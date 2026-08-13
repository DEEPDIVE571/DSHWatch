package com.dshwatch.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dshwatch.app.data.FeedLine
import com.dshwatch.app.data.MonitorRepository
import com.dshwatch.app.data.MonitorState
import com.dshwatch.app.data.PendingApproval
import com.dshwatch.app.data.PendingQuestion
import com.dshwatch.app.data.Phase
import com.dshwatch.app.data.SessionView

/** 流程图中的一个步骤。status: completed / in_progress / pending */
private data class FlowStep(val status: String, val title: String)

@Composable
fun DashboardScreen(state: MonitorState, modifier: Modifier = Modifier) {
    val primary = state.runningSessions.firstOrNull() ?: state.allSessions.firstOrNull()
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Header(state)
        if (state.approvals.isNotEmpty()) {
            Text("待授权", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
            state.approvals.forEach { ApprovalBanner(it) }
        }
        if (state.questions.isNotEmpty()) {
            Text("待回答", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
            state.questions.forEach { QuestionBanner(it) }
        }
        if (primary == null) {
            EmptyState()
        } else {
            // 同步率100% 显示条件：本轮已完成（turnDone）或动态流最后一条是本轮完成（重连后仍保持）
            val lastFeed = state.feed.filter { it.sessionId == primary.sessionId }.lastOrNull()
            val showSync = primary.turnDone ||
                lastFeed?.turnEnd == true ||
                (primary.todos.isNotEmpty() && primary.doneTodos == primary.todos.size)
            FlowchartHeader(primary, state.currentTask, showSync)
            Flowchart(primary, state.feed)
            BottomInfo(primary)
            if (state.sessions.size > 1) OtherSessions(state, primary)
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------- 顶部状态 ----------

@Composable
private fun Header(state: MonitorState) {
    val dotColor = when (state.phase) {
        Phase.Connected -> MaterialTheme.colorScheme.primary
        Phase.Connecting -> MaterialTheme.colorScheme.secondary
        Phase.Disconnected -> MaterialTheme.colorScheme.error
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(dotColor, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text("DSH Watch", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        when (state.phase) {
            Phase.Connecting -> Text("连接中…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Phase.Connected -> Text(
                "外部供电",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Phase.Disconnected -> Text("内部供电", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    state.lastError?.let {
        Spacer(Modifier.height(6.dp))
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun EmptyState() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("暂无会话", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "连接后，智能体的工作步骤会以流程图形式显示在这里",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------- 授权 / 提问横幅 ----------

@Composable
private fun ApprovalBanner(p: PendingApproval) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("需要授权：${p.toolName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                p.reason ?: "智能体请求执行需要授权的操作",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row {
                Button(onClick = { MonitorRepository.approve(p.rpcId, p.approvalId, p.sessionId) }) { Text("允许") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = { MonitorRepository.reject(p.rpcId, p.approvalId, p.sessionId) }) { Text("拒绝") }
            }
        }
    }
}

@Composable
private fun QuestionBanner(q: PendingQuestion) {
    var showDialog by remember { mutableStateOf(false) }
    val question = q.questions.firstOrNull()?.question ?: "需要你的回答"
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("DSH 提问", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(question, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            Row {
                Button(onClick = { showDialog = true }) { Text("回答") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = { MonitorRepository.cancelQuestion(q.rpcId) }) { Text("取消") }
            }
        }
    }
    if (showDialog) {
        AnswerDialog(q, onDismiss = { showDialog = false })
    }
}

// ---------- 流程图 ----------

@Composable
private fun FlowchartHeader(s: SessionView, currentTask: Int, showSync: Boolean) {
    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (s.running) {
                    Text("运行中", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(s.updatedAt.relativeTime(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                if (currentTask > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            "Task%03d".format(currentTask),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text("会话 ${s.shortId}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            var detailsExpanded by remember { mutableStateOf(false) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { detailsExpanded = !detailsExpanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    s.goal ?: s.title ?: "工作进度",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    if (detailsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = "展开详情",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (detailsExpanded) {
                Column(Modifier.padding(top = 6.dp, bottom = 4.dp)) {
                    (s.goal ?: s.title)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    }
                    s.cwd?.let {
                        Text("目录：$it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    s.stats?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    s.lastActivity?.let {
                        Text("最近：$it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        // 右侧固定区域：进度圆环（始终显示）+ 同步率，与文字列之间留足间距
        Spacer(Modifier.width(16.dp))
        Box(Modifier.width(72.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val ringProgress = if (s.todos.isNotEmpty()) {
                    s.doneTodos.toFloat() / s.todos.size
                } else if (s.turnDone) {
                    1f
                } else {
                    0f
                }
                CompletionRing(
                    progress = ringProgress,
                    size = 52.dp,
                    stroke = 4.dp
                )
                Spacer(Modifier.height(4.dp))
                val syncVisible by animateFloatAsState(
                    targetValue = if (showSync) 1f else 0f,
                    animationSpec = tween(500),
                    label = "syncRate"
                )
                if (syncVisible > 0f) {
                    Text(
                        "同步率100%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .scale(0.7f + 0.3f * syncVisible)
                            .alpha(syncVisible)
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun Flowchart(s: SessionView, feed: List<FeedLine>) {
    val steps = stepsOf(s, feed)
    val currentIndex = steps.indexOfFirst { it.status == "in_progress" }
        .let { if (it == -1) steps.indexOfFirst { st -> st.status != "completed" } else it }
        .let { if (it == -1) steps.lastIndex else it }

    steps.forEachIndexed { index, step ->
        val isCurrent = index == currentIndex && currentIndex >= 0
        StepNode(step, isLast = index == steps.lastIndex, isCurrent = isCurrent)
    }
}

private fun stepsOf(s: SessionView, feed: List<FeedLine>): List<FlowStep> {
    if (s.todos.isNotEmpty()) {
        return s.todos.map { FlowStep(it.status, it.content) }
    }
    val acts = feed
        .filter { it.sessionId == s.sessionId && it.kind != "approval" && it.kind != "question" }
        .map { it.text }
        .distinct()
        .takeLast(6)
    if (acts.isEmpty()) return listOf(FlowStep("in_progress", "等待处理中…"))
    return acts.mapIndexed { i, t ->
        if (i == acts.size - 1) FlowStep("in_progress", t) else FlowStep("completed", t)
    }
}

@Composable
private fun StepNode(step: FlowStep, isLast: Boolean, isCurrent: Boolean) {
    val (dotColor, titleColor, statusWord) = when (step.status) {
        "completed" -> Triple(
            MaterialTheme.colorScheme.onSurface,
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            "完成"
        )
        "in_progress" -> Triple(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onSurface,
            "进行中"
        )
        else -> Triple(
            MaterialTheme.colorScheme.outline,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "待处理"
        )
    }
    Row(Modifier.height(IntrinsicSize.Min)) {
        // 节点列：圆点 + 连接线
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isCurrent) {
                // 当前步骤：淡蓝光晕 + 高亮圆点
                Box(
                    Modifier
                        .size(26.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(13.dp).background(dotColor, CircleShape))
                }
            } else {
                Box(
                    Modifier
                        .size(12.dp)
                        .padding(2.dp)
                        .background(dotColor, CircleShape)
                )
            }
            if (!isLast) {
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(2.dp)
                        .height(26.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                )
                Spacer(Modifier.height(4.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.padding(top = if (isCurrent) 5.dp else 0.dp)) {
            Text(
                step.title,
                style = if (isCurrent) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (isCurrent) {
                Text(
                    statusWord,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// ---------- 底部信息 ----------

@Composable
private fun BottomInfo(s: SessionView) {
    s.stats?.let {
        Spacer(Modifier.height(20.dp))
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (s.jobs.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            s.jobs.take(4).forEach { j ->
                val color = when (j.status) {
                    "running" -> MaterialTheme.colorScheme.primary
                    "completed" -> MaterialTheme.colorScheme.secondary
                    "failed", "killed" -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(shape = RoundedCornerShape(8.dp), color = color.copy(alpha = 0.12f)) {
                    Text(
                        j.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

// ---------- 其他会话 ----------

@Composable
private fun OtherSessions(state: MonitorState, primary: SessionView) {
    Spacer(Modifier.height(24.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    Spacer(Modifier.height(16.dp))
    Text("其他会话", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(4.dp))
    state.allSessions.filter { it.sessionId != primary.sessionId }.forEach { s ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(if (s.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                s.goal ?: s.title ?: "会话 ${s.shortId}",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(s.updatedAt.relativeTime(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
