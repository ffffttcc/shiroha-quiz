package com.yiqiu.shirohaquiz.ui.screens

import androidx.activity.compose.backpressedinline
import androidx.activity.compose.onBackPressed
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiqiu.shirohaquiz.R
import com.yiqiu.shirohaquiz.state.QuizBank
import com.yiqiu.shirohaquiz.state.QuizRepository

@Composable
fun BatchImportScreen(
    onBack: () -> Unit,
    onImportComplete: (imported: Int, skipped: Int, failed: Int) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = QuizRepository.getInstance(context)
    var selectedGroup by remember { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf("") }
    var selectedChapter by remember { mutableStateOf("") }
    var importStatus by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "批量导入题库",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Group selector
            OutlinedTextField(
                value = selectedGroup,
                onValueChange = { selectedGroup = it },
                label = { Text("科目") },
                modifier = Modifier.fillMaxWidth(1f)
            )
            // Book selector
            OutlinedTextField(
                value = selectedBook,
                onValueChange = { selectedBook = it },
                label = { Text("书") },
                modifier = Modifier.fillMaxWidth(1f)
            )
            // Chapter selector
            OutlinedTextField(
                value = selectedChapter,
                onValueChange = { selectedChapter = it },
                label = { Text("章节") },
                modifier = Modifier.fillMaxWidth(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = importStatus,
            onValueChange = { importStatus = it },
            label = { Text("状态") },
            modifier = Modifier.fillMaxWidth(),
            readOnly = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = "",
            onValueChange = {},
            label = { Text("备注") },
            modifier = Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Number,
            isError = importStatus != "完成",
            supportingText = {
                if (importStatus != "完成") {
                    Text(importStatus, style = MaterialTheme.typography.bodySmall)
                }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextButton(
            onClick = {
                // Basic validation
                if (selectedGroup.isNotBlank() && selectedBook.isNotBlank() && selectedChapter.isNotBlank()) {
                    importStatus = "正在导入..."
                    // Call the repository batch import
                    repository.importBanksBatch(
                        listOf(QuizRepository.BankImportRequest(
                            groupName = selectedGroup,
                            bookName = selectedBook,
                            name = selectedChapter,
                            questions = emptyList()
                        ))
                    }
                    importStatus = "完成"
                }
            }
        ) {
            Text("开始导入")
                .modifier(Modifier.padding(8.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextButton(
            onClick = onBack,
            modifier = Modifier.padding(8.dp)
        ) {
            Text("返回")
        }
    }
}
