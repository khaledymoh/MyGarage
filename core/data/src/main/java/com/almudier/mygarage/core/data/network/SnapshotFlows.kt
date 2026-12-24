package com.almudier.mygarage.core.data.network

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val SERVER_CHECK_TIMEOUT_MS = 15_000L

/** The query's results as they change. An empty first answer is only sent when the server confirms it, see [FirstAnswerCheck]. */
internal fun <T> Query.snapshotFlow(transform: (QuerySnapshot) -> T): Flow<T> = callbackFlow {
    val answers = FirstAnswerCheck(
        scope = this,
        askServer = { get(Source.SERVER).await() },
        send = { trySend(transform(it)) },
        fail = { closeWithListenerError(it) },
    )
    val registration = addSnapshotListener { snapshot, error ->
        when {
            error != null -> closeWithListenerError(error)
            snapshot != null -> answers.onAnswer(snapshot, isUnconfirmedEmpty = snapshot.isEmpty && snapshot.metadata.isFromCache)
        }
    }
    awaitClose { registration.remove() }
}

/** The document as it changes. A missing document as first answer is only sent when the server confirms it, see [FirstAnswerCheck]. */
internal fun <T> DocumentReference.snapshotFlow(transform: (DocumentSnapshot) -> T): Flow<T> = callbackFlow {
    val answers = FirstAnswerCheck(
        scope = this,
        askServer = { get(Source.SERVER).await() },
        send = { trySend(transform(it)) },
        fail = { closeWithListenerError(it) },
    )
    val registration = addSnapshotListener { snapshot, error ->
        when {
            error != null -> closeWithListenerError(error)
            snapshot != null -> answers.onAnswer(snapshot, isUnconfirmedEmpty = !snapshot.exists() && snapshot.metadata.isFromCache)
        }
    }
    awaitClose { registration.remove() }
}

/**
 * Keeps "nothing stored on this phone" from looking like "nothing there".
 *
 * Firestore's first answer can be an empty one from its cache, offline but also online when the
 * same query was empty before. Such an answer is held while [askServer] is asked once: its result
 * is sent, or [fail] ends the flow when it fails or takes longer than [timeoutMs]. An answer the
 * listener sends in the meantime wins. After the first sent answer everything is sent as it comes.
 */
internal class FirstAnswerCheck<S : Any>(
    private val scope: CoroutineScope,
    private val askServer: suspend () -> S,
    private val send: (S) -> Unit,
    private val fail: (Throwable) -> Unit,
    private val timeoutMs: Long = SERVER_CHECK_TIMEOUT_MS,
) {
    // The listener and the check can answer on different threads.
    private val lock = Any()
    private var isSettled = false
    private var check: Job? = null

    fun onAnswer(answer: S, isUnconfirmedEmpty: Boolean) {
        synchronized(lock) {
            if (isSettled || !isUnconfirmedEmpty) {
                isSettled = true
                check?.cancel()
                send(answer)
            } else if (check == null) {
                check = scope.launch { checkWithServer() }
            }
        }
    }

    private suspend fun checkWithServer() {
        val result = try {
            withTimeoutOrNull(timeoutMs) { askServer() }
                ?.let { Result.success(it) }
                ?: Result.failure(NetworkException(NetworkError.Timeout))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
        synchronized(lock) {
            if (isSettled) return
            isSettled = true
            result.fold(send, fail)
        }
    }
}
