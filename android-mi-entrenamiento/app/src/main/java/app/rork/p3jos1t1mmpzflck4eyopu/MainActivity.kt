package app.rork.p3jos1t1mmpzflck4eyopu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.rork.p3jos1t1mmpzflck4eyopu.timer.RestTimer
import app.rork.p3jos1t1mmpzflck4eyopu.ui.navigation.AppNavigation
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        RestTimer.restore(applicationContext)
        setContent {
            AppTheme {
                AppNavigation()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Si el descanso terminó con la app en segundo plano, avisa ahora (una sola vez).
        RestTimer.fireIfDue(applicationContext)
    }
}
