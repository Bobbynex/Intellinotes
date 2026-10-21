package com.example.intellinotes.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    private val noteFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    private val fullDateFormat = SimpleDateFormat("EEEE, dd MMMM yyyy 'at' HH:mm", Locale.getDefault())
    private val titleFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun format(timestamp: Long): String = noteFormat.format(Date(timestamp))
    
    fun formatFullDate(timestamp: Long): String = fullDateFormat.format(Date(timestamp))

    fun titleTimestamp(timestamp: Long = System.currentTimeMillis()): String = titleFormat.format(Date(timestamp))
}
