package app.rork.p3jos1t1mmpzflck4eyopu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.rork.p3jos1t1mmpzflck4eyopu.data.Exercise
import app.rork.p3jos1t1mmpzflck4eyopu.data.ExerciseRestriction
import app.rork.p3jos1t1mmpzflck4eyopu.data.Muscle
import app.rork.p3jos1t1mmpzflck4eyopu.data.RestrictionItem
import app.rork.p3jos1t1mmpzflck4eyopu.data.RestrictionType
import app.rork.p3jos1t1mmpzflck4eyopu.data.SessionExercise
import app.rork.p3jos1t1mmpzflck4eyopu.data.WorkoutSet
import app.rork.p3jos1t1mmpzflck4eyopu.rememberRepo
import app.rork.p3jos1t1mmpzflck4eyopu.timer.RestTimer
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.*
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ───────────── Selector de ejercicios (biblioteca) ─────────────

/** Filtra por texto (nombre, grupo o material) y categoría. */
fun filterExercises(list: List<Exercise>, query: String, category: String?, favorites: Boolean = false): List<Exercise> {
    val q = query.trim().lowercase(ES)
    return list.filter { e ->
        (category == null || e.primaryMuscle == category) &&
            (!favorites || e.isFavorite) &&
            (q.isEmpty() || e.name.lowercase(ES).contains(q) || Muscle.label(e.primaryMuscle).lowercase(ES).contains(q) ||
                e.equipment.lowercase(ES).contains(q))
    }
}

@Composable
fun PickExerciseScreen(nav: NavController, mode: String, target: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val all by repo.library.observeExercises().collectAsStateWithLifecycle(emptyList())
    val avoid = rememberAvoidIds()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val list = remember(all, query, category, favorites) { filterExercises(all, query, category, favorites) }

    val title = when (mode) {
        "session" -> "Añadir a la sesión"
        "restrict" -> "Ejercicio a evitar"
        else -> "Añadir ejercicio"
    }

    fun choose(e: Exercise) {
        if (busy) return
        busy = true
        when (mode) {
            "day" -> { nav.popBackStack(); nav.navigate("addcfg/$target/${e.id}") }
            "session" -> scope.launch { repo.addExerciseToSession(target, e.id); nav.popBackStack() }
            "restrict" -> scope.launch {
                repo.personal.insertRestriction(ExerciseRestriction(exerciseId = e.id, injuryId = target, type = RestrictionType.AVOID))
                nav.popBackStack()
            }
            else -> nav.popBackStack()
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, onBack = { nav.popBackStack() }, subtitle = "Biblioteca")
        SearchField(query, { query = it }, "Buscar por nombre, grupo o material", Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(10.dp))
        ChipsRow {
            ChoiceChip("Todos", category == null && !favorites) { category = null; favorites = false }
            ChoiceChip("Favoritos", favorites) { favorites = !favorites }
            Muscle.categories.forEach { m -> ChoiceChip(m.label, category == m.key) { category = if (category == m.key) null else m.key } }
        }
        LazyColumn(contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (list.isEmpty()) item {
                EmptyState(Icons.Rounded.SearchOff, "Sin resultados", "Prueba con otro nombre o crea el ejercicio en la Biblioteca.")
            }
            items(list, key = { it.id }) { e ->
                ExerciseRow(e, onClick = { choose(e) }, avoid = e.id in avoid && mode != "restrict", trailing = {
                    Icon(Icons.Rounded.AddCircle, "Elegir", tint = C.Accent, modifier = Modifier.padding(end = 6.dp))
                })
            }
        }
    }
}

// ───────────── Sesión serie a serie ─────────────

