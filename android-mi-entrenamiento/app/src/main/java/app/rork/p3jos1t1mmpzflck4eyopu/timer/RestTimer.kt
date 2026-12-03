package app.rork.p3jos1t1mmpzflck4eyopu.timer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.rork.p3jos1t1mmpzflck4eyopu.MainActivity
import app.rork.p3jos1t1mmpzflck4eyopu.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Temporizador de descanso. La hora de fin se guarda en disco (SharedPreferences) para que,
 * aunque el sistema cierre la app, se recupere el tiempo restante.
 * Tres mecanismos aseguran el aviso: el servicio en primer plano (con wake lock), una alarma
 * exacta del sistema y la propia interfaz. [fireIfDue] garantiza que solo suene una vez.
 */
object RestTimer {
    data class State(val endAt: Long, val totalSeconds: Int, val label: String)

    const val CHANNEL_RUNNING = "rest_running"
    const val CHANNEL_DONE = "rest_done"
    const val NOTIF_RUNNING = 41
    const val NOTIF_DONE = 42
    const val ACTION_FIRE = "app.rork.miEntrenamiento.REST_FIRE"
    const val ACTION_ADD = "app.rork.miEntrenamiento.REST_ADD"
    const val ACTION_SKIP = "app.rork.miEntrenamiento.REST_SKIP"

    private val _state = MutableStateFlow<State?>(null)
    val state: StateFlow<State?> = _state

    /** Se emite cada vez que termina un descanso (para la interfaz). */
    val finishedCount = MutableStateFlow(0)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("rest_timer", Context.MODE_PRIVATE)

    private fun load(ctx: Context): State? {
        val p = prefs(ctx)
        val end = p.getLong("endAt", 0L)
        if (end <= 0L) return null
        return State(end, p.getInt("total", 0), p.getString("label", "") ?: "")
    }

    private fun save(ctx: Context, s: State?) {
        val e = prefs(ctx).edit()
        if (s == null) e.clear() else e.putLong("endAt", s.endAt).putInt("total", s.totalSeconds).putString("label", s.label)
        e.commit()
        _state.value = s
    }

    fun createChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_RUNNING, "Descanso en curso", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Cuenta atrás del descanso entre series"
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_DONE, "Descanso terminado", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Aviso al terminar el descanso"
                setSound(null, null) // el sonido lo reproduce la app con volumen de alarma
                enableVibration(false)
            }
        )
    }

    /** Al abrir la app: recupera un descanso en curso o avisa si terminó mientras estaba cerrada. */
    fun restore(ctx: Context) {
        val s = load(ctx) ?: run { _state.value = null; return }
        val now = System.currentTimeMillis()
        if (s.endAt > now) {
            _state.value = s
            scheduleAlarm(ctx, s.endAt)
            startService(ctx)
        } else {
            fireIfDue(ctx)
        }
    }

    fun start(ctx: Context, seconds: Int, label: String) {
        if (seconds <= 0) return
        NotificationManagerCompat.from(ctx).cancel(NOTIF_DONE)
        val s = State(System.currentTimeMillis() + seconds * 1000L, seconds, label)
        save(ctx, s)
        scheduleAlarm(ctx, s.endAt)
        startService(ctx)
    }

    fun addSeconds(ctx: Context, seconds: Int) {
        val s = load(ctx) ?: return
        val n = s.copy(endAt = s.endAt + seconds * 1000L, totalSeconds = s.totalSeconds + seconds)
        save(ctx, n)
        scheduleAlarm(ctx, n.endAt)
        startService(ctx)
    }

    /** Saltar: da el descanso por terminado ya, sin sonido. */
    fun skip(ctx: Context) = clear(ctx)

    /** Detener: cancela el temporizador. */
    fun stop(ctx: Context) = clear(ctx)

    private fun clear(ctx: Context) {
        save(ctx, null)
        cancelAlarm(ctx)
        ctx.stopService(Intent(ctx, RestTimerService::class.java))
    }

    /** Suena y vibra una sola vez si el descanso ya terminó. */
    @Synchronized
    fun fireIfDue(ctx: Context): Boolean {
        val s = load(ctx) ?: return false
        val now = System.currentTimeMillis()
        if (now < s.endAt - 400) return false
        save(ctx, null)
        cancelAlarm(ctx)
        ctx.stopService(Intent(ctx, RestTimerService::class.java))
        // Si terminó hace mucho (app cerrada durante horas), no molestar.
        if (now - s.endAt < 5 * 60_000L) alert(ctx, s)
        finishedCount.value += 1
        return true
    }

    private fun alert(ctx: Context, s: State) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val r = RingtoneManager.getRingtone(ctx.applicationContext, uri)
            r?.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            r?.play()
            Handler(Looper.getMainLooper()).postDelayed({ runCatching { r?.stop() } }, 2600)
        }
        runCatching {
            val v: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
                ctx.getSystemService(VibratorManager::class.java).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 450, 180, 450, 180, 700)
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createWaveform(pattern, -1))
            else @Suppress("DEPRECATION") v.vibrate(pattern, -1)
        }
        runCatching {
            val n = NotificationCompat.Builder(ctx, CHANNEL_DONE)
                .setSmallIcon(R.drawable.ic_stat_timer)
                .setContentTitle("Descanso terminado")
                .setContentText(if (s.label.isNotBlank()) "Siguiente serie: ${s.label}" else "¡A por la siguiente serie!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setTimeoutAfter(60_000)
                .setContentIntent(openAppIntent(ctx))
                .build()
            NotificationManagerCompat.from(ctx).notify(NOTIF_DONE, n)
        }
    }

    fun openAppIntent(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun receiverIntent(ctx: Context, action: String, code: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, code, Intent(ctx, RestAlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun canScheduleExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    private fun scheduleAlarm(ctx: Context, at: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = receiverIntent(ctx, ACTION_FIRE, 1)
        runCatching {
            if (canScheduleExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun cancelAlarm(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java)?.cancel(receiverIntent(ctx, ACTION_FIRE, 1))
    }

    private fun startService(ctx: Context) {
        runCatching { ContextCompat.startForegroundService(ctx, Intent(ctx, RestTimerService::class.java)) }
    }
}
