package com.daygrid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private data class DayEntry(val note: String = "", val value: String = "", val color: Int = 0)
private data class TrackTable(val id: String, val name: String, val type: String, val entries: Map<String, DayEntry> = emptyMap())

private val palette = listOf(
    Color(0xFF252B36), Color(0xFF2E7D5B), Color(0xFFB94B52), Color(0xFFBA873D),
    Color(0xFF456DAA), Color(0xFF8060A8), Color(0xFF268A91), Color(0xFF9A6680)
)
private val bg = Color(0xFF101318)
private val panel = Color(0xFF1A2029)
private val muted = Color(0xFF9AA5B5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DayGridApp() }
    }
}

@Composable
private fun DayGridApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tables by remember { mutableStateOf(loadTables(context)) }
    var selectedId by remember { mutableStateOf(tables.firstOrNull()?.id ?: "") }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var editDate by remember { mutableStateOf<LocalDate?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    val selected = tables.firstOrNull { it.id == selectedId } ?: tables.firstOrNull()

    fun updateTable(updated: TrackTable) {
        tables = tables.map { if (it.id == updated.id) updated else it }
        saveTables(context, tables)
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF83B7FF), background = bg, surface = panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("DayGrid", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Твой календарь привычек", color = muted, fontSize = 13.sp)
                    }
                    TextButton(onClick = { showStats = true }) { Text("Статистика") }
                }
                Spacer(Modifier.height(18.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tables, key = { it.id }) { table ->
                        FilterChip(selected = table.id == selected?.id, onClick = { selectedId = table.id }, label = { Text(table.name) })
                    }
                    item { AssistChip(onClick = { showAdd = true }, label = { Text("+ Таблица") }) }
                }
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(month.format(DateTimeFormatter.ofPattern("LLLL yyyy")).replaceFirstChar { it.uppercase() }, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Row {
                        TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
                        TextButton(onClick = { month = YearMonth.now() }) { Text("Сегодня") }
                        TextButton(onClick = { month = month.plusMonths(1) }) { Text("›") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach {
                        Text(it, color = muted, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                val firstOffset = month.atDay(1).dayOfWeek.value - 1
                val cellCount = ((firstOffset + month.lengthOfMonth() + 6) / 7) * 7
                for (week in 0 until cellCount / 7) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0..6) {
                            val dayNumber = week * 7 + col - firstOffset + 1
                            if (dayNumber in 1..month.lengthOfMonth()) {
                                val date = month.atDay(dayNumber)
                                val entry = selected?.entries?.get(date.toString()]
                                val cellColor = if (entry == null) panel else palette.getOrElse(entry.color) { palette[0] }
                                Box(Modifier.weight(1f).aspectRatio(0.92f).background(cellColor, RoundedCornerShape(10.dp)).clickable { editDate = date }.padding(6.dp)) {
                                    Text(dayNumber.toString(), color = if (entry == null) Color.White else Color.White, fontWeight = if (date == LocalDate.now()) FontWeight.Bold else FontWeight.Normal)
                                    if (!entry?.note.isNullOrBlank() || !entry?.value.isNullOrBlank()) {
                                        Box(Modifier.align(Alignment.BottomEnd).size(6.dp).background(Color(0xFFB8D5FF), RoundedCornerShape(50)))
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f).aspectRatio(0.92f))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.weight(1f))
                Text("Нажми на день, чтобы добавить заметку или изменить цвет.", color = muted, fontSize = 12.sp)
                if (selected != null) {
                    val monthEntries = selected.entries.filterKeys { runCatching { LocalDate.parse(it) }.getOrNull()?.let { d -> YearMonth.from(d) == month } == true }
                    Text("Заполнено дней: ${monthEntries.size}", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }

    if (showAdd) AddTableDialog(onDismiss = { showAdd = false }) { name, type ->
        val new = TrackTable(System.currentTimeMillis().toString(), name, type)
        tables = tables + new
        selectedId = new.id
        saveTables(context, tables)
        showAdd = false
    }
    if (editDate != null && selected != null) {
        val date = editDate!!
        val old = selected.entries[date.toString()] ?: DayEntry()
        EditDayDialog(date, old, selected.type, onDismiss = { editDate = null }) { note, value, color ->
            val autoColor = when (selected.type) {
                "SLEEP" -> if ((value.toDoubleOrNull() ?: 0.0) >= 8.0) 1 else 3
                "ATTENDANCE" -> if (value == "1") 1 else 2
                else -> color
            }
            updateTable(selected.copy(entries = selected.entries + (date.toString() to DayEntry(note, value, autoColor))))
            editDate = null
        }
    }
    if (showStats && selected != null) {
        val now = LocalDate.now()
        val monthCount = selected.entries.count { (key, _) -> runCatching { YearMonth.from(LocalDate.parse(key)) == YearMonth.from(now) }.getOrDefault(false) }
        val yearCount = selected.entries.count { (key, _) -> runCatching { LocalDate.parse(key).year == now.year }.getOrDefault(false) }
        AlertDialog(onDismissRequest = { showStats = false }, title = { Text("Статистика · ${selected.name}") },
            text = { Column { Text("За этот месяц: $monthCount отмеченных дней"); Spacer(Modifier.height(8.dp)); Text("За этот год: $yearCount отмеченных дней"); Spacer(Modifier.height(8.dp)); Text("Всего записей: ${selected.entries.size}") } },
            confirmButton = { TextButton(onClick = { showStats = false }) { Text("Закрыть") } })
    }
}

@Composable
private fun AddTableDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("GENERAL") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Новая таблица") },
        text = { Column {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            Text("Тип таблицы", color = muted)
            listOf("GENERAL" to "Обычная", "SLEEP" to "Сон", "ATTENDANCE" to "Посещаемость").forEach { (v, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = type == v, onClick = { type = v }); Text(label) }
            }
        } },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onAdd(name.trim(), type) }) { Text("Создать") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } })
}

