package app.rork.p3jos1t1mmpzflck4eyopu.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.rork.p3jos1t1mmpzflck4eyopu.data.Exercise
import app.rork.p3jos1t1mmpzflck4eyopu.data.ExerciseRestriction
import app.rork.p3jos1t1mmpzflck4eyopu.data.Muscle
import app.rork.p3jos1t1mmpzflck4eyopu.data.RestrictionType
import app.rork.p3jos1t1mmpzflck4eyopu.data.Routine
import app.rork.p3jos1t1mmpzflck4eyopu.data.RoutineDay
import app.rork.p3jos1t1mmpzflck4eyopu.rememberRepo
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.*
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

// ───────────── Biblioteca ─────────────

@Composable
fun LibraryScreen(nav: NavController) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val all by repo.library.observeExercises().collectAsStateWithLifecycle(emptyList())
    val avoid = rememberAvoidIds()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var favorites by rememberSaveable { mutableStateOf(false) }
    val list = filterExercises(all, query, category, favorites)

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Biblioteca", subtitle = "${all.size} ejercicios", actions = {
            IconButton(onClick = { nav.navigate("exerciseEdit/0") }) { Icon(Icons.Rounded.Add, "Nuevo ejercicio", tint = C.Accent) }
        })
        SearchField(query, { query = it }, "Buscar por nombre, grupo o máquina", Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(10.dp))
        ChipsRow {
            ChoiceChip("Todos", category == null && !favorites) { category = null; favorites = false }
            ChoiceChip("★ Favoritos", favorites) { favorites = !favorites }
            Muscle.categories.forEach { m -> ChoiceChip(m.label, category == m.key) { category = if (category == m.key) null else m.key } }
        }
        LazyColumn(contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (list.isEmpty()) item {
                EmptyState(Icons.Rounded.SearchOff, "Sin resultados", "No hay ejercicios con ese filtro. Puedes crear uno nuevo.", action = {
                    SecondaryButton("Crear ejercicio", { nav.navigate("exerciseEdit/0") }, icon = Icons.Rounded.Add, tint = C.Accent)
                })
            }
            items(list, key = { it.id }) { e ->
                ExerciseRow(
                    e, onClick = { nav.navigate("exercise/${e.id}") }, avoid = e.id in avoid,
                    onToggleFavorite = { scope.launch { repo.library.setFavorite(e.id, !e.isFavorite) } },
                )
            }
        }
    }
}

// ───────────── Ficha ─────────────

