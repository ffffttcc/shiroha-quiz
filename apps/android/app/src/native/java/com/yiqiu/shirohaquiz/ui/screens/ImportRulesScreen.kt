package com.yiqiu.shirohaquiz.ui.screens

import androidx.activity.compose.backpressedinline
import androidx.activity.compose.onBackPressed
import androidx.compose.foundation.Button
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.appBarStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SoftKeyboardController
import androidx.compose.ui.text.style.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.pt
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.yiqiu.shirohaquiz.R

@Composable
fun ImportRulesScreen(onBack: () -> Unit) {
    var expanded by remember(true) { mutableStateOf(true) }

    var showBrief by remember(true) { mutableStateOf(true) }

    val context = LocalContext.current

    // 加载 md 内容，只有第一次加载
    val briefText by remember {
        withContext(context.coroutineContext) {
            try {
                context.assets.open("import_rules/rules_brief.md").bufferedReader().readText()
            } catch (e: Exception) {
                "规则文件未找到，请检查 assets/import_rules/ 目录"
            }
        }
    }

    val fullText by remember {
        withContext(context.coroutineContext) {
            try {
                context.assets.open("import_rules/rules_full.md").bufferedReader().readText()
            } catch (e: Exception) {
                "规则文件未找到，请检查 assets/import_rules/ 目录"
            }
        }
    }

    // 顶部栏
    TopAppBar(
        title = { Text("题目导入规则", style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            Button(
                onClick = onBack,
                contentDescription = "返回",
                modifier = Modifier.padding(4.dp)
            ) {
                Text("返回", style = MaterialTheme.typography.bodySmall)
            }
        },
        colors = AppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
    )

    // 切换按钮行
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            selected = showBrief,
            onClick = { showBrief = true },
            modifier = Modifier.padding(4.dp)
        ) {
            Text("精炼版")
        }
        Button(
            selected = !showBrief,
            onClick = { showBrief = false },
            modifier = Modifier.padding(4.dp)
        ) {
            Text("完整版")
        }
    }

    // 正文区域
    val currentText = if (showBrief) briefText else fullText

    ScrollableColumn(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(weight = 1f)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        scrollState = rememberScrollState()
    ) {
        Text(
            text = currentText,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 14.sp,
            maxLines = Int.MAX_VALUE,
            overflow = TextOverflow.Visible,
            selectionContainer = true,
        )
    }

    // 底部按钮
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.End
    ) {
        Button(
            onClick = { LocalClipboardManager.current.setText(AnnotatedString(currentText)) },
            modifier = Modifier.padding(4.dp)
        ) {
            Text("复制")
        }
        Button(
            onClick = withLocalContext(
                activityOrNull
            )?.let { activity ->
                activity?.let {
                    val launcher = rememberLauncherForActivityResult(
                        ActivityResultContracts.CreateDocument("text/markdown")
                    )
                    launcher.launch {
                        outputUri ->
                        outputUri?.let { uri ->
                            outputUri
                                ?.let { file ->
                                    context.contentResolver
                                        .openOutputStream(uri)
                                        ?.use { it.write(currentText.toByteArray()) }
                                }
                            context.onActivityResult(
                                launcher.contractResultCode,
                                launcher.resultData
                            )
                        }
                    } ?: Unit
                ) {
                    Text("导出 .md")
                }
    }
}
