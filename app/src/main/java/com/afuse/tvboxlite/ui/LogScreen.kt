package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.LogBook

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(onBack: () -> Unit) {
    var logs by remember { mutableStateOf(LogBook.all()) }
    var filter by remember { mutableIntStateOf(0) } // 0=全部 1=仅错误 2=仅警告

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text("运行日志", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Ink) }
                },
                actions = {
                    IconButton(onClick = { LogBook.clear(); logs = LogBook.all() }) {
                        Icon(Icons.Default.Delete, "清空", tint = Err)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surf)
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("全部", "错误", "警告").forEachIndexed { i, n ->
                    FilterChip(
                        selected = filter == i,
                        onClick = { filter = i },
                        label = { Text(n, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Pri.copy(alpha = 0.2f),
                            selectedLabelColor = Pri,
                            containerColor = Card,
                            labelColor = Dim
                        )
                    )
                }
            }

            val shown = logs.filter {
                when (filter) {
                    1 -> it.level == "E"
                    2 -> it.level == "W"
                    else -> true
                }
            }

            if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📋", fontSize = 32.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("暂无日志", color = Dim, fontSize = 13.sp)
                        Text("发生错误时会记录在这里", color = Dim, fontSize = 11.sp)
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(shown, key = { it.time + it.msg }) { e ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(Card)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(e.time, color = Dim, fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(68.dp))
                            Text(
                                e.level, color = when (e.level) {
                                    "E" -> Err
                                    "W" -> Warn
                                    else -> Pri
                                }, fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(22.dp)
                            )
                            Text(e.msg, color = Ink, fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()))
                        }
                    }
                }
            }
        }
    }
}
