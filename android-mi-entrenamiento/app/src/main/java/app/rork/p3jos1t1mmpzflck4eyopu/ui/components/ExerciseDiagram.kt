package app.rork.p3jos1t1mmpzflck4eyopu.ui.components

import android.content.Context
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Esquemas técnicos dibujados por código a partir de assets/diagrams.json:
 * cada patrón define la postura inicial y final de una figura de perfil (mirando a la derecha)
 * y el material (asiento, poleas, barras). Brazos y piernas se resuelven con cinemática inversa
 * de dos segmentos, y la animación interpola entre ambas posturas.
 */

@Serializable
data class DProp(
    val t: String,
    val p: List<Float>? = null,
    val w: Float? = null,
    val from: List<Float>? = null,
    val to: String? = null,
    val at: String? = null,
)

@Serializable
data class DPose(
    val hip: List<Float>,
    val torso: Float,
    val hand: List<Float>,
    val elbow: Int = 1,
    val foot: List<Float>,
    val knee: Int = -1,
    val footAngle: Float? = null,
    val foot2: List<Float>? = null,
    val knee2: Int? = null,
    val foot2Angle: Float? = null,
    val props: List<DProp> = emptyList(),
)

@Serializable
data class DPattern(val props: List<DProp> = emptyList(), val start: DPose, val end: DPose, val floor: Float? = null)

object Diagrams {
    @Volatile private var cache: Map<String, DPattern>? = null
    private val json = Json { ignoreUnknownKeys = true }

    fun all(ctx: Context): Map<String, DPattern> = cache ?: synchronized(this) {
        cache ?: runCatching {
            val text = ctx.assets.open("diagrams.json").bufferedReader().use { it.readText() }
            json.decodeFromString<Map<String, DPattern>>(text)
        }.getOrDefault(emptyMap()).also { cache = it }
    }
}

private object Len {
    const val TORSO = 26f; const val NECK = 3f; const val HEAD = 5f
    const val UPPER = 15f; const val FORE = 14f; const val THIGH = 21f; const val SHIN = 20f; const val FOOT = 7f
}

private fun dir(deg: Float): Offset {
    val r = Math.toRadians(deg.toDouble())
    return Offset(sin(r).toFloat(), cos(r).toFloat())
}

private fun List<Float>.o() = Offset(this[0], this[1])
private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun lerp(a: Offset, b: Offset, t: Float) = Offset(lerp(a.x, b.x, t), lerp(a.y, b.y, t))

/** Devuelve (articulación intermedia, extremo). */
private fun ik(root: Offset, target: Offset, a: Float, b: Float, side: Int): Pair<Offset, Offset> {
    val dx = target.x - root.x
    val dy = target.y - root.y
    val raw = max(hypot(dx, dy), 0.001f)
    val d = min(max(raw, abs(a - b) + 0.01f), a + b - 0.01f)
    val u = Offset(dx / raw, dy / raw)
    val n = Offset(-u.y, u.x)
    val along = (a * a - b * b + d * d) / (2 * d)
    val h = sqrt(max(0f, a * a - along * along))
    val j = root + u * along + n * (h * side)
    val jl = max(hypot(target.x - j.x, target.y - j.y), 0.001f)
    val e = Offset(j.x + (target.x - j.x) / jl * b, j.y + (target.y - j.y) / jl * b)
    return j to e
}

private class Joints(
    val hip: Offset, val shoulder: Offset, val head: Offset, val elbow: Offset, val hand: Offset,
    val knee: Offset, val foot: Offset, val toe: Offset,
    val knee2: Offset?, val foot2: Offset?, val toe2: Offset?,
) {
    fun at(name: String?): Offset? = when (name) {
        "hand" -> hand; "shoulder" -> shoulder; "hip" -> hip; "knee" -> knee; "foot" -> foot; "foot2" -> foot2
        else -> null
    }
}

