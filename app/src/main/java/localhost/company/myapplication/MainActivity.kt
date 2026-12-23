package localhost.company.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint
import localhost.company.myapplication.presentation.App
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var isReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !isReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FieldVisitTimeTrackerTheme {
                App(onReady = { isReady = true })
            }
        }
    }
}
