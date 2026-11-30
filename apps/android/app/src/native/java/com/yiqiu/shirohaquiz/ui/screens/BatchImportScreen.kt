package com.yiqiu.shirohaquiz.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiqiu.shirohaquiz.R
import com.yiqiu.shirohaquiz.importer.assets.QuestionImportAssetExtractor
import com.yiqiu.shirohaquiz.state.DEFAULT_BANK_GROUP_NAME
import com.yiqiu.shirohaquiz.state.QuizBank
import com.yiqiu.shirohaquiz.state.QuizRepository
import com.yiqiu.shirohaquiz.ui.components.ActionPillButton
import com.yiqiu.shirohaquiz.ui.components.GlassCard
import com.yiqiu.shirohaquiz.ui.components.LoadingIllustration
import com.yiqiu.shirohaquiz.ui.components.NoticeCard
import com.yiqiu.shirohaquiz.ui.components.ShirohaHeader
import com.yiqiu.shirohaquiz.ui.theme.ShirohaColors
import com.yiqiu.shirohaquiz.ui.theme.ShirohaDimens
import com.yiqiu.shirohaquiz.ui.theme.ShirohaMotion
import com.yiqiu.shirohaquiz.ui.theme.ShirohaRadius
import com.yiqiu.shirohaquiz.ui.theme.ShirohaSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

