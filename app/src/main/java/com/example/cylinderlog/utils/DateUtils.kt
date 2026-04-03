package com.example.cylinderlog.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    // This formatter turns a date into "25 Nov 2025"
    // We use this for display AND for comparing dates.
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    fun formatDate(date: Date?): String {
        if (date == null) return ""
        return dateFormatter.format(date)
    }

    fun formatDate(millis: Long?): String {
        if (millis == null) return ""
        return dateFormatter.format(Date(millis))
    }

    // Checks if a Receipt Date matches the Selected Calendar Date
    fun isSameDay(receiptDate: Date?, selectedMillis: Long?): Boolean {
        if (receiptDate == null || selectedMillis == null) return false

        val receiptString = formatDate(receiptDate)
        val selectedString = formatDate(selectedMillis)

        return receiptString == selectedString
    }
}