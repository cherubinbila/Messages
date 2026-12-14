package org.fossify.messages.activities

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.getTempFile
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ExportResult
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.dialogs.AddBlockedKeywordDialog
import org.fossify.messages.dialogs.ExportBlockedKeywordsDialog
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.toArrayList
import org.fossify.messages.helpers.BlockedKeywordsExporter
import org.fossify.messages.helpers.BlockedKeywordsImporter
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.PageMenu
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingsPageScreen
import org.fossify.messages.ui.settings.SettingsSection
import java.io.FileOutputStream
import java.io.OutputStream

private const val ACTION_COPY = 1
private const val ACTION_DELETE = 2

/**
 * The blocked keywords, drawn with Compose: a tap edits one, a long press copies or deletes it, the
 * + adds one and the menu imports or exports the list.
 */
@Suppress("TooManyFunctions") // Import and export, as before
class ManageBlockedKeywordsActivity : SimpleActivity() {
    private var keywords by mutableStateOf<List<String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        updateBlockedKeywords()
    }

    override fun onResume() {
        super.onResume()
        setMessagesContent {
            val shown = keywords
            val rows = shown.orEmpty().mapIndexed { index, keyword ->
                SettingItem(id = index, title = keyword) { addOrEditBlockedKeyword(keyword) }.apply {
                    onLongClick = { showKeywordActions(keyword) }
                }
            }
            SettingsPageScreen(
                title = getString(R.string.manage_blocked_keywords),
                sections = if (rows.isEmpty()) emptyList() else listOf(SettingsSection(null, rows)),
                highlightId = null,
                onBack = ::finish,
                emptyText = if (shown?.isEmpty() == true) getString(R.string.not_blocking_keywords) else null,
                actions = {
                    IconButton(onClick = { addOrEditBlockedKeyword() }) {
                        Icon(Icons.Filled.Add, getString(R.string.add_a_blocked_keyword))
                    }
                    PageMenu(
                        listOf(
                            getString(R.string.import_blocked_keywords) to ::tryImportBlockedKeywords,
                            getString(R.string.export_blocked_keywords) to ::tryExportBlockedNumbers,
                        )
                    )
                },
            )
        }
    }

    private val createDocument =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            try {
                val outputStream = uri?.let { contentResolver.openOutputStream(it) }
                if (outputStream != null) {
                    exportBlockedKeywordsTo(outputStream)
                }
            } catch (e: Exception) {
                showErrorToast(e)
            }
        }

    private val getContent =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            try {
                if (uri != null) {
                    tryImportBlockedKeywordsFromFile(uri)
                }
            } catch (e: Exception) {
                showErrorToast(e)
            }
        }

    private fun tryImportBlockedKeywords() {
        val mimeType = "text/plain"
        try {
            getContent.launch(mimeType)
        } catch (_: ActivityNotFoundException) {
            toast(org.fossify.commons.R.string.system_service_disabled, Toast.LENGTH_LONG)
        } catch (e: Exception) {
            showErrorToast(e)
        }
    }

    private fun tryImportBlockedKeywordsFromFile(uri: Uri) {
        when (uri.scheme) {
            "file" -> importBlockedKeywords(uri.path!!)
            "content" -> {
                val tempFile = getTempFile("blocked", "blocked_keywords.txt")
                if (tempFile == null) {
                    toast(org.fossify.commons.R.string.unknown_error_occurred)
                    return
                }

                try {
                    val inputStream = contentResolver.openInputStream(uri)
                    val out = FileOutputStream(tempFile)
                    inputStream!!.copyTo(out)
                    importBlockedKeywords(tempFile.absolutePath)
                } catch (e: Exception) {
                    showErrorToast(e)
                }
            }

            else -> toast(org.fossify.commons.R.string.invalid_file_format)
        }
    }

    private fun importBlockedKeywords(path: String) {
        ensureBackgroundThread {
            val result = BlockedKeywordsImporter(this).importBlockedKeywords(path)
            toast(
                when (result) {
                    BlockedKeywordsImporter.ImportResult.IMPORT_OK -> org.fossify.commons.R.string.importing_successful
                    BlockedKeywordsImporter.ImportResult.IMPORT_FAIL -> org.fossify.commons.R.string.no_items_found
                }
            )
            updateBlockedKeywords()
        }
    }

    private fun exportBlockedKeywordsTo(outputStream: OutputStream?) {
        ensureBackgroundThread {
            val blockedKeywords = config.blockedKeywords.toArrayList()
            if (blockedKeywords.isEmpty()) {
                toast(org.fossify.commons.R.string.no_entries_for_exporting)
            } else {
                BlockedKeywordsExporter.exportBlockedKeywords(blockedKeywords, outputStream) {
                    toast(
                        when (it) {
                            ExportResult.EXPORT_OK -> org.fossify.commons.R.string.exporting_successful
                            else -> org.fossify.commons.R.string.exporting_failed
                        }
                    )
                }
            }
        }
    }

    private fun tryExportBlockedNumbers() {
        ExportBlockedKeywordsDialog(
            activity = this,
            path = config.lastBlockedKeywordExportPath,
            hidePath = true
        ) { file ->
            try {
                createDocument.launch(file.name)
            } catch (_: ActivityNotFoundException) {
                toast(
                    org.fossify.commons.R.string.system_service_disabled,
                    Toast.LENGTH_LONG
                )
            } catch (e: Exception) {
                showErrorToast(e)
            }
        }
    }

    private fun updateBlockedKeywords() {
        ensureBackgroundThread {
            val blockedKeywords = config.blockedKeywords.sorted()
            runOnUiThread { keywords = blockedKeywords }
        }
    }

    private fun showKeywordActions(keyword: String) {
        val choices = arrayListOf(
            RadioItem(ACTION_COPY, getString(org.fossify.commons.R.string.copy_to_clipboard)),
            RadioItem(ACTION_DELETE, getString(org.fossify.commons.R.string.delete)),
        )
        RadioGroupDialog(activity = this, items = choices) { action ->
            when (action as Int) {
                ACTION_COPY -> copyToClipboard(keyword)
                ACTION_DELETE -> {
                    config.removeBlockedKeyword(keyword)
                    updateBlockedKeywords()
                }
            }
        }
    }

    private fun addOrEditBlockedKeyword(keyword: String? = null) {
        AddBlockedKeywordDialog(this, keyword) {
            updateBlockedKeywords()
        }
    }
}
