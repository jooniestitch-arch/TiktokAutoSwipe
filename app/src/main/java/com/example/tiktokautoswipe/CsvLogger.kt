package com.example.tiktokautoswipe

import android.content.Context
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Appends one row per swipe to a CSV file stored in the app's private
 * external files directory.
 *
 * Columns: Date, Time, Width, Height, Resolution, Framerate
 *
 * IMPORTANT: "Width"/"Height"/"Resolution" here are the DEVICE SCREEN
 * dimensions at the moment of the swipe -- not TikTok's internal video
 * stream resolution, which no public Android API exposes. "Framerate" is
 * written as N/A for the same reason: there is no way for a third-party
 * app to read the frame rate of a video another app is decoding without
 * root access. See README.md for details.
 */
object CsvLogger {

    private const val FILE_NAME = "tiktok_auto_swipe_log.csv"
    private const val HEADER = "Date,Time,Width,Height,Resolution,Framerate"

    fun getCsvFile(context: Context): File {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val file = File(dir, FILE_NAME)
        if (!file.exists()) {
            file.writeText(HEADER + "\n")
        }
        return file
    }

    fun appendRow(context: Context, widthPx: Int, heightPx: Int) {
        val file = getCsvFile(context)
        val now = Date()
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now)
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now)
        val resolution = "${widthPx}x${heightPx}"
        val framerate = "N/A"

        val row = listOf(date, time, widthPx.toString(), heightPx.toString(), resolution, framerate)
            .joinToString(",")

        FileWriter(file, true).use { it.appendLine(row) }
    }

    fun rowCount(context: Context): Int {
        val file = getCsvFile(context)
        return (file.readLines().size - 1).coerceAtLeast(0) // minus header
    }
}
