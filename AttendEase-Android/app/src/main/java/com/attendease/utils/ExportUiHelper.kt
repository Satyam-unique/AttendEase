package com.attendease.utils

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.attendease.data.repository.Resource
import com.attendease.viewmodel.ExportFormat
import com.attendease.viewmodel.ExportPayload
import com.attendease.viewmodel.ExportViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Coordinates attendance export (Excel .xlsx / PDF .pdf) across screens.
 * Must be instantiated as a Fragment field so ActivityResultLaunchers register
 * before the Fragment reaches STARTED state.
 */
class ExportUiHelper(private val fragment: Fragment) {

    private var pendingPayload: ExportPayload? = null
    private var loadingCallback: ((Boolean) -> Unit)? = null
    private var anchorViewProvider: () -> View? = { fragment.view }

    private val excelLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.CreateDocument(EXCEL_MIME)
    ) { uri ->
        writeReportToUri(uri, ExportFormat.EXCEL)
    }

    private val pdfLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.CreateDocument(PDF_MIME)
    ) { uri ->
        writeReportToUri(uri, ExportFormat.PDF)
    }

    fun bind(
        lifecycleOwner: LifecycleOwner,
        exportViewModel: ExportViewModel,
        anchorView: () -> View? = { fragment.view },
        onLoadingChanged: (Boolean) -> Unit
    ) {
        anchorViewProvider = anchorView
        loadingCallback = onLoadingChanged

        exportViewModel.exportState.observe(lifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> onLoadingChanged(true)
                is Resource.Error -> {
                    onLoadingChanged(false)
                    showMessage(resource.message)
                    exportViewModel.clearExportState()
                }
                is Resource.Success -> {
                    onLoadingChanged(false)
                    pendingPayload = resource.data
                    exportViewModel.clearExportState()
                    val payload = resource.data
                    val fileName = buildFileName(
                        studentId = payload.dashboard.user.studentId,
                        format = payload.format
                    )
                    if (payload.format == ExportFormat.EXCEL) {
                        excelLauncher.launch(fileName)
                    } else {
                        pdfLauncher.launch(fileName)
                    }
                }
                null -> Unit
            }
        }
    }

    fun showFormatPicker(exportViewModel: ExportViewModel) {
        val options = arrayOf("Excel Workbook (.xlsx)", "PDF Report (.pdf)")
        MaterialAlertDialogBuilder(fragment.requireContext())
            .setTitle("Download Attendance Report")
            .setItems(options) { _, which ->
                val format = if (which == 0) ExportFormat.EXCEL else ExportFormat.PDF
                exportViewModel.prepareExport(format)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun writeReportToUri(uri: Uri?, format: ExportFormat) {
        val payload = pendingPayload
        pendingPayload = null
        if (uri == null || payload == null) return

        val context = fragment.context?.applicationContext ?: return
        loadingCallback?.invoke(true)

        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        when (format) {
                            ExportFormat.EXCEL -> AttendanceExcelExporter.writeWorkbook(
                                outputStream = stream,
                                dashboard = payload.dashboard,
                                records = payload.records
                            )
                            ExportFormat.PDF -> AttendancePdfExporter.writePdf(
                                outputStream = stream,
                                dashboard = payload.dashboard,
                                records = payload.records
                            )
                        }
                    } ?: error("Unable to open destination file for writing")
                }
            }

            loadingCallback?.invoke(false)
            if (result.isSuccess) {
                val label = if (format == ExportFormat.EXCEL) "Excel report" else "PDF report"
                val mime = if (format == ExportFormat.EXCEL) EXCEL_MIME else PDF_MIME
                showSavedSnackbar("$label saved", uri, mime)
            } else {
                showMessage(result.exceptionOrNull()?.localizedMessage ?: "Failed to save report")
            }
        }
    }

    private fun showSavedSnackbar(message: String, uri: Uri, mimeType: String) {
        val view = anchorViewProvider() ?: return
        Snackbar.make(view, message, Snackbar.LENGTH_LONG)
            .setAction("Open") { openDocument(uri, mimeType) }
            .show()
    }

    private fun openDocument(uri: Uri, mimeType: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            fragment.startActivity(Intent.createChooser(intent, "Open attendance report"))
        } catch (_: ActivityNotFoundException) {
            showMessage("No installed app can open this file type")
        }
    }

    private fun showMessage(message: String) {
        val view = anchorViewProvider() ?: return
        Snackbar.make(view, message, Snackbar.LENGTH_LONG).show()
    }

    private fun buildFileName(studentId: String, format: ExportFormat): String {
        val safeId = studentId.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Student" }
        val ext = if (format == ExportFormat.EXCEL) "xlsx" else "pdf"
        return "AttendEase_${safeId}_${DateUtils.todayIso()}.$ext"
    }

    companion object {
        private const val EXCEL_MIME =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        private const val PDF_MIME = "application/pdf"
    }
}
