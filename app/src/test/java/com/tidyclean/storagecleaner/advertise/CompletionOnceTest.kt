package com.tidyclean.storagecleaner.advertise

import org.junit.Assert.assertEquals
import org.junit.Test

class CompletionOnceTest {
    @Test
    fun completionOnce_forwards_only_the_first_completion() {
        val received = mutableListOf<Boolean>()
        val completion = CompletionOnce<Boolean> { received += it }

        completion.complete(true)
        completion.complete(false)

        assertEquals(listOf(true), received)
    }
}
