package com.gameapicapture.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gameapicapture.model.CapturedRequest
import com.gameapicapture.model.CapturedResponse
import com.gameapicapture.model.LogEntry
import com.gameapicapture.model.LogLevel
import com.gameapicapture.ui.components.LogViewer
import com.gameapicapture.ui.components.RequestListItem
import com.gameapicapture.ui.theme.*
import com.gameapicapture.utils.ExportUtils
import com.gameapicapture.viewmodel.CaptureUiState

enum class MainTab { REQUESTS, RESPONSES, LOGS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainCaptureScreen(
    uiState: CaptureUiState,
    onStartCapture: () -> Unit,
    onStopCapture: () -> Unit,
    onClearCaptures: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onEndpointFilterChanged: (String?) -> Unit,
    onRequestSelected: (String) -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableStateOf(MainTab.REQUESTS) }
    var showFilterMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (uiState.isCapturing) ProxyGreen else TextMuted)
                        )
                        Text(
                            text = if (uiState.isCapturing) "CAPTURING" else "IDLE",
                            color = if (uiState.isCapturing) ProxyGreen else TextMuted,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Game API Capture", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceCard),
                actions = {
                    // Export button
                    IconButton(onClick = {
                        val file = ExportUtils.exportAllToFile(context, uiState.requests, uiState.responses)
                        ExportUtils.shareFile(context, file)
                    }) {
                        Icon(Icons.Default.Share, "Export", tint = ProxyBlue)
                    }
                    // Clear button
                    IconButton(onClick = onClearCaptures) {
                        Icon(Icons.Default.Delete, "Clear", tint = TextSecondary)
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
            // Error banner
            uiState.errorMessage?.let { error ->
                Surface(color = ErrorRed.copy(alpha = 0.15f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(error, color = ErrorRed, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismissError, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, null, tint = ErrorRed)
                        }
                    }
                }
            }

            // File write status banner
            if (uiState.fileWriteStatus.isNotEmpty()) {
                Surface(color = SurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("localconfig.json status:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(uiState.fileWriteStatus, color = TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            // Control buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartCapture,
                    enabled = !uiState.isCapturing,
                    modifier = Modifier.weight(1f).height(44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ProxyGreen,
                        disabledContainerColor = ProxyGreen.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp), tint = Color.Black)
                    Spacer(Modifier.width(4.dp))
                    Text("Start", color = Color.Black, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onStopCapture,
                    enabled = uiState.isCapturing,
                    modifier = Modifier.weight(1f).height(44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorRed,
                        disabledContainerColor = ErrorRed.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Stop, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stop", fontWeight = FontWeight.Bold)
                }
            }

            // Search + filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChanged,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Search endpoints, URLs, body...", color = TextMuted, fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChanged("") }, modifier = Modifier.size(18.dp)) {
                                Icon(Icons.Default.Close, null, tint = TextMuted)
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ProxyGreen,
                        unfocusedBorderColor = DividerColor,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = ProxyGreen
                    ),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                    shape = RoundedCornerShape(8.dp)
                )
                // Endpoint filter menu
                Box {
                    IconButton(
                        onClick = { showFilterMenu = true },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (uiState.selectedEndpointFilter != null) ProxyBlue.copy(0.2f) else SurfaceCard)
                    ) {
                        Icon(
                            Icons.Default.FilterList,
                            "Filter",
                            tint = if (uiState.selectedEndpointFilter != null) ProxyBlue else TextSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false },
                        modifier = Modifier.background(SurfaceCard)
                    ) {
                        DropdownMenuItem(
                            text = { Text("All endpoints", color = TextPrimary, fontSize = 13.sp) },
                            onClick = { onEndpointFilterChanged(null); showFilterMenu = false }
                        )
                        uiState.allEndpoints.forEach { ep ->
                            DropdownMenuItem(
                                text = { Text(ep, color = ProxyBlue, fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                                onClick = { onEndpointFilterChanged(ep); showFilterMenu = false }
                            )
                        }
                    }
                }
            }

            // Stats row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatChip("${uiState.filteredRequests.size} Requests", ProxyGreen)
                StatChip("${uiState.responses.size} Responses", ProxyBlue)
                StatChip("${uiState.allEndpoints.size} Endpoints", ProxyOrange)
            }

            // Tabs
            TabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = SurfaceCard,
                contentColor = ProxyGreen,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                        color = ProxyGreen
                    )
                }
            ) {
                MainTab.values().forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = {
                            Text(
                                tab.name,
                                color = if (selectedTab == tab) ProxyGreen else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            // Content
            when (selectedTab) {
                MainTab.REQUESTS -> RequestsTab(
                    requests = uiState.filteredRequests,
                    onRequestSelected = onRequestSelected,
                    onCopyRequest = { req ->
                        clipboard.setText(AnnotatedString(ExportUtils.buildRequestText(req)))
                    }
                )
                MainTab.RESPONSES -> ResponsesTab(
                    requests = uiState.filteredRequests,
                    responses = uiState.responses,
                    onCopyResponse = { req, res ->
                        clipboard.setText(AnnotatedString(ExportUtils.buildResponseText(req, res)))
                    }
                )
                MainTab.LOGS -> LogViewer(logs = uiState.logs)
            }
        }
    }
}

@Composable
private fun RequestsTab(
    requests: List<CapturedRequest>,
    onRequestSelected: (String) -> Unit,
    onCopyRequest: (CapturedRequest) -> Unit
) {
    if (requests.isEmpty()) {
        EmptyState("No requests captured yet.\nPress Start to begin capturing.")
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(requests, key = { it.id }) { req ->
                RequestListItem(
                    request = req,
                    onClick = { onRequestSelected(req.id) },
                    onCopy = { onCopyRequest(req) }
                )
                Divider(color = DividerColor, thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun ResponsesTab(
    requests: List<CapturedRequest>,
    responses: Map<String, CapturedResponse>,
    onCopyResponse: (CapturedRequest, CapturedResponse) -> Unit
) {
    val responsePairs = requests.mapNotNull { req ->
        responses[req.id]?.let { res -> req to res }
    }
    if (responsePairs.isEmpty()) {
        EmptyState("No responses captured yet.")
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(responsePairs, key = { it.first.id }) { (req, res) ->
                ResponseListItem(req = req, res = res, onCopy = { onCopyResponse(req, res) })
                Divider(color = DividerColor, thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun ResponseListItem(
    req: CapturedRequest,
    res: CapturedResponse,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(res.statusCode)
                Text(req.endpoint, color = TextPrimary, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${res.durationMs}ms  •  ${res.bodyText?.length ?: 0} bytes",
                color = TextMuted,
                fontSize = 11.sp
            )
            res.bodyText?.take(80)?.let { preview ->
                Text(preview, color = TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
            }
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Default.ContentCopy, "Copy response", tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun StatusBadge(code: Int) {
    val color = when {
        code in 200..299 -> SuccessGreen
        code in 300..399 -> ProxyBlue
        code in 400..499 -> WarningOrange
        else -> ErrorRed
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.2f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(code.toString(), color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun StatChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = TextMuted, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
