package dev.erencansever.sailwise.data

import dev.erencansever.sailwise.domain.result.DataError
import dev.erencansever.sailwise.domain.result.DataResult
import java.io.IOException
import java.time.DateTimeException
import kotlin.coroutines.cancellation.CancellationException
import retrofit2.HttpException

/**
 * Runs [block] and converts expected failures into [DataResult.Failure].
 * CancellationException is always rethrown: swallowing it would break structured concurrency.
 */
internal suspend fun <T> safeCall(block: suspend () -> T): DataResult<T> = try {
    DataResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    DataResult.Failure(DataError.Server(e.code()))
} catch (e: IOException) {
    DataResult.Failure(DataError.Network)
} catch (e: IllegalArgumentException) { // includes kotlinx.serialization.SerializationException
    DataResult.Failure(DataError.Parsing)
} catch (e: DateTimeException) {
    DataResult.Failure(DataError.Parsing)
}
