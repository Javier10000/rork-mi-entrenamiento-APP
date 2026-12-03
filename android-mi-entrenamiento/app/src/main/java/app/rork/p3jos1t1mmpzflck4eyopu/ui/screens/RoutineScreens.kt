package app.rork.p3jos1t1mmpzflck4eyopu.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.rork.p3jos1t1mmpzflck4eyopu.data.RestrictionItem
import app.rork.p3jos1t1mmpzflck4eyopu.data.RestrictionType
import app.rork.p3jos1t1mmpzflck4eyopu.data.Routine
import app.rork.p3jos1t1mmpzflck4eyopu.data.RoutineDay
import app.rork.p3jos1t1mmpzflck4eyopu.data.RoutineExercise
import app.rork.p3jos1t1mmpzflck4eyopu.rememberRepo
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.AppCard
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.AppField
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.AvoidWarning
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.BigButton
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.ChoiceChip
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.ConfirmDialog
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.EmptyState
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.ExerciseThumb
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.Pill
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.ScreenHeader
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.SecondaryButton
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.SectionTitle
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.TextInputDialog
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.WEEKDAY_NAMES
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.WEEKDAY_SHORT
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.fmtKg
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.parseNum
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import kotlinx.coroutines.launch

/** Ids de ejercicios marcados como «evitar» en alguna lesión. */
@Composable
fun rememberAvoidIds(): Set<Long> {
    val repo = rememberRepo()
    val all by repo.personal.observeRestrictions().collectAsStateWithLifecycle(emptyList())
    return remember(all) { all.filter { it.restriction.type == RestrictionType.AVOID }.map { it.restriction.exerciseId }.toSet() }
}

@Composable
fun MenuItem(text: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, color = if (danger) C.Danger else C.Text) },
        leadingIcon = { Icon(icon, null, tint = if (danger) C.Danger else C.Muted) },
        onClick = onClick,
    )
}

// ───────────── Lista de rutinas ─────────────

@Composable
fun RoutinesScreen(nav: NavController) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val routines by repo.routines.observeRoutines().collectAsStateWithLifecycle(emptyList())
    val counts by repo.routines.observeDayCounts().collectAsStateWithLifecycle(emptyList())
    val all = remember(counts) { counts.associate { it.routineId to it.count } }
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Routine?>(null) }
    var deleting by remember { mutableStateOf<Routine?>(null) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Rutinas", actions = {
            IconButton(onClick = { creating = true }) { Icon(Icons.Rounded.Add, "Nueva rutina", tint = C.Accent) }
        })
        if (routines.isEmpty()) {
            EmptyState(
                Icons.Rounded.CalendarMonth, "Sin rutinas",
                "Crea una rutina, añade sus días y elige los ejercicios desde la biblioteca.",
                action = { SecondaryButton("Nueva rutina", onClick = { creating = true }, icon = Icons.Rounded.Add) },
            )
        }
        LazyColumn(contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(routines, key = { _, r -> r.id }) { i, r ->
                var menu by remember { mutableStateOf(false) }
                AppCard(onClick = { nav.navigate("routine/${r.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, style = MaterialTheme.typography.titleLarge)
                            Text("${all[r.id] ?: 0} días", style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                        }
                        if (r.isActive) Pill("Activa", icon = Icons.Rounded.CheckCircle)
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Opciones", tint = C.Muted) }
                            DropdownMenu(menu, onDismissRequest = { menu = false }, containerColor = C.Surface2) {
                                if (!r.isActive) MenuItem("Usar como rutina activa", Icons.Rounded.CheckCircle) { menu = false; scope.launch { repo.routines.setActive(r.id) } }
                                MenuItem("Renombrar", Icons.Rounded.Edit) { menu = false; renaming = r }
                                MenuItem("Duplicar", Icons.Rounded.ContentCopy) { menu = false; scope.launch { repo.duplicateRoutine(r.id) } }
                                if (i > 0) MenuItem("Subir", Icons.Rounded.ArrowUpward) { menu = false; scope.launch { repo.moveRoutine(routines, i, -1) } }
                                if (i < routines.lastIndex) MenuItem("Bajar", Icons.Rounded.ArrowDownward) { menu = false; scope.launch { repo.moveRoutine(routines, i, 1) } }
                                MenuItem("Borrar", Icons.Rounded.Delete, danger = true) { menu = false; deleting = r }
                            }
                        }
                    }
                }
            }
        }
    }
    if (creating) TextInputDialog("Nueva rutina", "Nombre", "", confirm = "Crear", onConfirm = { name ->
        scope.launch { val id = repo.createRoutine(name); nav.navigate("routine/$id") }
    }, onDismiss = { creating = false })
    renaming?.let { r ->
        TextInputDialog("Renombrar rutina", "Nombre", r.name, onConfirm = { scope.launch { repo.routines.updateRoutine(r.copy(name = it)) } }, onDismiss = { renaming = null })
    }
    deleting?.let { r ->
        ConfirmDialog(
            "¿Borrar «${r.name}»?", "Se borran sus días y ejercicios configurados. Tu historial de entrenamientos no se toca.",
            "Borrar", onConfirm = { scope.launch { repo.routines.deleteRoutine(r) } }, onDismiss = { deleting = null },
        )
    }
}

