package com.fieldvisittracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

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
