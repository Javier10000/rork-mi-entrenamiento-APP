package app.rork.p3jos1t1mmpzflck4eyopu.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper

/** Recibe la alarma exacta y las acciones de la notificación (+15 s, Saltar). */
class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        when (intent.action) {
            RestTimer.ACTION_FIRE -> {
                val pending = goAsync()
                RestTimer.fireIfDue(ctx)
                // Deja tiempo para que suene el aviso antes de liberar el proceso.
                Handler(Looper.getMainLooper()).postDelayed({ pending.finish() }, 3000)
            }
            RestTimer.ACTION_ADD -> RestTimer.addSeconds(ctx, 15)
            RestTimer.ACTION_SKIP -> RestTimer.skip(ctx)
        }
    }
}
