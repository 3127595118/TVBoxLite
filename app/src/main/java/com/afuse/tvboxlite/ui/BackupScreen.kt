package com.afuse.tvboxlite.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.Backup

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(true) }

    // 选择导入文件
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text.isNullOrBlank()) {
                ok = false; msg = "文件为空"; return@rememberLauncherForActivityResult
            }
            val n = Backup.import(ctx, text).getOrThrow()
            ok = true; msg = "已恢复 $n 项数据"
        } catch (e: Exception) {
            ok = false; msg = "恢复失败：${e.message}"
        }
    }

    // 选择导出位置
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val json = Backup.export(ctx)
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            ok = true; msg = "已导出到 ${uri.lastPathSegment ?: "文件"}"
        } catch (e: Exception) {
            ok = false; msg = "导出失败：${e.message}"
        }
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text("备份与恢复", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Ink) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surf)
            )
        }
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                "把所有配置、收藏、观看记录、播放进度和偏好打包成一个 JSON 文件。",
                color = Dim, fontSize = 12.sp, lineHeight = 18.sp
            )
            Spacer(Modifier.height(18.dp))

            BigButton("📤", "导出备份", "保存到手机任意位置", Pri) {
                exportLauncher.launch("tvbox-lite-backup-${System.currentTimeMillis() / 1000}.json")
            }
            Spacer(Modifier.height(12.dp))
            BigButton("📥", "恢复备份", "从备份文件恢复全部数据", Card2) {
                importLauncher.launch("application/json")
            }

            msg?.let {
                Spacer(Modifier.height(16.dp))
                Text(
                    it,
                    color = if (ok) Ok else Err,
                    fontSize = 12.5.sp,
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (ok) Ok.copy(alpha = 0.1f) else Err.copy(alpha = 0.1f))
                        .padding(13.dp)
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "提示：恢复会覆盖当前所有数据，请先导出一份备份。",
                color = Warn, fontSize = 11.sp, lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun BigButton(emoji: String, title: String, sub: String, bg: androidx.compose.ui.graphics.Color,
                      onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg)
            .clickable { onClick() }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 26.sp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = androidx.compose.ui.graphics.Color.White,
                fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(sub, color = androidx.compose.ui.graphics.Color(0xCCFFFFFF), fontSize = 11.5.sp)
        }
    }
}
