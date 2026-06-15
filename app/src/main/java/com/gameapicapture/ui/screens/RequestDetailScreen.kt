package com.gameapicapture.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gameapicapture.model.CapturedRequest
import com.gameapicapture.model.CapturedResponse
import com.gameapicapture.ui.theme.*
import com.gameapicapture.utils.ExportUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DetailTab { REQUEST, RESPONSE }
enum class ViewMode { TEXT, HEADERS, RAW, HEX }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestDetailScreen(
    request: CapturedRequest,
    response: CapturedResponse?,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var detailTab by remember { mutableStateOf(DetailTab.REQUEST) }
    var viewMode by remember { mutableStateOf(ViewMode.TEXT) }
    val dateFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            request.endpoint,
                            color = ProxyGreen,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            dateFormat.format(Date(request.timestamp)),
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceCard),
                actions = {
                    val textToCopy = when (detailTab) {
                        DetailTab.REQUEST -> ExportUtils.buildRequestText(request)
                        DetailTab.RESPONSE -> response?.let { ExportUtils.buildResponseText(request, it) } ?: ""
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(textToCopy)) }) {
                        Icon(Icons.Default.ContentCopy, "Copy", tint = ProxyBlue)
                    }
                }
            )
        },
        containerColor = SurfaceDark
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Summary row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCard)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InfoChip("Method", request.method, ProxyOrange)
                response?.let { InfoChip("Status", "${it.statusCode}", statusColor(it.statusCode)) }
                response?.let { InfoChip("Duration", "${it.durationMs}ms", ProxyBlue) }
            }

            // URL
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceElevated
            ) {
                Text(
                    text = request.url,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2
                )
            }

            // Req/Res tabs
            TabRow(
                selectedTabIndex = detailTab.ordinal,
                containerColor = SurfaceCard,
                contentColor = ProxyGreen,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[detailTab.ordinal]),
                        color = ProxyGreen
                    )
                }
            ) {
                Tab(
                    selected = detailTab == DetailTab.REQUEST,
                    onClick = { detailTab = DetailTab.REQUEST },
                    text = {
                        Text(
                            "Request",
                            color = if (detailTab == DetailTab.REQUEST) ProxyGreen else TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                )
                Tab(
                    selected = detailTab == DetailTab.RESPONSE,
                    onClick = { detailTab = DetailTab.RESPONSE },
                    text = {
                        Text(
                            "Response ${response?.let { "(${it.statusCode})" } ?: ""}",
                            color = if (detailTab == DetailTab.RESPONSE) ProxyGreen else TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                )
            }

            // View mode selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceCard)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ViewMode.values().forEach { mode ->
                    FilterChip(
                        selected = viewMode == mode,
                        onClick = { viewMode = mode },
                        label = { Text(mode.name, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ProxyGreen.copy(alpha = 0.2f),
                            selectedLabelColor = ProxyGreen,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            // Content
            val scrollState = rememberScrollState()
            val content = when (detailTab) {
                DetailTab.REQUEST -> when (viewMode) {
                    ViewMode.TEXT -> request.bodyText ?: "(no body)"
                    ViewMode.HEADERS -> request.headersAsString()
                    ViewMode.RAW -> buildRequestRaw(request)
                    ViewMode.HEX -> request.bodyHex ?: "(no body)"
                }
                DetailTab.RESPONSE -> when (viewMode) {
                    ViewMode.TEXT -> response?.bodyText ?: "(no response)"
                    ViewMode.HEADERS -> response?.headersAsString() ?: "(no response)"
                    ViewMode.RAW -> response?.let { buildResponseRaw(it) } ?: "(no response)"
                    ViewMode.HEX -> response?.bodyHex ?: "(no response)"
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SurfaceDark)
                    .padding(12.dp)
            ) {
                Text(
                    text = content,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .horizontalScroll(rememberScrollState()),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

private fun buildRequestRaw(req: CapturedRequest): String {
    val sb = StringBuilder()
    sb.appendLine("${req.method} ${req.url} HTTP/1.1")
    req.headers.forEach { (k, v) -> sb.appendLine("$k: $v") }
    sb.appendLine()
    req.bodyText?.let { sb.append(it) }
    return sb.toString()
}

private fun buildResponseRaw(res: CapturedResponse): String {
    val sb = StringBuilder()
    sb.appendLine("HTTP/1.1 ${res.statusCode} ${res.statusMessage}")
    res.headers.forEach { (k, v) -> sb.appendLine("$k: $v") }
    sb.appendLine()
    res.bodyText?.let { sb.append(it) }
    return sb.toString()
}

private fun statusColor(code: Int) = when {
    code in 200..299 -> SuccessGreen
    code in 300..399 -> ProxyBlue
    code in 400..499 -> WarningOrange
    else -> ErrorRed
}

@Composable
private fun InfoChip(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = TextMuted, fontSize = 10.sp)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(color.copy(alpha = 0.2f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}
