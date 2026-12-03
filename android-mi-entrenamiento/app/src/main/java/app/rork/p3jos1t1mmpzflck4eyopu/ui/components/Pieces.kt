package app.rork.p3jos1t1mmpzflck4eyopu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.rork.p3jos1t1mmpzflck4eyopu.data.Exercise
import app.rork.p3jos1t1mmpzflck4eyopu.data.Muscle
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C
import java.util.Calendar
import java.util.TimeZone

/** Miniatura: esquema (posición final) o mapa muscular reducido. */
@Composable
fun ExerciseThumb(diagram: String?, primary: String, size: Dp = 52.dp) {
    val ctx = LocalContext.current
    Box(Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(C.Surface2), contentAlignment = Alignment.Center) {
        if (hasDiagram(ctx, diagram)) {
            ExerciseDiagram(diagram!!, Modifier.size(size), animate = false, fixedPhase = 1f)
        } else {
            Text(
                Muscle.label(primary).take(2).uppercase(ES),
                style = MaterialTheme.typography.titleMedium, color = C.Accent,
            )
        }
    }
}

@Composable
fun ExerciseRow(
    e: Exercise,
    onClick: () -> Unit,
    avoid: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Surface).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumb(e.diagram, e.primaryMuscle)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(Muscle.label(e.primaryMuscle), e.equipment).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = C.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (avoid) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = C.Amber, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("No recomendable por lesión", style = MaterialTheme.typography.bodySmall, color = C.Amber)
                }
            }
        }
        if (onToggleFavorite != null) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (e.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    if (e.isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                    tint = if (e.isFavorite) C.Amber else C.Faint,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) C.Accent else C.Surface)
            .border(1.dp, if (selected) C.Accent else C.Line, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (selected) C.OnAccent else C.Text)
    }
}

@Composable
fun ChipsRow(modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp), content: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Surface).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = C.Muted)
        androidx.compose.foundation.text.BasicTextField(
            value = value, onValueChange = onChange, singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = C.Text),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(C.Accent),
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 15.dp),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = C.Faint)
                inner()
            },
        )
    }
}

/** Campo de fecha que abre el selector de Material. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, value: Long?, onChange: (Long?) -> Unit, modifier: Modifier = Modifier, allowClear: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface).border(1.dp, C.Line, RoundedCornerShape(14.dp))
            .clickable { open = true }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = C.Muted)
            Text(value?.let { fmtDate(it) } ?: "Sin fecha", style = MaterialTheme.typography.bodyLarge)
        }
        if (allowClear && value != null) TextButton(onClick = { onChange(null) }) { Text("Quitar", color = C.Muted) }
        Icon(Icons.Rounded.CalendarToday, null, tint = C.Accent)
    }
    if (open) {
        // El selector trabaja en UTC: convertimos a/desde la medianoche local.
        val initialUtc = value?.let { localToUtcMidnight(it) } ?: localToUtcMidnight(System.currentTimeMillis())
        val state = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(utcMidnightToLocal(it)) }
                    open = false
                }) { Text("Aceptar", color = C.Accent) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancelar", color = C.Muted) } },
            colors = DatePickerDefaults.colors(containerColor = C.Surface),
        ) { DatePicker(state) }
    }
}

private fun localToUtcMidnight(ms: Long): Long {
    val l = Calendar.getInstance().apply { timeInMillis = ms }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear(); set(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

private fun utcMidnightToLocal(ms: Long): Long {
    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = ms }
    return Calendar.getInstance().apply {
        clear(); set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH), 12, 0)
    }.timeInMillis
}

/** Diálogo con un único campo de texto. */
@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initial: String,
    confirm: String = "Guardar",
    keyboardType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text(title) },
        text = { AppField(text, { text = it }, label, keyboardType = keyboardType) },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onConfirm(text.trim()); onDismiss() }) {
                Text(confirm, color = if (text.isNotBlank()) C.Accent else C.Faint)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = C.Muted) } },
    )
}

/** Fila de menú simple con icono. */
@Composable
fun MenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String? = null, tint: androidx.compose.ui.graphics.Color = C.Accent, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Surface).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = C.Muted)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = C.Faint)
    }
}
