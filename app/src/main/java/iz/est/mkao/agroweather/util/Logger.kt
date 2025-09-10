package iz.est.mkao.agroweather.util

import android.util.Log
import iz.est.mkao.agroweather.BuildConfig

/**
 * Centralized logging utility following Android best practices
 */
object Logger {

//    private const val TAG_PREFIX = "FarmWeather"

    fun d(tag: String, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, message, throwable)
        }
    }

    fun i(tag: String, message: String, throwable: Throwable? = null) {
        Log.i(tag, message, throwable)
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        Log.w(tag, message, throwable)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
    }
}