@Composable
fun SessionScreen(nav: NavController) {
    val repo = rememberRepo()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val session by repo.workouts.observeOpenSession().collectAsStateWithLifecycle(null)
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(350); loaded = true }

    val s = session
    if (s == null) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Entrenamiento", onBack = { nav.popBackStack() })
            if (loaded) EmptyState(
                Icons.Rounded.FitnessCenter, "No hay entrenamiento en curso",
                "Empieza un día de tu rutina desde Hoy o Rutinas, o registra un entrenamiento libre.",
                action = { SecondaryButton("Entrenamiento libre", onClick = { scope.launch { repo.startSession(null) } }, icon = Icons.Rounded.Bolt) },
            )
        }
        return
    }
    val exercises by remember(s.id) { repo.workouts.observeSessionExercises(s.id) }.collectAsStateWithLifecycle(emptyList())
    val sets by remember(s.id) { repo.workouts.observeSessionSets(s.id) }.collectAsStateWithLifecycle(emptyList())
    val restrictions by repo.personal.observeRestrictions().collectAsStateWithLifecycle(emptyList())
    var selected by rememberSaveable(s.id) { mutableIntStateOf(0) }
    var finishing by remember { mutableStateOf(false) }
    var editingSet by remember { mutableStateOf<WorkoutSet?>(null) }
    var removingEx by remember { mutableStateOf<SessionExercise?>(null) }
    var showAlternatives by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(20_000) } }

    val idx = selected.coerceIn(0, (exercises.size - 1).coerceAtLeast(0))
    val se = exercises.getOrNull(idx)

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            s.dayName.ifBlank { "Entrenamiento" }, onBack = { nav.popBackStack() },
            subtitle = listOf(s.routineName, fmtDuration(now - s.startedAt)).filter { it.isNotBlank() }.joinToString(" · "),
            actions = {
                TextButton(onClick = { finishing = true }) { Text("Terminar", color = C.Accent, fontWeight = FontWeight.Bold) }
            },
        )
        if (exercises.isNotEmpty()) {
            ChipsRow(Modifier.padding(bottom = 6.dp)) {
                exercises.forEachIndexed { i, x ->
                    val done = sets.count { it.exerciseId == x.exerciseId }
                    ChoiceChip(
                        (if (done >= x.targetSets) "✓ " else "") + "${x.exerciseName}  $done/${x.targetSets}",
                        i == idx,
                    ) { selected = i }
                }
            }
        }
        if (se == null) {
            Column(Modifier.weight(1f).padding(20.dp)) {
                EmptyState(Icons.Rounded.FitnessCenter, "Sesión sin ejercicios", "Añade los ejercicios que vas a hacer desde la biblioteca.")
                BigButton("Añadir ejercicio", onClick = { nav.navigate("pick/session/${s.id}") }, icon = Icons.Rounded.Add)
            }
        } else {
            val exSets = sets.filter { it.exerciseId == se.exerciseId }.sortedBy { it.setNumber }
            val avoidItems = restrictions.filter { it.restriction.exerciseId == se.exerciseId }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                ExerciseHeaderCard(
                    se, exSets.size, avoidItems,
                    menu = menu, onMenu = { menu = it },
                    onInfo = { nav.navigate("exercise/${se.exerciseId}") },
                    onAlternative = { showAlternatives = true },
                    onAdd = { nav.navigate("pick/session/${s.id}") },
                    onRemove = { removingEx = se },
                    canRemove = exSets.isEmpty(),
                )
                PreviousSets(se.exerciseId, s.id)
                if (exSets.isNotEmpty()) {
                    SectionTitle("Series hechas")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        exSets.forEach { w ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Surface).clickable { editingSet = w }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(30.dp).clip(CircleShape).background(C.Accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Check, null, tint = C.Accent, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Text("Serie ${w.setNumber}", style = MaterialTheme.typography.bodyLarge, color = C.Muted, modifier = Modifier.weight(1f))
                                Text("${fmtKg(w.weightKg)} kg × ${w.reps}", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.Edit, "Editar", tint = C.Faint, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                SetInput(sessionId = s.id, se = se, doneCount = exSets.size, lastInSession = exSets.lastOrNull(), onCompleted = { done ->
                    if (done >= se.targetSets && idx < exercises.lastIndex) {
                        // Avanza al siguiente ejercicio pendiente.
                        val next = exercises.indexOfFirst { x -> x.position > se.position && sets.count { it.exerciseId == x.exerciseId } < x.targetSets }
                        selected = if (next >= 0) next else idx + 1
                    }
                })
                Spacer(Modifier.height(16.dp))
                SecondaryButton("Añadir otro ejercicio", onClick = { nav.navigate("pick/session/${s.id}") }, icon = Icons.Rounded.Add, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(96.dp))
            }
        }
    }

    if (finishing) {
        ConfirmDialog(
            "¿Terminar entrenamiento?",
            if (sets.isEmpty()) "No has registrado ninguna serie. La sesión se borrará." else "Se guardan ${sets.size} series en tu historial.",
            if (sets.isEmpty()) "Borrar sesión" else "Terminar",
            destructive = sets.isEmpty(),
            onConfirm = {
                scope.launch {
                    RestTimer.stop(ctx)
                    if (sets.isEmpty()) {
                        repo.workouts.deleteSession(s)
                        nav.popBackStack()
                    } else {
                        repo.finishSession(s.id)
                        nav.popBackStack()
                        nav.navigate("historyDetail/${s.id}")
                    }
                }
            },
            onDismiss = { finishing = false },
        )
    }
    editingSet?.let { w ->
        EditSetDialog(w, onSave = { scope.launch { repo.workouts.updateSet(it) } }, onDelete = { scope.launch { repo.workouts.deleteSet(w) } }, onDismiss = { editingSet = null })
    }
    removingEx?.let { x ->
        ConfirmDialog("¿Quitar «${x.exerciseName}» de esta sesión?", "Solo se quita de este entrenamiento.", "Quitar",
            onConfirm = { scope.launch { repo.workouts.deleteSessionExercise(x) } }, onDismiss = { removingEx = null })
    }
    if (showAlternatives && se != null) {
        AlternativesDialog(se.exerciseId, onDismiss = { showAlternatives = false }) { alt ->
            scope.launch {
                val done = sets.count { it.exerciseId == se.exerciseId }
                if (done == 0) {
                    repo.workouts.updateSessionExercise(se.copy(exerciseId = alt.id, exerciseName = alt.name))
                } else {
                    repo.workouts.insertSessionExercise(
                        se.copy(id = 0, exerciseId = alt.id, exerciseName = alt.name, position = repo.workouts.nextSessionExercisePosition(s.id))
                    )
                    selected = exercises.size
                }
            }
        }
    }
}

