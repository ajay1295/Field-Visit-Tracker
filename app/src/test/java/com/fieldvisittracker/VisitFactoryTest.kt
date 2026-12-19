package com.fieldvisittracker

import com.fieldvisittracker.data.*
import org.junit.Assert.*
import org.junit.Test

class VisitFactoryTest {
    @Test fun createsPendingVisitWithNormalizedFieldsAndPhoto() {
        val visit = VisitFactory.create(
            shopName = "  Corner Market  ",
            outcome = VisitOutcome.FOLLOW_UP_REQUIRED,
            note = "  Call next week  ",
            photoPath = "/private/shop-front.jpg",
            timestamp = 1234L
        )

        assertEquals("Corner Market", visit.shopName)
        assertEquals("Call next week", visit.note)
        assertEquals(VisitOutcome.FOLLOW_UP_REQUIRED, visit.outcome)
        assertEquals("/private/shop-front.jpg", visit.photoPath)
        assertEquals(1234L, visit.timestamp)
        assertEquals(SyncStatus.PENDING, visit.status)
        assertTrue(visit.id.isNotBlank())
        assertNotEquals(visit.id, VisitFactory.create("Shop", VisitOutcome.SUCCESSFUL, "", "/photo").id)
    }

    @Test fun formRequiresShopNameAndPhoto() {
        assertFalse(VisitInputValidator.isValid("Shop", null))
        assertFalse(VisitInputValidator.isValid("Shop", "  "))
        assertFalse(VisitInputValidator.isValid("  ", "/photo"))
        assertTrue(VisitInputValidator.isValid("Shop", "/photo"))
    }
}