private fun solve(a: DPose, b: DPose, t: Float): Joints {
    val hip = lerp(a.hip.o(), b.hip.o(), t)
    val td = dir(lerp(a.torso, b.torso, t))
    val sh = hip + td * Len.TORSO
    val head = sh + td * (Len.NECK + Len.HEAD)
    val (el, hand) = ik(sh, lerp(a.hand.o(), b.hand.o(), t), Len.UPPER, Len.FORE, a.elbow)
    val (kn, ankle) = ik(hip, lerp(a.foot.o(), b.foot.o(), t), Len.THIGH, Len.SHIN, a.knee)
    val toe = ankle + dir(lerp(a.footAngle ?: 90f, b.footAngle ?: 90f, t)) * Len.FOOT
    var k2: Offset? = null; var f2: Offset? = null; var t2: Offset? = null
    if (a.foot2 != null && b.foot2 != null) {
        val r = ik(hip, lerp(a.foot2.o(), b.foot2.o(), t), Len.THIGH, Len.SHIN, a.knee2 ?: a.knee)
        k2 = r.first; f2 = r.second
        t2 = r.second + dir(lerp(a.foot2Angle ?: 90f, b.foot2Angle ?: 90f, t)) * Len.FOOT
    }
    return Joints(hip, sh, head, el, hand, kn, ankle, toe, k2, f2, t2)
}

private fun DrawScope.drawPattern(p: DPattern, t: Float, figure: Color, accent: Color) {
    val s = min(size.width, size.height) / 100f
    val ox = (size.width - 100f * s) / 2
    val oy = (size.height - 100f * s) / 2
    fun pt(o: Offset) = Offset(ox + o.x * s, oy + o.y * s)
    fun line(a: Offset, b: Offset, w: Float, c: Color) = drawLine(c, pt(a), pt(b), strokeWidth = w * s, cap = StrokeCap.Round)

    val j = solve(p.start, p.end, t)
    val floor = p.floor ?: 90f
    line(Offset(0f, floor), Offset(100f, floor), 0.8f, C.Line)

    val equip = Color(0xFF4D6470)
    val dynamicProps = p.start.props.mapIndexed { i, ps ->
        val pe = p.end.props.getOrNull(i)
        if (ps.p != null && pe?.p != null) ps.copy(p = ps.p.indices.map { k -> lerp(ps.p[k], pe.p[k], t) }) else ps
    }
    val props = p.props + dynamicProps
    for (pr in props) {
        when (pr.t) {
            "line" -> pr.p?.let { line(Offset(it[0], it[1]), Offset(it[2], it[3]), pr.w ?: 2.5f, equip) }
            "cable" -> {
                val from = pr.from?.o() ?: continue
                val to = j.at(pr.to) ?: continue
                line(from, to, 0.7f, C.Muted)
                drawCircle(C.Muted, 1.6f * s, pt(from))
            }
        }
    }
    val back = figure.copy(alpha = 0.45f)
    if (j.knee2 != null && j.foot2 != null && j.toe2 != null) {
        line(j.hip, j.knee2, 3.2f, back); line(j.knee2, j.foot2, 3.2f, back); line(j.foot2, j.toe2, 2.6f, back)
    }
    line(j.hip, j.shoulder, 4f, figure)
    line(j.hip, j.knee, 3.4f, figure); line(j.knee, j.foot, 3.4f, figure); line(j.foot, j.toe, 2.8f, figure)
    line(j.shoulder, j.elbow, 3f, figure); line(j.elbow, j.hand, 3f, figure)
    drawCircle(figure, Len.HEAD * s, pt(j.head))
    for (pr in props) {
        val at = j.at(pr.at) ?: continue
        when (pr.t) {
            "grip" -> drawCircle(accent, 2f * s, pt(at))
            "bar" -> drawCircle(accent, 4.5f * s, pt(at), style = Stroke(2f * s))
            "db" -> drawRoundRect(accent, pt(at) - Offset(4f * s, 2f * s), Size(8f * s, 4f * s), CornerRadius(1f * s))
            "roll", "pad" -> drawCircle(accent, 3f * s, pt(at))
        }
    }
}

/** Esquema animado (o fijo en [fixedPhase]: 0 = inicio, 1 = final). */
@Composable
fun ExerciseDiagram(
    pattern: String,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    fixedPhase: Float = 1f,
    figure: Color = C.Text,
) {
    val ctx = LocalContext.current
    val p = remember(pattern) { Diagrams.all(ctx)[pattern] } ?: return
    if (animate) {
        val tr = rememberInfiniteTransition(label = "diagram")
        val t = tr.animateFloat(
            initialValue = 0f, targetValue = 0f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = 3400
                    0f at 0; 0f at 500; 1f at 1600; 1f at 2200; 0f at 3300
                },
                RepeatMode.Restart,
            ),
            label = "phase",
        )
        Canvas(modifier) { drawPattern(p, t.value, figure, C.Accent) }
    } else {
        Canvas(modifier) { drawPattern(p, fixedPhase, figure, C.Accent) }
    }
}

fun hasDiagram(ctx: Context, pattern: String?): Boolean = pattern != null && Diagrams.all(ctx).containsKey(pattern)
