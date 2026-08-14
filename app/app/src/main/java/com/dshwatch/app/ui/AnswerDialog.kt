package com.dshwatch.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dshwatch.app.L10n
import com.dshwatch.app.data.MonitorRepository
import com.dshwatch.app.data.PendingQuestion
import com.dshwatch.app.data.QuestionItem

/**
 * 回答 DSH 提问的对话框：支持单选、多选、无选项时自由文本。
 *
 * 采用「一题一页」的翻页形式，底部显示 "1/2" 页码指示：
 * - 每次只展示一道题，通过「上一页/下一页」切换；
 * - 当前题的选项区在有界高度内可滚动（防止单题选项过多时溢出）；
 * - 最后一页显示「提交」，汇总所有题的回答一次性发回 DSH。
 *
 * 不再使用 [androidx.compose.material3.AlertDialog]（其内部自带滚动，嵌套会手势冲突）。
 */
@Composable
fun AnswerDialog(q: PendingQuestion, onDismiss: () -> Unit) {
    if (q.questions.isEmpty()) return

    // 每道题的选择状态（跨翻页保留）
    val selections = remember(q.rpcId) {
        q.questions.associate { it.id to mutableStateOf<Set<String>>(emptySet()) }
    }
    val customTexts = remember(q.rpcId) {
        q.questions.associate { it.id to mutableStateOf("") }
    }
    var page by remember(q.rpcId) { mutableIntStateOf(0) }

    val total = q.questions.size
    val question = q.questions[page]

    // 对话框最高不超过屏幕高度的 82%，保证当前页选项区始终有界
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.82f).dp

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxDialogHeight)
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(
                    L10n.s.dshQuestion,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))

                // 当前题内容区：内容短时收缩，内容长时在剩余空间内滚动
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    QuestionBlock(question, selections[question.id]!!, customTexts[question.id]!!)
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${page + 1} / $total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        MonitorRepository.cancelQuestion(q.rpcId)
                        onDismiss()
                    }) {
                        Text(L10n.s.cancelQuestion)
                    }
                    if (page > 0) {
                        TextButton(onClick = { page -= 1 }) {
                            Text(L10n.s.previous)
                        }
                    }
                    if (page < total - 1) {
                        TextButton(onClick = { page += 1 }) {
                            Text(L10n.s.next)
                        }
                    } else {
                        TextButton(onClick = {
                            val answers = q.questions.map { it0 ->
                                val selected = selections[it0.id]!!.value.toList()
                                val custom = customTexts[it0.id]!!.value.trim()
                                it0.id to (if (custom.isNotEmpty()) listOf(custom) else selected)
                            }
                            MonitorRepository.answerQuestion(q.rpcId, q.sessionId, answers)
                            onDismiss()
                        }) {
                            Text(L10n.s.submit)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionBlock(question: QuestionItem, selected: MutableState<Set<String>>, custom: MutableState<String>) {
    Column {
        question.header?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
        Text(question.question, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        question.detail?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        if (question.options.isEmpty()) {
            OutlinedTextField(
                value = custom.value,
                onValueChange = { custom.value = it },
                placeholder = { Text(L10n.s.inputAnswer) },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            question.options.forEach { option ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    if (question.multiSelect) {
                        Checkbox(
                            checked = option.label in selected.value,
                            onCheckedChange = { checked ->
                                selected.value = if (checked) {
                                    selected.value + option.label
                                } else {
                                    selected.value - option.label
                                }
                            }
                        )
                    } else {
                        RadioButton(
                            selected = option.label in selected.value,
                            onClick = { selected.value = setOf(option.label) }
                        )
                    }
                    Column {
                        Text(option.label, style = MaterialTheme.typography.bodyMedium)
                        option.description?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