// ───────────── Detalle de rutina: días ─────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayEditDialog(day: RoutineDay?, onSave: (String, Int?) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(day?.name ?: "") }
    var weekday by remember { mutableStateOf(day?.weekday) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text(if (day == null) "Nuevo día" else "Editar día") },
        text = {
            Column {
                AppField(name, { name = it }, "Nombre", placeholder = "Ej.: Pecho y tríceps")
                Spacer(Modifier.height(14.dp))
                Text("Día de la semana", style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChoiceChip("Sin día", weekday == null) { weekday = null }
                    WEEKDAY_SHORT.forEachIndexed { i, l -> ChoiceChip(l, weekday == i + 1) { weekday = i + 1 } }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), weekday); onDismiss() }) {
                Text("Guardar", color = if (name.isNotBlank()) C.Accent else C.Faint)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = C.Muted) } },
    )
}

@Composable
fun RoutineDetailScreen(nav: NavController, routineId: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val routine by repo.routines.observeRoutine(routineId).collectAsStateWithLifecycle(null)
    val days by repo.routines.observeDays(routineId).collectAsStateWithLifecycle(emptyList())
    val exercises by repo.routines.observeRoutineExercises(routineId).collectAsStateWithLifecycle(emptyList())
    var renaming by remember { mutableStateOf(false) }
    var editingDay by remember { mutableStateOf<RoutineDay?>(null) }
    var newDay by remember { mutableStateOf(false) }
    var deletingDay by remember { mutableStateOf<RoutineDay?>(null) }
    val r = routine ?: return

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(r.name, onBack = { nav.popBackStack() }, subtitle = if (r.isActive) "Rutina activa" else "Rutina", actions = {
            IconButton(onClick = { renaming = true }) { Icon(Icons.Rounded.Edit, "Renombrar", tint = C.Muted) }
        })
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!r.isActive) item {
                SecondaryButton("Usar como rutina activa", onClick = { scope.launch { repo.routines.setActive(r.id) } }, icon = Icons.Rounded.CheckCircle, modifier = Modifier.fillMaxWidth())
            }
            if (days.isEmpty()) item {
                EmptyState(Icons.Rounded.CalendarMonth, "Sin días", "Añade los días de entrenamiento, por ejemplo «Pierna» el lunes.")
            }
            itemsIndexed(days, key = { _, d -> d.id }) { i, d ->
                var menu by remember { mutableStateOf(false) }
                val list = exercises.filter { it.item.dayId == d.id }
                AppCard(onClick = { nav.navigate("day/${d.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.weekday?.let { WEEKDAY_NAMES[it - 1] } ?: "Sin día fijo", style = MaterialTheme.typography.bodySmall, color = C.Accent)
                            Text(d.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                if (list.isEmpty()) "Sin ejercicios" else list.joinToString(" · ") { it.exerciseName },
                                style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 2,
                            )
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Opciones", tint = C.Muted) }
                            DropdownMenu(menu, onDismissRequest = { menu = false }, containerColor = C.Surface2) {
                                MenuItem("Editar nombre y día", Icons.Rounded.Edit) { menu = false; editingDay = d }
                                MenuItem("Duplicar", Icons.Rounded.ContentCopy) { menu = false; scope.launch { repo.duplicateDay(d) } }
                                if (i > 0) MenuItem("Subir", Icons.Rounded.ArrowUpward) { menu = false; scope.launch { repo.moveDay(days, i, -1) } }
                                if (i < days.lastIndex) MenuItem("Bajar", Icons.Rounded.ArrowDownward) { menu = false; scope.launch { repo.moveDay(days, i, 1) } }
                                MenuItem("Borrar", Icons.Rounded.Delete, danger = true) { menu = false; deletingDay = d }
                            }
                        }
                    }
                }
            }
            item { BigButton("Añadir día", onClick = { newDay = true }, icon = Icons.Rounded.Add, color = C.Surface2, textColor = C.Accent) }
        }
    }
    if (renaming) TextInputDialog("Renombrar rutina", "Nombre", r.name, onConfirm = { scope.launch { repo.routines.updateRoutine(r.copy(name = it)) } }, onDismiss = { renaming = false })
    if (newDay) DayEditDialog(null, onSave = { name, wd ->
        scope.launch { repo.routines.insertDay(RoutineDay(routineId = r.id, name = name, weekday = wd, position = repo.routines.nextDayPosition(r.id))) }
    }, onDismiss = { newDay = false })
    editingDay?.let { d ->
        DayEditDialog(d, onSave = { name, wd -> scope.launch { repo.routines.updateDay(d.copy(name = name, weekday = wd)) } }, onDismiss = { editingDay = null })
    }
    deletingDay?.let { d ->
        ConfirmDialog("¿Borrar «${d.name}»?", "Se quitan sus ejercicios de la rutina. El historial se conserva.", "Borrar",
            onConfirm = { scope.launch { repo.routines.deleteDay(d) } }, onDismiss = { deletingDay = null })
    }
}

