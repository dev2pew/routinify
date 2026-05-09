package cyou.lucky.routinify.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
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
            title = "Create task",
            onDismiss = onDismiss,
            onSave = onCreateTask,
        )
        is EditorTarget.EditTask -> {
            val task = database.tasks.firstOrNull { it.id == editorTarget.id }
            if (task != null) {
                TaskEditorDialog(
                    title = "Edit task",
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
            title = "Create routine",
            onDismiss = onDismiss,
            onSave = onCreateRoutine,
        )
        is EditorTarget.EditRoutine -> {
            val routine = database.routines.firstOrNull { it.id == editorTarget.id }
            if (routine != null) {
                RoutineEditorDialog(
                    title = "Edit routine",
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
    initialDeadline: String = "120",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
) {
    BasicEditorDialog(
        title = title,
        initialName = initialName,
        initialDescription = initialDescription,
        initialSchedule = initialSchedule,
        initialSubtasks = initialSubtasks,
        initialDeadline = initialDeadline,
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
    initialSubtasks: String = "load clothes\nenable washing machine\nhang clothes",
    initialFrequency: String = "daily",
    initialDeadline: String = "240",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
) {
    BasicEditorDialog(
        title = title,
        initialName = initialName,
        initialDescription = initialDescription,
        initialSchedule = initialSchedule,
        initialSubtasks = initialSubtasks,
        initialFrequency = initialFrequency,
        initialDeadline = initialDeadline,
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
                    label = { Text("Name *") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Date and time: yyyy-MM-dd HH:mm *") },
                    singleLine = true,
                )
                if (showFrequency) {
                    OutlinedTextField(
                        value = frequency,
                        onValueChange = { frequency = it },
                        label = { Text("Frequency: daily, weekly, monthly") },
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    value = subtasks,
                    onValueChange = { subtasks = it },
                    label = { Text(if (showFrequency) "Subtasks *" else "Subtasks") },
                    minLines = 3,
                )
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Deadline minutes after schedule. Empty = disabled") },
                    singleLine = true,
                )
                Text(
                    text = "Every edit creates a new immutable version. Completion history keeps references to the old version.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, description, schedule, subtasks, frequency, deadline) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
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
        title = { Text("Battery optimization") },
        text = {
            Text("For reliable reminders, disable battery optimization for this app where supported. Some devices may still show an optimized or restricted state depending on OEM rules.")
        },
        confirmButton = { Button(onClick = onAccept) { Text("Accept") } },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDecline) { Text("Decline") }
                TextButton(onClick = onDoNotShowAgain) { Text("Do not show again") }
            }
        },
    )
}
