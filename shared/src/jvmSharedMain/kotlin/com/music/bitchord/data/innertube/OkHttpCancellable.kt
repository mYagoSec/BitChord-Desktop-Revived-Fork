package com.music.bitchord.data.innertube

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

/**
 * Executes an OkHttp request without pinning a coroutine worker to Call.execute().
 *
 * Cancelling the caller cancels the underlying Call as well, including while a response body is
 * being consumed in the callback. This matters for the stream resolver: its per-attempt timeout
 * must not leave a blocking network read running after the client walk has been abandoned.
 */
suspend fun <T> OkHttpClient.executeCancellable(
    request: Request,
    consume: (Response) -> T,
): T = suspendCancellableCoroutine { continuation ->
    val call = newCall(request)
    continuation.invokeOnCancellation { call.cancel() }

    try {
        call.enqueue(
            object : Callback {
                override fun onFailure(call: Call, error: IOException) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.failure(error))
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    val result = runCatching { response.use(consume) }
                    if (continuation.isActive) {
                        continuation.resumeWith(result)
                    }
                }
            },
        )
    } catch (failure: Throwable) {
        if (continuation.isActive) {
            continuation.resumeWith(Result.failure(failure))
        }
    }
}
