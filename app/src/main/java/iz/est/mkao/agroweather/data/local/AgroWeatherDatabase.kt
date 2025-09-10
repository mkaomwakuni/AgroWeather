package iz.est.mkao.agroweather.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import iz.est.mkao.agroweather.data.local.converters.WeatherConverters
import iz.est.mkao.agroweather.data.local.converters.NewsConverters
import iz.est.mkao.agroweather.data.local.dao.*
import iz.est.mkao.agroweather.data.local.entities.*
import iz.est.mkao.agroweather.data.model.ChatMessage
import iz.est.mkao.agroweather.data.model.ChatSession
import iz.est.mkao.agroweather.util.Constants

@Database(
    entities = [
        ChatMessage::class,
        ChatSession::class,
        WeatherCacheEntity::class,
        NewsCacheEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(
    RoomConverters::class,
    WeatherConverters::class,
    NewsConverters::class
)
abstract class AgroWeatherDatabase : RoomDatabase() {

    abstract fun chatDao(): ChatDao
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun newsCacheDao(): NewsCacheDao

    companion object {
        @Volatile
        private var INSTANCE: AgroWeatherDatabase? = null

        fun getInstance(context: Context): AgroWeatherDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AgroWeatherDatabase::class.java,
                    Constants.Database.DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration() // For development - remove in production
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)

                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS weather_cache (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    location TEXT NOT NULL,
                                    data TEXT NOT NULL,
                                    timestamp INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )

                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS news_cache (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    category TEXT NOT NULL,
                                    data TEXT NOT NULL,
                                    timestamp INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                        }
                    })
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}
