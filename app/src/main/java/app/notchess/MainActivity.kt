package app.notchess

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.notchess.platform.AndroidServices
import app.notchess.ui.NotchessApp
import app.notchess.ui.theme.NotchessTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val services = AndroidServices.get(applicationContext)
        setContent {
            NotchessTheme {
                NotchessApp(services)
            }
        }
    }
}
