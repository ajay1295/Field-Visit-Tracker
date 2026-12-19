package com.fieldvisittracker

import com.fieldvisittracker.data.RetryPolicy
import org.junit.Assert.*
import org.junit.Test

class RetryPolicyTest {
    @Test fun retriesInitialAndIntermediateFailures() {
        assertTrue(RetryPolicy.shouldRetry(0))
        assertTrue(RetryPolicy.shouldRetry(1))
        assertTrue(RetryPolicy.shouldRetry(3))
    }

    @Test fun stopsAfterConfiguredRetryLimit() {
        assertFalse(RetryPolicy.shouldRetry(RetryPolicy.MAX_RETRIES))
        assertFalse(RetryPolicy.shouldRetry(RetryPolicy.MAX_RETRIES + 1))
    }
}