@Composable
private fun ExerciseHeaderCard(
    se: SessionExercise,
    done: Int,
    restrictions: List<RestrictionItem>,
    menu: Boolean,
    onMenu: (Boolean) -> Unit,
    onInfo: () -> Unit,
    onAlternative: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    canRemove: Boolean,
) {
    AppCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(se.exerciseName, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Objetivo ${se.targetSets} × ${se.targetReps}" + (se.startWeightKg?.let { " · ${fmtKg(it)} kg" } ?: "") + " · descanso ${se.restSeconds} s",
                    style = MaterialTheme.typography.bodyMedium, color = C.Muted,
                )
                if (se.notes.isNotBlank()) Text(se.notes, style = MaterialTheme.typography.bodySmall, color = C.Faint)
            }
            Box {
                IconButton(onClick = { onMenu(true) }) { Icon(Icons.Rounded.MoreVert, "Opciones", tint = C.Muted) }
                DropdownMenu(menu, onDismissRequest = { onMenu(false) }, containerColor = C.Surface2) {
                    MenuItem("Ver ficha", Icons.Rounded.Info) { onMenu(false); onInfo() }
                    MenuItem("Cambiar por alternativa", Icons.Rounded.SwapHoriz) { onMenu(false); onAlternative() }
                    MenuItem("Añadir ejercicio", Icons.Rounded.Add) { onMenu(false); onAdd() }
                    if (canRemove) MenuItem("Quitar de la sesión", Icons.Rounded.Delete, danger = true) { onMenu(false); onRemove() }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // Progreso de series
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(maxOf(se.targetSets, done)) { i ->
                Box(
                    Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (i < done) C.Accent else C.Surface2)
                )
            }
        }
        restrictions.forEach {
            Spacer(Modifier.height(10.dp))
            if (it.restriction.type == RestrictionType.AVOID) {
                AvoidWarning("No recomendable" + (it.injuryName?.let { n -> " por «$n»" } ?: "") + (if (it.restriction.text.isNotBlank()) ": ${it.restriction.text}" else "") + ". Tú decides.")
            } else {
                Text(
                    RestrictionType.label(it.restriction.type) + ": " + it.restriction.text.ifBlank { "—" },
                    style = MaterialTheme.typography.bodySmall, color = C.Amber,
                )
            }
        }
    }
}

@Composable
private fun PreviousSets(exerciseId: Long, sessionId: Long) {
    val repo = rememberRepo()
    var prev by remember(exerciseId) { mutableStateOf<List<WorkoutSet>>(emptyList()) }
    LaunchedEffect(exerciseId, sessionId) { prev = repo.workouts.getPreviousSessionSets(exerciseId, sessionId) }
    if (prev.isEmpty()) return
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface2).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.History, null, tint = C.Muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            "Última vez (${fmtDate(prev.first().completedAt, "d MMM")}): " + prev.joinToString("  ") { "${fmtKg(it.weightKg)}×${it.reps}" },
            style = MaterialTheme.typography.bodyMedium, color = C.Muted,
        )
    }
}

