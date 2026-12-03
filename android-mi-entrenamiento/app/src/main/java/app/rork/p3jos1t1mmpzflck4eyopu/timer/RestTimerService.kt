package app.rork.p3jos1t1mmpzflck4eyopu.timer

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import app.rork.p3jos1t1mmpzflck4eyopu.R

/** Servicio en primer plano que mantiene viva la cuenta atrás con la pantalla bloqueada. */
class RestTimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private val tick = Runnable { check() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val s = RestTimer.state.value ?: run {
            RestTimer.restore(applicationContext)
            RestTimer.state.value
        }
        val notification = NotificationCompat.Builder(this, RestTimer.CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("Descansando")
            .setContentText(s?.label?.takeIf { it.isNotBlank() } ?: "Mi Entrenamiento")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setShowWhen(true)
            .setWhen(s?.endAt ?: System.currentTimeMillis())
            .setContentIntent(RestTimer.openAppIntent(this))
            .addAction(0, "+15 s", RestTimer.receiverIntent(this, RestTimer.ACTION_ADD, 2))
            .addAction(0, "Saltar", RestTimer.receiverIntent(this, RestTimer.ACTION_SKIP, 3))
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        runCatching { ServiceCompat.startForeground(this, RestTimer.NOTIF_RUNNING, notification, type) }
        if (s == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val remaining = s.endAt - System.currentTimeMillis()
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MiEntrenamiento:rest").apply {
                setReferenceCounted(false)
                acquire(remaining.coerceAtLeast(0) + 10_000L)
            }
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, remaining.coerceAtLeast(0))
        return START_STICKY
    }

    private fun check() {
        val s = RestTimer.state.value
        if (s == null) { stopSelf(); return }
        if (!RestTimer.fireIfDue(applicationContext)) {
            handler.postDelayed(tick, (s.endAt - System.currentTimeMillis()).coerceIn(100, 1000))
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}
