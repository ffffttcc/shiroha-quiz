package com.yiqiu.shirohaquiz.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yiqiu.shirohaquiz.ai.KnowledgeBase
import com.yiqiu.shirohaquiz.state.QuizRepository
import com.yiqiu.shirohaquiz.ui.components.GlassCard
import com.yiqiu.shirohaquiz.ui.components.ShirohaHeader
import com.yiqiu.shirohaquiz.ui.theme.ShirohaSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 知识库：按科目导入 Markdown / 纯文本，导入时切块并建向量索引；
 * 练习页「AI 补解析」会检索相关片段一并送给模型。
 */
@Composable
fun KnowledgeBaseScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var subject by remember { mutableStateOf(KnowledgeBase.subjects(context).firstOrNull() ?: "分析化学") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableStateOf(0) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        status = "正在读取文件…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val name = queryDisplayName(context, uri) ?: "未命名文档"
                    val text = context.contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    } ?: throw IllegalStateException("无法读取该文件")
                    val (chunks, _) = KnowledgeBase.importDocument(
                        context = context,
                        subject = subject.trim(),
                        title = name,
                        text = text,
                        apiBaseUrl = QuizRepository.aiApiBaseUrl,
                        apiKey = QuizRepository.aiApiKey,
                        embeddingModel = QuizRepository.aiEmbeddingModel
                    )
                    "已导入《$name》，切块 $chunks 个"
                }
            }
            busy = false
            status = result.getOrElse { "导入失败：${it.message ?: "未知错误"}" }
            refreshTick++
        }
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ShirohaSpacing.Xl, vertical = ShirohaSpacing.Sm),
        verticalArrangement = Arrangement.spacedBy(ShirohaSpacing.Lg)
    ) {
        ShirohaHeader(
            kicker = "知识库",
            title = "知识库",
            subtitle = "导入 Markdown/纯文本，按科目建索引；AI 补解析会引用相关片段"
        )

        GlassCard {
            Text("导入前先确认 AI 接口可用，且支持 /embeddings（如 text-embedding-3-small）。", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("科目（用于分类，例如 分析化学 / 药理）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    enabled = !busy && subject.isNotBlank(),
                    onClick = { picker.launch(arrayOf("text/plain", "text/markdown", "application/octet-stream")) }
                ) { Text(if (busy) "处理中…" else "选择 Markdown/TXT 导入") }
                Spacer(Modifier.weight(1f))
                Text(
                    "共 ${KnowledgeBase.totalChunks(context)} 块（刷新 $refreshTick）",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            status?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        val subjects = KnowledgeBase.subjects(context)
        if (subjects.isEmpty()) {
            GlassCard { Text("还没有导入任何资料。", style = MaterialTheme.typography.bodyMedium) }
        } else {
            subjects.forEach { sub ->
                GlassCard {
                    Text(sub, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    val docs = KnowledgeBase.docs(context, sub)
                    if (docs.isEmpty()) {
                        Text("（空）", style = MaterialTheme.typography.bodySmall)
                    } else {
                        docs.forEach { doc ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(doc.title, style = MaterialTheme.typography.bodyMedium)
                                    Text("${doc.chunkCount} 块", style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(onClick = {
                                    KnowledgeBase.deleteDocument(context, sub, doc.id)
                                    refreshTick++
                                }) { Text("删除") }
                            }
                        }
                    }
                }
            }
        }

        TextButton(onClick = onBack) { Text("返回") }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: android.net.Uri): String? {
    val cursor = context.contentResolver.query(uri, null, null, null, null) ?: return null
    return cursor.use {
        val idx = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && it.moveToFirst()) it.getString(idx) else null
    }
}
