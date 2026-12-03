package app.rork.p3jos1t1mmpzflck4eyopu.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.rork.p3jos1t1mmpzflck4eyopu.data.BodyWeight
import app.rork.p3jos1t1mmpzflck4eyopu.data.Profile
import app.rork.p3jos1t1mmpzflck4eyopu.rememberRepo
import app.rork.p3jos1t1mmpzflck4eyopu.timer.RestTimer
import app.rork.p3jos1t1mmpzflck4eyopu.ui.components.*
import app.rork.p3jos1t1mmpzflck4eyopu.ui.navigation.hasNotificationPermission
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(nav: NavController) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val profile by repo.personal.observeProfile().collectAsStateWithLifecycle(null)
    val weights by repo.personal.observeWeights().collectAsStateWithLifecycle(emptyList())
    val injuries by repo.personal.observeInjuries().collectAsStateWithLifecycle(emptyList())
    var editing by remember { mutableStateOf(false) }
    var addingWeight by remember { mutableStateOf(false) }
    var deletingWeight by remember { mutableStateOf<BodyWeight?>(null) }
    var showAllWeights by remember { mutableStateOf(false) }

    var notif by remember { mutableStateOf(hasNotificationPermission(ctx)) }
    var exact by remember { mutableStateOf(RestTimer.canScheduleExact(ctx)) }
    fun batteryOk() = (ctx.getSystemService(PowerManager::class.java))?.isIgnoringBatteryOptimizations(ctx.packageName) ?: true
    var battery by remember { mutableStateOf(batteryOk()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notif = hasNotificationPermission(ctx); exact = RestTimer.canScheduleExact(ctx); battery = batteryOk()
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notif = it }

    val p = profile ?: Profile()
    // Pesos en orden cronológico para la gráfica.
    val sorted = weights.sortedBy { it.date }
    val latest = sorted.lastOrNull()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Perfil", actions = {
            IconButton(onClick = { editing = true }) { Icon(Icons.Rounded.Edit, "Editar datos", tint = C.Muted) }
        })
        Column(Modifier.padding(horizontal = 20.dp)) {
            AppCard(onClick = { editing = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(C.Accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Text(p.name.take(1).uppercase(ES).ifBlank { "?" }, style = MaterialTheme.typography.headlineSmall, color = C.Accent)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name.ifBlank { "Tu nombre" }, style = MaterialTheme.typography.titleLarge)
                        val age = p.birthYear?.let { Calendar.getInstance().get(Calendar.YEAR) - it }
                        Text(
                            listOfNotNull(p.sex.ifBlank { null }, age?.let { "$it años" }, p.heightCm?.let { "${fmtKg(it)} cm" }).joinToString(" · ")
                                .ifBlank { "Toca para completar tus datos" },
                            style = MaterialTheme.typography.bodyMedium, color = C.Muted,
                        )
                    }
                }
                if (p.goal.isNotBlank() || p.targetWeightKg != null || p.activityLevel.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Divider()
                    Spacer(Modifier.height(12.dp))
                    if (p.goal.isNotBlank()) {
                        Text("Objetivo", style = MaterialTheme.typography.labelMedium, color = C.Muted)
                        Text(p.goal, style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        p.targetWeightKg?.let { Pill("Peso objetivo ${fmtKg(it)} kg") }
                        if (p.activityLevel.isNotBlank()) Pill(p.activityLevel, color = C.Muted)
                    }
                }
            }

            // Peso corporal
            SectionTitle("Peso corporal", action = {
                TextButton(onClick = { addingWeight = true }) { Text("Registrar", color = C.Accent) }
            })
            AppCard {
                if (latest == null) {
                    Text("Sin registros", style = MaterialTheme.typography.titleMedium)
                    Text("Registra tu peso para ver su evolución.", style = MaterialTheme.typography.bodySmall, color = C.Muted)
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${fmtKg(latest.weightKg)}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text(" kg", style = MaterialTheme.typography.titleMedium, color = C.Muted, modifier = Modifier.padding(bottom = 6.dp))
                        Spacer(Modifier.weight(1f))
                        val prev = sorted.getOrNull(sorted.size - 2)
                        if (prev != null) {
                            val d = Math.round((latest.weightKg - prev.weightKg) * 10) / 10.0
                            Pill((if (d > 0) "+" else "") + "${fmtKg(d)} kg", color = if (d == 0.0) C.Muted else C.Accent)
                        }
                    }
                    Text("Último: ${fmtDate(latest.date)}" + (p.targetWeightKg?.let { " · objetivo ${fmtKg(it)} kg" } ?: ""),
                        style = MaterialTheme.typography.bodySmall, color = C.Muted)
                    if (sorted.size >= 2) {
                        Spacer(Modifier.height(12.dp))
                        LineChart(sorted.takeLast(30).map { it.weightKg }, Modifier.fillMaxWidth().height(150.dp))
                    }
                }
            }
            if (weights.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                AppCard(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    val shown = weights.sortedByDescending { it.date }.let { if (showAllWeights) it else it.take(5) }
                    shown.forEachIndexed { i, w ->
                        if (i > 0) Divider()
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${fmtKg(w.weightKg)} kg", style = MaterialTheme.typography.titleSmall)
                                Text(fmtDate(w.date) + (if (w.note.isNotBlank()) " · ${w.note}" else ""), style = MaterialTheme.typography.bodySmall, color = C.Muted)
                            }
                            IconButton(onClick = { deletingWeight = w }) { Icon(Icons.Rounded.DeleteOutline, "Borrar", tint = C.Faint) }
                        }
                    }
                    if (weights.size > 5) TextButton(onClick = { showAllWeights = !showAllWeights }) {
                        Text(if (showAllWeights) "Ver menos" else "Ver todos (${weights.size})", color = C.Accent)
                    }
                }
            }

            // Accesos
            SectionTitle("Salud y datos")
            val active = injuries.count { it.status != "recuperada" }
            MenuRow(Icons.Rounded.Healing, "Lesiones y limitaciones",
                if (active > 0) "$active activa${if (active > 1) "s" else ""} · ejercicios a evitar y adaptaciones" else "Molestias, evolución y ejercicios a evitar",
                tint = C.Amber) { nav.navigate("injuries") }
            Spacer(Modifier.height(10.dp))
            MenuRow(Icons.Rounded.History, "Historial de entrenamientos", "Todas tus sesiones registradas") { nav.navigate("history") }
            Spacer(Modifier.height(10.dp))
            MenuRow(Icons.Rounded.Backup, "Copia de seguridad", "Exportar o importar todos tus datos") { nav.navigate("backup") }

            // Temporizador
            SectionTitle("Temporizador con el móvil bloqueado")
            AppCard(padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                PermissionRow("Notificaciones", "Para avisarte al terminar el descanso.", notif) {
                    if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else openAppSettings(ctx)
                }
                Divider()
                PermissionRow("Alarmas exactas", "Para que suene justo a tiempo.", exact) {
                    if (Build.VERSION.SDK_INT >= 31) runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                    }.onFailure { openAppSettings(ctx) }
                }
                Divider()
                PermissionRow("Sin restricción de batería", "Evita que el sistema pare el temporizador.", battery) {
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }.onFailure { openAppSettings(ctx) }
                }
            }
            Text(
                "Algunos fabricantes (Xiaomi, Huawei, Samsung, OnePlus…) cierran apps en segundo plano. Si el aviso no suena con la pantalla apagada, " +
                    "busca en Ajustes › Batería la opción «Sin restricciones» o «Inicio automático» para Mi Entrenamiento.",
                style = MaterialTheme.typography.bodySmall, color = C.Faint, modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PhoneAndroid, null, tint = C.Accent)
                Spacer(Modifier.width(12.dp))
                Text("Todo se guarda solo en este teléfono. Sin cuentas ni Internet. Haz copias de seguridad de vez en cuando.",
                    style = MaterialTheme.typography.bodySmall, color = C.Muted)
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (editing) ProfileDialog(p, onSave = { scope.launch { repo.personal.upsertProfile(it) } }, onDismiss = { editing = false })
    if (addingWeight) WeightDialog(latest?.weightKg, onSave = { scope.launch { repo.personal.insertWeight(it) } }, onDismiss = { addingWeight = false })
    deletingWeight?.let { w ->
        ConfirmDialog("¿Borrar este registro?", "${fmtKg(w.weightKg)} kg del ${fmtDate(w.date)}.", "Borrar",
            onConfirm = { scope.launch { repo.personal.deleteWeight(w) } }, onDismiss = { deletingWeight = null })
    }
}