data class ImportRow(
    val sourceGroupName: String,
    val sourceBookName: String,
    val sourceName: String,
    val questionCount: Int,
    var targetGroupName: String,
    var targetBookName: String,
    var targetName: String,
    var isExpanded: Boolean = false
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BatchImportScreen(
    onBack: () -> Unit,
    onImportComplete: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val importScope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf("") }
    var isStatusWarn by remember { mutableStateOf(false) }
    var isImportBusy by remember { mutableStateOf(false) }
    var busyText by remember { mutableStateOf("") }

    // Parsed banks from multi-file selection
    var parsedBanks by remember { mutableStateOf<List<QuizBank>>(emptyList()) }
    // User-editable import mappings
    var importRows by remember { mutableStateOf<List<ImportRow>>(emptyList()) }
    // Result summary
    var importSummary by remember { mutableStateOf<QuizRepository.BankImportSummary?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    // Exit confirmation dialog
    var showExitDialog by remember { mutableStateOf(false) }

    // Available subjects (groupNames) from existing banks + manual entry
    val existingGroupNames = remember(QuizRepository.banks) {
        QuizRepository.banks
            .map { it.groupName.ifBlank { DEFAULT_BANK_GROUP_NAME } }
            .distinct()
            .sorted()
    }

    // Multi-file picker
    val multiFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNullOrEmpty() || isImportBusy) return@rememberLauncherForActivityResult
        isImportBusy = true
        busyText = "正在读取 ${uris.size} 个文件……"
        statusText = busyText
        isStatusWarn = false
        importScope.launch {
            val banks = mutableListOf<QuizBank>()
            val warnings = mutableListOf<String>()
            for (uri in uris) {
                val fileName = queryFileName(context, uri)
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        readImportedContent(context, uri, fileName)
                    }
                }
                when (val decodeResult = result.getOrElse {
                    QuestionImportAssetExtractor.DecodeResult.Failure("文件无法读取：$fileName")
                }) {
                    is QuestionImportAssetExtractor.DecodeResult.Success -> {
                        val content = decodeResult.content
                        if (content.text.isNotBlank()) {
                            val jsonPreview = QuizRepository.parseImportJsonPreview(content.text)
                            jsonPreview?.banks?.forEach { bank ->
                                banks.add(bank)
                            }
                            if (jsonPreview == null) {
                                warnings.add("$fileName：非 JSON 格式，已忽略")
                            }
                        } else {
                            warnings.add("$fileName：无可用文本内容")
                        }
                        if (content.warnings.isNotEmpty()) {
                            warnings.addAll(content.warnings.map { "$fileName：$it" })
                        }
                    }
                    is QuestionImportAssetExtractor.DecodeResult.Failure -> {
                        warnings.add("$fileName：${decodeResult.userMessage}")
                    }
                }
            }
            isImportBusy = false
            if (banks.isNotEmpty()) {
                parsedBanks = banks
                val rows = banks.map { bank ->
                    ImportRow(
                        sourceGroupName = bank.groupName.ifBlank { DEFAULT_BANK_GROUP_NAME },
                        sourceBookName = bank.bookName,
                        sourceName = bank.name,
                        questionCount = bank.questions.size,
                        targetGroupName = bank.groupName.ifBlank { DEFAULT_BANK_GROUP_NAME },
                        targetBookName = bank.bookName,
                        targetName = bank.name
                    )
                }
                importRows = rows
                statusText = "已解析 ${banks.size} 个题库，共 ${banks.sumOf { it.questions.size }} 题。请核对分类后确认导入。"
                if (warnings.isNotEmpty()) {
                    statusText += "\n提示：${warnings.take(3).joinToString("；")}${if (warnings.size > 3) " 等 ${warnings.size} 条" else ""}"
                }
                isStatusWarn = warnings.isNotEmpty()
            } else {
                statusText = "未能从选中文件中解析出有效题库。${warnings.take(3).joinToString("；")}"
                isStatusWarn = true
            }
        }
    }

    fun startImport() {
        if (isImportBusy || importRows.isEmpty()) return
        isImportBusy = true
        busyText = "正在批量导入……"
        statusText = busyText
        isStatusWarn = false
        importScope.launch {
            val requests = importRows.map { row ->
                val matchingBank = parsedBanks.firstOrNull {
                    it.name == row.sourceName &&
                    it.groupName.ifBlank { DEFAULT_BANK_GROUP_NAME } == row.sourceGroupName &&
                    it.bookName == row.sourceBookName
                }
                QuizRepository.BankImportRequest(
                    groupName = row.targetGroupName.trim().ifBlank { DEFAULT_BANK_GROUP_NAME },
                    bookName = row.targetBookName.trim(),
                    name = row.targetName.trim().ifBlank { "导入题库" },
                    questions = matchingBank?.questions ?: emptyList()
                )
            }
            val summary = QuizRepository.importBanksBatch(context, requests, skipExisting = true)
            isImportBusy = false
            importSummary = summary
            showResultDialog = true
            statusText = "导入完成：成功 ${summary.imported}，跳过 ${summary.skipped}，失败 ${summary.failed}"
            isStatusWarn = summary.failed > 0
        }
    }

    // Back handler - show exit confirmation if there's unsaved work
    BackHandler(enabled = !isImportBusy && !showResultDialog && !showExitDialog) {
        if (importRows.isNotEmpty() || parsedBanks.isNotEmpty()) {
            showExitDialog = true
        } else {
            onBack()
        }
    }

    // Exit confirmation dialog
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("放弃当前导入？") },
            text = { Text("已解析 ${parsedBanks.size} 个题库，确定要返回吗？") },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; onBack() }) { Text("确定放弃") }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("继续编辑") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = ShirohaSpacing.Xl,
                top = ShirohaSpacing.Sm,
                end = ShirohaSpacing.Xl,
                bottom = ShirohaSpacing.Xxl
            ),
        verticalArrangement = Arrangement.spacedBy(ShirohaSpacing.Lg)
    ) {
        // Header
        ShirohaHeader(
            kicker = "Import",
            title = "批量导入题库",
            subtitle = "多选 JSON 文件 → 核对分类 → 一键入库"
        )

        // Status / Progress
        if (isImportBusy) {
            LoadingIllustration(
                text = busyText.ifBlank { "正在处理……" },
                imageRes = R.drawable.illus_loading_state_webp
            )
        } else if (statusText.isNotBlank()) {
            NoticeCard(statusText, warning = isStatusWarn)
        }

        // Main content
        if (parsedBanks.isEmpty()) {
            // Empty state - pick files
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(ShirohaSpacing.Xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ShirohaSpacing.Lg)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "选择多个 JSON 题库文件",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "支持：多题库 JSON 数组、单题库对象、备份包片段\n每文件可含多个题库（groupName/bookName/name）",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.FolderOpen,
                        text = "选择文件",
                        primary = true,
                        modifier = Modifier.width(200.dp).height(50.dp),
                        fillWidthContent = true,
                        onClick = { multiFilePicker.launch(arrayOf("application/json")) }
                    )
                }
            }
        } else {
            // Table
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(ShirohaSpacing.Sm)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("已解析 ${parsedBanks.size} 个题库 · ${parsedBanks.sumOf { it.questions.size }} 题",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ActionPillButton(
                            icon = Icons.Rounded.FolderOpen,
                            text = "再选文件",
                            primary = false,
                            modifier = Modifier.height(36.dp),
                            onClick = { multiFilePicker.launch(arrayOf("application/json")) }
                        )
                    }

                    // Table header row
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        color = ShirohaColors.BrandPrimarySoft,
                        shape = RoundedCornerShape(ShirohaRadius.Sm)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("来源：科目 / 书 / 章节", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.weight(2f))
                            Text("目标分类", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.weight(3f))
                            Text("题数", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.width(60.dp))
                        }
                    }

                    // Rows
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(importRows, key = { it.sourceName + it.sourceGroupName }) { row ->
                            ImportRowItem(
                                row = row,
                                allGroupNames = existingGroupNames,
                                onRowChange = { updatedRow ->
                                    importRows = importRows.map { if (it.sourceName == row.sourceName && it.sourceGroupName == row.sourceGroupName && it.sourceBookName == row.sourceBookName) updatedRow else it }
                                }
                            )
                        }
                    }

                    // Confirm button
                    if (importRows.isNotEmpty()) {
                        Spacer(Modifier.height(ShirohaSpacing.Sm))
                        ActionPillButton(
                            icon = Icons.Rounded.Save,
                            text = "确认导入 (${importRows.size} 个题库)",
                            primary = true,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(48.dp),
                            fillWidthContent = true,
                            enabled = !isImportBusy,
                            onClick = { startImport() }
                        )
                    }
                }
            }
        }

        // Result dialog
        if (showResultDialog) {
            importSummary?.let { summary ->
                AlertDialog(
                    onDismissRequest = {
                        showResultDialog = false
                        if (summary.failed == 0) {
                            onImportComplete("已导入 ${summary.imported} 个题库，跳过 ${summary.skipped}，失败 ${summary.failed}")
                            onBack()
                        }
                    },
                    title = { Text("批量导入完成") },
                    text = {
                        Column(modifier = Modifier.padding(ShirohaSpacing.Sm), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("成功导入：", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${summary.imported}", fontWeight = FontWeight.SemiBold, color = if (summary.imported > 0) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface)
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("跳过（重名）：", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${summary.skipped}", color = MaterialTheme.colorScheme.onSurface)
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("失败：", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${summary.failed}", fontWeight = FontWeight.SemiBold, color = if (summary.failed > 0) Color(0xFFF44336) else MaterialTheme.colorScheme.onSurface)
                            }
                            if (summary.messages.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("详情：", style = MaterialTheme.typography.labelLarge)
                                LazyColumn(
                                    modifier = Modifier.height(200.dp).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(summary.messages) { msg ->
                                        Text("• $msg", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showResultDialog = false
                            if (summary.failed == 0) {
                                onImportComplete("已导入 ${summary.imported} 个题库，跳过 ${summary.skipped}，失败 ${summary.failed}")
                                onBack()
                            }
                        }) { Text("确定") }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportRowItem(
    row: ImportRow,
    allGroupNames: List<String>,
    onRowChange: (ImportRow) -> Unit
) {
    var groupNameExpanded by remember { mutableStateOf(false) }

    val groupNameOptions = (allGroupNames + listOf("➕ 新建分组")).distinct()
    val groupNameText = remember { mutableStateOf(row.targetGroupName) }
    val bookNameText = remember { mutableStateOf(row.targetBookName) }
    val nameText = remember { mutableStateOf(row.targetName) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(ShirohaRadius.Sm),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, ShirohaColors.LineSoft)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            // Source info (read-only)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(2f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("来源：${row.sourceGroupName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    if (row.sourceBookName.isNotBlank()) {
                        Text("书/章：${row.sourceBookName} / ${row.sourceName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("章节：${row.sourceName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${row.questionCount} 题", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                }
            }

            // Target editable fields
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Target GroupName dropdown
                Box(modifier = Modifier.weight(1f)) {
                    DropdownMenu(
                        expanded = groupNameExpanded,
                        onDismissRequest = { groupNameExpanded = false }
                    ) {
                        groupNameOptions.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt) },
                                onClick = {
                                    if (opt == "➕ 新建分组") {
                                        // For now, just let user type in the field
                                    } else {
                                        groupNameText.value = opt
                                        onRowChange(row.copy(targetGroupName = opt))
                                    }
                                    groupNameExpanded = false
                                }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = groupNameText.value,
                        onValueChange = { groupNameText.value = it; onRowChange(row.copy(targetGroupName = it)) },
                        label = { Text("目标科目") },
                        singleLine = true,
                        trailingIcon = {
                            Icon(
                                imageVector = if (groupNameExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                modifier = androidx.compose.ui.Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        androidx.compose.foundation.gestures.detectTapGestures(
                                            onTap = { groupNameExpanded = !groupNameExpanded }
                                        )
                                    }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Target BookName
                OutlinedTextField(
                    value = bookNameText.value,
                    onValueChange = { bookNameText.value = it; onRowChange(row.copy(targetBookName = it)) },
                    label = { Text("目标书/章") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                // Target Name
                OutlinedTextField(
                    value = nameText.value,
                    onValueChange = { nameText.value = it; onRowChange(row.copy(targetName = it)) },
                    label = { Text("目标章节名") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// Helper functions
private fun queryFileName(context: Context, uri: Uri): String {
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    cursor?.use {
        val index = it.getColumnIndex("_display_name")
        if (index >= 0 && it.moveToFirst()) {
            return it.getString(index) ?: "未命名文件"
        }
    }
    return uri.lastPathSegment ?: "未命名文件"
}

private fun readImportedContent(
    context: Context,
    uri: Uri,
    fileName: String
): QuestionImportAssetExtractor.DecodeResult {
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: return QuestionImportAssetExtractor.DecodeResult.Failure("文件无法读取，请确认文件仍可访问。")
    return QuestionImportAssetExtractor.decodeDetailed(context, bytes, fileName)
}