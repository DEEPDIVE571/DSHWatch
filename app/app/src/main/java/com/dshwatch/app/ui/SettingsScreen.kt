package com.dshwatch.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.dshwatch.app.data.DshClient
import com.dshwatch.app.data.MonitorRepository
import com.dshwatch.app.data.Prefs
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val scope = rememberCoroutineScope()

    var serverUrl by rememberSaveable { mutableStateOf(prefs.serverUrl) }
    var token by rememberSaveable { mutableStateOf(prefs.token) }
    var showToken by rememberSaveable { mutableStateOf(false) }

    var monitoring by rememberSaveable { mutableStateOf(prefs.monitoringEnabled) }
    var autostart by rememberSaveable { mutableStateOf(prefs.autostart) }
    var notifyApproval by rememberSaveable { mutableStateOf(prefs.notifyApproval) }
    var notifyQuestion by rememberSaveable { mutableStateOf(prefs.notifyQuestion) }
    var notifyJobs by rememberSaveable { mutableStateOf(prefs.notifyJobs) }
    var notifyText by rememberSaveable { mutableStateOf(prefs.notifyText) }
    var notifyTextSaved by remember { mutableStateOf(false) }

    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("连接设置", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = serverUrl,
            onValueChange = { serverUrl = it },
            label = { Text("服务器地址") },
            placeholder = { Text("http://192.168.1.100:3081") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "PC 上 dsh-lan-bridge 输出的局域网地址，形如 http://192.168.x.x:3081",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            label = { Text("访问令牌 (X-Dsh-Lan-Token)") },
            singleLine = true,
            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = showToken, onCheckedChange = { showToken = it })
            Spacer(Modifier.width(8.dp))
            Text("显示令牌", style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(12.dp))
        Row {
            Button(onClick = {
                testing = true
                testResult = null
                scope.launch {
                    val c = DshClient(normalizeUrl(serverUrl), token)
                    val d = c.unary("host.describe")
                    testResult = if (d != null) {
                        val model = d.optString("model").ifEmpty { "未知模型" }
                        "连接成功 · DSH ${d.optString("version")} · $model"
                    } else {
                        "连接失败：请检查地址、桥接器与令牌"
                    }
                    testing = false
                }
            }, enabled = !testing && serverUrl.isNotBlank()) {
                if (testing) {
                    CircularProgressIndicator(Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("测试连接")
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                prefs.serverUrl = serverUrl
                prefs.token = token
                prefs.monitoringEnabled = monitoring
                prefs.autostart = autostart
                prefs.notifyApproval = notifyApproval
                prefs.notifyQuestion = notifyQuestion
                prefs.notifyJobs = notifyJobs
                prefs.notifyText = notifyText
                MonitorRepository.reconnect(prefs.serverUrl, prefs.token)
            }) {
                Text("保存并重连")
            }
        }
        testResult?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }

        Spacer(Modifier.height(16.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(12.dp)) {
                SettingSwitch("后台监控", "保持前台服务连接，接收授权与进度通知", monitoring) { monitoring = it }
                SettingSwitch("开机自启动", "重启手机后自动开始监控（部分厂商需额外授权）", autostart) { autostart = it }
                SettingSwitch("授权通知", "需要新一轮授权时推送高优先级通知", notifyApproval) { notifyApproval = it }
                SettingSwitch("提问通知", "智能体提问时推送通知", notifyQuestion) { notifyQuestion = it }
                SettingSwitch("任务完成通知", "每轮处理完成时推送 TaskNNN 通知", notifyJobs) { notifyJobs = it }
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = notifyText,
            onValueChange = {
                notifyText = it
                notifyTextSaved = false
            },
            label = { Text("任务完成通知文本") },
            supportingText = { Text("替换默认的「${com.dshwatch.app.data.Prefs.DEFAULT_NOTIFY_TEXT}」，留空恢复默认") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                prefs.notifyText = notifyText
                notifyTextSaved = true
            }) {
                Text("保存通知文本")
            }
            if (notifyTextSaved) {
                Spacer(Modifier.width(10.dp))
                Text("✓ 已保存", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(Modifier.height(16.dp))
        val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
        val ignoringBattery = pm.isIgnoringBatteryOptimizations(context.packageName)
        OutlinedButton(
            onClick = {
                if (Build.VERSION.SDK_INT >= 23) {
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(intent)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (ignoringBattery) "电池优化：已豁免" else "请求忽略电池优化（提升后台存活率）")
        }
        Text(
            "说明：Android 会按内存压力回收后台应用。本应用使用前台服务 + 常驻通知对抗回收；" +
                "小米/华为/OPPO/vivo 等厂商还需在系统设置里允许自启动与后台运行，详见 README。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )

        Spacer(Modifier.height(16.dp))
        ResetStateButton()
        Spacer(Modifier.height(24.dp))
        AboutCard(context)
        Spacer(Modifier.height(24.dp))
    }
}

/** 重置状态与概览：点击后二次确认。 */
@Composable
private fun ResetStateButton() {
    var showConfirm by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { showConfirm = true },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
    ) {
        Text("重置状态与概览")
    }
    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("重置状态与概览？") },
            text = {
                Text("将清除当前会话列表、动态记录和当日任务计数（Task 编号回到 001），然后重新拉取数据。连接配置不受影响。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        MonitorRepository.resetState()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确认重置")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("取消") }
            }
        )
    }
}

/** 关于：MAGI / 第三新东京市 指导开发（英文）。 */
@Composable
private fun AboutCard(context: android.content.Context) {
    val version = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp)) {
            Text("About", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("DSH Watch v$version", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Developed under MAGI supervision at NERV Headquarters, Tokyo-3 (第三新東京市).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "GitHub: github.com/DEEPDIVE571",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/DEEPDIVE571"))
                        )
                    } catch (_: Exception) {}
                }
            )
        }
    }
}

@Composable
private fun SettingSwitch(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun normalizeUrl(raw: String): String {
    var u = raw.trim()
    if (u.isEmpty()) return u
    if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://$u"
    return u.trimEnd('/')
}
