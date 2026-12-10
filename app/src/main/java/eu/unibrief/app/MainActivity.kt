package eu.unibrief.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import eu.unibrief.app.ui.navigation.AppNavigation
import eu.unibrief.app.ui.theme.UniBriefTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The Material3 NavigationBar draws to the bottom edge; without this the
        // system adds a translucent contrast scrim behind it on gesture/3-button nav.
        // Safe at any API level: apps target at least 36 and minSdk is 29.
        window.isNavigationBarContrastEnforced = false
        setContent {
            UniBriefTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}
