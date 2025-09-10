package iz.est.mkao.agroweather.util

object Constants {
    
    object Network {
        const val CONNECT_TIMEOUT = 30L
        const val READ_TIMEOUT = 30L
        const val WRITE_TIMEOUT = 30L
        const val CACHE_SIZE = 10L * 1024 * 1024 // 10 MB
    }
    
    object Weather {
        const val HEAT_STRESS_THRESHOLD = 30.0
        const val COLD_STRESS_THRESHOLD = 5.0
        const val HIGH_PRECIPITATION_PROBABILITY = 70.0
        const val HIGH_WIND_SPEED_THRESHOLD = 25.0
        const val MAX_FORECAST_DAYS = 16
        const val DEFAULT_FORECAST_DAYS = 7
    }
    
    object Irrigation {
        const val WARM_SEASON_CROP_MIN_SOIL_TEMP = 15.0
        const val COOL_SEASON_CROP_MIN_SOIL_TEMP = 4.0
        const val SANDY_SOIL_IRRIGATE_THRESHOLD = 0.5
        const val LOAMY_SOIL_IRRIGATE_THRESHOLD = 0.35
        const val CLAY_SOIL_IRRIGATE_THRESHOLD = 0.45
        const val HIGH_PRECIPITATION_THRESHOLD = 0.5
        const val DEFAULT_SOIL_MOISTURE = 0.4
        const val DEFAULT_SOIL_TEMPERATURE = 18.0
    }
    
    object Database {
        const val DATABASE_NAME = "farm_weather_database"
        const val DATABASE_VERSION = 1
        const val WEATHER_CACHE_DURATION = 30 * 60 * 1000L // 30 minutes
        const val NEWS_CACHE_DURATION = 60 * 60 * 1000L // 1 hour

        // Table names
        const val WEATHER_CACHE_TABLE = "weather_cache"
        const val NEWS_CACHE_TABLE = "news_cache"
    }
    
    object Notifications {
        const val IRRIGATION_CHANNEL_ID = "irrigation_notifications"
        const val WEATHER_ALERTS_CHANNEL_ID = "weather_alerts"
        const val IRRIGATION_NOTIFICATION_ID = 1001
        const val WEATHER_ALERT_NOTIFICATION_ID = 1002
        const val IRRIGATION_CHECK_WORK_TAG = "irrigation_check_work"
    }
}
