package app.rork.p3jos1t1mmpzflck4eyopu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.rork.p3jos1t1mmpzflck4eyopu.data.WorkoutSet
import app.rork.p3jos1t1mmpzflck4eyopu.rememberRepo
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.AppCard
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.BigButton
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.ChipsRow
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.ChoiceChip
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.Divider
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.EmptyState
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.ExerciseThumb
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.Pill
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.SecondaryButton
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.SectionTitle
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.WEEKDAY_SHORT
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.fmtDayHeader
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.fmtKg
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.isoWeekday
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.startOfWeek
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/** Avance de un ejercicio en su última sesión respecto a las anteriores. */
data class ProgressItem(val exerciseId: Long, val name: String, val best: Double, val reps: Int, val delta: Double, val isRecord: Boolean, val at: Long)

fun recentProgress(sets: List<WorkoutSet>, limit: Int = 4): List<ProgressItem> {
    val byExercise = sets.groupBy { it.exerciseId }
    return byExercise.mapNotNull { (id, list) ->
        val bySession = list.groupBy { it.sessionId }.values.sortedBy { s -> s.maxOf { it.completedAt } }
        val last = bySession.last()
        val top = last.maxWith(compareBy<WorkoutSet> { it.weightKg }.thenBy { it.reps })
        val previous = bySession.dropLast(1)
        if (previous.isEmpty()) return@mapNotNull ProgressItem(id, top.exerciseName, top.weightKg, top.reps, 0.0, false, top.completedAt)
        val prevBest = previous.flatten().maxOf { it.weightKg }
        val prevSession = previous.last().maxOf { it.weightKg }
        ProgressItem(id, top.exerciseName, top.weightKg, top.reps, top.weightKg - prevSession, top.weightKg > prevBest, top.completedAt)
    }.sortedByDescending { it.at }.take(limit)
}

@Composable
fun TodayScreen(nav: NavController) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val routine by repo.routines.observeActiveRoutine().collectAsStateWithLifecycle(null)
    val days by remember(routine?.id) { routine?.let { repo.routines.observeDays(it.id) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(emptyList())
    val today = isoWeekday()
    val todayDay = days.firstOrNull { it.weekday == today }
    val exercises by remember(todayDay?.id) { todayDay?.let { repo.routines.observeDayExercises(it.id) } ?: flowOf(emptyList()) }
        .collectAsStateWithLifecycle(emptyList())
    val open by repo.workouts.observeOpenSession().collectAsStateWithLifecycle(null)
    val summaries by repo.workouts.observeSessionSummaries().collectAsStateWithLifecycle(emptyList())
    val allSets by repo.workouts.observeAllSets().collectAsStateWithLifecycle(emptyList())

    val weekStart = startOfWeek()
    val weekSessions = summaries.filter { it.session.date >= weekStart && it.setCount > 0 }
    val trainedDays = weekSessions.map { isoWeekday(it.session.date) }.toSet()
    val plannedDays = days.mapNotNull { it.weekday }.toSet()
    val target = if (plannedDays.isNotEmpty()) plannedDays.size else days.size
    val progress = remember(allSets) { recentProgress(allSets) }

    fun start(dayId: Long?) = scope.launch { repo.startSession(dayId); nav.navigate("session") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(fmtDayHeader(System.currentTimeMillis()), style = MaterialTheme.typography.bodyLarge, color = C.Muted)
                Text(
                    when {
                        todayDay != null -> "Hoy: ${todayDay.name}"
                        routine == null -> "Mi Entrenamiento"
                        else -> "Hoy: descanso"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                if (open != null) {
                    AppCard(color = C.Accent.copy(alpha = 0.12f), onClick = { nav.navigate("session") }) {
                        Text("Entrenamiento en curso", style = MaterialTheme.typography.titleMedium, color = C.Accent)
                        Text(open!!.dayName, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                        Spacer(Modifier.height(12.dp))
                        BigButton("Continuar entrenamiento", onClick = { nav.navigate("session") }, icon = Icons.Rounded.PlayArrow)
                    }
                } else if (routine == null) {
                    AppCard {
                        EmptyState(
                            Icons.Rounded.CalendarMonth, "Crea tu primera rutina",
                            "Organiza tus días y ejercicios. También puedes registrar un entrenamiento libre.",
                            action = { SecondaryButton("Ir a Rutinas", onClick = { nav.navigate("routines") }, icon = Icons.Rounded.Add) },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    BigButton("Registrar entrenamiento libre", onClick = { start(null) }, icon = Icons.Rounded.Bolt)
                } else if (todayDay != null) {
                    AppCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(routine!!.name, style = MaterialTheme.typography.bodyMedium, color = C.Muted, modifier = Modifier.weight(1f))
                            Pill("${exercises.size} ejercicios")
                        }
                        Spacer(Modifier.height(8.dp))
                        if (exercises.isEmpty()) {
                            Text("Este día aún no tiene ejercicios.", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        exercises.forEachIndexed { i, it ->
                            if (i > 0) Divider()
                            Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                ExerciseThumb(it.diagram, it.primaryMuscle, 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(it.exerciseName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${it.item.sets} × ${it.item.reps}" + (it.item.startWeightKg?.let { w -> " · ${fmtKg(w)} kg" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall, color = C.Muted,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    BigButton("Registrar entrenamiento", onClick = { start(todayDay.id) }, icon = Icons.Rounded.PlayArrow)
                } else {
                    AppCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SelfImprovement)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Hoy no tienes día asignado", style = MaterialTheme.typography.titleMedium)
                                Text("Puedes entrenar cualquier día de «${routine!!.name}».", style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                            }
                        }
                    }
                    if (days.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Elige el día que quieres hacer", style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                    }
                }
            }
        }
        if (open == null && routine != null && days.isNotEmpty()) {
            item {
                Spacer(Modifier.height(10.dp))
                ChipsRow {
                    days.filter { it.id != todayDay?.id }.forEach { d -> ChoiceChip(d.name, false) { start(d.id) } }
                    ChoiceChip("Entrenamiento libre", false) { start(null) }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionTitle("Esta semana")
                AppCard {
                    Text(
                        if (target > 0) "${weekSessions.size} de $target sesiones" else "${weekSessions.size} sesiones",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WEEKDAY_SHORT.forEachIndexed { i, label ->
                            val wd = i + 1
                            val done = wd in trainedDays
                            val planned = wd in plannedDays
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape)
                                        .background(if (done) C.Accent else C.Surface2)
                                        .border(2.dp, if (wd == today) C.Text else if (planned && !done) C.Accent.copy(alpha = 0.6f) else androidx.compose.ui.graphics.Color.Transparent, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (done) C.OnAccent else C.Muted)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionTitle("Últimos progresos")
                if (progress.isEmpty()) {
                    AppCard { Text("Cuando registres series verás aquí tus avances.", color = C.Muted, style = MaterialTheme.typography.bodyMedium) }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        progress.forEach { p ->
                            AppCard(onClick = { nav.navigate("exercise/${p.exerciseId}") }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${fmtKg(p.best)} kg × ${p.reps}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    }
                                    when {
                                        p.isRecord -> Pill("Nuevo récord", icon = Icons.Rounded.EmojiEvents)
                                        p.delta > 0 -> Pill("+${fmtKg(p.delta)} kg")
                                        p.delta < 0 -> Pill("${fmtKg(p.delta)} kg", color = C.Muted)
                                        else -> Pill("=", color = C.Muted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Icon(v: androidx.compose.ui.graphics.vector.ImageVector) =
    androidx.compose.material3.Icon(v, null, tint = C.Accent, modifier = Modifier.size(32.dp))
