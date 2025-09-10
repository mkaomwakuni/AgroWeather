package iz.est.mkao.agroweather.util

import android.util.Log
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Simple centralized error handling utility
 */
object ErrorHandler {

    private const val TAG = "ErrorHandler"

    /**
     * Convert exceptions to user-friendly error messages
     */
    fun getErrorMessage(throwable: Throwable): String {
        return getSimpleErrorMessage(throwable)
    }

    fun handleError(tag: String, message: String, throwable: Throwable? = null): String {
        val errorMsg = throwable?.localizedMessage ?: message
        Log.e(tag, "$message: $errorMsg", throwable)
        return errorMsg
    }

    fun getSimpleErrorMessage(throwable: Throwable): String {
        return when (throwable) {
            is UnknownHostException,
            is ConnectException -> "No internet connection"

            is SocketTimeoutException -> "Connection timeout"
            is HttpException -> when (throwable.code()) {
                401 -> "Authentication failed"
                403 -> "Access forbidden"
                404 -> "Requested resource not found"
                429 -> "Too many requests"
                500, 502, 503, 504 -> "Server error"
                else -> "Server error (${throwable.code()})"
            }
            is IOException -> "Network error"
            else -> throwable.localizedMessage ?: "Unknown error occurred"
        }
    }

    /**
     * Check if error is recoverable (can retry)
     */
    fun isRecoverableError(throwable: Throwable): Boolean {
        return when (throwable) {
            is SocketTimeoutException,
            is UnknownHostException,
            is ConnectException,
            is IOException -> true

            is HttpException -> throwable.code() in listOf(408, 429, 500, 502, 503, 504)

            else -> false
        }
    }

    /**
     * Determine retry delay based on error type
     */
    fun getRetryDelay(throwable: Throwable, attempt: Int): Long {
        val baseDelay = when (throwable) {
            is HttpException -> when (throwable.code()) {
                429 -> 60000L // Rate limited - wait 1 minute
                else -> 1000L
            }
            is SocketTimeoutException -> 2000L
            else -> 1000L
        }

        // Exponential backoff with jitter
        return baseDelay * (attempt + 1) + (0..1000).random()
    }
}
