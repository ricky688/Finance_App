package com.example.vibefinance.data.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface CalendarEventDataSource {
    fun hasReadPermission(): Boolean
    suspend fun listCalendars(): List<SystemCalendarInfo>
    suspend fun queryInstances(
        calendarIds: Set<Long>,
        windowStartMillis: Long,
        windowEndMillis: Long,
    ): List<CalendarEventInstance>
}

class AndroidCalendarEventDataSource(
    private val context: Context,
) : CalendarEventDataSource {

    override fun hasReadPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    override suspend fun listCalendars(): List<SystemCalendarInfo> = withContext(Dispatchers.IO) {
        if (!hasReadPermission()) return@withContext emptyList()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.VISIBLE,
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1"
        runCatching {
            val results = mutableListOf<SystemCalendarInfo>()
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                null,
                "${CalendarContract.Calendars.IS_PRIMARY} DESC, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                val nameIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accountIdx = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
                val colorIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_COLOR)
                val primaryIdx = cursor.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val displayName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val accountName = if (accountIdx >= 0) cursor.getString(accountIdx).orEmpty() else ""
                    val color = if (colorIdx >= 0) cursor.getInt(colorIdx) else 0xFF3B82F6.toInt()
                    val isPrimary = primaryIdx >= 0 && cursor.getInt(primaryIdx) == 1
                    results.add(
                        SystemCalendarInfo(
                            calendarId = id,
                            displayName = displayName.ifBlank { accountName.ifBlank { "#$id" } },
                            accountName = accountName,
                            colorInt = color,
                            isPrimary = isPrimary,
                        )
                    )
                }
            }
            results
        }.getOrDefault(emptyList())
    }

    override suspend fun queryInstances(
        calendarIds: Set<Long>,
        windowStartMillis: Long,
        windowEndMillis: Long,
    ): List<CalendarEventInstance> = withContext(Dispatchers.IO) {
        if (!hasReadPermission() || calendarIds.isEmpty() || windowEndMillis <= windowStartMillis) {
            return@withContext emptyList()
        }
        val projection = arrayOf(
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.RRULE,
            CalendarContract.Instances.RDATE,
            CalendarContract.Instances.ORIGINAL_ID,
        )
        runCatching {
            val results = mutableListOf<CalendarEventInstance>()
            CalendarContract.Instances.query(
                context.contentResolver,
                projection,
                windowStartMillis,
                windowEndMillis,
            )?.use { cursor ->
                val calIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
                val eventIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val rruleIdx = cursor.getColumnIndex(CalendarContract.Instances.RRULE)
                val rdateIdx = cursor.getColumnIndex(CalendarContract.Instances.RDATE)
                val origIdx = cursor.getColumnIndex(CalendarContract.Instances.ORIGINAL_ID)
                while (cursor.moveToNext()) {
                    val calId = if (calIdx >= 0) cursor.getLong(calIdx) else continue
                    if (calId !in calendarIds) continue
                    val eventId = if (eventIdx >= 0) cursor.getLong(eventIdx) else continue
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty().trim() else ""
                    if (title.isBlank()) continue
                    val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else continue
                    val rawEnd = if (endIdx >= 0) cursor.getLong(endIdx) else begin
                    val end = if (rawEnd >= begin) rawEnd else begin
                    val allDay = allDayIdx >= 0 && cursor.getInt(allDayIdx) == 1
                    val rrule = if (rruleIdx >= 0) cursor.getString(rruleIdx)?.takeIf { it.isNotBlank() } else null
                    val rdate = if (rdateIdx >= 0) cursor.getString(rdateIdx)?.takeIf { it.isNotBlank() } else null
                    val originalId = if (origIdx >= 0) cursor.getString(origIdx)?.takeIf { it.isNotBlank() } else null
                    val recurring = rrule != null || rdate != null || originalId != null
                    results.add(
                        CalendarEventInstance(
                            calendarId = calId,
                            eventId = eventId,
                            title = title,
                            beginMillis = begin,
                            endMillis = end,
                            allDay = allDay,
                            isRecurring = recurring,
                            rrule = rrule,
                        )
                    )
                }
            }
            results.sortedBy { it.beginMillis }
        }.getOrDefault(emptyList())
    }
}
