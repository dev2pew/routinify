package cyou.lucky.routinify.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.RoutinifyDatabase
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun EditorDialogHost(
    editorTarget: EditorTarget?,
    database: RoutinifyDatabase,
    onDismiss: () -> Unit,
    onCreateTask: (String, String, String, String, String) -> Unit,
    onEditTask: (String, String, String, String, String, String) -> Unit,
    onCreateRoutine: (String, String, String, String, String, String) -> Unit,
    onEditRoutine: (String, String, String, String, String, String, String) -> Unit,
) {
    when (editorTarget) {
        EditorTarget.NewTask -> TaskEditorDialog(
            title = stringResource(R.string.dialog_create_task_title),
            onDismiss = onDismiss,
            onSave = onCreateTask,
        )

        is EditorTarget.EditTask -> {
            val task = database.tasks.firstOrNull { it.id == editorTarget.id }
            if (task != null) {
                TaskEditorDialog(
                    title = stringResource(R.string.dialog_edit_task_title),
                    initialName = task.name,
                    initialDescription = task.description,
                    initialSchedule = formatEditorDateTime(task.scheduledAtEpochMillis),
                    initialSubtasks = task.subtasks.joinToString("\n") { it.name },
                    initialDeadline = task.deadlinePolicy.relativeMinutes?.toString().orEmpty(),
                    onDismiss = onDismiss,
                    onSave = { name, desc, schedule, subtasks, deadline ->
                        onEditTask(task.id, name, desc, schedule, subtasks, deadline)
                    },
                )
            }
        }

        EditorTarget.NewRoutine -> RoutineEditorDialog(
            title = stringResource(R.string.dialog_create_routine_title),
            onDismiss = onDismiss,
            onSave = onCreateRoutine,
        )

        is EditorTarget.EditRoutine -> {
            val routine = database.routines.firstOrNull { it.id == editorTarget.id }
            if (routine != null) {
                RoutineEditorDialog(
                    title = stringResource(R.string.dialog_edit_routine_title),
                    initialName = routine.name,
                    initialDescription = routine.description,
                    initialSchedule = formatEditorDateTime(routine.startAtEpochMillis),
                    initialSubtasks = routine.subtasks.joinToString("\n") { it.name },
                    initialFrequency = routine.recurrenceRule.frequency.name.lowercase(),
                    initialDeadline = routine.deadlinePolicy.relativeMinutes?.toString().orEmpty(),
                    onDismiss = onDismiss,
                    onSave = { name, desc, schedule, subtasks, frequency, deadline ->
                        onEditRoutine(
                            routine.id,
                            name,
                            desc,
                            schedule,
                            subtasks,
                            frequency,
                            deadline,
                        )
                    },
                )
            }
        }

        null -> Unit
    }
}

@Composable
fun TaskEditorDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    initialSchedule: String = formatEditorDateTime(System.currentTimeMillis() + 60L * 60L * 1000L),
    initialSubtasks: String = "",
    initialDeadline: String = "",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
) {
    val defaultDeadline = stringResource(R.string.editor_default_task_deadline)
    BasicEditorDialog(
        title = title,
        initialName = initialName,
        initialDescription = initialDescription,
        initialSchedule = initialSchedule,
        initialSubtasks = initialSubtasks,
        initialDeadline = initialDeadline.ifBlank { defaultDeadline },
        showFrequency = false,
        onDismiss = onDismiss,
        onSave = { name, description, schedule, subtasks, _, deadline ->
            onSave(name, description, schedule, subtasks, deadline)
        },
    )
}

