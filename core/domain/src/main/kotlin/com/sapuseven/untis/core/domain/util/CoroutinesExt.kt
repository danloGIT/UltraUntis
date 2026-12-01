package com.sapuseven.untis.core.domain.util

import kotlinx.coroutines.CancellationException

inline fun <R> runSuspendCatching(block: () -> R): Result<R> = try {
	Result.success(block())
} catch (e: CancellationException) {
	throw e
} catch (e: Throwable) {
	Result.failure(e)
}
