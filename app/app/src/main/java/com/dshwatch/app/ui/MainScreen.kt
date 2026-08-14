package com.dshwatch.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dshwatch.app.L10n
import com.dshwatch.app.data.MonitorRepository

private enum class Tab(val icon: ImageVector) {
    Dashboard(Icons.Filled.Dashboard),
    Feed(Icons.Filled.List),
    Settings(Icons.Filled.Settings)
}

@Composable
fun MainScreen() {
    val state by MonitorRepository.state.collectAsState()
    val s = L10n.s
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = Tab.entries

    Scaffold(
        floatingActionButton = {
            // 主页悬浮刷新按钮：轻量重新拉取会话列表（不重连、不拉历史）
            if (tabs[tab] == Tab.Dashboard) {
                FloatingActionButton(onClick = { MonitorRepository.refresh() }) {
                    if (state.refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = s.tabOverview)
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, t ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = {
                            Text(
                                when (t) {
                                    Tab.Dashboard -> s.tabOverview
                                    Tab.Feed -> s.tabFeed
                                    Tab.Settings -> s.tabSettings
                                }
                            )
                        }
                    )
                }
            }
        }
    ) { padding ->
        when (tabs[tab]) {
            Tab.Dashboard -> DashboardScreen(state, Modifier.padding(padding))
            Tab.Feed -> FeedScreen(state, Modifier.padding(padding))
            Tab.Settings -> SettingsScreen(Modifier.padding(padding))
        }
    }
}
