package cyou.lucky.routinify.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine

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
                    initialSchedule = RoutinifyEngine.formatDateTime(task.scheduledAtEpochMillis),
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
                    initialSchedule = RoutinifyEngine.formatDateTime(routine.startAtEpochMillis),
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
    initialSchedule: String = RoutinifyEngine.formatDateTime(System.currentTimeMillis() + 60L * 60L * 1000L),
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
    initialSchedule: String = RoutinifyEngine.formatDateTime(System.currentTimeMillis() + 60L * 60L * 1000L),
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
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    var schedule by rememberSaveable { mutableStateOf(initialSchedule) }
    var subtasks by rememberSaveable { mutableStateOf(initialSubtasks) }
    var frequency by rememberSaveable { mutableStateOf(initialFrequency) }
    var deadline by rememberSaveable { mutableStateOf(initialDeadline) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.label_name_required)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.label_description)) },
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text(stringResource(R.string.label_schedule_required)) },
                    singleLine = true,
                )
                if (showFrequency) {
                    OutlinedTextField(
                        value = frequency,
                        onValueChange = { frequency = it },
                        label = { Text(stringResource(R.string.label_frequency)) },
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    value = subtasks,
                    onValueChange = { subtasks = it },
                    label = {
                        Text(
                            stringResource(
                                if (showFrequency) {
                                    R.string.label_subtasks_required
                                } else {
                                    R.string.label_subtasks_optional
                                },
                            ),
                        )
                    },
                    minLines = 3,
                )
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text(stringResource(R.string.label_deadline)) },
                    singleLine = true,
                )
                Text(
                    text = stringResource(R.string.editor_version_note),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    name,
                    description,
                    schedule,
                    subtasks,
                    frequency,
                    deadline
                )
            }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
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
