package cyou.lucky.routinify.ui

import android.content.Context
import android.text.format.DateUtils
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val editorFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
private val displayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy HH:mm")

fun formatEditorDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .toLocalDateTime()
        .format(editorFormatter)

fun formatDisplayDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .toLocalDateTime()
        .format(displayFormatter)

fun formatRelativeDateTime(
    context: Context,
    epochMillis: Long,
    now: Long = System.currentTimeMillis()
): String =
    DateUtils.getRelativeTimeSpanString(
        epochMillis,
        now,
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()

fun parseEditorDateTime(value: String, zoneId: ZoneId = ZoneId.systemDefault()): Long =
    LocalDateTime.parse(value, editorFormatter)
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()
