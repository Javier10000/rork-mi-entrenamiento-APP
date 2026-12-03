package app.rork.p3jos1t1mmpzflck4eyopu

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.rork.p3jos1t1mmpzflck4eyopu.data.AppDatabase
import app.rork.p3jos1t1mmpzflck4eyopu.data.Repository
import app.rork.p3jos1t1mmpzflck4eyopu.timer.RestTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MiEntrenamientoApp : Application() {
    lateinit var repo: Repository
        private set
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        repo = Repository(this, AppDatabase.build(this))
        RestTimer.createChannels(this)
        appScope.launch { repo.seedIfNeeded() }
    }
}

@Composable
fun rememberRepo(): Repository = (LocalContext.current.applicationContext as MiEntrenamientoApp).repo
