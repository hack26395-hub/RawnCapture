package com.gameapicapture.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gameapicapture.model.LogEntry
import com.gameapicapture.model.LogLevel
import com.gameapicapture.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

@Composable
fun LogViewer(logs: List<LogEntry>) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            scope.launch {
                listState.animateScrollToItem(logs.size - 1)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        items(logs, key = { it.id }) { entry ->
            LogLine(entry)
        }
    }
}

@Composable
private fun LogLine(entry: LogEntry) {
    val levelColor = when (entry.level) {
        LogLevel.INFO -> ProxyGreen
        LogLevel.WARNING -> WarningOrange
        LogLevel.ERROR -> ErrorRed
        LogLevel.DEBUG -> TextMuted
    }
    val levelTag = when (entry.level) {
        LogLevel.INFO -> "I"
        LogLevel.WARNING -> "W"
        LogLevel.ERROR -> "E"
        LogLevel.DEBUG -> "D"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            timeFormat.format(Date(entry.timestamp)),
            color = TextMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            "[$levelTag]",
            color = levelColor,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
        )
        Text(
            "[${entry.tag}]",
            color = ProxyBlue,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            entry.message,
            color = if (entry.level == LogLevel.DEBUG) TextMuted else TextPrimary,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1f)
        )
    }
}
