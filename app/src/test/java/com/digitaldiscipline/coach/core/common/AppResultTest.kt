package com.digitaldiscipline.coach.core.common

import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppResultTest {

    @Test
    fun `map transforms Success value and preserves Error`() {
        val success: AppResult<Int> = AppResult.Success(21)
        val mapped = success.map { it * 2 }
        assertEquals(AppResult.Success(42), mapped)
        assertEquals(42, mapped.getOrNull())

        val error: AppResult<Int> = AppResult.Error(message = "Storage unavailable")
        val mappedError = error.map { it * 2 }
        assertEquals(error, mappedError)
        assertNull(mappedError.getOrNull())
    }

    @Test
    fun `runCatchingResult returns Success on normal execution`() {
        val result = runCatchingResult { "steady" }
        assertEquals(AppResult.Success("steady"), result)
    }

    @Test
    fun `runCatchingResult converts non-cancellation exceptions to Error`() {
        val result = runCatchingResult<String>(fallbackMessage = "fallback") {
            throw IllegalStateException("disk full")
        }
        assertTrue(result is AppResult.Error)
        val error = result as AppResult.Error
        assertEquals("disk full", error.message)
        assertTrue(error.cause is IllegalStateException)
    }

    @Test(expected = CancellationException::class)
    fun `runCatchingResult rethrows CancellationException`() {
        runCatchingResult<Unit> {
            throw CancellationException("job cancelled")
        }
    }
}
