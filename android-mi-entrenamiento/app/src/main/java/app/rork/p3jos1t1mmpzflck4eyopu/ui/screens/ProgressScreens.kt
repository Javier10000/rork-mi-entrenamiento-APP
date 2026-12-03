package app.rork.p3jos1t1mmpzflck4eyopu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.rork.p3jos1t1mmpzflck4eyopu.data.SessionSummary
import app.rork.p3jos1t1mmpzflck4eyopu.data.WorkoutSet
import app.rork.p3jos1t1mmpzflck4eyopu.rememberRepo
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.*
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import kotlinx.coroutines.launch

// ───────────── Historial ─────────────

@Composable
fun HistoryScreen(nav: NavController) {
    val repo = rememberRepo()
    val summaries by repo.workouts.observeSessionSummaries().collectAsStateWithLifecycle(emptyList())
    val allSets by repo.workouts.observeAllSets().collectAsStateWithLifecycle(emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase(ES)
    val matching = remember(allSets, q) {
        if (q.isEmpty()) null else allSets.filter { it.exerciseName.lowercase(ES).contains(q) }.map { it.sessionId }.toSet()
    }
    val list = summaries.filter { s ->
        matching == null || s.session.id in matching || s.session.dayName.lowercase(ES).contains(q) || s.session.routineName.lowercase(ES).contains(q)
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Historial", onBack = { nav.popBackStack() }, subtitle = "${summaries.size} sesiones")
        SearchField(query, { query = it }, "Buscar ejercicio o día", Modifier.padding(horizontal = 20.dp))
        LazyColumn(contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item {
                EmptyState(Icons.Rounded.History, if (q.isEmpty()) "Aún no hay entrenamientos" else "Sin resultados",
                    if (q.isEmpty()) "Cada sesión que registres aparecerá aquí, aunque cambies o borres tus rutinas." else "Prueba con otro nombre.")
            }
            items(list, key = { it.session.id }) { s -> SessionCard(s) { nav.navigate(if (s.session.endedAt == null) "session" else "historyDetail/${s.session.id}") } }
        }
    }
}

@Composable
private fun SessionCard(s: SessionSummary, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(fmtDayHeader(s.session.date), style = MaterialTheme.typography.bodySmall, color = C.Accent)
                Text(s.session.dayName.ifBlank { "Entrenamiento" }, style = MaterialTheme.typography.titleMedium)
                if (s.session.routineName.isNotBlank()) Text(s.session.routineName, style = MaterialTheme.typography.bodySmall, color = C.Muted)
            }
            if (s.session.endedAt == null) Pill("En curso", color = C.Amber)
        }
        Spacer(Modifier.height(10.dp))
        Row {
            StatBlock("${s.exerciseCount}", "ejercicios", Modifier.weight(1f))
            StatBlock("${s.setCount}", "series", Modifier.weight(1f))
            StatBlock(fmtVolume(s.volume), "volumen", Modifier.weight(1f))
            s.session.endedAt?.let { StatBlock(fmtDuration(it - s.session.startedAt), "duración", Modifier.weight(1f)) }
        }
    }
}

