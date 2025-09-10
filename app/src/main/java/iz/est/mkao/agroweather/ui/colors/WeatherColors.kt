package iz.est.mkao.agroweather.ui.colors

import androidx.compose.ui.graphics.Color
import iz.est.mkao.agroweather.domain.model.WeatherThemeColors

/**
 * Weather-based color theme provider
 */
object WeatherColors {

    /**
     * Get weather-appropriate colors based on weather conditions and temperature
     */
    fun getWeatherColors(iconCode: String, temperature: Double): WeatherThemeColors {
        return when {
            iconCode.contains("clear") && temperature > 25 -> WeatherThemeColors(
                primary = Color(0xFFFFD700), // Gold
                secondary = Color(0xFFFF8C00), // Dark orange
                accent = Color(0xFFFF6B35), // Red orange
            )

            iconCode.contains("clear") -> WeatherThemeColors(
                primary = Color(0xFF87CEEB), // Sky blue
                secondary = Color(0xFF4682B4), // Steel blue
                accent = Color(0xFF1E88E5), // Blue
            )

            iconCode.contains("rain") || iconCode.contains("showers") -> WeatherThemeColors(
                primary = Color(0xFF708090), // Slate gray
                secondary = Color(0xFF4682B4), // Steel blue
                accent = Color(0xFF2F4F4F), // Dark slate gray
            )

            iconCode.contains("cloudy") || iconCode.contains("overcast") -> WeatherThemeColors(
                primary = Color(0xFFB0C4DE), // Light steel blue
                secondary = Color(0xFF778899), // Light slate gray
                accent = Color(0xFF696969), // Dim gray
            )

            iconCode.contains("partly") -> WeatherThemeColors(
                primary = Color(0xFF87CEFA), // Light sky blue
                secondary = Color(0xFF4A90E2), // Blue
                accent = Color(0xFF1976D2), // Primary blue
            )

            iconCode.contains("night") -> WeatherThemeColors(
                primary = Color(0xFF191970), // Midnight blue
                secondary = Color(0xFF483D8B), // Dark slate blue
                accent = Color(0xFF2F2F4F), // Dark slate gray
            )

            iconCode.contains("thunder") || iconCode.contains("storm") -> WeatherThemeColors(
                primary = Color(0xFF2F2F2F), // Dark gray
                secondary = Color(0xFF4B0082), // Indigo
                accent = Color(0xFF8B008B), // Dark magenta
            )

            iconCode.contains("snow") -> WeatherThemeColors(
                primary = Color(0xFFF0F8FF), // Alice blue
                secondary = Color(0xFFE6E6FA), // Lavender
                accent = Color(0xFFD3D3D3), // Light gray
            )

            else -> WeatherThemeColors(
                primary = Color(0xFF4A90E2),
                secondary = Color(0xFF7BB3F7),
                accent = Color(0xFF6BA6CD),
            )
        }
    }
}