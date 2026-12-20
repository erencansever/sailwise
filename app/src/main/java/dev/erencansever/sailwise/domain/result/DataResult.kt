package dev.erencansever.sailwise.domain.result

/**
 * Outcome of a data operation. Errors are modelled as values (not exceptions) so every
 * caller is forced by the compiler to handle them, and the UI can show a specific message.
 */
sealed interface DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>
    data class Failure(val error: DataError) : DataResult<Nothing>
}

sealed interface DataError {
    /** No connection, timeout, DNS failure... */
    data object Network : DataError

    /** The server answered with a non-2xx HTTP code. */
    data class Server(val code: Int) : DataError

    /** The response could not be parsed or contained invalid values. */
    data object Parsing : DataError
}

inline fun <T, R> DataResult<T>.map(transform: (T) -> R): DataResult<R> = when (this) {
    is DataResult.Success -> DataResult.Success(transform(data))
    is DataResult.Failure -> this
}
