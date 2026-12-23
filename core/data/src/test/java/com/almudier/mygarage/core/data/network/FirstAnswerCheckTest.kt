package com.almudier.mygarage.core.data.network

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FirstAnswerCheckTest {
    private val empty = emptyList<String>()
    private val cars = listOf("BMW")
    private val sent = mutableListOf<List<String>>()
    private val failures = mutableListOf<Throwable>()
    private var asked = 0

    private fun TestScope.check(
        scope: CoroutineScope = backgroundScope,
        server: suspend () -> List<String> = { error("The server must not be asked") },
    ) = FirstAnswerCheck(
        scope = scope,
        askServer = {
            asked++
            server()
        },
        send = { sent += it },
        fail = { failures += it },
        timeoutMs = 15_000,
    )

    @Test
    fun `stored data is sent at once`() = runTest {
        check().onAnswer(cars, isUnconfirmedEmpty = false)
        runCurrent()
        assertEquals(listOf(cars), sent)
        assertEquals(0, asked)
    }

    @Test
    fun `an empty answer from the server is sent at once`() = runTest {
        check().onAnswer(empty, isUnconfirmedEmpty = false)
        runCurrent()
        assertEquals(listOf(empty), sent)
        assertEquals(0, asked)
    }

    @Test
    fun `an empty answer from the cache waits until the server confirms it`() = runTest {
        val server = CompletableDeferred<List<String>>()
        check { server.await() }.onAnswer(empty, isUnconfirmedEmpty = true)
        runCurrent()
        assertTrue(sent.isEmpty())

        server.complete(empty)
        runCurrent()

        assertEquals(listOf(empty), sent)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `the server's data is sent when the cache was wrong`() = runTest {
        check { cars }.onAnswer(empty, isUnconfirmedEmpty = true)
        runCurrent()
        assertEquals(listOf(cars), sent)
    }

    @Test
    fun `when the server can't be asked it fails instead of sending the empty answer`() = runTest {
        check { throw IllegalStateException("offline") }.onAnswer(empty, isUnconfirmedEmpty = true)
        runCurrent()
        assertTrue(sent.isEmpty())
        assertEquals("offline", failures.single().message)
    }

    @Test
    fun `it fails with a timeout after 15 seconds`() = runTest {
        check { awaitCancellation() }.onAnswer(empty, isUnconfirmedEmpty = true)
        advanceTimeBy(15_000)
        assertTrue(failures.isEmpty())
        runCurrent()
        assertEquals(NetworkError.Timeout, (failures.single() as NetworkException).error)
        assertTrue(sent.isEmpty())
    }

    @Test
    fun `an answer that arrives during the check wins`() = runTest {
        val server = CompletableDeferred<List<String>>()
        val check = check { server.await() }
        check.onAnswer(empty, isUnconfirmedEmpty = true)
        runCurrent()

        check.onAnswer(cars, isUnconfirmedEmpty = false)
        server.completeExceptionally(IllegalStateException("offline"))
        advanceTimeBy(20_000)

        assertEquals(listOf(cars), sent)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun `an empty answer after something was sent is sent`() = runTest {
        val check = check()
        check.onAnswer(cars, isUnconfirmedEmpty = false)
        check.onAnswer(empty, isUnconfirmedEmpty = true)
        runCurrent()
        assertEquals(listOf(cars, empty), sent)
        assertEquals(0, asked)
    }

    @Test
    fun `the server is asked only once`() = runTest {
        val check = check { awaitCancellation() }
        repeat(2) { check.onAnswer(empty, isUnconfirmedEmpty = true) }
        runCurrent()
        assertEquals(1, asked)
    }

    @Test
    fun `leaving the screen ends the check silently`() = runTest {
        val screen = CoroutineScope(backgroundScope.coroutineContext + Job())
        check(screen) { awaitCancellation() }.onAnswer(empty, isUnconfirmedEmpty = true)
        runCurrent()
        screen.cancel()
        advanceTimeBy(20_000)
        assertTrue(sent.isEmpty())
        assertTrue(failures.isEmpty())
    }
}
