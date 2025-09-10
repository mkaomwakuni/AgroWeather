package iz.est.mkao.agroweather

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import iz.est.mkao.agroweather.data.preferences.UserPreferences
import iz.est.mkao.agroweather.data.scheduler.IrrigationNotificationScheduler
import iz.est.mkao.agroweather.util.AppLifecycleObserver
import javax.inject.Inject
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import iz.est.mkao.agroweather.data.worker.IrrigationNotificationWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit

@HiltAndroidApp
class AgroWeatherApp : Application() {

    @Inject
    lateinit var irrigationNotificationScheduler: IrrigationNotificationScheduler

    @Inject
    lateinit var userPreferences: UserPreferences

    override fun onCreate() {
        super.onCreate()

        validateApiKeys()
        scheduleCriticalNotifications()
    }

    private fun validateApiKeys() {
        val missingKeys = mutableListOf<String>()

        if (BuildConfig.WEATHER_API_KEY == "your_weather_api_key_here") {
            missingKeys.add("WEATHER_API_KEY")
        }

        if (BuildConfig.GEMINI_API_KEY == "your_gemini_api_key_here") {
            missingKeys.add("GEMINI_API_KEY")
        }

        if (BuildConfig.NEWS_API_KEY == "your_news_api_key_here") {
            missingKeys.add("NEWS_API_KEY")
        }

        if (missingKeys.isNotEmpty()) {
            Log.w("AgroWeatherApp", "Missing API keys: ${missingKeys.joinToString(", ")}")
        }
    }

    private fun scheduleCriticalNotifications() {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)

        if (currentMonth in Calendar.MARCH..Calendar.OCTOBER) {
            val workRequest = PeriodicWorkRequestBuilder<IrrigationNotificationWorker>(
                repeatInterval = 6,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            ).setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            ).build()

            WorkManager.getInstance(this)
                .enqueueUniquePeriodicWork(
                    "critical_irrigation_check",
                    ExistingPeriodicWorkPolicy.KEEP,
                    workRequest
                )
        }
    }

    companion object {
        val WEATHER_API_KEY: String get() = BuildConfig.WEATHER_API_KEY
        val GEMINI_API_KEY: String get() = BuildConfig.GEMINI_API_KEY
        val NEWS_API_KEY: String get() = BuildConfig.NEWS_API_KEY
    }
}