@Composable
fun HistoryDetailScreen(nav: NavController, sessionId: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val session by repo.workouts.observeSession(sessionId).collectAsStateWithLifecycle(null)
    val sets by repo.workouts.observeSessionSets(sessionId).collectAsStateWithLifecycle(emptyList())
    var editing by remember { mutableStateOf<WorkoutSet?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var editingNotes by remember { mutableStateOf(false) }
    val s = session ?: return
    val groups = sets.groupBy { it.exerciseId }.values.sortedBy { g -> g.minOf { it.completedAt } }
    val volume = sets.sumOf { it.weightKg * it.reps }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(s.dayName.ifBlank { "Entrenamiento" }, onBack = { nav.popBackStack() }, subtitle = s.routineName.ifBlank { null }, actions = {
            IconButton(onClick = { deleting = true }) { Icon(Icons.Rounded.Delete, "Borrar sesión", tint = C.Muted) }
        })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            DateField("Fecha", s.date, { d -> if (d != null) scope.launch { repo.workouts.updateSession(s.copy(date = d)) } })
            Spacer(Modifier.height(12.dp))
            AppCard {
                Row {
                    StatBlock("${groups.size}", "ejercicios", Modifier.weight(1f))
                    StatBlock("${sets.size}", "series", Modifier.weight(1f))
                    StatBlock(fmtVolume(volume), "volumen", Modifier.weight(1f))
                    s.endedAt?.let { StatBlock(fmtDuration(it - s.startedAt), "duración", Modifier.weight(1f)) }
                }
            }
            SectionTitle("Notas", action = {
                TextButton(onClick = { editingNotes = true }) { Text(if (s.notes.isBlank()) "Añadir" else "Editar", color = C.Accent) }
            })
            if (s.notes.isNotBlank()) Text(s.notes, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
            SectionTitle("Series")
            if (sets.isEmpty()) Text("Esta sesión no tiene series.", color = C.Muted)
            groups.forEach { g ->
                AppCard(Modifier.padding(bottom = 10.dp)) {
                    Text(g.first().exerciseName, style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.clickable { nav.navigate("exercise/${g.first().exerciseId}") })
                    Spacer(Modifier.height(6.dp))
                    g.sortedBy { it.setNumber }.forEach { w ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { editing = w }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Serie ${w.setNumber}", color = C.Muted, modifier = Modifier.weight(1f))
                            Text("${fmtKg(w.weightKg)} kg × ${w.reps}", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.Edit, "Editar", tint = C.Faint, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    editing?.let { w ->
        EditSetDialog(w, onSave = { scope.launch { repo.workouts.updateSet(it) } }, onDelete = { scope.launch { repo.workouts.deleteSet(w) } }, onDismiss = { editing = null })
    }
    if (editingNotes) {
        NotesDialog(s.notes, onSave = { scope.launch { repo.workouts.updateSession(s.copy(notes = it)) } }, onDismiss = { editingNotes = false })
    }
    if (deleting) {
        ConfirmDialog("¿Borrar esta sesión?", "Se borrarán sus ${sets.size} series del historial. No se puede deshacer.", "Borrar",
            onConfirm = { scope.launch { repo.workouts.deleteSession(s); nav.popBackStack() } }, onDismiss = { deleting = false })
    }
}

@Composable
fun NotesDialog(initial: String, title: String = "Notas", onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text(title) },
        text = { AppField(text, { text = it }, title, singleLine = false, minLines = 3) },
        confirmButton = { TextButton(onClick = { onSave(text.trim()); onDismiss() }) { Text("Guardar", color = C.Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = C.Muted) } },
    )
}

// ───────────── Progreso ─────────────

private enum class Metric(val label: String) { MAX("Peso máximo"), E1RM("1RM estimado"), VOLUME("Volumen") }

@Composable
fun ProgressScreen(nav: NavController) {
    val repo = rememberRepo()
    val allSets by repo.workouts.observeAllSets().collectAsStateWithLifecycle(emptyList())
    val exercises = remember(allSets) {
        allSets.groupBy { it.exerciseId }.map { (id, l) -> Triple(id, l.last().exerciseName, l.maxOf { it.completedAt }) }.sortedByDescending { it.third }
    }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var metric by rememberSaveable { mutableStateOf(Metric.MAX) }
    val exId = selectedId?.takeIf { id -> exercises.any { it.first == id } } ?: exercises.firstOrNull()?.first

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader("Progreso", actions = {
                IconButton(onClick = { nav.navigate("history") }) { Icon(Icons.Rounded.History, "Historial", tint = C.Muted) }
            })
        }
        if (allSets.isEmpty()) {
            item {
                EmptyState(Icons.AutoMirrored.Rounded.ShowChart, "Sin datos todavía",
                    "Registra tus series y aquí verás la evolución de tus cargas, tu volumen semanal y tus récords.")
            }
            return@LazyColumn
        }
        item {
            ChipsRow {
                exercises.forEach { (id, name, _) -> ChoiceChip(name, id == exId) { selectedId = id } }
            }
        }
        if (exId != null) item {
            val sets = allSets.filter { it.exerciseId == exId }
            val bySession = sets.groupBy { it.sessionId }.values.sortedBy { l -> l.minOf { it.completedAt } }.takeLast(12)
            val values = bySession.map { l ->
                when (metric) {
                    Metric.MAX -> l.maxOf { it.weightKg }
                    Metric.E1RM -> l.maxOf { e1rm(it.weightKg, it.reps) }
                    Metric.VOLUME -> l.sumOf { it.weightKg * it.reps }
                }
            }
            val best = sets.maxWith(compareBy<WorkoutSet> { it.weightKg }.thenBy { it.reps })
            val bestE = sets.maxOf { e1rm(it.weightKg, it.reps) }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(12.dp))
                AppCard {
                    Text(sets.last().exerciseName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when (metric) {
                            Metric.VOLUME -> fmtVolume(values.last())
                            else -> "${fmtKg(Math.round(values.last() * 10) / 10.0)} kg"
                        },
                        style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = C.Accent,
                    )
                    Text("${metric.label} · última sesión", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Metric.entries.forEach { m -> ChoiceChip(m.label, metric == m) { metric = m } }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (values.size < 2) {
                        Text("Necesitas al menos dos sesiones de este ejercicio para ver la curva.", style = MaterialTheme.typography.bodySmall, color = C.Faint)
                    }
                    LineChart(values, Modifier.fillMaxWidth().height(170.dp))
                    Spacer(Modifier.height(12.dp))
                    Row {
                        StatBlock("${fmtKg(best.weightKg)} × ${best.reps}", "mejor serie", Modifier.weight(1f))
                        StatBlock("${fmtKg(Math.round(bestE * 10) / 10.0)} kg", "1RM estimado", Modifier.weight(1f))
                        StatBlock("${sets.map { it.sessionId }.distinct().size}", "sesiones", Modifier.weight(1f))
                    }
                    Text("El 1RM estimado es orientativo (fórmula de Epley).", style = MaterialTheme.typography.bodySmall, color = C.Faint, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        item {
            val weekStart = startOfWeek()
            val weeks = (7 downTo 0).map { w -> weekStart - w * 7L * 86_400_000L }
            val vols = weeks.map { ws -> allSets.filter { it.completedAt >= ws && it.completedAt < ws + 7L * 86_400_000L }.sumOf { it.weightKg * it.reps } }
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionTitle("Volumen semanal")
                AppCard {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(fmtVolume(vols.last()), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("esta semana", style = MaterialTheme.typography.bodyMedium, color = C.Muted, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    val prev = vols[vols.size - 2]
                    if (prev > 0) {
                        val pct = ((vols.last() - prev) / prev * 100).toInt()
                        Text((if (pct >= 0) "+" else "") + "$pct % frente a la semana anterior", style = MaterialTheme.typography.bodySmall, color = if (pct >= 0) C.Accent else C.Muted)
                    }
                    Spacer(Modifier.height(12.dp))
                    BarChart(vols, weeks.map { fmtDate(it, "d/M") }, Modifier.fillMaxWidth().height(150.dp))
                }
            }
        }
        item {
            val records = remember(allSets) {
                allSets.groupBy { it.exerciseId }.map { (_, l) -> l.maxWith(compareBy<WorkoutSet> { it.weightKg }.thenBy { it.reps }.thenBy { -it.completedAt }) }
                    .sortedByDescending { it.completedAt }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionTitle("Récords personales")
                AppCard(padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    records.forEachIndexed { i, r ->
                        if (i > 0) Divider()
                        Row(Modifier.fillMaxWidth().clickable { nav.navigate("exercise/${r.exerciseId}") }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = C.Amber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.exerciseName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(fmtDate(r.completedAt), style = MaterialTheme.typography.bodySmall, color = C.Faint)
                            }
                            Text("${fmtKg(r.weightKg)} kg × ${r.reps}", style = MaterialTheme.typography.titleSmall, color = C.Accent)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionTitle("Comparar")
                MenuRow(Icons.AutoMirrored.Rounded.CompareArrows, "Comparar dos sesiones", "Peso, series y volumen ejercicio a ejercicio") { nav.navigate("compare") }
                Spacer(Modifier.height(10.dp))
                MenuRow(Icons.Rounded.History, "Historial completo", "Todas tus sesiones, consultables y editables") { nav.navigate("history") }
            }
        }
    }
}

// ───────────── Comparar sesiones ─────────────

@Composable
fun CompareScreen(nav: NavController) {
    val repo = rememberRepo()
    val summaries by repo.workouts.observeSessionSummaries().collectAsStateWithLifecycle(emptyList())
    val allSets by repo.workouts.observeAllSets().collectAsStateWithLifecycle(emptyList())
    val done = summaries.filter { it.setCount > 0 }
    var aId by rememberSaveable { mutableStateOf<Long?>(null) }
    var bId by rememberSaveable { mutableStateOf<Long?>(null) }
    var picking by remember { mutableStateOf<Int?>(null) }

    // Por defecto: las dos últimas sesiones del mismo día de rutina, si existen.
    LaunchedEffect(done.size) {
        if (aId == null && done.size >= 2) {
            val latest = done.first()
            val sameDay = done.drop(1).firstOrNull { it.session.dayName == latest.session.dayName } ?: done[1]
            aId = sameDay.session.id; bId = latest.session.id
        }
    }
    val a = done.firstOrNull { it.session.id == aId }
    val b = done.firstOrNull { it.session.id == bId }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Comparar sesiones", onBack = { nav.popBackStack() })
        if (done.size < 2) {
            EmptyState(Icons.AutoMirrored.Rounded.CompareArrows, "Necesitas dos sesiones", "Cuando tengas al menos dos entrenamientos registrados podrás compararlos.")
            return@Column
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SessionSlot("Sesión A", a, Modifier.weight(1f)) { picking = 0 }
                SessionSlot("Sesión B", b, Modifier.weight(1f)) { picking = 1 }
            }
            if (a != null && b != null) {
                val sa = allSets.filter { it.sessionId == a.session.id }
                val sb = allSets.filter { it.sessionId == b.session.id }
                SectionTitle("Totales")
                AppCard {
                    CompareLine("Series", "${sa.size}", "${sb.size}", (sb.size - sa.size).toDouble(), "")
                    Divider()
                    CompareLine("Volumen", fmtVolume(sa.sumOf { it.weightKg * it.reps }), fmtVolume(sb.sumOf { it.weightKg * it.reps }),
                        sb.sumOf { it.weightKg * it.reps } - sa.sumOf { it.weightKg * it.reps }, " kg")
                }
                SectionTitle("Por ejercicio")
                val ids = (sa.map { it.exerciseId } + sb.map { it.exerciseId }).distinct()
                ids.forEach { id ->
                    val la = sa.filter { it.exerciseId == id }
                    val lb = sb.filter { it.exerciseId == id }
                    val name = (lb.firstOrNull() ?: la.first()).exerciseName
                    AppCard(Modifier.padding(bottom = 10.dp)) {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        val ma = la.maxOfOrNull { it.weightKg }
                        val mb = lb.maxOfOrNull { it.weightKg }
                        CompareLine("Peso máx.", ma?.let { "${fmtKg(it)} kg" } ?: "—", mb?.let { "${fmtKg(it)} kg" } ?: "—",
                            if (ma != null && mb != null) mb - ma else 0.0, " kg")
                        CompareLine("Series", la.joinToString(" ") { "${fmtKg(it.weightKg)}×${it.reps}" }.ifBlank { "—" },
                            lb.joinToString(" ") { "${fmtKg(it.weightKg)}×${it.reps}" }.ifBlank { "—" }, 0.0, "", showDelta = false)
                        CompareLine("Volumen", fmtVolume(la.sumOf { it.weightKg * it.reps }), fmtVolume(lb.sumOf { it.weightKg * it.reps }),
                            lb.sumOf { it.weightKg * it.reps } - la.sumOf { it.weightKg * it.reps }, " kg")
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    picking?.let { slot ->
        AlertDialog(
            onDismissRequest = { picking = null },
            containerColor = C.Surface,
            title = { Text(if (slot == 0) "Elegir sesión A" else "Elegir sesión B") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    done.forEach { s ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                if (slot == 0) aId = s.session.id else bId = s.session.id
                                picking = null
                            }.padding(vertical = 10.dp, horizontal = 4.dp),
                        ) {
                            Column {
                                Text(s.session.dayName.ifBlank { "Entrenamiento" }, style = MaterialTheme.typography.titleSmall)
                                Text("${fmtDate(s.session.date)} · ${s.setCount} series", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picking = null }) { Text("Cerrar", color = C.Muted) } },
        )
    }
}

@Composable
private fun SessionSlot(label: String, s: SessionSummary?, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(C.Surface).clickable(onClick = onClick).padding(14.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = C.Accent)
        Text(s?.session?.dayName?.ifBlank { "Entrenamiento" } ?: "Elegir", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(s?.let { fmtDate(it.session.date) } ?: "", style = MaterialTheme.typography.bodySmall, color = C.Muted)
    }
}

@Composable
private fun CompareLine(label: String, a: String, b: String, delta: Double, unit: String, showDelta: Boolean = true) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(76.dp))
        Text(a, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(b, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        if (showDelta) {
            val color = when { delta > 0 -> C.Accent; delta < 0 -> C.Danger; else -> C.Faint }
            Text(
                when { delta > 0 -> "+${fmtKg(Math.round(delta * 10) / 10.0)}$unit"; delta < 0 -> "${fmtKg(Math.round(delta * 10) / 10.0)}$unit"; else -> "=" },
                color = color, style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
