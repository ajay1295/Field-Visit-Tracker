package com.fieldvisittracker.data

import androidx.work.*
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VisitRepository @Inject constructor(private val dao: VisitDao, private val work: WorkManager) {
    fun observeToday(): kotlinx.coroutines.flow.Flow<List<Visit>> {
        val now = Calendar.getInstance()
        val start = (now.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val end = start + TimeUnit.DAYS.toMillis(1)
        return dao.observeToday(start, end)
    }

    suspend fun add(shopName: String, outcome: VisitOutcome, note: String, photoPath: String) {
        val visit = Visit(UUID.randomUUID().toString(), shopName.trim(), outcome, note.trim(), System.currentTimeMillis(), photoPath = photoPath)
        dao.insert(visit)
        enqueue(visit.id)
    }

    suspend fun retry(id: String) { dao.setStatus(id, SyncStatus.PENDING); enqueue(id) }

    private fun enqueue(id: String) {
        val request = OneTimeWorkRequestBuilder<VisitSyncWorker>()
            .setInputData(workDataOf(VisitSyncWorker.KEY_ID to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        work.enqueueUniqueWork("visit-$id", ExistingWorkPolicy.KEEP, request)
    }
}
