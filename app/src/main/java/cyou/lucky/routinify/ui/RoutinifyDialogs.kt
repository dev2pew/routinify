package cyou.lucky.routinify.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import cyou.lucky.routinify.domain.RecurrenceFrequency
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutinifyDatabase
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun EditorDialogHost(
    editorTarget: EditorTarget?,
    database: RoutinifyDatabase,
    onDismiss: () -> Unit,
    onCreateTask: (String, String, String, String, String) -> Unit,
    onEditTask: (String, String, String, String, String, String) -> Unit,
    onCreateRoutine: (String, String, String, String, RecurrenceRule, String) -> Unit,
    onEditRoutine: (String, String, String, String, String, RecurrenceRule, String) -> Unit,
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
                    initialRecurrenceRule = routine.recurrenceRule,
                    initialDeadline = routine.deadlinePolicy.relativeMinutes?.toString().orEmpty(),
                    onDismiss = onDismiss,
                    onSave = { name, desc, schedule, subtasks, recurrenceRule, deadline ->
                        onEditRoutine(
                            routine.id,
                            name,
                            desc,
                            schedule,
                            subtasks,
                            recurrenceRule,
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
    initialRecurrenceRule: RecurrenceRule = RecurrenceRule(),
    initialDeadline: String = "",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, RecurrenceRule, String) -> Unit,
) {
    val defaultDeadline = stringResource(R.string.editor_default_routine_deadline)
    BasicEditorDialog(
        title = title,
        initialName = initialName,
        initialDescription = initialDescription,
        initialSchedule = initialSchedule,
        initialSubtasks = initialSubtasks,
        initialRecurrenceRule = initialRecurrenceRule,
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
    initialRecurrenceRule: RecurrenceRule = RecurrenceRule(),
    initialDeadline: String,
    showFrequency: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, RecurrenceRule, String) -> Unit,
) {
    val now = remember { System.currentTimeMillis() + 60L * 60L * 1000L }
    val initialEpoch = remember(initialSchedule) {
        runCatching { parseEditorDateTime(initialSchedule) }.getOrElse { now }
    }
    val initialScheduleDate = remember(initialEpoch) {
        Instant.ofEpochMilli(initialEpoch).atZone(ZoneId.systemDefault()).toLocalDate()
    }
    val initialWeekdays = remember(initialRecurrenceRule, initialScheduleDate) {
        if (initialRecurrenceRule.frequency == RecurrenceFrequency.WEEKLY) {
            initialRecurrenceRule.daysOfWeek.ifEmpty { listOf(initialScheduleDate.dayOfWeek.value) }
        } else {
            emptyList()
        }
    }
    val initialDayOfMonth = remember(initialRecurrenceRule, initialScheduleDate) {
        if (initialRecurrenceRule.frequency == RecurrenceFrequency.MONTHLY) {
            (initialRecurrenceRule.dayOfMonth ?: initialScheduleDate.dayOfMonth).toString()
        } else {
            initialScheduleDate.dayOfMonth.toString()
        }
    }
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    var selectedAtEpochMillis by rememberSaveable { mutableLongStateOf(initialEpoch) }
    var subtasks by rememberSaveable { mutableStateOf(parseSubtaskNames(initialSubtasks)) }
    var frequencyName by rememberSaveable {
        mutableStateOf(initialRecurrenceRule.frequency.name)
    }
    var selectedWeekdays by rememberSaveable { mutableStateOf(initialWeekdays) }
    var dayOfMonth by rememberSaveable { mutableStateOf(initialDayOfMonth) }
    var deadline by rememberSaveable { mutableStateOf(initialDeadline) }
    var subtaskDraft by rememberSaveable { mutableStateOf("") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showSubtaskDialog by rememberSaveable { mutableStateOf(false) }

    val formattedEditorSchedule = formatEditorDateTime(selectedAtEpochMillis)
    val formattedDisplaySchedule = formatDisplayDateTime(selectedAtEpochMillis)
    val scheduleDate = remember(selectedAtEpochMillis) {
        Instant.ofEpochMilli(selectedAtEpochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    }
    val frequency = remember(frequencyName) { RecurrenceFrequency.valueOf(frequencyName) }
    val selectedDayOfMonth = dayOfMonth.trim().toIntOrNull()
    val recurrenceIsValid = when (frequency) {
        RecurrenceFrequency.DAILY -> true
        RecurrenceFrequency.WEEKLY -> selectedWeekdays.isNotEmpty()
        RecurrenceFrequency.MONTHLY -> selectedDayOfMonth in 1..31
    }
    val recurrenceRule = remember(
        frequency,
        selectedWeekdays,
        selectedDayOfMonth,
        scheduleDate,
    ) {
        when (frequency) {
            RecurrenceFrequency.DAILY -> RecurrenceRule(RecurrenceFrequency.DAILY)
            RecurrenceFrequency.WEEKLY -> RecurrenceRule(
                frequency = RecurrenceFrequency.WEEKLY,
                daysOfWeek = selectedWeekdays.sorted(),
            )

            RecurrenceFrequency.MONTHLY -> RecurrenceRule(
                frequency = RecurrenceFrequency.MONTHLY,
                dayOfMonth = selectedDayOfMonth ?: scheduleDate.dayOfMonth,
            )
        }
    }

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
                        RecurrenceFrequency.entries.forEach { option ->
                            FilterChip(
                                selected = frequency == option,
                                onClick = {
                                    frequencyName = option.name
                                    if (option == RecurrenceFrequency.WEEKLY &&
                                        selectedWeekdays.isEmpty()
                                    ) {
                                        selectedWeekdays = listOf(scheduleDate.dayOfWeek.value)
                                    }
                                    if (option == RecurrenceFrequency.MONTHLY &&
                                        dayOfMonth.trim().toIntOrNull() !in 1..31
                                    ) {
                                        dayOfMonth = scheduleDate.dayOfMonth.toString()
                                    }
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            when (option) {
                                                RecurrenceFrequency.WEEKLY -> R.string.frequency_weekly
                                                RecurrenceFrequency.MONTHLY -> R.string.frequency_monthly
                                                RecurrenceFrequency.DAILY -> R.string.frequency_daily
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    when (frequency) {
                        RecurrenceFrequency.WEEKLY -> {
                            Text(
                                text = stringResource(R.string.label_weekdays),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                (1..7).forEach { dayValue ->
                                    val selected = dayValue in selectedWeekdays
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            selectedWeekdays = if (selected) {
                                                selectedWeekdays - dayValue
                                            } else {
                                                (selectedWeekdays + dayValue).sorted()
                                            }
                                        },
                                        label = {
                                            Text(stringResource(dayOfWeekLabelResId(dayValue)))
                                        },
                                    )
                                }
                            }
                            if (selectedWeekdays.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.error_select_weekday),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        RecurrenceFrequency.MONTHLY -> {
                            OutlinedTextField(
                                value = dayOfMonth,
                                onValueChange = { dayOfMonth = it.filter(Char::isDigit).take(2) },
                                label = { Text(stringResource(R.string.label_day_of_month)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = stringResource(R.string.helper_day_of_month),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (selectedDayOfMonth !in 1..31) {
                                Text(
                                    text = stringResource(R.string.error_invalid_day_of_month),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        RecurrenceFrequency.DAILY -> Unit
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
                    listOf(
                        "" to R.string.deadline_disabled,
                        "30" to R.string.deadline_30m,
                        "120" to R.string.deadline_2h,
                        "1440" to R.string.deadline_1d
                    ).forEach { (value, labelRes) ->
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
                enabled = recurrenceIsValid,
                onClick = {
                    onSave(
                        name,
                        description,
                        formattedEditorSchedule,
                        subtasks.joinToString("\n"),
                        recurrenceRule,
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
        val datePickerState =
            rememberDatePickerState(initialSelectedDateMillis = startOfDay(selectedAtEpochMillis))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedDate =
                            datePickerState.selectedDateMillis ?: startOfDay(selectedAtEpochMillis)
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

@Composable
fun FreezeRoutineDialog(
    routineName: String,
    initialStartAtEpochMillis: Long,
    initialEndAtEpochMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long, String) -> Unit,
) {
    val zoneId = ZoneId.systemDefault()
    var startDateText by rememberSaveable {
        mutableStateOf(formatFreezeDate(initialStartAtEpochMillis, zoneId))
    }
    var endDateText by rememberSaveable {
        mutableStateOf(formatFreezeDate(initialEndAtEpochMillis, zoneId))
    }
    var reason by rememberSaveable { mutableStateOf("") }
    var showStartPicker by rememberSaveable { mutableStateOf(false) }
    var showEndPicker by rememberSaveable { mutableStateOf(false) }
    val parsedStart = parseFreezeDate(startDateText, zoneId)
    val parsedEnd = parseFreezeDate(endDateText, zoneId)
    val validationError = when {
        parsedStart == null || parsedEnd == null -> R.string.error_invalid_freeze_date
        parsedEnd.isBefore(parsedStart) -> R.string.error_invalid_freeze_range
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_freeze_routine_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = routineName,
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedTextField(
                    value = startDateText,
                    onValueChange = { startDateText = it },
                    label = { Text(stringResource(R.string.label_freeze_from)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endDateText,
                    onValueChange = { endDateText = it },
                    label = { Text(stringResource(R.string.label_freeze_until)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.label_date_format_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = { showStartPicker = true },
                        label = { Text(stringResource(R.string.label_freeze_from)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.DateRange, contentDescription = null)
                        },
                    )
                    AssistChip(
                        onClick = { showEndPicker = true },
                        label = { Text(stringResource(R.string.label_freeze_until)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.DateRange, contentDescription = null)
                        },
                    )
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(stringResource(R.string.label_freeze_reason)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (validationError != null) {
                    Text(
                        text = stringResource(validationError),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = validationError == null,
                onClick = {
                    val start = requireNotNull(parsedStart)
                    val end = requireNotNull(parsedEnd)
                    onConfirm(
                        start.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                        end.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L,
                        reason.trim(),
                    )
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

    if (showStartPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = parsedStart?.atStartOfDay(zoneId)?.toInstant()
                ?.toEpochMilli() ?: initialStartAtEpochMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = state.selectedDateMillis ?: initialStartAtEpochMillis
                        startDateText = formatFreezeDate(selected, zoneId)
                        showStartPicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = state)
        }
    }

    if (showEndPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = parsedEnd?.atStartOfDay(zoneId)?.toInstant()
                ?.toEpochMilli() ?: initialEndAtEpochMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = state.selectedDateMillis ?: initialEndAtEpochMillis
                        endDateText = formatFreezeDate(selected, zoneId)
                        showEndPicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = state)
        }
    }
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

private fun formatFreezeDate(
    epochMillis: Long,
    zoneId: ZoneId,
): String = Instant.ofEpochMilli(epochMillis)
    .atZone(zoneId)
    .toLocalDate()
    .format(DateTimeFormatter.ISO_LOCAL_DATE)

private fun parseFreezeDate(
    value: String,
    zoneId: ZoneId,
): LocalDate? = runCatching {
    LocalDate.parse(value.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
}.getOrNull()
