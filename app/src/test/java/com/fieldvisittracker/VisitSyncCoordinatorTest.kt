package com.fieldvisittracker

import com.fieldvisittracker.data.*
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class VisitSyncCoordinatorTest {
    @Test fun reportsSyncedOnlyWhenVisitAndPhotoBothSucceed() = runBlocking {
        val photo = tempPhoto()
        try {
            val api = RecordingApi(visitResult = true, photoResult = true)
            val visit = visitWith(photo)
            assertEquals(SyncAttemptOutcome.SYNCED, VisitSyncCoordinator(api).sync(visit, 0))
            assertEquals(1, api.visitCalls)
            assertEquals(1, api.photoCalls)
        } finally { photo.delete() }
    }

    @Test fun photoFailureRetriesWithStableIdempotencyKeys() = runBlocking {
        val photo = tempPhoto()
        try {
            val api = RecordingApi(visitResult = true, photoResult = false)
            val coordinator = VisitSyncCoordinator(api)
            val visit = visitWith(photo)

            assertEquals(SyncAttemptOutcome.RETRY, coordinator.sync(visit, 0))
            assertEquals(SyncAttemptOutcome.RETRY, coordinator.sync(visit, 1))
            assertEquals(listOf("${visit.id}:visit", "${visit.id}:visit"), api.visitKeys)
            assertEquals(listOf("${visit.id}:photo", "${visit.id}:photo"), api.photoKeys)
        } finally { photo.delete() }
    }

    @Test fun exhaustedRetriesFailAndMissingPhotoFailsWithoutApiCall() = runBlocking {
        val photo = tempPhoto()
        try {
            val api = RecordingApi(visitResult = false, photoResult = true)
            val coordinator = VisitSyncCoordinator(api)
            assertEquals(SyncAttemptOutcome.FAILED, coordinator.sync(visitWith(photo), RetryPolicy.MAX_RETRIES))
            assertEquals(SyncAttemptOutcome.FAILED, coordinator.sync(visitWith(File(photo.parentFile, "missing-photo")), 0))
            assertEquals(1, api.visitCalls)
            assertEquals(1, api.photoCalls)
        } finally { photo.delete() }
    }

    @Test fun apiExceptionUsesRetryPolicy() = runBlocking {
        val photo = tempPhoto()
        try {
            val api = object : VisitApi {
                override suspend fun submitVisit(visit: Visit, idempotencyKey: String): Boolean = throw IOException("temporary failure")
                override suspend fun uploadPhoto(visitId: String, photo: File, idempotencyKey: String): Boolean = true
            }
            val coordinator = VisitSyncCoordinator(api)
            assertEquals(SyncAttemptOutcome.RETRY, coordinator.sync(visitWith(photo), 0))
            assertEquals(SyncAttemptOutcome.FAILED, coordinator.sync(visitWith(photo), RetryPolicy.MAX_RETRIES))
        } finally { photo.delete() }
    }

    private fun tempPhoto(): File = File.createTempFile("visit-photo", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
    private fun visitWith(photo: File) = VisitFactory.create("Shop", VisitOutcome.SUCCESSFUL, "", photo.absolutePath, 1L)

    private class RecordingApi(
        private val visitResult: Boolean,
        private val photoResult: Boolean
    ) : VisitApi {
        var visitCalls = 0
        var photoCalls = 0
        val visitKeys = mutableListOf<String>()
        val photoKeys = mutableListOf<String>()
        override suspend fun submitVisit(visit: Visit, idempotencyKey: String): Boolean {
            visitCalls++
            visitKeys += idempotencyKey
            return visitResult
        }
        override suspend fun uploadPhoto(visitId: String, photo: File, idempotencyKey: String): Boolean {
            photoCalls++
            photoKeys += idempotencyKey
            return photoResult
        }
    }
}
