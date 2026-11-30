package com.yiqiu.shirohaquiz.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yiqiu.shirohaquiz.state.QuizRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FileState(
    var groupName: String = "",
    var bookName: String = "",
    var name: String = ""
)

data class BatchImportResult(
    val imported: Int,
    val skipped: Int,
    val failed: Int,
    val messages: List<String> = emptyList()
)

@Composable
fun BatchImportScreen(
    onBack: () -> Unit,
    onImportFinished: (imported: Int, skipped: Int, failed: Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val fileUris by remember { mutableStateOf<MutableList<Uri>>(mutableListOf()) }
    val fileStates by remember { mutableStateOf<Map<String, FileState>>(emptyMap()) }
    var isImporting by remember { mutableStateOf(false) }
    var importResult by remember { mutableStateOf<BatchImportResult?>(null) }
    var statusText by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val newUris = fileUris.value.toMutableSet()
        newUris.addAll(uris)
        fileUris.value = newUris.sortedBy { it.lastPathSegment ?: "" }.toMutableList()
        val newStates = fileStates.value.toMutableMap()
        newUris.forEach { uri ->
            if (!newStates.containsKey(uri.toString())) {
                newStates[uri.toString()] = FileState()
            }
        }
        fileStates.value = newStates
    }

    fun removeFile(uri: Uri) {
        val key = uri.toString()
        fileUris.value = fileUris.value.filter { it.toString() != key }
        fileStates.value = fileStates.value - key
    }

    fun doImport() {
        if (fileUris.value.isEmpty() || isImporting) return
        isImporting = true
        importResult = null
        statusText = "正在导入..."

        val requests = fileUris.value.mapNotNull { uri ->
            val state = fileStates.value[uri.toString()] ?: return@mapNotNull null
            val content = readUriContent(context, uri) ?: return@mapNotNull null
            val questions = parseQuestionsFromContent(content) ?: return@mapNotNull null
            QuizRepository.BankImportRequest(
                groupName = state.groupName,
                bookName = state.bookName,
                name = state.name,
                questions = questions
            )
        }

        if (requests.isEmpty()) {
            isImporting = false
            statusText = "没有可导入的题目。"
            return
        }

        scope.launch {
            val summary = QuizRepository.importBanksBatch(context, requests, skipExisting = true)
            isImporting = false
            importResult = BatchImportResult(
                imported = summary.imported,
                skipped = summary.skipped,
                failed = summary.failed,
                messages = summary.messages
            )
            statusText = "导入完成：导入 ${summary.imported}，跳过 ${summary.skipped}，失败 ${summary.failed}"
            onImportFinished(summary.imported, summary.skipped, summary.failed)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        BackHandler { onBack() }

        Text(
            text = "批量导入",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { filePicker.launch(arrayOf("application/json")) },
            enabled = !isImporting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "选择 JSON 文件（可多选）")
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (fileUris.value.isNotEmpty()) {
            Text(
                text = "已选 ${fileUris.value.size} 个文件：",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .height(300.dp)
            ) {
                fileUris.value.forEach { uri ->
                    val key = uri.toString()
                    val state = fileStates.value[key] ?: FileState()
                    val fileName = uri.lastPathSegment ?: key

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.groupName,
                                onValueChange = { state.groupName = it },
                                label = { Text(text = "科目") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.bookName,
                                onValueChange = { state.bookName = it },
                                label = { Text(text = "书") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.name,
                                onValueChange = { state.name = it },
                                label = { Text(text = "章节") },
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { removeFile(uri) }
                            ) {
                                Text(text = "移除")
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider()
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { doImport() },
            enabled = fileUris.value.isNotEmpty() && !isImporting,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isImporting) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(text = "开始导入")
        }

        importResult?.let { result ->
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp)
                ) {
                    Text(
                        text = "导入结果",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "导入：${result.imported}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "跳过：${result.skipped}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "失败：${result.failed}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (result.messages.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "详情：${result.messages.take(3).joinToString("，")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } ?: if (!statusText.isBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                overflow = TextOverflow.Ellipsis,
                maxLines = 3
            )
        } else {
            Spacer(modifier = Modifier.height(0.dp))
        }
    }
}

private fun readUriContent(context: android.content.Context, uri: android.net.Uri): String? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader().use { reader ->
                reader.readText()
            }
        }
    } catch (e: Exception) {
        null
    }
}

private fun parseQuestionsFromContent(content: String): List<com.yiqiu.shirohaquiz.importer.model.Question>? {
    return try {
        val preview = com.yiqiu.shirohaquiz.state.QuizRepository.parseImportJsonPreview(content)
        preview?.banks?.flatMap { it.questions } ?: emptyList()
    } catch (e: Exception) {
        null
    }
}
