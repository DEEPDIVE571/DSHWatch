package com.dshwatch.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dshwatch.app.L10n
import com.dshwatch.app.data.MonitorRepository
import com.dshwatch.app.data.PendingQuestion
import com.dshwatch.app.data.QuestionItem

/** 回答 DSH 提问的对话框：支持单选、多选、无选项时自由文本。 */
@Composable
fun AnswerDialog(q: PendingQuestion, onDismiss: () -> Unit) {
    // 每个问题的选择状态
    val selections = remember(q.rpcId) {
        q.questions.associate { it.id to mutableStateOf<Set<String>>(emptySet()) }
    }
    val customTexts = remember(q.rpcId) {
        q.questions.associate { it.id to mutableStateOf("") }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(L10n.s.dshQuestion) },
        text = {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .height(380.dp)
            ) {
                q.questions.forEach { question ->
                    QuestionBlock(question, selections[question.id]!!, customTexts[question.id]!!)
                    Spacer(Modifier.height(12.dp))
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = {
                    MonitorRepository.cancelQuestion(q.rpcId)
                    onDismiss()
                }) {
                    Text(L10n.s.cancelQuestion)
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = {
                    val answers = q.questions.map { question ->
                        val selected = selections[question.id]!!.value.toList()
                        val custom = customTexts[question.id]!!.value.trim()
                        question.id to (if (custom.isNotEmpty()) listOf(custom) else selected)
                    }
                    MonitorRepository.answerQuestion(q.rpcId, q.sessionId, answers)
                    onDismiss()
                }) {
                    Text(L10n.s.submit)
                }
            }
        }
    )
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