// ───────────── Ejercicios de un día ─────────────

@Composable
fun DayScreen(nav: NavController, dayId: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val day by repo.routines.observeDay(dayId).collectAsStateWithLifecycle(null)
    val items by repo.routines.observeDayExercises(dayId).collectAsStateWithLifecycle(emptyList())
    val avoid = rememberAvoidIds()
    var editingDay by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<RoutineExercise?>(null) }
    val d = day ?: return

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(d.name, onBack = { nav.popBackStack() }, subtitle = d.weekday?.let { WEEKDAY_NAMES[it - 1] } ?: "Sin día fijo", actions = {
            IconButton(onClick = { editingDay = true }) { Icon(Icons.Rounded.Edit, "Editar día", tint = C.Muted) }
        })
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (items.isEmpty()) item {
                EmptyState(Icons.Rounded.FitnessCenter, "Sin ejercicios", "Añade ejercicios desde la biblioteca y configura series, repeticiones y descanso.")
            }
            itemsIndexed(items, key = { _, it -> it.item.id }) { i, it ->
                val raw = items.map { x -> x.item }
                AppCard(onClick = { nav.navigate("reconfig/${it.item.id}") }, padding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExerciseThumb(it.diagram, it.primaryMuscle)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(it.exerciseName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                buildString {
                                    append("${it.item.sets} × ${it.item.reps}")
                                    it.item.startWeightKg?.let { w -> append(" · ${fmtKg(w)} kg") }
                                    append(" · ${it.item.restSeconds} s")
                                },
                                style = MaterialTheme.typography.bodySmall, color = C.Muted,
                            )
                            val extra = listOf(it.item.machine, it.item.notes).filter { s -> s.isNotBlank() }.joinToString(" · ")
                            if (extra.isNotBlank()) Text(extra, style = MaterialTheme.typography.bodySmall, color = C.Faint, maxLines = 2)
                            if (it.item.exerciseId in avoid) Text("No recomendable por lesión", style = MaterialTheme.typography.bodySmall, color = C.Amber)
                        }
                        Column {
                            IconButton(onClick = { scope.launch { repo.moveRoutineExercise(raw, i, -1) } }, enabled = i > 0) {
                                Icon(Icons.Rounded.ArrowUpward, "Subir", tint = if (i > 0) C.Muted else C.Line)
                            }
                            IconButton(onClick = { scope.launch { repo.moveRoutineExercise(raw, i, 1) } }, enabled = i < items.lastIndex) {
                                Icon(Icons.Rounded.ArrowDownward, "Bajar", tint = if (i < items.lastIndex) C.Muted else C.Line)
                            }
                        }
                        IconButton(onClick = { removing = it.item }) { Icon(Icons.Rounded.Delete, "Quitar", tint = C.Faint) }
                    }
                }
            }
            item {
                BigButton("Añadir ejercicio desde biblioteca", onClick = { nav.navigate("pick/day/$dayId") }, icon = Icons.Rounded.Add, color = C.Surface2, textColor = C.Accent)
            }
        }
        if (items.isNotEmpty()) {
            Box(Modifier.navigationBarsPadding().padding(20.dp, 8.dp, 20.dp, 12.dp)) {
                BigButton("Empezar este día", onClick = { scope.launch { repo.startSession(dayId); nav.navigate("session") } }, icon = Icons.Rounded.PlayArrow)
            }
        }
    }
    if (editingDay) DayEditDialog(d, onSave = { name, wd -> scope.launch { repo.routines.updateDay(d.copy(name = name, weekday = wd)) } }, onDismiss = { editingDay = false })
    removing?.let { re ->
        ConfirmDialog("¿Quitar este ejercicio del día?", "La ficha sigue en la biblioteca y el historial se conserva.", "Quitar",
            onConfirm = { scope.launch { repo.routines.deleteRoutineExercise(re) } }, onDismiss = { removing = null })
    }
}

