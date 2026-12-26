package com.music.bitchord.desktop

import kotlinx.coroutines.CancellationException

/**
 * Like [runCatching], but keeps structured coroutine cancellation meaningful.
 *
 * Use at suspend request boundaries where ordinary failures should be returned as [Result],
 * while cancellation must stop the caller instead of being reported as a normal failure.
 */
internal suspend fun <T> runCatchingPreservingCancellation(
    block: suspend () -> T,
): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Throwable) {
    Result.failure(failure)
}