@Composable
private fun EditDayDialog(date: LocalDate, entry: DayEntry, type: String, onDismiss: () -> Unit, onSave: (String, String, Int) -> Unit) {
    var note by remember { mutableStateOf(entry.note) }
    var value by remember { mutableStateOf(entry.value) }
    var color by remember { mutableIntStateOf(entry.color) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy"))) },
        text = { Column {
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Описание") }, minLines = 2)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text(if (type == "SLEEP") "Часы сна" else if (type == "ATTENDANCE") "1 — был, 0 — пропуск" else "Числовое значение") }, singleLine = true)
            Spacer(Modifier.height(12.dp))
            Text("Цвет", color = muted)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                palette.forEachIndexed { index, c ->
                    Box(Modifier.size(28.dp).background(c, RoundedCornerShape(8.dp)).clickable { color = index })
                }
            }
        } },
        confirmButton = { TextButton(onClick = { onSave(note, value, color) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } })
}

private fun saveTables(context: android.content.Context, tables: List<TrackTable>) {
    val array = JSONArray()
    tables.forEach { table ->
        val obj = JSONObject().put("id", table.id).put("name", table.name).put("type", table.type)
        val entries = JSONObject()
        table.entries.forEach { (date, e) -> entries.put(date, JSONObject().put("note", e.note).put("value", e.value).put("color", e.color)) }
        obj.put("entries", entries)
        array.put(obj)
    }
    context.getSharedPreferences("daygrid", 0).edit().putString("tables", array.toString()).apply()
}

private fun loadTables(context: android.content.Context): List<TrackTable> {
    return try {
        val raw = context.getSharedPreferences("daygrid", 0).getString("tables", null) ?: return listOf(TrackTable("default", "Моя таблица", "GENERAL"))
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            val entriesObj = obj.optJSONObject("entries") ?: JSONObject()
            val entries = entriesObj.keys().asSequence().associateWith { key ->
                val e = entriesObj.getJSONObject(key)
                DayEntry(e.optString("note"), e.optString("value"), e.optInt("color"))
            }
            TrackTable(obj.getString("id"), obj.getString("name"), obj.optString("type", "GENERAL"), entries)
        }.ifEmpty { listOf(TrackTable("default", "Моя таблица", "GENERAL")) }
    } catch (_: Exception) { listOf(TrackTable("default", "Моя таблица", "GENERAL")) }
}
