package app.rork.p3jos1t1mmpzflck4eyopu.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.rork.p3jos1t1mmpzflck4eyopu.data.Injury
import app.rork.p3jos1t1mmpzflck4eyopu.data.InjuryNote
import app.rork.p3jos1t1mmpzflck4eyopu.data.RestrictionItem
import app.rork.p3jos1t1mmpzflck4eyopu.data.RestrictionType
import app.rork.p3jos1t1mmpzflck4eyopu.rememberRepo
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.*
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import kotlinx.coroutines.launch

private fun statusLabel(s: String) = when (s) { "mejorando" -> "Mejorando"; "recuperada" -> "Recuperada"; else -> "Activa" }
private fun statusColor(s: String): Color = when (s) { "mejorando" -> C.Accent; "recuperada" -> C.Muted; else -> C.Amber }

private const val NO_DIAGNOSIS = "Esta sección es tu diario personal. La app no diagnostica ni sustituye a un profesional sanitario: ante dolor o dudas, consulta con tu médico o fisioterapeuta."

// ───────────── Lista ─────────────

@Composable
fun InjuriesScreen(nav: NavController) {
    val repo = rememberRepo()
    val injuries by repo.personal.observeInjuries().collectAsStateWithLifecycle(emptyList())
    val restrictions by repo.personal.observeRestrictions().collectAsStateWithLifecycle(emptyList())
    val order = listOf("activa", "mejorando", "recuperada")
    val sorted = injuries.sortedWith(compareBy<Injury> { order.indexOf(it.status).let { i -> if (i < 0) 0 else i } }.thenByDescending { it.startDate })

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Lesiones", onBack = { nav.popBackStack() }, actions = {
            IconButton(onClick = { nav.navigate("injuryEdit/0") }) { Icon(Icons.Rounded.Add, "Nueva lesión", tint = C.Accent) }
        })
        LazyColumn(contentPadding = PaddingValues(20.dp, 4.dp, 20.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (sorted.isEmpty()) item {
                EmptyState(Icons.Rounded.Healing, "Sin lesiones registradas", "Anota molestias o lesiones, su evolución y los ejercicios que prefieres evitar o adaptar.", action = {
                    SecondaryButton("Añadir lesión", { nav.navigate("injuryEdit/0") }, icon = Icons.Rounded.Add, tint = C.Accent)
                })
            }
            items(sorted, key = { it.id }) { i ->
                val rs = restrictions.filter { it.restriction.injuryId == i.id }
                AppCard(onClick = { nav.navigate("injury/${i.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(i.name, style = MaterialTheme.typography.titleMedium)
                            Text(listOf(i.bodyArea, i.type).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = C.Muted)
                        }
                        Pill(statusLabel(i.status), color = statusColor(i.status))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Desde ${fmtDate(i.startDate)}" + (i.endDate?.let { " hasta ${fmtDate(it)}" } ?: "") +
                            " · ${rs.count { it.restriction.type == RestrictionType.AVOID }} a evitar · ${rs.count { it.restriction.type == RestrictionType.ADAPT }} adaptaciones",
                        style = MaterialTheme.typography.bodySmall, color = C.Faint,
                    )
                }
            }
            item {
                Text(NO_DIAGNOSIS, style = MaterialTheme.typography.bodySmall, color = C.Faint, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

// ───────────── Detalle ─────────────

@Composable
fun InjuryDetailScreen(nav: NavController, id: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val injury by repo.personal.observeInjury(id).collectAsStateWithLifecycle(null)
    val notes by repo.personal.observeInjuryNotes(id).collectAsStateWithLifecycle(emptyList())
    val restrictions by repo.personal.observeRestrictionsForInjury(id).collectAsStateWithLifecycle(emptyList())
    var addingNote by remember { mutableStateOf(false) }
    var deletingNote by remember { mutableStateOf<InjuryNote?>(null) }
    var editingRestriction by remember { mutableStateOf<RestrictionItem?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val i = injury ?: return
    val chrono = notes.sortedBy { it.date }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(i.name, onBack = { nav.popBackStack() }, subtitle = i.bodyArea.ifBlank { null }, actions = {
            IconButton(onClick = { nav.navigate("injuryEdit/${i.id}") }) { Icon(Icons.Rounded.Edit, "Editar", tint = C.Muted) }
            IconButton(onClick = { deleting = true }) { Icon(Icons.Rounded.Delete, "Borrar", tint = C.Muted) }
        })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(statusLabel(i.status), color = statusColor(i.status), filled = i.status == "activa")
                    Spacer(Modifier.width(8.dp))
                    Pill(i.type, color = C.Muted)
                }
                Spacer(Modifier.height(12.dp))
                Row {
                    StatBlock(fmtDate(i.startDate, "d MMM yy"), "inicio", Modifier.weight(1f))
                    StatBlock(i.endDate?.let { fmtDate(it, "d MMM yy") } ?: "—", "fin", Modifier.weight(1f))
                    StatBlock("${chrono.lastOrNull()?.pain ?: i.severity}/10", "dolor actual", Modifier.weight(1f), color = painColor(chrono.lastOrNull()?.pain ?: i.severity))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("activa", "mejorando", "recuperada").forEach { s ->
                        ChoiceChip(statusLabel(s), i.status == s) {
                            scope.launch {
                                repo.personal.updateInjury(i.copy(status = s, endDate = if (s == "recuperada") (i.endDate ?: System.currentTimeMillis()) else i.endDate))
                            }
                        }
                    }
                }
            }
            if (i.description.isNotBlank()) {
                SectionTitle("Descripción"); Text(i.description, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
            }
            if (i.limitations.isNotBlank()) {
                SectionTitle("Limitaciones"); Text(i.limitations, style = MaterialTheme.typography.bodyMedium, color = C.Muted)
            }

            SectionTitle("Evolución del dolor", action = {
                TextButton(onClick = { addingNote = true }) { Text("Anotar", color = C.Accent) }
            })
            AppCard {
                if (chrono.size >= 2) {
                    LineChart(chrono.takeLast(30).map { it.pain.toDouble() }, Modifier.fillMaxWidth().height(140.dp), color = C.Amber)
                    Spacer(Modifier.height(8.dp))
                }
                if (notes.isEmpty()) Text("Anota cómo va (dolor de 0 a 10 y comentario) para ver su evolución.", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                notes.sortedByDescending { it.date }.forEachIndexed { idx, n ->
                    if (idx > 0) Divider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(painColor(n.pain).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Text("${n.pain}", color = painColor(n.pain), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(fmtDate(n.date), style = MaterialTheme.typography.labelMedium, color = C.Muted)
                            if (n.text.isNotBlank()) Text(n.text, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { deletingNote = n }) { Icon(Icons.Rounded.DeleteOutline, "Borrar", tint = C.Faint) }
                    }
                }
            }

            SectionTitle("Ejercicios afectados", action = {
                TextButton(onClick = { nav.navigate("pick/restrict/${i.id}") }) { Text("Añadir", color = C.Accent) }
            })
            Text("Los marcados como «No recomendable» muestran un aviso en rutinas, biblioteca y sesión. Nunca se bloquean.",
                style = MaterialTheme.typography.bodySmall, color = C.Faint, modifier = Modifier.padding(bottom = 8.dp))
            if (restrictions.isEmpty()) Text("Ninguno todavía.", color = C.Muted, style = MaterialTheme.typography.bodyMedium)
            restrictions.forEach { r ->
                val color = when (r.restriction.type) { RestrictionType.AVOID -> C.Amber; RestrictionType.ADAPT -> C.Accent; else -> C.Muted }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(C.Surface)
                        .clickable { editingRestriction = r }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.exerciseName, style = MaterialTheme.typography.titleSmall)
                        Text(RestrictionType.label(r.restriction.type) + (if (r.restriction.text.isNotBlank()) " · ${r.restriction.text}" else ""),
                            style = MaterialTheme.typography.bodySmall, color = color)
                    }
                    IconButton(onClick = { nav.navigate("exercise/${r.restriction.exerciseId}") }) {
                        Icon(Icons.Rounded.Info, "Ver ficha", tint = C.Faint)
                    }
                    IconButton(onClick = { scope.launch { repo.personal.deleteRestriction(r.restriction) } }) {
                        Icon(Icons.Rounded.Close, "Quitar", tint = C.Faint)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(NO_DIAGNOSIS, style = MaterialTheme.typography.bodySmall, color = C.Faint)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (addingNote) PainNoteDialog(chrono.lastOrNull()?.pain ?: i.severity,
        onSave = { pain, text, date -> scope.launch { repo.personal.insertInjuryNote(InjuryNote(injuryId = i.id, date = date, pain = pain, text = text)) } },
        onDismiss = { addingNote = false })
    deletingNote?.let { n ->
        ConfirmDialog("¿Borrar esta anotación?", "Dolor ${n.pain}/10 del ${fmtDate(n.date)}.", "Borrar",
            onConfirm = { scope.launch { repo.personal.deleteInjuryNote(n) } }, onDismiss = { deletingNote = null })
    }
    editingRestriction?.let { r ->
        RestrictionDialog(
            injuries = emptyList(), showInjury = false,
            initialType = r.restriction.type, initialText = r.restriction.text, initialInjury = r.restriction.injuryId,
            onSave = { type, text, _ -> scope.launch { repo.personal.updateRestriction(r.restriction.copy(type = type, text = text)) } },
            onDismiss = { editingRestriction = null },
        )
    }
    if (deleting) {
        ConfirmDialog("¿Borrar «${i.name}»?",
            "Se borrarán sus anotaciones de dolor. Las limitaciones de ejercicios vinculadas se conservan sin lesión asociada; quítalas antes si no las quieres.",
            "Borrar", onConfirm = { scope.launch { repo.personal.deleteInjury(i); nav.popBackStack() } }, onDismiss = { deleting = false })
    }
}

private fun painColor(p: Int): Color = when { p >= 7 -> C.Danger; p >= 4 -> C.Amber; else -> C.Accent }

@Composable
private fun PainNoteDialog(initial: Int, onSave: (Int, String, Long) -> Unit, onDismiss: () -> Unit) {
    var pain by remember { mutableFloatStateOf(initial.toFloat()) }
    var text by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("¿Cómo va?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${pain.toInt()}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = painColor(pain.toInt()))
                    Text(" / 10 dolor", color = C.Muted, modifier = Modifier.padding(bottom = 8.dp))
                }
                Slider(
                    value = pain, onValueChange = { pain = it }, valueRange = 0f..10f, steps = 9,
                    colors = SliderDefaults.colors(thumbColor = painColor(pain.toInt()), activeTrackColor = painColor(pain.toInt()), inactiveTrackColor = C.Surface2),
                )
                DateField("Fecha", date, { d -> if (d != null) date = d })
                AppField(text, { text = it }, "Comentario (opcional)", singleLine = false, minLines = 2)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(pain.toInt(), text.trim(), date); onDismiss() }) { Text("Guardar", color = C.Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = C.Muted) } },
    )
}

// ───────────── Crear / editar ─────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InjuryEditScreen(nav: NavController, id: Long) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<Injury?>(null) }
    var loaded by remember { mutableStateOf(id == 0L) }
    var name by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("Molestia") }
    var start by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var end by rememberSaveable { mutableStateOf<Long?>(null) }
    var status by rememberSaveable { mutableStateOf("activa") }
    var severity by rememberSaveable { mutableFloatStateOf(3f) }
    var description by rememberSaveable { mutableStateOf("") }
    var limitations by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id != 0L && !loaded) {
            repo.personal.getInjury(id)?.let { i ->
                original = i; name = i.name; area = i.bodyArea; type = i.type; start = i.startDate; end = i.endDate
                status = i.status; severity = i.severity.toFloat(); description = i.description; limitations = i.limitations
            }
            loaded = true
        }
    }

    fun save() {
        if (saving) return
        if (name.isBlank()) { error = "Escribe un nombre"; return }
        saving = true
        val base = original ?: Injury(name = name.trim(), startDate = start)
        val i = base.copy(
            name = name.trim(), bodyArea = area.trim(), type = type, startDate = start, endDate = end,
            status = status, severity = severity.toInt(), description = description.trim(), limitations = limitations.trim(),
        )
        scope.launch {
            if (i.id == 0L) {
                val newId = repo.personal.insertInjury(i)
                nav.popBackStack(); nav.navigate("injury/$newId")
            } else {
                repo.personal.updateInjury(i); nav.popBackStack()
            }
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(if (id == 0L) "Nueva lesión" else "Editar lesión", onBack = { nav.popBackStack() }, actions = {
            TextButton(onClick = { save() }) { Text("Guardar", color = C.Accent, fontWeight = FontWeight.Bold) }
        })
        if (!loaded) return@Column
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppField(name, { name = it; error = null }, "Nombre", placeholder = "Ej.: molestia hombro derecho")
            error?.let { Text(it, color = C.Danger, style = MaterialTheme.typography.bodySmall) }
            AppField(area, { area = it }, "Zona del cuerpo", placeholder = "Ej.: hombro, rodilla, lumbar")
            Text("Tipo", style = MaterialTheme.typography.labelLarge, color = C.Muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Molestia", "Lesión", "Sobrecarga", "Operación", "Otra").forEach { t -> ChoiceChip(t, type == t) { type = t } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField("Inicio", start, { d -> if (d != null) start = d }, Modifier.weight(1f))
                DateField("Fin", end, { end = it }, Modifier.weight(1f), allowClear = true)
            }
            Text("Estado", style = MaterialTheme.typography.labelLarge, color = C.Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("activa", "mejorando", "recuperada").forEach { s -> ChoiceChip(statusLabel(s), status == s) { status = s } }
            }
            Text("Intensidad inicial: ${severity.toInt()}/10", style = MaterialTheme.typography.labelLarge, color = C.Muted)
            Slider(
                value = severity, onValueChange = { severity = it }, valueRange = 0f..10f, steps = 9,
                colors = SliderDefaults.colors(thumbColor = painColor(severity.toInt()), activeTrackColor = painColor(severity.toInt()), inactiveTrackColor = C.Surface2),
            )
            AppField(description, { description = it }, "Descripción", singleLine = false, minLines = 3)
            AppField(limitations, { limitations = it }, "Limitaciones", singleLine = false, minLines = 2, placeholder = "Ej.: nada por encima de la cabeza")
            Text(NO_DIAGNOSIS, style = MaterialTheme.typography.bodySmall, color = C.Faint)
            BigButton("Guardar", { save() }, enabled = !saving, icon = Icons.Rounded.Check)
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ───────────── Copia de seguridad ─────────────

@Composable
fun BackupScreen(nav: NavController) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var pending by remember { mutableStateOf<app.rork.p3jos1t1mmpzflck4eyopu.data.Backup.Pending?>(null) }

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) scope.launch {
            busy = true
            message = app.rork.p3jos1t1mmpzflck4eyopu.data.Backup.export(ctx, repo, uri).fold(
                { true to "Copia guardada con $it series registradas, fotos incluidas." },
                { false to "No se pudo guardar la copia: ${it.message ?: "error desconocido"}" },
            )
            busy = false
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) scope.launch {
            busy = true
            app.rork.p3jos1t1mmpzflck4eyopu.data.Backup.read(ctx, uri).fold(
                { pending = it; message = null },
                { message = false to "No se pudo leer el archivo: ${it.message ?: "no es una copia válida"}" },
            )
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Copia de seguridad", onBack = { nav.popBackStack() })
        Column(Modifier.padding(horizontal = 20.dp)) {
            AppCard {
                Icon(Icons.Rounded.CloudUpload, null, tint = C.Accent, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(8.dp))
                Text("Exportar", style = MaterialTheme.typography.titleLarge)
                Text("Crea un único archivo .zip con todos tus datos: perfil, peso, biblioteca, rutinas, historial, lesiones y tus fotos. " +
                    "Guárdalo donde quieras (Drive, Descargas, correo…).", style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                Spacer(Modifier.height(14.dp))
                BigButton("Exportar copia", {
                    exportLauncher.launch("mi-entrenamiento-${fmtDate(System.currentTimeMillis(), "yyyyMMdd")}.zip")
                }, enabled = !busy, icon = Icons.Rounded.Download)
            }
            Spacer(Modifier.height(12.dp))
            AppCard {
                Icon(Icons.Rounded.SettingsBackupRestore, null, tint = C.Amber, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(8.dp))
                Text("Importar", style = MaterialTheme.typography.titleLarge)
                Text("Restaura una copia, por ejemplo en un móvil nuevo. Antes de sustituir nada te enseño qué contiene y te pido confirmación.",
                    style = MaterialTheme.typography.bodyMedium, color = C.Muted)
                Spacer(Modifier.height(14.dp))
                BigButton("Importar copia", { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    enabled = !busy, icon = Icons.Rounded.Upload, color = C.Surface2, textColor = C.Text)
            }
            if (busy) {
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = C.Accent, trackColor = C.Surface2)
            }
            message?.let { (ok, text) ->
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background((if (ok) C.Accent else C.Danger).copy(alpha = 0.13f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline, null, tint = if (ok) C.Accent else C.Danger)
                    Spacer(Modifier.width(10.dp))
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = if (ok) C.Accent else C.Danger)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Tus datos solo están en este teléfono. Si lo pierdes o lo cambias sin copia, se pierden. Te recomiendo exportar de vez en cuando.",
                style = MaterialTheme.typography.bodySmall, color = C.Faint)
            Spacer(Modifier.height(24.dp))
        }
    }

    pending?.let { p ->
        ConfirmDialog(
            "¿Sustituir todos tus datos?",
            "La copia contiene ${p.summary}.\n\nTodo lo que hay ahora en la app se reemplazará por la copia. No se puede deshacer: si tienes dudas, exporta primero tus datos actuales.",
            "Sustituir",
            onConfirm = {
                scope.launch {
                    busy = true
                    message = app.rork.p3jos1t1mmpzflck4eyopu.data.Backup.apply(repo, p).fold(
                        { true to "Copia restaurada correctamente." },
                        { false to "No se pudo restaurar: ${it.message ?: "error desconocido"}" },
                    )
                    busy = false
                }
            },
            onDismiss = { pending = null },
        )
    }
}