// ───────────── Configurar ejercicio en la rutina ─────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseConfigScreen(nav: NavController, dayId: Long, exerciseId: Long, routineExerciseId: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    var existing by remember { mutableStateOf<RoutineExercise?>(null) }
    var exName by remember { mutableStateOf("") }
    var exEquipment by remember { mutableStateOf("") }
    var restrictions by remember { mutableStateOf<List<RestrictionItem>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var sets by remember { mutableStateOf("3") }
    var reps by remember { mutableStateOf("10") }
    var weight by remember { mutableStateOf("") }
    var rest by remember { mutableStateOf("90") }
    var machine by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val re = if (routineExerciseId != 0L) repo.routines.getRoutineExercise(routineExerciseId) else null
        val exId = re?.exerciseId ?: exerciseId
        val e = repo.library.getExercise(exId)
        exName = e?.name ?: ""
        exEquipment = e?.equipment ?: ""
        restrictions = repo.personal.getRestrictionsForExercise(exId)
        if (re != null) {
            existing = re
            sets = re.sets.toString(); reps = re.reps; weight = re.startWeightKg?.let { fmtKg(it) } ?: ""
            rest = re.restSeconds.toString(); machine = re.machine; notes = re.notes
        } else {
            machine = e?.equipment ?: ""
        }
        loaded = true
    }
    if (!loaded) return
    val valid = (sets.toIntOrNull() ?: 0) in 1..20 && reps.isNotBlank() && (rest.toIntOrNull() ?: -1) in 0..1800
    val avoidItems = restrictions.filter { it.restriction.type == RestrictionType.AVOID }
    val otherItems = restrictions.filter { it.restriction.type != RestrictionType.AVOID }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(exName, onBack = { nav.popBackStack() }, subtitle = if (existing == null) "Añadir a la rutina" else "Configuración en la rutina", actions = {
            IconButton(onClick = { nav.navigate("exercise/${existing?.exerciseId ?: exerciseId}") }) { Icon(Icons.Rounded.Tune, "Ver ficha", tint = C.Muted) }
        })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            avoidItems.forEach {
                AvoidWarning(
                    "Marcado como no recomendable" + (it.injuryName?.let { n -> " por «$n»" } ?: "") +
                        (if (it.restriction.text.isNotBlank()) ": ${it.restriction.text}" else ".") +
                        " Puedes añadirlo igualmente; la decisión es tuya.",
                    Modifier.padding(bottom = 8.dp),
                )
            }
            otherItems.forEach {
                AppCard(Modifier.padding(bottom = 8.dp), color = C.Surface2, padding = PaddingValues(12.dp)) {
                    Text(RestrictionType.label(it.restriction.type), style = MaterialTheme.typography.labelLarge, color = C.Accent)
                    Text(it.restriction.text.ifBlank { "Sin detalle" }, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppField(sets, { sets = it.filter(Char::isDigit).take(2) }, "Series", Modifier.weight(1f), keyboardType = KeyboardType.Number)
                AppField(reps, { reps = it.take(9) }, "Repeticiones", Modifier.weight(1f), placeholder = "10 o 8-12")
            }
            Spacer(Modifier.height(12.dp))
            AppField(weight, { weight = it.take(7) }, "Peso inicial (kg)", keyboardType = KeyboardType.Decimal, placeholder = "Opcional")
            SectionTitle("Descanso entre series")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(45, 60, 90, 120, 150, 180, 240).forEach { s -> ChoiceChip(if (s < 60 || s % 60 != 0) "$s s" else "${s / 60} min", rest == s.toString()) { rest = s.toString() } }
            }
            Spacer(Modifier.height(10.dp))
            AppField(rest, { rest = it.filter(Char::isDigit).take(4) }, "Descanso (segundos)", keyboardType = KeyboardType.Number)
            Spacer(Modifier.height(12.dp))
            AppField(machine, { machine = it }, "Máquina o material", placeholder = exEquipment.ifBlank { "Ej.: Polea alta" })
            Spacer(Modifier.height(12.dp))
            AppField(notes, { notes = it }, "Observaciones", singleLine = false, minLines = 2, placeholder = "Ej.: asiento en 4, agarre neutro")
            Spacer(Modifier.height(20.dp))
        }
        Box(Modifier.navigationBarsPadding().padding(20.dp, 8.dp, 20.dp, 12.dp)) {
            BigButton(if (existing == null) "Añadir a la rutina" else "Guardar cambios", enabled = valid && !saving, onClick = {
                saving = true
                scope.launch {
                    val base = existing ?: RoutineExercise(dayId = dayId, exerciseId = exerciseId)
                    val cfg = base.copy(
                        sets = sets.toInt(), reps = reps.trim(), startWeightKg = parseNum(weight),
                        restSeconds = rest.toInt(), machine = machine.trim(), notes = notes.trim(),
                    )
                    if (existing == null) repo.addToDay(dayId, cfg) else repo.routines.updateRoutineExercise(cfg)
                    nav.popBackStack()
                }
            })
        }
    }
}
