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
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dshwatch.app.L10n
import com.dshwatch.app.data.FeedLine
import com.dshwatch.app.data.MonitorRepository
import com.dshwatch.app.data.MonitorState
import com.dshwatch.app.data.PendingApproval
import com.dshwatch.app.data.PendingQuestion
import com.dshwatch.app.data.Phase
import com.dshwatch.app.data.SessionView
import kotlinx.coroutines.delay

/** 流程图中的一个步骤。status: completed / in_progress / pending */
private data class FlowStep(val status: String, val title: String)

@Composable
fun DashboardScreen(state: MonitorState, modifier: Modifier = Modifier) {
    val selected = state.selectedSession
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Header(state)
        val s = L10n.s
        if (state.approvals.isNotEmpty()) {
            Text(s.pendingApproval, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
            state.approvals.forEach { ApprovalBanner(it) }
        }
        if (state.questions.isNotEmpty()) {
            Text(s.pendingQuestion, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
            state.questions.forEach { QuestionBanner(it) }
        }
        if (selected == null) {
            EmptyState()
        } else {
            FlowchartHeader(state, selected, state.currentTask)
            Flowchart(selected, state.feed)
            BottomInfo(selected)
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
    var showReset by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(dotColor, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text("DSH Watch", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        when (state.phase) {
            Phase.Connecting -> Text(L10n.s.connecting, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Phase.Connected -> Text(
                L10n.s.extPower,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Phase.Disconnected -> Text(L10n.s.intPower, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // 概览页对话重置入口
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = { showReset = true }) {
            Icon(
                Icons.Filled.RestartAlt,
                contentDescription = L10n.s.reset,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    state.lastError?.let {
        Spacer(Modifier.height(6.dp))
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text(L10n.s.resetTitle) },
            text = { Text(L10n.s.resetBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReset = false
                        MonitorRepository.resetState()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(L10n.s.resetConfirm) }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) { Text(L10n.s.cancel) }
            }
        )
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
        Text(L10n.s.emptySessions, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            L10n.s.emptySessionsHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------- 授权 / 提问横幅 ----------

@Composable
private fun ApprovalBanner(p: PendingApproval) {
    // 懒人模式：5s 倒计时显示
    var secondsLeft by remember(p.approvalId) { mutableStateOf(0) }
    if (p.autoApproveAt != null) {
        LaunchedEffect(p.autoApproveAt) {
            while (true) {
                val left = ((p.autoApproveAt - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
                secondsLeft = left.toInt()
                if (left <= 0) break
                delay(500)
            }
        }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("${L10n.s.approvalNeeded}${p.toolName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                p.reason ?: L10n.s.approvalReason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (p.autoApproveAt != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "${secondsLeft}${L10n.s.autoApproveCountdown}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
            Row {
                Button(onClick = { MonitorRepository.approve(p.rpcId, p.approvalId, p.sessionId) }) { Text(L10n.s.allow) }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = { MonitorRepository.reject(p.rpcId, p.approvalId, p.sessionId) }) { Text(L10n.s.reject) }
            }
        }
    }
}

@Composable
private fun QuestionBanner(q: PendingQuestion) {
    var showDialog by remember { mutableStateOf(false) }
    val question = q.questions.firstOrNull()?.question ?: L10n.s.pendingQuestion
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(L10n.s.dshQuestion, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(question, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            Row {
                Button(onClick = { showDialog = true }) { Text(L10n.s.answer) }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = { MonitorRepository.cancelQuestion(q.rpcId) }) { Text(L10n.s.cancel) }
            }
        }
    }
    if (showDialog) {
        AnswerDialog(q, onDismiss = { showDialog = false })
    }
}

// ---------- 流程图 ----------

@Composable
private fun FlowchartHeader(state: MonitorState, s: SessionView, currentTask: Int) {
    Spacer(Modifier.height(16.dp))
    Column {
        // 元信息行（全宽）
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (s.running) {
                Text(L10n.s.running, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
            Text("${L10n.s.session} ${s.shortId}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(6.dp))
        // 标题行 + 圆环：圆环中轴与标题中轴对齐，不随展开移动
        var detailsExpanded by remember { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable { detailsExpanded = !detailsExpanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    s.goal ?: s.title ?: L10n.s.workProgress,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (state.childrenOf(s.sessionId).any { it.running }) {
                    Spacer(Modifier.width(6.dp))
                    SubAgentBadge()
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    if (detailsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = L10n.s.details,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            // 圆环（放大 60dp，与标题中轴对齐，固定位置）
            Box(Modifier.width(80.dp), contentAlignment = Alignment.Center) {
                val ringProgress = if (s.todos.isNotEmpty()) {
                    s.doneTodos.toFloat() / s.todos.size
                } else if (s.turnDone) {
                    1f
                } else {
                    0f
                }
                CompletionRing(
                    progress = ringProgress,
                    size = 60.dp,
                    stroke = 4.dp,
                    showPercent = true,
                    // 有任务步骤时：每步完成快速跳动（实时跟随步骤）；无步骤时：整圈慢速填充
                    durationMs = if (s.todos.isNotEmpty()) 400 else 2200
                )
            }
        }
        // 副标题：其他主会话（仅实时在线状态，点击切换聚焦）
        val others = state.mainSessions.filter { it.sessionId != s.sessionId }
        if (others.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
        }
        if (others.size == 1) {
            OtherSessionSubtitle(others[0]) { MonitorRepository.selectSession(others[0].sessionId) }
        } else if (others.size >= 2) {
            var othersExpanded by remember { mutableStateOf(false) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { othersExpanded = !othersExpanded }
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${L10n.s.otherSessions} (${others.size})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    if (othersExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (othersExpanded) "收起" else "展开",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.weight(1f))
            }
            if (othersExpanded) {
                others.forEach { other ->
                    OtherSessionSubtitle(other) { MonitorRepository.selectSession(other.sessionId) }
                }
            }
        }
        // 二级菜单式展开详情（在标题下方展开，不影响上方布局与圆环位置）
        if (detailsExpanded) {
            Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                (s.goal ?: s.title)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 6, overflow = TextOverflow.Ellipsis)
                }
                s.cwd?.let {
                    Text("${L10n.s.path}：$it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                s.stats?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
                s.lastActivity?.let {
                    Text("${L10n.s.latest}：$it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
    if (acts.isEmpty()) return listOf(FlowStep("in_progress", L10n.s.waiting))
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

// ---------- 子代理徽标 / 其他会话副标题 ----------

/** 大标题后的「子代理」圆角矩形徽标：字号小、颜色淡，仅作存在提示，不可切换。 */
@Composable
private fun SubAgentBadge() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
    ) {
        Text(
            L10n.s.subAgent,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/** 其他主会话副标题：字号小、颜色淡，仅显示在线状态，点击切换聚焦。 */
@Composable
private fun OtherSessionSubtitle(session: SessionView, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(if (session.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            session.goal ?: session.title ?: "${L10n.s.session} ${session.shortId}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            if (session.running) L10n.s.online else L10n.s.offline,
            style = MaterialTheme.typography.labelSmall,
            color = if (session.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
