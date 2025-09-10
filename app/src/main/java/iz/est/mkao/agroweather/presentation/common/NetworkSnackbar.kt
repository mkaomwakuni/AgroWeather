package iz.est.mkao.agroweather.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import iz.est.mkao.agroweather.R
import iz.est.mkao.agroweather.util.NetworkUtils

/**
 * A network connectivity indicator snackbar component.
 * Features:
 * - Shows warning when network is unavailable
 * - Automatically hides when network is available
 * - Consistent Material Design styling
 * - Proper accessibility support
 *
 * @param modifier Modifier for customizing the component's appearance
 * @param isVisible Controls whether the snackbar should be shown (when network check fails)
 */
@Composable
fun NetworkSnackbar(
    modifier: Modifier = Modifier,
    isVisible: Boolean = true
) {
    val context = LocalContext.current
    val isNetworkAvailable = NetworkUtils.isNetworkAvailable(context)

    // Only show when explicitly visible AND network is unavailable
    if (isVisible && !isNetworkAvailable) {
        NetworkErrorContent(modifier = modifier)
    }
}

/**
 * Internal composable for rendering the network error content.
 * Separated to follow Single Responsibility Principle.
 *
 * @param modifier Modifier for styling
 */
@Composable
private fun NetworkErrorContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.error,
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            NetworkErrorIcon()
            Spacer(modifier = Modifier.width(8.dp))
            NetworkErrorText()
        }
    }
}

/**
 * Network error icon component.
 * Separated for reusability and maintainability (DRY principle).
 */
@Composable
private fun NetworkErrorIcon() {
    Icon(
        imageVector = Icons.Default.WifiOff,
        contentDescription = stringResource(R.string.network_error),
        modifier = Modifier.size(16.dp),
        tint = Color.White
    )
}

/**
 * Network error text component.
 * Separated for reusability and maintainability (DRY principle).
 */
@Composable
private fun NetworkErrorText() {
    Text(
        text = stringResource(R.string.network_error),
        fontSize = 14.sp,
        color = Color.White
    )
}

/**
 * Utility function to check network connectivity and return status message.
 *
 * This follows the Single Responsibility Principle by focusing only on
 * providing network status messaging.
 *
 * @return A localized network error message if network is unavailable, null otherwise
 */
@Composable
fun getNetworkStatusMessage(): String? {
    val context = LocalContext.current
    return if (!NetworkUtils.isNetworkAvailable(context)) {
        stringResource(R.string.network_error)
    } else {
        null
    }
}

/**
 * Higher-order component for wrapping content with network status awareness.
 *
 * This enables the Decorator pattern by adding network awareness to any content.
 *
 * @param modifier Modifier for styling
 * @param showSnackbar Whether to show the network snackbar
 * @param content The content to wrap with network awareness
 */
@Composable
fun WithNetworkStatus(
    modifier: Modifier = Modifier,
    showSnackbar: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()

        if (showSnackbar) {
            NetworkSnackbar(
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