@Composable
fun RoutineEditorDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    initialSchedule: String = formatEditorDateTime(System.currentTimeMillis() + 60L * 60L * 1000L),
    initialSubtasks: String = "",
    initialFrequency: String = "",
    initialDeadline: String = "",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
) {
    val defaultSubtasks = stringResource(R.string.editor_default_routine_subtasks)
    val defaultFrequency = stringResource(R.string.editor_default_frequency_daily)
    val defaultDeadline = stringResource(R.string.editor_default_routine_deadline)
    BasicEditorDialog(
        title = title,
        initialName = initialName,
        initialDescription = initialDescription,
        initialSchedule = initialSchedule,
        initialSubtasks = initialSubtasks.ifBlank { defaultSubtasks },
        initialFrequency = initialFrequency.ifBlank { defaultFrequency },
        initialDeadline = initialDeadline.ifBlank { defaultDeadline },
        showFrequency = true,
        onDismiss = onDismiss,
        onSave = onSave,
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun BasicEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialSchedule: String,
    initialSubtasks: String,
    initialFrequency: String = "daily",
    initialDeadline: String,
    showFrequency: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
) {
    val now = remember { System.currentTimeMillis() + 60L * 60L * 1000L }
    val initialEpoch = remember(initialSchedule) {
        runCatching { parseEditorDateTime(initialSchedule) }.getOrElse { now }
    }
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    var selectedAtEpochMillis by rememberSaveable { mutableLongStateOf(initialEpoch) }
    var subtasks by rememberSaveable { mutableStateOf(parseSubtaskNames(initialSubtasks)) }
    var frequency by rememberSaveable { mutableStateOf(initialFrequency) }
    var deadline by rememberSaveable { mutableStateOf(initialDeadline) }
    var subtaskDraft by rememberSaveable { mutableStateOf("") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showSubtaskDialog by rememberSaveable { mutableStateOf(false) }

    val formattedEditorSchedule = formatEditorDateTime(selectedAtEpochMillis)
    val formattedDisplaySchedule = formatDisplayDateTime(selectedAtEpochMillis)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.label_name_required)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.label_description)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = formattedDisplaySchedule,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_schedule_required)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = { showDatePicker = true },
                        label = { Text(stringResource(R.string.action_pick_date)) },
                        leadingIcon = { Icon(Icons.Rounded.DateRange, contentDescription = null) },
                    )
                    AssistChip(
                        onClick = { showTimePicker = true },
                        label = { Text(stringResource(R.string.action_pick_time)) },
                        leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                    )
                }
                if (showFrequency) {
                    Text(
                        text = stringResource(R.string.label_frequency),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("daily", "weekly", "monthly").forEach { option ->
                            FilterChip(
                                selected = frequency == option,
                                onClick = { frequency = option },
                                label = {
                                    Text(
                                        stringResource(
                                            when (option) {
                                                "weekly" -> R.string.frequency_weekly
                                                "monthly" -> R.string.frequency_monthly
                                                else -> R.string.frequency_daily
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(
                        if (showFrequency) {
                            R.string.label_subtasks_required
                        } else {
                            R.string.label_subtasks_optional
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subtasks.forEach { subtask ->
                        InputChip(
                            selected = false,
                            onClick = { subtasks = subtasks - subtask },
                            label = { Text(subtask) },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            },
                        )
                    }
                    AssistChip(
                        onClick = { showSubtaskDialog = true },
                        label = { Text(stringResource(R.string.action_add_subtask)) },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    )
                }
                if (subtasks.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.editor_subtasks_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text(stringResource(R.string.label_deadline)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("" to R.string.deadline_disabled, "30" to R.string.deadline_30m, "120" to R.string.deadline_2h, "1440" to R.string.deadline_1d).forEach { (value, labelRes) ->
                        FilterChip(
                            selected = deadline == value,
                            onClick = { deadline = value },
                            label = { Text(stringResource(labelRes)) },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.editor_version_note),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        description,
                        formattedEditorSchedule,
                        subtasks.joinToString("\n"),
                        frequency,
                        deadline,
                    )
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = startOfDay(selectedAtEpochMillis))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedDate = datePickerState.selectedDateMillis ?: startOfDay(selectedAtEpochMillis)
                        selectedAtEpochMillis = mergeDate(selectedAtEpochMillis, selectedDate)
                        showDatePicker = false
                    },
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentLocalDateTime = remember(selectedAtEpochMillis) {
            Instant.ofEpochMilli(selectedAtEpochMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
        }
        val timePickerState = rememberTimePickerState(
            initialHour = currentLocalDateTime.hour,
            initialMinute = currentLocalDateTime.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.action_pick_time)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedAtEpochMillis = mergeTime(
                            selectedAtEpochMillis,
                            timePickerState.hour,
                            timePickerState.minute,
                        )
                        showTimePicker = false
                    },
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showSubtaskDialog) {
        AlertDialog(
            onDismissRequest = { showSubtaskDialog = false },
            title = { Text(stringResource(R.string.dialog_add_subtask_title)) },
            text = {
                OutlinedTextField(
                    value = subtaskDraft,
                    onValueChange = { subtaskDraft = it },
                    label = { Text(stringResource(R.string.label_subtask_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val normalized = subtaskDraft.trim()
                        if (normalized.isNotEmpty() && normalized !in subtasks) {
                            subtasks = subtasks + normalized
                        }
                        subtaskDraft = ""
                        showSubtaskDialog = false
                    },
                ) { Text(stringResource(R.string.action_add_subtask)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        subtaskDraft = ""
                        showSubtaskDialog = false
                    },
                ) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
fun BatteryOptimizationDialog(
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onDoNotShowAgain: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.dialog_battery_title)) },
        text = {
            Text(stringResource(R.string.dialog_battery_body))
        },
        confirmButton = { Button(onClick = onAccept) { Text(stringResource(R.string.action_accept)) } },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDecline) { Text(stringResource(R.string.action_decline)) }
                TextButton(onClick = onDoNotShowAgain) { Text(stringResource(R.string.action_do_not_show_again)) }
            }
        },
    )
}

@Composable
fun ConfirmActionDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel)
            }
        },
    )
}

private fun parseSubtaskNames(value: String): List<String> = value
    .replace(',', '\n')
    .lines()
    .map(String::trim)
    .filter(String::isNotBlank)

private fun startOfDay(epochMillis: Long): Long =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

private fun mergeDate(existingEpochMillis: Long, selectedDateEpochMillis: Long): Long {
    val zoneId = ZoneId.systemDefault()
    val current = Instant.ofEpochMilli(existingEpochMillis).atZone(zoneId).toLocalDateTime()
    val selectedDate = Instant.ofEpochMilli(selectedDateEpochMillis).atZone(zoneId).toLocalDate()
    return LocalDateTime.of(selectedDate, current.toLocalTime())
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()
}

private fun mergeTime(existingEpochMillis: Long, hour: Int, minute: Int): Long {
    val zoneId = ZoneId.systemDefault()
    val currentDate = Instant.ofEpochMilli(existingEpochMillis).atZone(zoneId).toLocalDate()
    return LocalDateTime.of(currentDate, LocalTime.of(hour, minute))
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()
}
