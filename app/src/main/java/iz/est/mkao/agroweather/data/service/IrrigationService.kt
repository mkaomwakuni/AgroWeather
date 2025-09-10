package iz.est.mkao.agroweather.data.service

import iz.est.mkao.agroweather.data.model.DayWeather
import iz.est.mkao.agroweather.data.model.IrrigationParameters
import iz.est.mkao.agroweather.data.model.IrrigationRecommendation
import iz.est.mkao.agroweather.data.model.WeatherResponse
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Service for analyzing weather data and providing irrigation recommendations
 */
class IrrigationService {

    /**
     * Analyze weather data and determine the best days for irrigation
     * @param weatherData The weather data to analyze
     * @param parameters Custom irrigation parameters (optional)
     * @return List of irrigation recommendations sorted by score (best days first)
     */
    fun analyzeBestDaysToIrrigate(
        weatherData: WeatherResponse,
        parameters: IrrigationParameters = IrrigationParameters(),
    ): List<IrrigationRecommendation> {
        val recommendations = mutableListOf<IrrigationRecommendation>()
        val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        val daysToAnalyze = weatherData.days.take(parameters.daysToConsider)

        for (day in daysToAnalyze) {
            if (day.precip > 5.0) {
                continue
            }

            val date = LocalDate.parse(day.datetime, dateFormatter)

            val soilMoistureScore = day.soilMoisture?.let {
                calculateSoilMoistureScore(it, parameters.minSoilMoisture)
            } ?: 0.5f

            val precipProbScore = calculatePrecipProbabilityScore(
                day.precipprob,
                parameters.maxPrecipProbability,
            )

            val windScore = calculateWindScore(day.windspeed, parameters.maxWindSpeed)

            val tempScore = calculateTemperatureScore(
                day.temp,
                parameters.optimalTemperatureRange.first,
                parameters.optimalTemperatureRange.second,
            )


            val overallScore = calculateOverallScore(
                soilMoistureScore = soilMoistureScore,
                precipProbScore = precipProbScore,
                windScore = windScore,
                tempScore = tempScore,
            )

            val reason = generateRecommendationReason(
                day,
                overallScore,
                soilMoistureScore,
                precipProbScore,
                windScore,
                tempScore,
            )

            val recommendation = IrrigationRecommendation(
                date = date,
                score = overallScore,
                soilMoisture = day.soilMoisture,
                soilTemperature = day.soilTemperature,
                precipitation = day.precip,
                precipitationProbability = day.precipprob,
                evapotranspiration = day.evapotranspiration,
                temperature = day.temp,
                humidity = day.humidity,
                windSpeed = day.windspeed,
                conditions = day.conditions,
                recommendationReason = reason,
            )

            recommendations.add(recommendation)
        }

        return recommendations.sortedByDescending { it.score }
    }

    /**
     * Calculate soil moisture score component
     */
    private fun calculateSoilMoistureScore(
        soilMoisture: Double,
        minThreshold: Double,
    ): Float {
        if (soilMoisture <= minThreshold) {
            return 1.0f
        } else {
            return ((1.0 - ((soilMoisture - minThreshold) / (1.0 - minThreshold))).toFloat()).coerceIn(
                0.0f,
                1.0f
            )
        }
    }

    /**
     * Calculate precipitation probability score component
     */
    private fun calculatePrecipProbabilityScore(
        precipProbability: Double,
        maxThreshold: Double,
    ): Float {
        if (precipProbability >= maxThreshold) {
            return 0.0f
        } else {
            return ((1.0 - (precipProbability / maxThreshold)).toFloat()).coerceIn(0.0f, 1.0f)
        }
    }

    /**
     * Calculate wind score component
     */
    private fun calculateWindScore(
        windSpeed: Double,
        maxThreshold: Double,
    ): Float {
        if (windSpeed >= maxThreshold) {
            return 0.0f
        } else {
            return (1.0 - (windSpeed / maxThreshold)).toFloat().coerceIn(0.0f, 1.0f)
        }
    }

    /**
     * Calculate temperature score component
     */
    private fun calculateTemperatureScore(
        temperature: Double,
        minOptimal: Double,
        maxOptimal: Double,
    ): Float {
        return when {
            temperature in minOptimal..maxOptimal -> 1.0f
            temperature < minOptimal -> {
                (0.5 + (temperature / (2 * minOptimal))).toFloat().coerceIn(0.0f, 1.0f)
            }
            else -> {
                (1.0 - ((temperature - maxOptimal) / maxOptimal) * 0.5).toFloat().coerceIn(0.0f, 1.0f)
            }
        }
    }

    /**
     * Calculate overall irrigation score using weighted components
     */
    private fun calculateOverallScore(
        soilMoistureScore: Float,
        precipProbScore: Float,
        windScore: Float,
        tempScore: Float,
    ): Float {
        val totalScore = (soilMoistureScore * 0.4f) +
            (precipProbScore * 0.3f) +
            (windScore * 0.2f) +
            (tempScore * 0.1f)

        return totalScore.coerceIn(0.0f, 1.0f)
    }

    /**
     * Generate a human-readable recommendation reason
     */
    private fun generateRecommendationReason(
        day: DayWeather,
        overallScore: Float,
        soilMoistureScore: Float,
        precipProbScore: Float,
        windScore: Float,
        tempScore: Float,
    ): String {
        val sb = StringBuilder()

        when {
            overallScore >= 0.8 -> sb.append("Highly recommended for irrigation. ")
            overallScore >= 0.6 -> sb.append("Good conditions for irrigation. ")
            overallScore >= 0.4 -> sb.append("Moderate conditions for irrigation. ")
            else -> sb.append("Not recommended for irrigation. ")
        }

        if (soilMoistureScore > 0.7) {
            sb.append("Soil moisture is low. ")
        }

        if (precipProbScore < 0.3) {
            sb.append("High chance of rain. ")
        } else {
            sb.append("Low chance of rain. ")
        }

        if (windScore < 0.5) {
            sb.append("Wind conditions may affect irrigation effectiveness. ")
        }

        if (tempScore < 0.5) {
            sb.append("Temperature conditions are not optimal. ")
        }

        return sb.toString().trim()
    }
}