/** Entrada de la siguiente serie: kg y repeticiones grandes; COMPLETADO aparece cuando ambos son válidos. */
@Composable
private fun SetInput(sessionId: Long, se: SessionExercise, doneCount: Int, lastInSession: WorkoutSet?, onCompleted: (Int) -> Unit) {
    val repo = rememberRepo()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var kg by remember(se.id) { mutableStateOf("") }
    var reps by remember(se.id) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    // Prellenado: última serie de hoy, si no la sesión anterior, si no el peso inicial de la rutina.
    LaunchedEffect(se.id, se.exerciseId, doneCount) {
        if (lastInSession != null) {
            kg = fmtKg(lastInSession.weightKg); reps = lastInSession.reps.toString()
        } else {
            val prev = repo.workouts.getPreviousSessionSets(se.exerciseId, sessionId)
            val p = prev.firstOrNull()
            kg = p?.let { fmtKg(it.weightKg) } ?: se.startWeightKg?.let { fmtKg(it) } ?: ""
            reps = p?.reps?.toString() ?: se.targetReps.takeWhile { it.isDigit() }
        }
    }
    val kgVal = parseNum(kg)
    val repsVal = reps.toIntOrNull()
    val valid = kgVal != null && kgVal >= 0 && repsVal != null && repsVal in 1..200

    SectionTitle("Serie ${doneCount + 1}" + if (doneCount >= se.targetSets) " (extra)" else " de ${se.targetSets}")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BigNumberField("Peso (kg)", kg, { kg = it }, KeyboardType.Decimal, Modifier.weight(1f),
            onMinus = { kg = fmtKg(((kgVal ?: 0.0) - 2.5).coerceAtLeast(0.0)) },
            onPlus = { kg = fmtKg((kgVal ?: 0.0) + 2.5) })
        BigNumberField("Repeticiones", reps, { reps = it.filter(Char::isDigit).take(3) }, KeyboardType.Number, Modifier.weight(1f),
            onMinus = { reps = ((repsVal ?: 1) - 1).coerceAtLeast(1).toString() },
            onPlus = { reps = ((repsVal ?: 0) + 1).toString() })
    }
    Spacer(Modifier.height(14.dp))
    AnimatedVisibility(valid, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        BigButton(
            if (saving) "Guardando…" else "COMPLETADO",
            enabled = !saving,
            height = 72.dp,
            icon = Icons.Rounded.CheckCircle,
            onClick = {
                if (saving || !valid) return@BigButton
                saving = true
                scope.launch {
                    val saved = repo.completeSet(sessionId, se, kgVal!!, repsVal!!)
                    if (saved != null) {
                        if (se.restSeconds > 0) RestTimer.start(ctx, se.restSeconds, "${se.exerciseName} · Serie ${saved.setNumber}")
                        onCompleted(doneCount + 1)
                    }
                    delay(400)
                    saving = false
                }
            },
        )
    }
    if (!valid) {
        Text("Escribe el peso y las repeticiones para completar la serie.", style = MaterialTheme.typography.bodySmall, color = C.Faint, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun BigNumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(C.Surface).border(1.dp, C.Line, RoundedCornerShape(20.dp)).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = C.Muted)
        BasicTextField(
            value = value,
            onValueChange = { onChange(it.take(7)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = MaterialTheme.typography.displaySmall.copy(color = C.Text, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 40.sp),
            cursorBrush = SolidColor(C.Accent),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StepButton(Icons.Rounded.Remove, "Menos", onMinus)
            StepButton(Icons.Rounded.Add, "Más", onPlus)
        }
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(C.Surface2).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = C.Accent)
    }
}

@Composable
fun EditSetDialog(w: WorkoutSet, onSave: (WorkoutSet) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var kg by remember { mutableStateOf(fmtKg(w.weightKg)) }
    var reps by remember { mutableStateOf(w.reps.toString()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val valid = parseNum(kg) != null && (reps.toIntOrNull() ?: 0) > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("${w.exerciseName} · Serie ${w.setNumber}") },
        text = {
            Column {
                AppField(kg, { kg = it.take(7) }, "Peso (kg)", keyboardType = KeyboardType.Decimal)
                Spacer(Modifier.height(10.dp))
                AppField(reps, { reps = it.filter(Char::isDigit).take(3) }, "Repeticiones", keyboardType = KeyboardType.Number)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Rounded.Delete, null, tint = C.Danger); Spacer(Modifier.width(6.dp)); Text("Borrar serie", color = C.Danger)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onSave(w.copy(weightKg = parseNum(kg)!!, reps = reps.toInt())); onDismiss() }) {
                Text("Guardar", color = if (valid) C.Accent else C.Faint)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = C.Muted) } },
    )
    if (confirmDelete) {
        ConfirmDialog("¿Borrar esta serie?", "Se quitará del historial.", "Borrar", onConfirm = { onDelete(); onDismiss() }, onDismiss = { confirmDelete = false })
    }
}

@Composable
private fun AlternativesDialog(exerciseId: Long, onDismiss: () -> Unit, onPick: (Exercise) -> Unit) {
    val repo = rememberRepo()
    val alts by remember(exerciseId) { repo.library.observeAlternatives(exerciseId) }.collectAsStateWithLifecycle(emptyList())
    val avoid = rememberAvoidIds()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("Cambiar por alternativa") },
        text = {
            if (alts.isEmpty()) {
                Text("Este ejercicio no tiene alternativas guardadas. Puedes añadirlas al editar su ficha o usar «Añadir ejercicio».", color = C.Muted)
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alts.forEach { a -> ExerciseRow(a, onClick = { onPick(a); onDismiss() }, avoid = a.id in avoid) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar", color = C.Muted) } },
    )
}