private fun openAppSettings(ctx: android.content.Context) {
    runCatching {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
    }
}

@Composable
private fun PermissionRow(title: String, text: String, ok: Boolean, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber, null, tint = if (ok) C.Accent else C.Amber)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(text, style = MaterialTheme.typography.bodySmall, color = C.Muted)
        }
        if (!ok) TextButton(onClick = onFix) { Text("Activar", color = C.Amber) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileDialog(p: Profile, onSave: (Profile) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(p.name) }
    var sex by remember { mutableStateOf(p.sex) }
    var birth by remember { mutableStateOf(p.birthYear?.toString() ?: "") }
    var height by remember { mutableStateOf(p.heightCm?.let { fmtKg(it) } ?: "") }
    var goal by remember { mutableStateOf(p.goal) }
    var target by remember { mutableStateOf(p.targetWeightKg?.let { fmtKg(it) } ?: "") }
    var activity by remember { mutableStateOf(p.activityLevel) }
    var notes by remember { mutableStateOf(p.notes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("Tus datos") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppField(name, { name = it }, "Nombre")
                Text("Sexo", style = MaterialTheme.typography.labelMedium, color = C.Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Hombre", "Mujer", "Otro").forEach { s -> ChoiceChip(s, sex == s) { sex = if (sex == s) "" else s } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppField(birth, { birth = it.filter(Char::isDigit).take(4) }, "Año de nacimiento", Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    AppField(height, { height = it }, "Altura (cm)", Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                }
                AppField(goal, { goal = it }, "Objetivo", singleLine = false, placeholder = "Ej.: ganar fuerza sin molestias de hombro")
                AppField(target, { target = it }, "Peso objetivo (kg)", keyboardType = KeyboardType.Decimal)
                Text("Actividad", style = MaterialTheme.typography.labelMedium, color = C.Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Principiante", "Intermedio", "Avanzado").forEach { s -> ChoiceChip(s, activity == s) { activity = if (activity == s) "" else s } }
                }
                AppField(notes, { notes = it }, "Notas", singleLine = false, minLines = 2)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(p.copy(
                    name = name.trim(), sex = sex, birthYear = birth.toIntOrNull()?.takeIf { it in 1900..2100 },
                    heightCm = parseNum(height), goal = goal.trim(), targetWeightKg = parseNum(target),
                    activityLevel = activity, notes = notes.trim(),
                ))
                onDismiss()
            }) { Text("Guardar", color = C.Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = C.Muted) } },
    )
}

@Composable
private fun WeightDialog(last: Double?, onSave: (BodyWeight) -> Unit, onDismiss: () -> Unit) {
    var kg by remember { mutableStateOf(last?.let { fmtKg(it) } ?: "") }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }
    val value = parseNum(kg)?.takeIf { it in 20.0..400.0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("Registrar peso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppField(kg, { kg = it }, "Peso (kg)", keyboardType = KeyboardType.Decimal)
                DateField("Fecha", date, { d -> if (d != null) date = d })
                AppField(note, { note = it }, "Nota (opcional)")
            }
        },
        confirmButton = {
            TextButton(enabled = value != null, onClick = {
                onSave(BodyWeight(date = date, weightKg = value!!, note = note.trim())); onDismiss()
            }) { Text("Guardar", color = if (value != null) C.Accent else C.Faint) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = C.Muted) } },
    )
}
