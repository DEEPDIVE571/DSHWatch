package com.dshwatch.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dshwatch.app.data.FeedLine
import com.dshwatch.app.data.MonitorState

/** 分类定义：标题、图标、匹配的 kind。 */
private class FeedGroup(val title: String, val icon: ImageVector, val kind: String)

private val GROUPS = listOf(
    FeedGroup("报错", Icons.Filled.ErrorOutline, "error"),
    FeedGroup("消息", Icons.Filled.Message, "message"),
    FeedGroup("工具调用", Icons.Filled.Build, "tool"),
    FeedGroup("事件", Icons.Filled.Event, "event"),
    FeedGroup("任务", Icons.Filled.CheckCircle, "todo"),
    FeedGroup("授权", Icons.Filled.Notifications, "approval"),
    FeedGroup("提问", Icons.Filled.QuestionAnswer, "question"),
    FeedGroup("系统", Icons.Filled.Info, "system")
)

@Composable
@androidx.compose.runtime.ReadOnlyComposable
private fun kindColor(kind: String): Color = when (kind) {
    "error" -> MaterialTheme.colorScheme.error
    "approval" -> MaterialTheme.colorScheme.error
    "question" -> MaterialTheme.colorScheme.secondary
    "tool" -> MaterialTheme.colorScheme.primary
    "message" -> MaterialTheme.colorScheme.onSurface
    "todo" -> MaterialTheme.colorScheme.secondary
    "system" -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun kindLabel(kind: String): String = when (kind) {
    "error" -> "报错"
    "approval" -> "授权"
    "question" -> "提问"
    "tool" -> "工具"
    "message" -> "消息"
    "todo" -> "任务"
    "system" -> "系统"
    else -> "事件"
}

@Composable
fun FeedScreen(state: MonitorState, modifier: Modifier = Modifier) {
    if (state.feed.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("暂无动态", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "连接后，会话事件（工具调用、消息、任务更新、授权请求）会实时显示在这里",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        return
    }

    // 最新 3 条单独置顶；其余按类型分组
    val latest = state.feed.takeLast(3).asReversed()
    val history = state.feed.dropLast(3)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        item {
            Text("最新动态", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(8.dp))
        }
        itemsIndexed(latest, key = { i, _ -> "latest-$i" }) { _, line ->
            LatestCard(line)
            Spacer(Modifier.size(6.dp))
        }

        item {
            Spacer(Modifier.size(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(Modifier.size(16.dp))
            Text("历史动态", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "按类型分组，点击分组展开查看",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.size(8.dp))
        }

        GROUPS.forEach { group ->
            val items = history.filter { it.kind == group.kind }
            if (items.isNotEmpty()) {
                item(key = group.kind) { HistoryGroup(group, items) }
            }
        }
    }
}

/** 最新动态卡片：新→旧，带类型色标，本轮完成显示对号。 */
@Composable
private fun LatestCard(line: FeedLine) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (line.turnEnd) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (line.turnEnd) {
                AutoFillCheckRing(size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "本轮处理完成",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(kindColor(line.kind), CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    line.text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.width(8.dp))
            FeedTrailing(line)
        }
    }
}

/** 右侧固定宽度、右对齐的"标签 + 时间"两行栏（保证所有行对齐）。 */
@Composable
private fun FeedTrailing(line: FeedLine) {
    Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(88.dp)) {
        Text(
            if (line.turnEnd) "同步率100%" else kindLabel(line.kind),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (line.turnEnd) FontWeight.Bold else FontWeight.Normal,
            color = if (line.turnEnd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            line.at.clockTime(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/** 一个分类分组：标题 + 数量徽标 + 展开箭头；展开后显示该分类下的动态（新→旧）。 */
@Composable
private fun HistoryGroup(group: FeedGroup, items: List<FeedLine>) {
    var expanded by remember(group.kind) { mutableStateOf(false) }
    Column(Modifier.padding(bottom = 8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                group.icon,
                contentDescription = group.title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(group.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    "${items.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        if (expanded) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 4.dp, end = 4.dp)
            ) {
                items.asReversed().take(40).forEach { line ->
                    HistoryItem(line)
                }
            }
        }
    }
}

/** 分组内的一条动态。 */
@Composable
private fun HistoryItem(line: FeedLine) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (line.turnEnd) {
            AutoFillCheckRing(size = 16.dp, stroke = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                "本轮完成",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        } else {
            Box(
                Modifier
                    .size(6.dp)
                    .background(kindColor(line.kind), CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                line.text,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.width(8.dp))
        FeedTrailing(line)
    }
}
