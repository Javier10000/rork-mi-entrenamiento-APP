package app.rork.p3jos1t1mmpzflck4eyopu.ui.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rork.p3jos1t1mmpzflck4eyopu.timer.RestTimer
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.BigButton
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.SecondaryButton
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import kotlinx.coroutines.delay

/** Milisegundos restantes, actualizados en pantalla; al llegar a 0 avisa (una sola vez). */
@Composable
private fun rememberRemaining(state: RestTimer.State): Long {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.endAt) {
        while (true) {
            now = System.currentTimeMillis()
            if (now >= state.endAt) { RestTimer.fireIfDue(ctx.applicationContext); break }
            delay(200)
        }
    }
    return (state.endAt - now).coerceAtLeast(0)
}

fun fmtClock(ms: Long): String {
    val total = ((ms + 999) / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}

@Composable
fun TimerOverlay(state: RestTimer.State, onMinimize: () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    val remaining = rememberRemaining(state)
    val progress = if (state.totalSeconds > 0) remaining / (state.totalSeconds * 1000f) else 0f
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color0, C.Canvas)))
            .clickable(remember { MutableInteractionSource() }, null) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinimize) { Icon(Icons.Rounded.KeyboardArrowDown, "Minimizar", tint = C.Text) }
            Text("Descanso", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(Modifier.width(48.dp))
        }
        Text(state.label, style = MaterialTheme.typography.bodyLarge, color = C.Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 16.dp.toPx()
                    val inset = stroke / 2
                    val sz = Size(size.width - stroke, size.height - stroke)
                    drawArc(C.Surface2, 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(stroke))
                    drawArc(C.Accent, -90f, 360f * progress, false, Offset(inset, inset), sz, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(fmtClock(remaining), fontSize = 72.sp, fontWeight = FontWeight.Bold, color = C.Text)
                    Text("de ${fmtClock(state.totalSeconds * 1000L)}", style = MaterialTheme.typography.bodyLarge, color = C.Muted)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigButton("+15 s", onClick = { RestTimer.addSeconds(ctx, 15) }, modifier = Modifier.weight(1f), color = C.Surface2, textColor = C.Text)
            BigButton("Saltar", onClick = { RestTimer.skip(ctx) }, modifier = Modifier.weight(1f), icon = Icons.Rounded.SkipNext)
        }
        Spacer(Modifier.height(12.dp))
        SecondaryButton("Detener temporizador", onClick = { RestTimer.stop(ctx) }, icon = Icons.Rounded.Close, tint = C.Danger, modifier = Modifier.fillMaxWidth())
        Text(
            "Sonará y vibrará al terminar, aunque bloquees el móvil.",
            style = MaterialTheme.typography.bodySmall, color = C.Faint, textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}

private val Color0 = androidx.compose.ui.graphics.Color(0xFF12302F)

@Composable
fun MiniTimerBar(state: RestTimer.State, onExpand: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current.applicationContext
    val remaining = rememberRemaining(state)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(C.Surface2)
            .clickable(onClick = onExpand)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Timer, null, tint = C.Accent)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(fmtClock(remaining), style = MaterialTheme.typography.titleLarge, color = C.Accent)
            Text(state.label, style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1)
        }
        Box(
            Modifier.clip(CircleShape).background(C.Surface).clickable { RestTimer.addSeconds(ctx, 15) }.padding(horizontal = 12.dp, vertical = 8.dp),
        ) { Text("+15 s", style = MaterialTheme.typography.labelLarge) }
        IconButton(onClick = { RestTimer.skip(ctx) }) { Icon(Icons.Rounded.SkipNext, "Saltar", tint = C.Text) }
    }
}
