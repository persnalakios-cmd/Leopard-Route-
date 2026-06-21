package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import coil.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.animation.core.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.data.CourierRoute
import com.example.data.DispatchLog
import com.example.data.RouteData
import com.example.ui.theme.*
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDashboard(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val chatMessages by viewModel.chatFeed.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()
    val isAnalyzing by viewModel.isAnalyzing.collectAsState()
    val queryText by viewModel.currentTextQuery.collectAsState()
    val useGrounding by viewModel.useGrounding.collectAsState()
    val selectedBitmap by viewModel.selectImageBitmap.collectAsState()
    val activeTrigger by viewModel.triggeredAction.collectAsState()
    val routeHighlight by viewModel.selectedRouteInfo.collectAsState()
    val dispatchLogs by viewModel.logs.collectAsState()
    val routes by viewModel.routesFlow.collectAsState()
    val riders by viewModel.ridersFlow.collectAsState()
    val isGeminiLiveOpen by viewModel.isGeminiLiveOpen.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0: Live Feed, 1: Directory, 2: Sqlite Logs
    var selectedPresetImageName by remember { mutableStateOf<String?>(null) }
    var voicePresetSelected by remember { mutableStateOf<String?>(null) }

    // Launcher for device images (Real Image uploads)
    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    viewModel.submitScannedImage(bitmap)
                    Toast.makeText(context, "Slip Image loaded successfully!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error loading image: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (isGeminiLiveOpen) {
        GeminiLiveScreen(
            viewModel = viewModel,
            onClose = {
                viewModel.stopSpeaking()
                viewModel.stopListeningSpeech()
                viewModel.isGeminiLiveOpen.value = false
            }
        )
    } else {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CargoNavy)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .testTag("app_logo_icon"),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = "https://leopardsweb.com/leop/Assets/Image-resources/250x179.png",
                                contentDescription = "Leopard Courier Logo",
                                modifier = Modifier.fillMaxSize().padding(2.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "LEOPARD COURIER",
                                color = WarmWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("app_header_title")
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Operations & Route Hub",
                                color = SlateTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Key Status Indicator
                    val apiKey = BuildConfig.GEMINI_API_KEY
                    val hasKey = apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY"
                    val statusText = if (hasKey) "Online (Gemini Grounding)" else "Offline Fallback (Active)"
                    val statusColor = if (hasKey) EmeraldDeliver else AmberCourier

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusColor.copy(alpha = 0.15f))
                            .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusText,
                                color = statusColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CargoNavy)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                // Horizontal Stats Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard(
                        title = "Routes",
                        value = "5 Active",
                        icon = Icons.Default.Route,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Riders",
                        value = "11 Online",
                        icon = Icons.Default.People,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Logs",
                        value = "${dispatchLogs.size} Scanned",
                        icon = Icons.Default.History,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Modern Navigation Tabs
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = CargoNavy,
                    contentColor = AmberCourier,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                            color = AmberCourier
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Operations Feed", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.Forum, contentDescription = "Feed", modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Route Database", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Default.ContactPage, contentDescription = "Riders", modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        text = { Text("Operations Log", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = "Logs", modifier = Modifier.size(18.dp)) }
                    )
                }

                // Tab Content Block
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    when (activeTab) {
                        0 -> FeedTab(
                            messages = chatMessages,
                            isAnalyzing = isAnalyzing,
                            viewModel = viewModel
                        )
                        1 -> DirectoryTab(
                            routes = routes,
                            routeHighlight = routeHighlight,
                            onRouteSelectedForDetail = { viewModel.selectedRouteInfo.value = it },
                            context = context,
                            viewModel = viewModel
                        )
                        2 -> HistoryLogsTab(
                            logs = dispatchLogs,
                            onDelete = { viewModel.deleteLog(it) },
                            onClearAll = { viewModel.clearAllLogs() }
                        )
                    }
                }

                // Input & Active Controls Footer Panel
                InputFooterPanel(
                    queryText = queryText,
                    onQueryChange = { viewModel.currentTextQuery.value = it },
                    isRecording = isRecording,
                    useGrounding = useGrounding,
                    selectedBitmap = selectedBitmap,
                    onClearImage = { viewModel.clearImgSelection() },
                    onMicClicked = { viewModel.handleMicPressed() },
                    onSendClicked = { viewModel.submitQuery() },
                    onToggleGrounding = { viewModel.toggleGrounding() },
                    onGalleryClicked = { imageLauncher.launch("image/*") }
                )
            }

            // Real-time Action Automation Intent Banner (Floating Alert Box)
            AnimatedVisibility(
                visible = activeTrigger != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 120.dp)
            ) {
                activeTrigger?.let { trigger ->
                    ActionTriggerAlertCard(
                        trigger = trigger,
                        onDismiss = { viewModel.clearTrigger() },
                        context = context
                    )
                }
            }
        }
    }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CargoCarbon),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, SlateTextSecondary.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .padding(10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AmberCourier.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AmberCourier,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(text = title, color = SlateTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(text = value, color = WarmWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FeedTab(
    messages: List<ChatMessage>,
    isAnalyzing: Boolean,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize()) {
        // Chat Message Log
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            reverseLayout = false,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { message ->
                ChatBubbleRow(message)
            }
            if (isAnalyzing) {
                item {
                    LoadingShimmerBubble()
                }
            }
        }

    }
}


@Composable
fun ChatBubbleRow(msg: ChatMessage) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!msg.isUser) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(AmberCourier.copy(alpha = 0.15f))
                    .border(1.dp, AmberCourier, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("C", color = AmberCourier, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (msg.isUser) HighDensityBlueSoft else CargoCarbon
                ),
                shape = RoundedCornerShape(
                    topStart = 12.dp,
                    topEnd = 12.dp,
                    bottomStart = if (msg.isUser) 12.dp else 2.dp,
                    bottomEnd = if (msg.isUser) 2.dp else 12.dp
                ),
                border = BorderStroke(
                    1.dp,
                    if (msg.isUser) HighDensityBlueSoft else HighDensityBorder
                ),
                modifier = Modifier.testTag(if (msg.isUser) "user_chat_bubble" else "assistant_chat_bubble")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (msg.image != null) {
                        Image(
                            bitmap = msg.image.asImageBitmap(),
                            contentDescription = "Uploaded Slip",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .padding(bottom = 6.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                    if (msg.isAudio) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                            Icon(Icons.Default.Mic, contentDescription = null, tint = AmberCourier, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Voice query recording", color = AmberCourier, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = msg.text,
                        color = if (msg.isUser) AmberCourier else WarmWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp
                    )
                }
            }

            Text(
                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp)),
                color = SlateTextSecondary,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

@Composable
fun LoadingShimmerBubble() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(AmberCourier.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text("AI", color = AmberCourier, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = CargoCarbon),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.widthIn(max = 200.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = AmberCourier,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyzing routing database...", color = SlateTextSecondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun RouteEditDialog(
    route: CourierRoute?,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    var routeName by remember { mutableStateOf(route?.name ?: "") }
    var codName by remember { mutableStateOf(route?.codRider ?: "") }
    var codPhone by remember { mutableStateOf(route?.let { viewModel.getRiderPhoneDynamic(it.codRider) } ?: "") }
    var expName by remember { mutableStateOf(route?.expressRider ?: "") }
    var expPhone by remember { mutableStateOf(route?.let { viewModel.getRiderPhoneDynamic(it.expressRider) } ?: "") }
    var areasCsv by remember { mutableStateOf(route?.areas?.joinToString(", ") ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CargoNavy,
        title = {
            Text(
                text = if (route == null) "Add Route Setup" else "Edit Route: ${route.name}",
                color = WarmWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = routeName,
                    onValueChange = { routeName = it },
                    label = { Text("Route (e.g. ROUTE 6)", color = SlateTextSecondary, fontSize = 11.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = WarmWhite, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberCourier,
                        unfocusedBorderColor = SlateTextSecondary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("route_name_input")
                )

                OutlinedTextField(
                    value = codName,
                    onValueChange = { codName = it },
                    label = { Text("COD Rider Name", color = SlateTextSecondary, fontSize = 11.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = WarmWhite, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberCourier,
                        unfocusedBorderColor = SlateTextSecondary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("route_cod_rider_input")
                )

                OutlinedTextField(
                    value = codPhone,
                    onValueChange = { codPhone = it },
                    label = { Text("COD Rider Phone", color = SlateTextSecondary, fontSize = 11.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = WarmWhite, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberCourier,
                        unfocusedBorderColor = SlateTextSecondary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("route_cod_phone_input")
                )

                OutlinedTextField(
                    value = expName,
                    onValueChange = { expName = it },
                    label = { Text("Express Rider Name", color = SlateTextSecondary, fontSize = 11.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = WarmWhite, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberCourier,
                        unfocusedBorderColor = SlateTextSecondary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("route_express_rider_input")
                )

                OutlinedTextField(
                    value = expPhone,
                    onValueChange = { expPhone = it },
                    label = { Text("Express Rider Phone", color = SlateTextSecondary, fontSize = 11.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = WarmWhite, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberCourier,
                        unfocusedBorderColor = SlateTextSecondary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("route_express_phone_input")
                )

                OutlinedTextField(
                    value = areasCsv,
                    onValueChange = { areasCsv = it },
                    label = { Text("Covered Areas (Comma Separated)", color = SlateTextSecondary, fontSize = 11.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = WarmWhite, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberCourier,
                        unfocusedBorderColor = SlateTextSecondary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("route_areas_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (routeName.isNotBlank()) {
                        viewModel.upsertRoute(
                            id = route?.id ?: 0,
                            name = routeName.trim(),
                            codName = codName.trim(),
                            codPhone = codPhone.trim(),
                            expName = expName.trim(),
                            expPhone = expPhone.trim(),
                            areasCsv = areasCsv.trim()
                        )
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmberCourier),
                modifier = Modifier.testTag("save_route_button")
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_route_button")) {
                Text("Cancel", color = SlateTextSecondary)
            }
        }
    )
}

@Composable
fun DirectoryTab(
    routes: List<CourierRoute>,
    routeHighlight: CourierRoute?,
    onRouteSelectedForDetail: (CourierRoute) -> Unit,
    context: Context,
    viewModel: MainViewModel
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var routeToEdit by remember { mutableStateOf<CourierRoute?>(null) }

    if (showAddDialog) {
        RouteEditDialog(route = null, viewModel = viewModel, onDismiss = { showAddDialog = false })
    }

    if (routeToEdit != null) {
        RouteEditDialog(route = routeToEdit, viewModel = viewModel, onDismiss = { routeToEdit = null })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTIVE DELIVERY ROUTE CONFIGURATIONS",
                    color = AmberCourier,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberCourier),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.height(28.dp).testTag("add_route_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Route", tint = Color.White, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Route", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(routes) { route ->
            val isHighlighted = routeHighlight?.id == route.id
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isHighlighted) CargoCarbon else CargoCarbon.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    if (isHighlighted) 1.5.dp else 0.5.dp,
                    if (isHighlighted) AmberCourier else SlateTextSecondary.copy(alpha = 0.2f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onRouteSelectedForDetail(route) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = route.name,
                            color = WarmWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { routeToEdit = route },
                                modifier = Modifier.size(24.dp).testTag("edit_route_btn_${route.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Route",
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteRoute(route.id) },
                                modifier = Modifier.size(24.dp).testTag("delete_route_btn_${route.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Route",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("COD RIDER", color = SlateTextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(route.codRider, color = WarmWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            val phoneCod = viewModel.getRiderPhoneDynamic(route.codRider)
                            if (phoneCod != null && phoneCod.isNotBlank()) {
                                Text(
                                    phoneCod, 
                                    color = AmberCourier, 
                                    fontSize = 11.sp, 
                                    modifier = Modifier.clickable { launchDialer(context, phoneCod) }
                                )
                            } else {
                                Text("No Phone", color = SlateTextSecondary, fontSize = 11.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("EXPRESS RIDER", color = SlateTextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(route.expressRider, color = WarmWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            val phoneExp = viewModel.getRiderPhoneDynamic(route.expressRider)
                            if (phoneExp != null && phoneExp.isNotBlank()) {
                                Text(
                                    phoneExp, 
                                    color = ElectricBlue, 
                                    fontSize = 11.sp, 
                                    modifier = Modifier.clickable { launchDialer(context, phoneExp) }
                                )
                            } else {
                                Text("No Phone", color = SlateTextSecondary, fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("COVERED LOCAL AREAS:", color = SlateTextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    FlowRowLayout(route.areas)
                }
            }
        }
    }
}

@Composable
fun FlowRowLayout(items: List<String>) {
    // Simple inline Flow Row render using basic line wrapping calculations
    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = items.joinToString(", "),
            color = WarmWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 15.sp
        )
    }
}

@Composable
fun HistoryLogsTab(
    logs: List<DispatchLog>,
    onDelete: (Int) -> Unit,
    onClearAll: () -> Unit
) {
    if (logs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = SlateTextSecondary, modifier = Modifier.size(44.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("No scanned dispatches yet.", color = SlateTextSecondary, fontSize = 14.sp)
                Text("Verify routing to create persistent local SQLite logs.", color = SlateTextSecondary, fontSize = 11.sp)
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SCAN ARCHIVE HISTORY", color = AmberCourier, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    "CLEAR ALL", 
                    color = ErrorCrimson, 
                    fontSize = 11.sp, 
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .clickable { onClearAll() }
                        .testTag("clear_history_log_btn")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CargoCarbon),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val icon = when (log.source) {
                                        "VOICE" -> Icons.Default.Mic
                                        "IMAGE" -> Icons.Default.Image
                                        else -> Icons.Default.ChatBubble
                                    }
                                    Icon(icon, contentDescription = null, tint = AmberCourier, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = log.source, color = AmberCourier, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Log",
                                    tint = ErrorCrimson,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDelete(log.id) }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = log.address, color = WarmWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (log.routeName.contains("Miss")) ErrorCrimson.copy(alpha = 0.2f) else EmeraldDeliver.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = log.routeName, 
                                        color = if (log.routeName.contains("Miss")) ErrorCrimson else EmeraldDeliver, 
                                        fontSize = 9.sp, 
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(log.timestamp)),
                                    color = SlateTextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                            if (log.riders.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Assignees: " + log.riders, color = SlateTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActionTriggerAlertCard(
    trigger: MainViewModel.ActionTrigger,
    onDismiss: () -> Unit,
    context: Context
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = HighDensityBlueSoft),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, HighDensityBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("action_trigger_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (trigger is MainViewModel.ActionTrigger.Call) Icons.Default.Call else Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = AmberCourier,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (trigger is MainViewModel.ActionTrigger.Call) "Calling Operation Triggered" else "WhatsApp Message Dispatch",
                        color = AmberCourier,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = SlateTextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onDismiss() }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.5f))
                    .padding(12.dp)
            ) {
                Column {
                    when (trigger) {
                        is MainViewModel.ActionTrigger.Call -> {
                            Text(
                                text = "[TRIGGER_ACTION: CALL, Name: ${trigger.name}, Number: ${trigger.number}]",
                                color = AmberCourier,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        is MainViewModel.ActionTrigger.WhatsApp -> {
                            Text(
                                text = "[TRIGGER_ACTION: WHATSAPP, Name: ${trigger.name}, Number: ${trigger.number}, Message: ${trigger.message}]",
                                color = AmberCourier,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = CargoNavy),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reject", color = AmberCourier, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        when (trigger) {
                            is MainViewModel.ActionTrigger.Call -> launchDialer(context, trigger.number)
                            is MainViewModel.ActionTrigger.WhatsApp -> launchWhatsApp(context, trigger.number, trigger.message)
                        }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberCourier),
                    modifier = Modifier.weight(1.3f)
                ) {
                    val actionName = if (trigger is MainViewModel.ActionTrigger.Call) "Dial Now" else "Open WhatsApp"
                    Text(actionName, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun InputFooterPanel(
    queryText: String,
    onQueryChange: (String) -> Unit,
    isRecording: Boolean,
    useGrounding: Boolean,
    selectedBitmap: Bitmap?,
    onClearImage: () -> Unit,
    onMicClicked: () -> Unit,
    onSendClicked: () -> Unit,
    onToggleGrounding: () -> Unit,
    onGalleryClicked: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CargoCarbon)
            .padding(12.dp)
    ) {
        // Active Attachment Preview if any
        if (selectedBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .background(CargoNavy.copy(alpha = 0.5f))
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        bitmap = selectedBitmap.asImageBitmap(),
                        contentDescription = "Active upload image",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ready for OCR Analysis (Pro model).", color = SlateTextSecondary, fontSize = 11.sp)
                }
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear",
                    tint = ErrorCrimson,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onClearImage() }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Grounding Tool Switch Toggle
            IconButton(
                onClick = { onToggleGrounding() },
                modifier = Modifier.testTag("grounding_toggle")
            ) {
                Icon(
                    imageVector = if (useGrounding) Icons.Default.Map else Icons.Default.Map,
                    contentDescription = "Map Grounding",
                    tint = if (useGrounding) AmberCourier else SlateTextSecondary
                )
            }

            // Image attachment upload button (positioned lower as requested)
            IconButton(
                onClick = { onGalleryClicked() },
                modifier = Modifier.testTag("gallery_attachment_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = "Attach Gallery Image Scan",
                    tint = ElectricBlue
                )
            }

            // Keyboard queries input box
            TextField(
                value = queryText,
                onValueChange = onQueryChange,
                placeholder = { Text("Describe address or route operation...", fontSize = 12.sp, color = SlateTextSecondary) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = CargoNavy,
                    unfocusedContainerColor = CargoNavy,
                    focusedTextColor = WarmWhite,
                    unfocusedTextColor = WarmWhite,
                    focusedIndicatorColor = AmberCourier,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .testTag("text_query_input"),
                trailingIcon = {
                    if (queryText.isNotEmpty()) {
                        IconButton(onClick = onSendClicked) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send text", tint = AmberCourier)
                        }
                    }
                }
            )

            // Prominent Central Microphone Button
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) ErrorCrimson.copy(alpha = 0.15f) else HighDensityBlueSoft)
                    .clickable { onMicClicked() }
                    .testTag("central_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) ErrorCrimson else AmberCourier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Microphone Button",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Mini prompt hints
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Dynamic Maps Grounding is " + (if (useGrounding) "ON" else "OFF"),
                color = if (useGrounding) AmberCourier else SlateTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            if (isRecording) {
                Text(
                    text = "🎙️ SPEAKING NOW...",
                    color = ErrorCrimson,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun launchDialer(context: Context, number: String) {
    try {
        val cleanNumber = number.replace(" ", "").replace("-", "").filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber"))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot open phone log: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

private fun launchWhatsApp(context: Context, number: String, message: String) {
    try {
        val cleanNumber = number.replace("-", "").replace(" ", "")
        val url = "https://api.whatsapp.com/send?phone=$cleanNumber&text=" + Uri.encode(message)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot direct to WhatsApp: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Creates a mocked, beautiful Bitmap envelope receipt with address tags.
 * This is incredibly cool for offline simulation!
 */
fun createMockEnvelopeBitmap(context: Context, address: String, cod: String, riderTag: String): Bitmap {
    val size = 512
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint()

    // background (Courier envelope white)
    paint.color = android.graphics.Color.WHITE
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

    // draw details frame borders
    paint.color = android.graphics.Color.BLUE
    paint.style = android.graphics.Paint.Style.STROKE
    paint.strokeWidth = 20f
    canvas.drawRect(30f, 30f, (size - 30).toFloat(), (size - 30).toFloat(), paint)

    // draw logo details
    paint.color = android.graphics.Color.RED
    paint.style = android.graphics.Paint.Style.FILL
    canvas.drawRect(40f, 40f, 150f, 100f, paint)

    paint.color = android.graphics.Color.BLACK
    paint.textSize = 24f
    canvas.drawText("EXPRESS CARGO", 50f, 150f, paint)

    // barcode simulator lines
    paint.color = android.graphics.Color.BLACK
    paint.strokeWidth = 8f
    var startX = 60f
    for (i in 0..12) {
        canvas.drawLine(startX, 180f, startX, 240f, paint)
        startX += if (i % 2 == 0) 12f else 22f
    }

    // address label text
    paint.textSize = 20f
    canvas.drawText("Consignment Address Details:", 50f, 280f, paint)
    paint.textSize = 22f
    paint.color = android.graphics.Color.DKGRAY
    canvas.drawText(address, 50f, 320f, paint)

    // package parameters
    paint.color = android.graphics.Color.BLACK
    paint.textSize = 20f
    canvas.drawText("Charge: $cod", 50f, 370f, paint)
    canvas.drawText(riderTag, 50f, 410f, paint)

    return bitmap
}

@Composable
fun GeminiLiveScreen(
    viewModel: MainViewModel,
    onClose: () -> Unit
) {
    val status by viewModel.geminiLiveStatus.collectAsState()
    val responseText by viewModel.geminiLiveTextResponse.collectAsState()
    val userPrompt by viewModel.geminiLiveUserPromptRef.collectAsState()
    val isSpeechListening by viewModel.isSpeechListening.collectAsState()
    val speechError by viewModel.speechError.collectAsState()

    // Set up active concentric circle scaling animations
    val infiniteTransition = rememberInfiniteTransition(label = "gemini_live_ripple")
    val scale1 by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ripple1"
    )
    val scale2 by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ripple2"
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    var customInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070A13)) // Obsidian Dark
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
            .testTag("gemini_live_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when (status) {
                                    "Listening" -> Color(0xFF10B981)
                                    "Analyzing" -> AmberCourier
                                    else -> ElectricBlue
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GEMINI LIVE DISPATCH VOICE",
                        color = WarmWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }

                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = WarmWhite)
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Animated concentric voice ripple simulator
            Box(
                modifier = Modifier
                    .size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                // Secondary outer ring
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .scale(if (isSpeechListening || status == "Speaking") scale2 else 1.0f)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSpeechListening -> Color(0xFF10B981).copy(alpha = 0.08f)
                                status == "Analyzing" -> AmberCourier.copy(alpha = 0.08f)
                                else -> ElectricBlue.copy(alpha = 0.08f)
                            }
                        )
                )

                // Primary outer ring
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .scale(if (isSpeechListening || status == "Speaking") scale1 else 1.0f)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSpeechListening -> Color(0xFF10B981).copy(alpha = 0.15f)
                                status == "Analyzing" -> AmberCourier.copy(alpha = 0.15f)
                                else -> ElectricBlue.copy(alpha = 0.15f)
                            }
                        )
                )

                // Central Active Mic Call Core
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSpeechListening -> Color(0xFF10B981)
                                status == "Analyzing" -> AmberCourier
                                else -> ElectricBlue
                            }
                        )
                        .border(
                            width = 3.dp,
                            color = Color.White.copy(alpha = if (isSpeechListening) pulseAlpha else 0.4f),
                            shape = CircleShape
                        )
                        .clickable {
                            if (isSpeechListening) {
                                viewModel.stopListeningSpeech()
                            } else {
                                viewModel.startListeningSpeech()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isSpeechListening -> Icons.Default.Mic
                            status == "Analyzing" -> Icons.Default.HourglassEmpty
                            else -> Icons.Default.VolumeUp
                        },
                        contentDescription = "Active call indicator",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Pulse Status details
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        isSpeechListening -> "🟢 LISTENING ACTIVE..."
                        status == "Analyzing" -> "⚡ RE-ROUTING IDEAS..."
                        else -> "🔊 VOICE RESPONSE ACTIVE"
                    },
                    color = when {
                        isSpeechListening -> Color(0xFF10B981)
                        status == "Analyzing" -> AmberCourier
                        else -> ElectricBlue
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                if (speechError != null) {
                    Text(
                        text = speechError ?: "",
                        color = Color(0xFFEF4444),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp)
                    )
                }

                if (userPrompt.isNotBlank()) {
                    Text(
                        text = "\"$userPrompt\"",
                        color = SlateTextSecondary,
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Scrollable real-time transcription / text card feedback
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                colors = CardDefaults.cardColors(containerColor = CargoCarbon),
                border = BorderStroke(1.dp, HighDensityBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = responseText.ifBlank { "Ask me anything about Saddar, Murree Road, Girja, or riders. Answer is spoken aloud..." },
                            color = WarmWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )

                        if (status == "Speaking") {
                            Button(
                                onClick = { viewModel.stopSpeaking() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.2f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .height(26.dp)
                            ) {
                                Text("Stop Voice Output", color = Color.Red, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Simulation Taps Header
            Text(
                text = "⚡ TAP SIMULATED AUDIO COMMANDS (URDU / ENGLISH)",
                color = SlateTextSecondary,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 6.dp)
            )

            // Dynamic Preset Taps
            val livePresets = listOf(
                "Saddar zone check karo",
                "Call to Haider express rider",
                "Saddique COD contact details",
                "Chakri road delivery areas check karo"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                livePresets.take(2).forEach { preset ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CargoCarbon)
                            .border(0.5.dp, SlateTextSecondary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .clickable { viewModel.submitGeminiLiveQuery(preset) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (preset.contains("Call")) "📞 Call Haider" else "📍 Saddar Map info",
                            color = WarmWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                livePresets.drop(2).forEach { preset ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CargoCarbon)
                            .border(0.5.dp, SlateTextSecondary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .clickable { viewModel.submitGeminiLiveQuery(preset) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (preset.contains("Saddique")) "👤 Saddique Contact" else "🚚 Chakri Road zone",
                            color = WarmWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Text Query Input box
            Text(
                text = "✍️ TYPE CUSTOM STATEMENT TO SPEAK OUT LOUD",
                color = SlateTextSecondary,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 4.dp)
            )

            TextField(
                value = customInput,
                onValueChange = { customInput = it },
                placeholder = { Text("Ask anything about courier delivery routes...", fontSize = 11.sp, color = SlateTextSecondary) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = CargoCarbon,
                    unfocusedContainerColor = CargoCarbon,
                    focusedTextColor = WarmWhite,
                    unfocusedTextColor = WarmWhite,
                    focusedIndicatorColor = AmberCourier,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (customInput.isNotBlank()) {
                        IconButton(
                            onClick = {
                                viewModel.submitGeminiLiveQuery(customInput.trim())
                                customInput = ""
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send text", tint = AmberCourier)
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Red End Session Button
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("end_live_session_btn")
            ) {
                Icon(Icons.Default.PhoneCallback, contentDescription = "End Call", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("🔴 CLOSE LIVE VOICE SESSION", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