private enum class MediaTab(val label: String) { PHOTO("Foto"), ILLUSTRATION("Ilustración"), ANIMATION("Animación") }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(nav: NavController, id: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val exercise by repo.library.observeExercise(id).collectAsStateWithLifecycle(null)
    val photos by repo.library.observePhotos(id).collectAsStateWithLifecycle(emptyList())
    val alternatives by repo.library.observeAlternatives(id).collectAsStateWithLifecycle(emptyList())
    val restrictions by repo.personal.observeRestrictionsForExercise(id).collectAsStateWithLifecycle(emptyList())
    val recent by repo.workouts.observeRecentSetsForExercise(id, 12).collectAsStateWithLifecycle(emptyList())
    val injuries by repo.personal.observeInjuries().collectAsStateWithLifecycle(emptyList())
    var menu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    var addingRestriction by remember { mutableStateOf(false) }
    var addingToRoutine by remember { mutableStateOf(false) }
    var photoMsg by remember { mutableStateOf<String?>(null) }
    var photoIndex by remember { mutableIntStateOf(0) }
    var deletingPhoto by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            photoMsg = if (repo.addPhoto(id, uri)) null else "No se pudo añadir la foto."
        }
    }
    val e = exercise ?: return
    val hasDiag = hasDiagram(ctx, e.diagram)
    var tab by rememberSaveable { mutableStateOf(if (photos.isNotEmpty() || !hasDiag) MediaTab.PHOTO else MediaTab.ILLUSTRATION) }
    LaunchedEffect(photos.size) { if (photoIndex >= photos.size) photoIndex = (photos.size - 1).coerceAtLeast(0) }
    val primary = Muscle.of(e.primaryMuscle)
    val secondary = Muscle.parseList(e.secondaryMuscles)
    val avoidList = restrictions.filter { it.restriction.type == RestrictionType.AVOID }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(e.name, onBack = { nav.popBackStack() }, actions = {
            IconButton(onClick = { scope.launch { repo.library.setFavorite(e.id, !e.isFavorite) } }) {
                Icon(if (e.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorito", tint = if (e.isFavorite) C.Amber else C.Muted)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Más", tint = C.Muted) }
                DropdownMenu(menu, { menu = false }, containerColor = C.Surface2) {
                    MenuItem("Editar ficha", Icons.Rounded.Edit) { menu = false; nav.navigate("exerciseEdit/${e.id}") }
                    MenuItem("Añadir foto", Icons.Rounded.AddPhotoAlternate) {
                        menu = false; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    MenuItem("Borrar ejercicio", Icons.Rounded.Delete, danger = true) {
                        menu = false
                        scope.launch { deleting = repo.library.countRoutineUses(e.id) }
                    }
                }
            }
        })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            // Multimedia
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface).padding(4.dp)) {
                MediaTab.entries.forEach { t ->
                    val sel = tab == t
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (sel) C.Surface2 else C.Surface)
                            .clickable { tab = t }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(t.label, style = MaterialTheme.typography.labelLarge, color = if (sel) C.Accent else C.Muted) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(22.dp)).background(C.Surface)) {
                when (tab) {
                    MediaTab.PHOTO -> {
                        if (photos.isNotEmpty()) {
                            val p = photos[photoIndex.coerceIn(0, photos.size - 1)]
                            AsyncImage(model = repo.photoFile(p.fileName), contentDescription = "Foto de ${e.name}",
                                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            Row(Modifier.align(Alignment.TopEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RoundIcon(Icons.Rounded.AddPhotoAlternate, "Añadir foto") {
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                RoundIcon(Icons.Rounded.Delete, "Borrar foto") { deletingPhoto = true }
                            }
                            if (photos.size > 1) Row(Modifier.align(Alignment.BottomCenter).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                photos.indices.forEach { i ->
                                    Box(Modifier.size(if (i == photoIndex) 10.dp else 8.dp).clip(CircleShape)
                                        .background(if (i == photoIndex) C.Accent else C.Text.copy(alpha = 0.5f)).clickable { photoIndex = i })
                                }
                            }
                        } else {
                            AddPhotoPlaceholder(primary, secondary) {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        }
                    }
                    MediaTab.ILLUSTRATION -> {
                        if (hasDiag) {
                            Row(Modifier.fillMaxSize().padding(12.dp)) {
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    ExerciseDiagram(e.diagram!!, Modifier.weight(1f).fillMaxWidth(), animate = false, fixedPhase = 0f)
                                    Text("Inicio", style = MaterialTheme.typography.labelMedium, color = C.Muted)
                                }
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    ExerciseDiagram(e.diagram!!, Modifier.weight(1f).fillMaxWidth(), animate = false, fixedPhase = 1f)
                                    Text("Final", style = MaterialTheme.typography.labelMedium, color = C.Accent)
                                }
                            }
                        } else MusclePanel(primary, secondary)
                    }
                    MediaTab.ANIMATION -> {
                        if (hasDiag) ExerciseDiagram(e.diagram!!, Modifier.fillMaxSize().padding(16.dp), animate = true)
                        else MusclePanel(primary, secondary)
                    }
                }
            }
            photoMsg?.let { Text(it, color = C.Danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
            if (tab != MediaTab.PHOTO) {
                Text(
                    if (hasDiag) "Esquema orientativo dibujado por la app, no es una fotografía. Añade tu foto para ver la técnica real."
                    else "Este ejercicio no tiene esquema fiable: se muestra el grupo muscular. Añade tu foto.",
                    style = MaterialTheme.typography.bodySmall, color = C.Faint, modifier = Modifier.padding(top = 6.dp),
                )
            }

            if (avoidList.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                AvoidWarning("No recomendable: " + avoidList.joinToString(" · ") { r ->
                    listOfNotNull(r.injuryName, r.restriction.text.ifBlank { null }).joinToString(": ").ifBlank { "marcado por ti" }
                })
            }

            // Músculos y material
            SectionTitle("Músculos")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(Muscle.label(e.primaryMuscle), filled = true)
                secondary.forEach { Pill(it.label, color = C.Muted) }
            }
            if (e.equipment.isNotBlank()) InfoBlock("Máquina o material", e.equipment)
            if (e.startPosition.isNotBlank()) InfoBlock("Posición inicial", e.startPosition)

            val steps = e.steps.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (steps.isNotEmpty()) {
                SectionTitle("Ejecución")
                steps.forEachIndexed { i, s ->
                    Row(Modifier.padding(bottom = 10.dp)) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(C.Accent), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = C.OnAccent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(s, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            val mistakes = e.commonMistakes.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (mistakes.isNotEmpty()) {
                SectionTitle("Errores habituales")
                mistakes.forEach { m ->
                    Row(Modifier.padding(bottom = 8.dp)) {
                        Icon(Icons.Rounded.Close, null, tint = C.Danger, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(m, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                    }
                }
            }
            if (e.observations.isNotBlank()) InfoBlock("Observaciones", e.observations)

            // Restricciones
            SectionTitle("Limitaciones y adaptaciones", action = {
                TextButton(onClick = { addingRestriction = true }) { Text("Añadir", color = C.Accent) }
            })
            if (restrictions.isEmpty()) Text("Sin limitaciones. Puedes marcarlo como no recomendable o anotar una adaptación.", style = MaterialTheme.typography.bodySmall, color = C.Faint)
            restrictions.forEach { r ->
                val color = when (r.restriction.type) { RestrictionType.AVOID -> C.Amber; RestrictionType.ADAPT -> C.Accent; else -> C.Muted }
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(C.Surface).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(RestrictionType.label(r.restriction.type) + (r.injuryName?.let { " · $it" } ?: ""), color = color, style = MaterialTheme.typography.labelLarge)
                        if (r.restriction.text.isNotBlank()) Text(r.restriction.text, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { scope.launch { repo.personal.deleteRestriction(r.restriction) } }) {
                        Icon(Icons.Rounded.Close, "Quitar", tint = C.Faint)
                    }
                }
            }

            // Alternativas
            SectionTitle("Alternativas")
            if (alternatives.isEmpty()) Text("Sin alternativas. Añádelas desde Editar ficha.", style = MaterialTheme.typography.bodySmall, color = C.Faint)
            alternatives.forEach { a ->
                Box(Modifier.padding(bottom = 8.dp)) { ExerciseRow(a, onClick = { nav.navigate("exercise/${a.id}") }) }
            }

            // Últimos registros
            SectionTitle("Últimos registros")
            if (recent.isEmpty()) Text("Todavía no has registrado este ejercicio.", style = MaterialTheme.typography.bodySmall, color = C.Faint)
            else AppCard(padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                recent.forEachIndexed { i, w ->
                    if (i > 0) Divider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        Text(fmtDate(w.completedAt, "d MMM"), color = C.Muted, modifier = Modifier.width(70.dp))
                        Text("Serie ${w.setNumber}", color = C.Muted, modifier = Modifier.weight(1f))
                        Text("${fmtKg(w.weightKg)} kg × ${w.reps}", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            BigButton("Añadir a rutina", { addingToRoutine = true }, icon = Icons.AutoMirrored.Rounded.PlaylistAdd)
            Spacer(Modifier.height(24.dp))
        }
    }

    deleting?.let { uses ->
        ConfirmDialog(
            "¿Borrar «${e.name}»?",
            (if (uses > 0) "Está en $uses ${if (uses == 1) "rutina" else "posiciones de rutinas"} y se quitará de ellas. " else "") +
                "Tus entrenamientos registrados se conservan en el historial.",
            "Borrar",
            onConfirm = { scope.launch { repo.deleteExercise(e); nav.popBackStack() } },
            onDismiss = { deleting = null },
        )
    }
    if (deletingPhoto && photos.isNotEmpty()) {
        val p = photos[photoIndex.coerceIn(0, photos.size - 1)]
        ConfirmDialog("¿Borrar esta foto?", "Se eliminará del teléfono.", "Borrar",
            onConfirm = { scope.launch { repo.deletePhoto(p) } }, onDismiss = { deletingPhoto = false })
    }
    if (addingRestriction) {
        RestrictionDialog(
            injuries = injuries.map { it.id to it.name },
            onSave = { type, text, injuryId ->
                scope.launch { repo.personal.insertRestriction(ExerciseRestriction(exerciseId = e.id, injuryId = injuryId, type = type, text = text)) }
            },
            onDismiss = { addingRestriction = false },
        )
    }
    if (addingToRoutine) {
        AddToRoutineDialog(onPick = { dayId -> addingToRoutine = false; nav.navigate("addcfg/$dayId/${e.id}") }, onDismiss = { addingToRoutine = false })
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).background(C.Canvas.copy(alpha = 0.7f)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = C.Text, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun MusclePanel(primary: Muscle?, secondary: List<Muscle>) {
    Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        MuscleMap(primary, secondary, Modifier.weight(1f).fillMaxHeight())
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text("Principal", style = MaterialTheme.typography.labelMedium, color = C.Muted)
            Text(primary?.label ?: "—", style = MaterialTheme.typography.titleMedium, color = C.Accent)
            if (secondary.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Secundarios", style = MaterialTheme.typography.labelMedium, color = C.Muted)
                Text(secondary.joinToString(", ") { it.label }, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AddPhotoPlaceholder(primary: Muscle?, secondary: List<Muscle>, onAdd: () -> Unit) {
    Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        MuscleMap(primary, secondary, Modifier.weight(1f).fillMaxHeight())
        Column(Modifier.weight(1f).padding(start = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).border(1.5.dp, C.Accent, CircleShape).clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.AddAPhoto, null, tint = C.Accent) }
            Spacer(Modifier.height(10.dp))
            Text("Añade tu foto", style = MaterialTheme.typography.titleSmall)
            Text("Desde la galería del móvil", style = MaterialTheme.typography.bodySmall, color = C.Muted)
        }
    }
}

@Composable
private fun InfoBlock(title: String, text: String) {
    SectionTitle(title)
    Text(text, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
}

/** Diálogo para añadir una limitación a un ejercicio (tipo, texto y lesión opcional). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestrictionDialog(
    injuries: List<Pair<Long, String>>,
    onSave: (type: String, text: String, injuryId: Long?) -> Unit,
    onDismiss: () -> Unit,
    initialType: String = RestrictionType.AVOID,
    initialText: String = "",
    initialInjury: Long? = null,
    showInjury: Boolean = true,
) {
    var type by remember { mutableStateOf(initialType) }
    var text by remember { mutableStateOf(initialText) }
    var injury by remember { mutableStateOf(initialInjury) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("Limitación") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RestrictionType.AVOID, RestrictionType.ADAPT, RestrictionType.NOTE).forEach { t ->
                        ChoiceChip(RestrictionType.label(t), type == t) { type = t }
                    }
                }
                Spacer(Modifier.height(12.dp))
                AppField(text, { text = it }, if (type == RestrictionType.ADAPT) "Cómo adaptarlo" else "Detalle (opcional)", singleLine = false, minLines = 2)
                if (showInjury && injuries.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Vinculada a lesión", style = MaterialTheme.typography.labelMedium, color = C.Muted)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Ninguna", injury == null) { injury = null }
                        injuries.forEach { (iid, name) -> ChoiceChip(name, injury == iid) { injury = iid } }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Es un aviso para ti: la app nunca bloquea un ejercicio ni hace diagnósticos.", style = MaterialTheme.typography.bodySmall, color = C.Faint)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(type, text.trim(), injury); onDismiss() }) { Text("Guardar", color = C.Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = C.Muted) } },
    )
}

/** Elegir rutina y día para añadir un ejercicio. */
@Composable
private fun AddToRoutineDialog(onPick: (dayId: Long) -> Unit, onDismiss: () -> Unit) {
    val repo = rememberRepo()
    val routines by repo.routines.observeRoutines().collectAsStateWithLifecycle(emptyList())
    var routine by remember { mutableStateOf<Routine?>(null) }
    var days by remember { mutableStateOf<List<RoutineDay>>(emptyList()) }
    LaunchedEffect(routine) { days = routine?.let { repo.routines.getDays(it.id) } ?: emptyList() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text(routine?.let { "Día de «${it.name}»" } ?: "Elegir rutina") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val r = routine
                if (r == null) {
                    if (routines.isEmpty()) Text("Aún no tienes rutinas. Créalas en la pestaña Rutinas.", color = C.Muted)
                    routines.forEach { rt -> PickRow(rt.name, if (rt.isActive) "Activa" else null) { routine = rt } }
                } else {
                    if (days.isEmpty()) Text("Esta rutina no tiene días todavía.", color = C.Muted)
                    days.forEach { d -> PickRow(d.name, d.weekday?.let { WEEKDAY_NAMES[it - 1] }) { onPick(d.id) } }
                }
            }
        },
        confirmButton = {
            if (routine != null) TextButton(onClick = { routine = null }) { Text("Atrás", color = C.Muted) }
            else TextButton(onClick = onDismiss) { Text("Cerrar", color = C.Muted) }
        },
    )
}

@Composable
private fun PickRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = C.Accent)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = C.Faint)
    }
}

// ───────────── Crear / editar ficha ─────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseEditScreen(nav: NavController, id: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val all by repo.library.observeExercises().collectAsStateWithLifecycle(emptyList())
    var original by remember { mutableStateOf<Exercise?>(null) }
    var loaded by remember { mutableStateOf(id == 0L) }
    var name by rememberSaveable { mutableStateOf("") }
    var primary by rememberSaveable { mutableStateOf(Muscle.CHEST.key) }
    var secondary by remember { mutableStateOf(setOf<String>()) }
    var equipment by rememberSaveable { mutableStateOf("") }
    var startPos by rememberSaveable { mutableStateOf("") }
    var steps by rememberSaveable { mutableStateOf("") }
    var mistakes by rememberSaveable { mutableStateOf("") }
    var observations by rememberSaveable { mutableStateOf("") }
    var altIds by remember { mutableStateOf(setOf<Long>()) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var pickingAlt by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id != 0L && !loaded) {
            repo.library.getExercise(id)?.let { e ->
                original = e
                name = e.name; primary = e.primaryMuscle; secondary = Muscle.parseList(e.secondaryMuscles).map { it.key }.toSet()
                equipment = e.equipment; startPos = e.startPosition; steps = e.steps; mistakes = e.commonMistakes; observations = e.observations
                altIds = repo.library.getAlternatives(id).map { it.id }.toSet()
            }
            loaded = true
        }
    }

    fun save() {
        if (saving) return
        val n = name.trim()
        if (n.isEmpty()) { nameError = "Escribe un nombre"; return }
        saving = true
        scope.launch {
            if (repo.library.countByName(n, id) > 0) {
                nameError = "Ya existe un ejercicio con ese nombre"; saving = false; return@launch
            }
            val base = original ?: Exercise(name = n, primaryMuscle = primary)
            val e = base.copy(
                name = n, primaryMuscle = primary,
                secondaryMuscles = Muscle.toCsv(secondary.filter { it != primary }.mapNotNull { Muscle.of(it) }),
                equipment = equipment.trim(), startPosition = startPos.trim(), steps = steps.trim(),
                commonMistakes = mistakes.trim(), observations = observations.trim(),
            )
            val newId = repo.saveExercise(e, altIds - id)
            if (id == 0L) {
                nav.popBackStack()
                nav.navigate("exercise/$newId")
            } else nav.popBackStack()
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(if (id == 0L) "Nuevo ejercicio" else "Editar ficha", onBack = { nav.popBackStack() }, actions = {
            TextButton(onClick = { save() }) { Text("Guardar", color = C.Accent, fontWeight = FontWeight.Bold) }
        })
        if (!loaded) return@Column
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            AppField(name, { name = it; nameError = null }, "Nombre")
            nameError?.let { Text(it, color = C.Danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }

            SectionTitle("Grupo principal")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Muscle.categories.forEach { m -> ChoiceChip(m.label, primary == m.key) { primary = m.key } }
            }
            SectionTitle("Músculos secundarios")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Muscle.entries.filter { it.key != primary }.forEach { m ->
                    ChoiceChip(m.label, m.key in secondary) { secondary = if (m.key in secondary) secondary - m.key else secondary + m.key }
                }
            }
            Spacer(Modifier.height(16.dp))
            AppField(equipment, { equipment = it }, "Máquina o material", placeholder = "Ej.: polea alta con cuerda")
            Spacer(Modifier.height(12.dp))
            AppField(startPos, { startPos = it }, "Posición inicial", singleLine = false, minLines = 2)
            Spacer(Modifier.height(12.dp))
            AppField(steps, { steps = it }, "Ejecución (un paso por línea)", singleLine = false, minLines = 4)
            Spacer(Modifier.height(12.dp))
            AppField(mistakes, { mistakes = it }, "Errores habituales (uno por línea)", singleLine = false, minLines = 3)
            Spacer(Modifier.height(12.dp))
            AppField(observations, { observations = it }, "Observaciones", singleLine = false, minLines = 2)

            SectionTitle("Alternativas", action = {
                TextButton(onClick = { pickingAlt = true }) { Text("Añadir", color = C.Accent) }
            })
            val alts = all.filter { it.id in altIds }
            if (alts.isEmpty()) Text("Ejercicios que pueden sustituir a este si la máquina está ocupada.", style = MaterialTheme.typography.bodySmall, color = C.Faint)
            alts.forEach { a ->
                Box(Modifier.padding(bottom = 8.dp)) {
                    ExerciseRow(a, onClick = {}, trailing = {
                        IconButton(onClick = { altIds = altIds - a.id }) { Icon(Icons.Rounded.Close, "Quitar", tint = C.Muted) }
                    })
                }
            }
            if (original?.diagram != null) {
                Text("El esquema dibujado de este ejercicio se conserva.", style = MaterialTheme.typography.bodySmall, color = C.Faint, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(16.dp))
            BigButton("Guardar ficha", { save() }, enabled = !saving, icon = Icons.Rounded.Check)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (pickingAlt) {
        AlternativePicker(all.filter { it.id != id && it.id !in altIds }, onPick = { altIds = altIds + it }, onDismiss = { pickingAlt = false })
    }
}

@Composable
private fun AlternativePicker(options: List<Exercise>, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    var q by remember { mutableStateOf("") }
    val list = filterExercises(options, q, null)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("Añadir alternativa") },
        text = {
            Column {
                SearchField(q, { q = it }, "Buscar")
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(list, key = { it.id }) { e ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(e.id); onDismiss() }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            ExerciseThumb(e.diagram, e.primaryMuscle, 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(Muscle.label(e.primaryMuscle), style = MaterialTheme.typography.bodySmall, color = C.Muted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar", color = C.Muted) } },
    )
}
