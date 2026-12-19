package com.fieldvisittracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class VisitOutcome(val label: String) {
    SUCCESSFUL("Successful"), CUSTOMER_UNAVAILABLE("Customer Unavailable"),
    FOLLOW_UP_REQUIRED("Follow-up Required"), NOT_INTERESTED("Not Interested")
}

enum class SyncStatus { PENDING, SYNCING, SYNCED, FAILED }

@Entity(tableName = "visits")
data class Visit(
    @PrimaryKey val id: String,
    val shopName: String,
    val outcome: VisitOutcome,
    val note: String,
    val timestamp: Long,
    val status: SyncStatus = SyncStatus.PENDING,
    val photoPath: String? = null
)

object VisitInputValidator {
    fun isValid(shopName: String, photoPath: String?): Boolean = shopName.isNotBlank() && !photoPath.isNullOrBlank()
}

object VisitFactory {
    fun create(
        shopName: String,
        outcome: VisitOutcome,
        note: String,
        photoPath: String,
        timestamp: Long = System.currentTimeMillis()
    ): Visit = Visit(
        id = UUID.randomUUID().toString(),
        shopName = shopName.trim(),
        outcome = outcome,
        note = note.trim(),
        timestamp = timestamp,
        status = SyncStatus.PENDING,
        photoPath = photoPath
    )
}
