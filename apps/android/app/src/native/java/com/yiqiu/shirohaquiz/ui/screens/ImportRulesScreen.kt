package com.yiqiu.shirohaquiz.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yiqiu.shirohaquiz.R

@Composable
fun ImportRulesScreen(onBack: () -> Unit) {
    var showBrief by remember { mutableStateOf(true) }

    val context = LocalContext.current

    val briefText by remember {
        try {
            context.assets.open("import_rules/rules_brief.md").bufferedReader().readText()
        } catch (e: Exception) {
            "规则文件未找到，请检查 assets/import_rules/ 目录"
        }
    }

    val fullText by remember {
        try {
            context.assets.open("import_rules/rules_full.md").bufferedReader().readText()
        } catch (e: Exception) {
            "规则文件未找到，请检查 assets/import_rules/ 目录"
        }
    }

    TopAppBar(
        title = { Text("题目导入规则", style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            TextButton(
                onClick = onBack,
                modifier = Modifier.padding(4.dp)
            ) {
                Text("返回", style = MaterialTheme.typography.bodySmall)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
    )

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

    val currentText = if (showBrief) briefText else fullText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = currentText,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 14.sp,
            maxLines = Int.MAX_VALUE,
            overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
            selectionContainer = true,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.End
    ) {
        Button(
            onClick = { },
            modifier = Modifier.padding(4.dp)
        ) {
            Text("复制")
        }
        Button(
            onClick = { },
            modifier = Modifier.padding(4.dp)
        ) {
            Text("导出 .md")
        }
    }
}
