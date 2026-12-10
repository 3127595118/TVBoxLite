package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.Cloud
import com.afuse.tvboxlite.data.VipState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MineScreen(
    vip: VipState,
    onVipChange: (VipState) -> Unit,
    onOpenSettings: () -> Unit
) {
    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var msgOk by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    Column(
        Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState())
    ) {
        // VIP 卡
        Column(
            Modifier.fillMaxWidth().padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (vip.vip)
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Pri, Pri2)
                        )
                    else
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Card, Card2)
                        )
                )
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (vip.vip) "👑" else "👤", fontSize = 26.sp
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (vip.vip) "VIP 会员" else "普通用户",
                        color = androidx.compose.ui.graphics.Color.White,
                        fontSize = 17.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (vip.vip) "有效期至 ${fmt.format(Date(vip.expire))} · 剩 ${vip.daysLeft} 天"
                        else "开通后解锁全源搜索、多配置管理",
                        color = androidx.compose.ui.graphics.Color(0xCCFFFFFF),
                        fontSize = 11.5.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Divider(color = androidx.compose.ui.graphics.Color(0x33FFFFFF))
            Spacer(Modifier.height(12.dp))

            Text(
                if (vip.vip) "权益已激活" else "输入卡密开通",
                color = androidx.compose.ui.graphics.Color.White,
                fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = key, onValueChange = { key = it.uppercase() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("VK-XXXXXXXXXXXX", color = Dim, fontSize = 12.sp) },
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = Ink),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = androidx.compose.ui.graphics.Color.White,
                    unfocusedBorderColor = androidx.compose.ui.graphics.Color(0x66FFFFFF),
                    cursorColor = androidx.compose.ui.graphics.Color.White
                )
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (key.isBlank()) return@Button
                    busy = true; msg = null
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { Cloud.redeem(key) }
                        r.onSuccess {
                            onVipChange(it)
                            msgOk = true
                            msg = "开通成功，有效期 ${it.daysLeft} 天"
                            key = ""
                        }.onFailure {
                            msgOk = false
                            msg = it.message ?: "兑换失败"
                        }
                        busy = false
                    }
                },
                enabled = !busy && key.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (vip.vip) androidx.compose.ui.graphics.Color(0x33FFFFFF)
                    else androidx.compose.ui.graphics.Color.White
                )
            ) {
                if (busy) CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = if (vip.vip) androidx.compose.ui.graphics.Color.White else Pri,
                    strokeWidth = 2.dp
                )
                else Text(
                    if (vip.vip) "续费 / 换卡密" else "立即开通",
                    color = if (vip.vip) androidx.compose.ui.graphics.Color.White else Pri,
                    fontWeight = FontWeight.Bold, fontSize = 13.5.sp
                )
            }
            msg?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = if (msgOk) androidx.compose.ui.graphics.Color(0xFF88FFAA)
                    else androidx.compose.ui.graphics.Color(0xFFFFAAAA), fontSize = 11.5.sp)
            }
        }

        // 权益说明
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(13.dp)).background(Card).padding(15.dp)
        ) {
            Text("VIP 权益", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp))
            listOf(
                "✓ 全源同时搜索" to true,
                "✓ 无限配置管理" to true,
                "✓ 收藏与记录云同步" to true,
                "✓ 优先线路解析" to true
            ).forEach { (t, _) ->
                Text(t, color = Dim, fontSize = 12.sp, lineHeight = 20.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "未开通也可正常使用：单源搜索、1 个配置、本地收藏",
                color = Dim, fontSize = 10.5.sp, lineHeight = 16.sp
            )
        }

        Spacer(Modifier.height(12.dp))
        MenuRow("设置", Icons.Default.Settings, onOpenSettings)
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun MenuRow(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp)).background(Card)
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Pri, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(11.dp))
        Text(title, color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text("›", color = Dim, fontSize = 18.sp)
    }
}
