package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Article
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.Store
import com.afuse.tvboxlite.data.UpdateInfo

@Composable
fun MineScreen(
    update: UpdateInfo?,
    onCheckUpdate: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenBackup: () -> Unit,
    progressCount: Int,
    favCount: Int,
    cfgCount: Int
) {
    Column(
        Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState())
    ) {
        // 头部卡片
        GalaxyCard(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            radius = 22.dp,
            colors = listOf(Color.White.copy(alpha = 0.35f), Pri2.copy(alpha = 0.35f)),
            fill = Pri,
            glow = true
        ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📺", fontSize = 28.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("TVBox Lite", color = androidx.compose.ui.graphics.Color.White,
                        fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(3.dp))
                    Text("v${com.afuse.tvboxlite.BuildConfig.VERSION_NAME} · 全部功能免费",
                        color = androidx.compose.ui.graphics.Color(0xCCFFFFFF), fontSize = 11.5.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row {
                StatItem("配置", cfgCount.toString(), Modifier.weight(1f))
                StatItem("收藏", favCount.toString(), Modifier.weight(1f))
                StatItem("在追", progressCount.toString(), Modifier.weight(1f))
            }
        }
        }

        // 更新提示
        update?.let { u ->
            if (u.hasUpdate) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Warn.copy(alpha = 0.15f))
                        .clickable { onCheckUpdate() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🎉", fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("发现新版本 ${u.latest}", color = Warn, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold)
                        Text("当前 ${u.current} · 点击查看", color = Dim, fontSize = 10.5.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        MenuRow("设置", "播放器、界面、配置", Icons.Default.Settings, onOpenSettings)
        MenuRow("检查更新", update?.let { if (it.hasUpdate) "有新版本" else "已是最新" } ?: "点击检查",
            Icons.Default.Refresh, onCheckUpdate)
        MenuRow("备份与恢复", "导出或导入全部数据", Icons.Default.Storage, onOpenBackup)
        MenuRow("运行日志", "查看错误与警告", Icons.Default.Article, onOpenLogs)
        MenuRow("关于", "开源信息与致谢", Icons.Default.Info, onOpenAbout)

        Spacer(Modifier.height(28.dp))
        Text(
            "本应用不含任何广告、追踪或数据收集\n所有配置与记录仅存本机",
            color = Dim, fontSize = 10.5.sp, lineHeight = 16.sp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = androidx.compose.ui.graphics.Color.White,
            fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = androidx.compose.ui.graphics.Color(0xBBFFFFFF), fontSize = 10.5.sp)
    }
}

@Composable
private fun MenuRow(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
                    onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Card)
            .pressable(scaleDown = 0.98f, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Pri, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(sub, color = Dim, fontSize = 10.5.sp)
        }
        Text("›", color = Dim, fontSize = 18.sp)
    }
}
