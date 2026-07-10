package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.Calculation
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HistoryExporter {

    fun exportHistory(context: Context, calculations: List<Calculation>) {
        if (calculations.isEmpty()) {
            Toast.makeText(context, "No calculation history to export", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            // Generate CSV content
            val csvHeader = "ID,Timestamp,Date,Expression,Result,Voice Input\n"
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            
            val csvBody = StringBuilder()
            calculations.forEach { calc ->
                val dateStr = dateFormat.format(Date(calc.timestamp))
                // Escape commas or quotes if any
                val escapedExpr = calc.expression.replace("\"", "\"\"")
                val escapedResult = calc.result.replace("\"", "\"\"")
                csvBody.append("${calc.id},${calc.timestamp},\"$dateStr\",\"$escapedExpr\",\"$escapedResult\",${if (calc.isVoiceInput) "Yes" else "No"}\n")
            }
            
            val csvContent = csvHeader + csvBody.toString()

            // Save to app external cache directory (no permissions required)
            val fileName = "calculation_history_${System.currentTimeMillis()}.csv"
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }
            val exportFile = File(exportDir, fileName)
            
            val writer = FileWriter(exportFile)
            writer.append(csvContent)
            writer.flush()
            writer.close()

            // Share the file via standard Share Sheet (which allows saving to Google Drive, local storage, etc.)
            val authority = "${context.packageName}.fileprovider"
            val fileUri: Uri = FileProvider.getUriForFile(context, authority, exportFile)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_SUBJECT, "Calculation History Export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooserIntent = Intent.createChooser(shareIntent, "Save or Share History").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            
            context.startActivity(chooserIntent)
            Toast.makeText(context, "History compiled! Choose where to save.", Toast.LENGTH_LONG).show()

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
