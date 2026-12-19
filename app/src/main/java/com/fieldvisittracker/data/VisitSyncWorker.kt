package com.fieldvisittracker.data

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.io.File
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

interface VisitApi {
    suspend fun submitVisit(visit: Visit, idempotencyKey: String): Boolean
    suspend fun uploadPhoto(visitId: String, photo: File, idempotencyKey: String): Boolean
}

enum class SyncAttemptOutcome { SYNCED, RETRY, FAILED }

class VisitSyncCoordinator @javax.inject.Inject constructor(private val api: VisitApi) {
    suspend fun sync(visit: Visit, attempt: Int): SyncAttemptOutcome {
        val photo = visit.photoPath?.let(::File)
        if (photo == null || !photo.exists() || photo.length() == 0L) return SyncAttemptOutcome.FAILED
        return try {
            val visitSent = api.submitVisit(visit, "${visit.id}:visit")
            val photoSent = api.uploadPhoto(visit.id, photo, "${visit.id}:photo")
            if (visitSent && photoSent) SyncAttemptOutcome.SYNCED
            else if (RetryPolicy.shouldRetry(attempt)) SyncAttemptOutcome.RETRY
            else SyncAttemptOutcome.FAILED
        } catch (error: Exception) {
            if (RetryPolicy.shouldRetry(attempt)) SyncAttemptOutcome.RETRY else SyncAttemptOutcome.FAILED
        }
    }
}

class FakeVisitApi @javax.inject.Inject constructor(@ApplicationContext context: Context) : VisitApi {
    private val idempotency = context.getSharedPreferences("fake_api_idempotency", Context.MODE_PRIVATE)

    override suspend fun submitVisit(visit: Visit, idempotencyKey: String): Boolean {
        delay(700)
        if (wasAccepted("visits", idempotencyKey)) return true
        if (idempotencyKey.hashCode().absoluteValue % 5 == 0 && markOnce("failed_visits", idempotencyKey)) return false
        accept("visits", idempotencyKey)
        return true
    }

    override suspend fun uploadPhoto(visitId: String, photo: File, idempotencyKey: String): Boolean {
        delay(900)
        if (!photo.exists() || photo.length() == 0L) return false
        if (wasAccepted("photos", idempotencyKey)) return true
        if (idempotencyKey.hashCode().absoluteValue % 7 == 0 && markOnce("failed_photos", idempotencyKey)) return false
        accept("photos", idempotencyKey)
        return true
    }

    @Synchronized private fun wasAccepted(type: String, key: String): Boolean = idempotency.getStringSet(type, mutableSetOf()).orEmpty().contains(key)
    @Synchronized private fun markOnce(type: String, key: String): Boolean {
        val keys = idempotency.getStringSet(type, mutableSetOf()).orEmpty().toMutableSet()
        if (!keys.add(key)) return false
        return idempotency.edit().putStringSet(type, keys).commit()
    }
    @Synchronized private fun accept(type: String, key: String) {
        val keys = idempotency.getStringSet(type, mutableSetOf()).orEmpty().toMutableSet()
        if (keys.add(key)) idempotency.edit().putStringSet(type, keys).commit()
    }
}

@HiltWorker
class VisitSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val dao: VisitDao,
    private val coordinator: VisitSyncCoordinator
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_ID) ?: return Result.failure()
        val visit = dao.get(id) ?: return Result.success()
        dao.setStatus(id, SyncStatus.SYNCING)
        return when (coordinator.sync(visit, runAttemptCount)) {
            SyncAttemptOutcome.SYNCED -> {
                dao.setStatus(id, SyncStatus.SYNCED)
                Result.success()
            }
            SyncAttemptOutcome.RETRY -> {
                dao.setStatus(id, SyncStatus.PENDING)
                Result.retry()
            }
            SyncAttemptOutcome.FAILED -> {
                dao.setStatus(id, SyncStatus.FAILED)
                Result.success()
            }
        }
    }
    companion object { const val KEY_ID = "visit_id" }
}

object RetryPolicy {
    const val MAX_RETRIES = 4
    fun shouldRetry(attempt: Int): Boolean = attempt < MAX_RETRIES
}
