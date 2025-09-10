package iz.est.mkao.agroweather.di

import android.app.Application
import android.content.Context
import com.google.ai.client.generativeai.GenerativeModel
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import iz.est.mkao.agroweather.AgroWeatherApp
import iz.est.mkao.agroweather.BuildConfig
import iz.est.mkao.agroweather.data.api.NewsApiService
import iz.est.mkao.agroweather.data.api.WeatherApiService
import iz.est.mkao.agroweather.data.local.AgroWeatherDatabase
import iz.est.mkao.agroweather.data.local.ChatDao
import iz.est.mkao.agroweather.data.preferences.UserPreferences
import iz.est.mkao.agroweather.data.repository.ChatRepository
import iz.est.mkao.agroweather.data.repository.ChatRepositoryImpl
import iz.est.mkao.agroweather.data.repository.CityRepository
import iz.est.mkao.agroweather.data.repository.NewsRepository
import iz.est.mkao.agroweather.data.repository.NewsRepositoryImpl
import iz.est.mkao.agroweather.data.repository.WeatherRepositoryImpl
import iz.est.mkao.agroweather.domain.repository.WeatherRepository
import iz.est.mkao.agroweather.util.AppLifecycleObserver
import iz.est.mkao.agroweather.util.Logger
import iz.est.mkao.agroweather.util.TemperatureUtils
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAgroWeatherDatabase(
        @ApplicationContext context: Context,
    ): AgroWeatherDatabase {
        return AgroWeatherDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideChatDao(database: AgroWeatherDatabase): ChatDao {
        return database.chatDao()
    }

    @Provides
    @Singleton
    fun provideWeatherCacheDao(database: AgroWeatherDatabase): iz.est.mkao.agroweather.data.local.dao.WeatherCacheDao {
        return database.weatherCacheDao()
    }

    @Provides
    @Singleton
    fun provideNewsCacheDao(database: AgroWeatherDatabase): iz.est.mkao.agroweather.data.local.dao.NewsCacheDao {
        return database.newsCacheDao()
    }

    @Provides
    @Singleton
    fun provideGenerativeModel(): GenerativeModel {
        // Uses Gemini 1.5 Flash Latest model
        return GenerativeModel(
            modelName = "gemini-2.0-flash",
            apiKey = AgroWeatherApp.GEMINI_API_KEY,
        )
    }

    @Provides
    @Singleton
    fun provideChatRepository(
        chatDao: ChatDao,
        generativeModel: GenerativeModel,
    ): ChatRepository {
        return ChatRepositoryImpl(chatDao, generativeModel)
    }

    @Provides
    @Singleton
    fun provideCacheDir(@ApplicationContext context: Context): File {
        return File(context.cacheDir, "http_cache")
    }

    @Provides
    @Singleton
    fun provideCache(cacheDir: File): Cache {
        return Cache(cacheDir, 10 * 1024 * 1024)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        @ApplicationContext context: Context,
        cache: Cache,
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .cache(cache)
            .addInterceptor { chain ->
                val request = chain.request()
                chain.proceed(request)
            }

        // Add logging interceptor only in debug mode
        if (BuildConfig.DEBUG) {
            val loggingInterceptor = HttpLoggingInterceptor { message ->
                Logger.d("HTTP", message)
            }
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY)
            builder.addInterceptor(loggingInterceptor)
        }

        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideWeatherApiService(retrofit: Retrofit): WeatherApiService {
        return retrofit.create(WeatherApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideWeatherRepository(
        weatherApiService: WeatherApiService,
    ): WeatherRepository {
        return WeatherRepositoryImpl(weatherApiService)
    }

    @Provides
    @Singleton
    fun provideCityRepository(): CityRepository {
        return CityRepository()
    }

    // Domain use cases
    @Provides
    @Singleton
    fun provideCalculateIrrigationSuitabilityUseCase(): iz.est.mkao.agroweather.domain.usecase.irrigation.CalculateIrrigationSuitabilityUseCase {
        return iz.est.mkao.agroweather.domain.usecase.irrigation.CalculateIrrigationSuitabilityUseCase()
    }

    @Provides
    @Singleton
    fun provideGetWeatherGradientUseCase(): iz.est.mkao.agroweather.domain.usecase.weather.GetWeatherGradientUseCase {
        return iz.est.mkao.agroweather.domain.usecase.weather.GetWeatherGradientUseCase()
    }

    @Provides
    @Singleton
    fun provideGetWeatherDescriptionsUseCase(): iz.est.mkao.agroweather.domain.usecase.weather.GetWeatherDescriptionsUseCase {
        return iz.est.mkao.agroweather.domain.usecase.weather.GetWeatherDescriptionsUseCase()
    }

    @Provides 
    @Singleton
    fun provideNewsRepository(newsApiService: NewsApiService): NewsRepository {
        return NewsRepositoryImpl(newsApiService)
    }

    @Provides
    @Singleton
    @NewsRetrofit
    fun provideNewsRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://newsapi.org/v2/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideNewsApiService(@NewsRetrofit retrofit: Retrofit): NewsApiService {
        return retrofit.create(NewsApiService::class.java)
    }



    @Provides
    @Singleton
    fun provideTemperatureUtils(
        userPreferences: UserPreferences,
    ): TemperatureUtils {
        return TemperatureUtils(userPreferences)
    }

    @Provides
    @Singleton
    fun provideUserPreferences(
        @ApplicationContext context: Context,
    ): UserPreferences {
        return UserPreferences(context)
    }

    @Provides
    @Singleton
    fun provideAppLifecycleObserver(): AppLifecycleObserver {
        return AppLifecycleObserver()
    }
}
