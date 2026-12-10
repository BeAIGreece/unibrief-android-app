package eu.unibrief.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.unibrief.app.R

/**
 * The UniBrief app logo (navy tile, stacked article cards, amber RSS arcs).
 * Used on the opening/loading surfaces, the Home header, Settings and empty states.
 * The artwork carries its own navy background, so no tint is applied.
 */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    contentDescription: String? = null
) {
    Icon(
        painter = painterResource(R.drawable.ic_app_logo),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = Color.Unspecified
    )
}

@Preview(name = "App logo")
@Composable
private fun AppLogoPreview() {
    MaterialTheme {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLogo(size = 96.dp)
            AppLogo(size = 48.dp)
            AppLogo(size = 24.dp)
        }
    }
}
