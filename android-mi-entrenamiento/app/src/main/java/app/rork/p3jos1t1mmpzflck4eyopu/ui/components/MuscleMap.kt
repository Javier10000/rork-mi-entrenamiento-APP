package app.rork.p3jos1t1mmpzflck4eyopu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import app.rork.p3jos1t1mmpzflck4eyopu.data.Muscle
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C

/** Región del mapa: elipse o rectángulo redondeado en un lienzo 100×200, reflejada en ambos lados. */
private class Region(val muscle: Muscle?, val cx: Float, val cy: Float, val w: Float, val h: Float, val rect: Boolean = false, val mirror: Boolean = true)

private val FRONT = listOf(
    Region(null, 50f, 18f, 20f, 22f, mirror = false),
    Region(null, 50f, 33f, 10f, 8f, rect = true, mirror = false),
    Region(Muscle.SHOULDERS, 31f, 45f, 15f, 15f),
    Region(Muscle.CHEST, 42f, 53f, 17f, 15f),
    Region(Muscle.BICEPS, 25f, 66f, 9f, 20f),
    Region(Muscle.FOREARMS, 21f, 89f, 8f, 22f),
    Region(null, 19f, 104f, 7f, 8f),
    Region(Muscle.ABS, 50f, 81f, 14f, 34f, rect = true, mirror = false),
    Region(Muscle.OBLIQUES, 39f, 80f, 7f, 26f),
    Region(null, 50f, 102f, 30f, 10f, rect = true, mirror = false),
    Region(Muscle.QUADS, 41f, 131f, 14f, 38f),
    Region(Muscle.ADDUCTORS, 47.5f, 120f, 4f, 20f),
    Region(null, 41f, 172f, 9f, 28f),
    Region(null, 41f, 191f, 10f, 5f),
)

private val BACK = listOf(
    Region(null, 50f, 18f, 20f, 22f, mirror = false),
    Region(Muscle.TRAPS, 50f, 40f, 26f, 14f, mirror = false),
    Region(Muscle.SHOULDERS, 31f, 46f, 14f, 14f),
    Region(Muscle.BACK, 41f, 63f, 15f, 28f),
    Region(Muscle.TRICEPS, 25f, 66f, 9f, 20f),
    Region(Muscle.FOREARMS, 21f, 89f, 8f, 22f),
    Region(null, 19f, 104f, 7f, 8f),
    Region(Muscle.LOWER_BACK, 50f, 88f, 14f, 16f, rect = true, mirror = false),
    Region(Muscle.GLUTES, 42f, 107f, 16f, 16f),
    Region(Muscle.HAMSTRINGS, 42f, 135f, 13f, 32f),
    Region(Muscle.CALVES, 42f, 169f, 11f, 22f),
    Region(null, 42f, 191f, 10f, 5f),
)

private fun DrawScope.drawBody(regions: List<Region>, primary: Muscle?, secondary: Set<Muscle>) {
    val s = minOf(size.width / 100f, size.height / 200f)
    val ox = (size.width - 100f * s) / 2
    val oy = (size.height - 200f * s) / 2
    fun one(r: Region, cx: Float) {
        val color = when {
            r.muscle != null && r.muscle == primary -> C.Accent
            r.muscle != null && r.muscle in secondary -> C.Accent.copy(alpha = 0.45f)
            r.muscle == null -> Color(0xFF2A3A44)
            else -> C.Surface2
        }
        val tl = Offset(ox + (cx - r.w / 2) * s, oy + (r.cy - r.h / 2) * s)
        val sz = Size(r.w * s, r.h * s)
        if (r.rect) drawRoundRect(color, tl, sz, CornerRadius(4f * s)) else drawOval(color, tl, sz)
    }
    for (r in regions) {
        one(r, r.cx)
        if (r.mirror) one(r, 100f - r.cx)
    }
}

/** Mapa muscular frontal y posterior: principal en turquesa, secundarios atenuados. */
@Composable
fun MuscleMap(primary: Muscle?, secondary: List<Muscle>, modifier: Modifier = Modifier) {
    val sec = secondary.toSet()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf("Frontal" to FRONT, "Posterior" to BACK).forEach { (label, regions) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth(0.8f).aspectRatio(0.5f)) { drawBody(regions, primary, sec) }
                Text(label, style = MaterialTheme.typography.bodySmall, color = C.Faint, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
