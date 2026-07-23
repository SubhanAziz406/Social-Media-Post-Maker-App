package com.example

import android.app.Application
import android.os.Bundle
import android.widget.Toast
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.model.Post
import com.example.data.model.Profile
import com.example.data.model.AnalyticsSnapshot
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.LinkedInColor
import com.example.ui.theme.FacebookColor
import com.example.ui.theme.InstagramColor
import com.example.ui.theme.ScheduleColor
import com.example.ui.theme.SuccessColor
import com.example.ui.viewmodel.SocialViewModel
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: android.content.Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "com.aistudio.socialpublisher" && uri.host == "oauth") {
            val code = uri.getQueryParameter("code")
            val state = uri.getQueryParameter("state")
            if (code != null) {
                val viewModel = androidx.lifecycle.ViewModelProvider(this)[com.example.ui.viewmodel.SocialViewModel::class.java]
                val platform = if (uri.toString().contains("facebook") || uri.toString().contains("instagram")) {
                    "facebook"
                } else {
                    "linkedin"
                }
                viewModel.handleAuthCode(platform, code, state ?: "")
            }
        }
    }
}

sealed class NavigationTab(val route: String, val title: String, val icon: ImageVector, val outlinedIcon: ImageVector) {
    object AIStudio : NavigationTab("creator", "AI Assistant", Icons.Default.AutoAwesome, Icons.Outlined.AutoAwesome)
    object Queue : NavigationTab("queue", "Queue", Icons.Default.Timeline, Icons.Outlined.Timeline)
    object Channels : NavigationTab("channels", "Profiles", Icons.Default.Link, Icons.Outlined.Link)
    object Analytics : NavigationTab("analytics", "Analytics", Icons.Default.BarChart, Icons.Outlined.BarChart)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen() {
    val context = LocalContext.current
    val viewModel: SocialViewModel = viewModel()
    
    val posts by viewModel.posts.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val analyticsSnapshots by viewModel.analytics.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val generatedText by viewModel.generatedText.collectAsState()
    val selectedTopic by viewModel.selectedTopic.collectAsState()
    val postEvent by viewModel.postResultEvent.collectAsState()

    var activeTab by remember { mutableStateOf<NavigationTab>(NavigationTab.AIStudio) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Display status callback toasts
    LaunchedEffect(postEvent) {
        postEvent?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearPostResultEvent()
        }
    }

    Scaffold(
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), thickness = 1.dp)
                NavigationBar(
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    val tabs = listOf(
                        NavigationTab.AIStudio,
                        NavigationTab.Queue,
                        NavigationTab.Channels,
                        NavigationTab.Analytics
                    )
                    tabs.forEach { tab ->
                        val isSelected = activeTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { activeTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) tab.icon else tab.outlinedIcon,
                                    contentDescription = tab.title,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_item_${tab.route}")
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // High-density App Brand Banner (Mockup Styled) - Clickable to open System Settings!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .clickable { showSettingsDialog = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "JD",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "SyncPost AI",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                letterSpacing = 0.2.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "System Settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = "Pro Dashboard (Click to Setup)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                // Quick Analytics boost trigger button
                IconButton(
                    onClick = { viewModel.generateQuickRandomMetric() },
                    modifier = Modifier.testTag("quick_refresh_metrics")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Simulate Metrics",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            
            // Subtle separation border below header
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp)

            // Crossfade transitions between panels
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                    },
                    label = "TabTransition"
                ) { targetState ->
                    when (targetState) {
                        NavigationTab.AIStudio -> CreatorPanel(
                            viewModel = viewModel,
                            profiles = profiles,
                            isGenerating = isGenerating,
                            generatedText = generatedText,
                            selectedTopic = selectedTopic
                        )
                        NavigationTab.Queue -> QueuePanel(
                            posts = posts,
                            profiles = profiles,
                            onPublishNow = { viewModel.publishPostNow(it) },
                            onDelete = { viewModel.deletePost(it) },
                            onReusePost = { post ->
                                viewModel.updateSelectedTopic(post.topic)
                                viewModel.updateGeneratedText(post.approvedText)
                                viewModel.updateSelectedTemplateId(post.visualTemplateId ?: "none")
                                viewModel.updateCustomWatermark(post.watermarkText ?: "")
                                activeTab = NavigationTab.AIStudio
                            }
                        )
                        NavigationTab.Channels -> ChannelsPanel(
                            profiles = profiles,
                            viewModel = viewModel
                        )
                        NavigationTab.Analytics -> AnalyticsPanel(
                            profiles = profiles,
                            analytics = analyticsSnapshots,
                            posts = posts
                        )
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            viewModel = viewModel,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

// ==========================================
// SCREEN 1: AI CREATOR PANEL
// ==========================================
@Composable
fun CreatorPanel(
    viewModel: SocialViewModel,
    profiles: List<Profile>,
    isGenerating: Boolean,
    generatedText: String,
    selectedTopic: String
) {
    val focusManager = LocalFocusManager.current
    var topicInput by remember { mutableStateOf(selectedTopic) }
    var draftEditableText by remember { mutableStateOf(generatedText) }

    val customGeminiKey by viewModel.customGeminiKey.collectAsState()
    val defaultWatermarkText by viewModel.defaultWatermark.collectAsState()

    var customWatermarkInput by remember { mutableStateOf("") }
    LaunchedEffect(defaultWatermarkText) {
        if (customWatermarkInput.isBlank()) {
            customWatermarkInput = defaultWatermarkText
        }
    }

    var selectedTemplateId by remember { mutableStateOf("none") }
    var selectedStyleId by remember { mutableStateOf("classic") }

    val vmSelectedTemplateId by viewModel.selectedTemplateId.collectAsState()
    val vmCustomWatermark by viewModel.customWatermark.collectAsState()

    LaunchedEffect(vmSelectedTemplateId) {
        if (vmSelectedTemplateId != "none" && vmSelectedTemplateId.isNotEmpty()) {
            val parts = vmSelectedTemplateId.split(":")
            selectedTemplateId = parts.getOrNull(0) ?: "none"
            selectedStyleId = parts.getOrNull(1) ?: "classic"
        } else {
            selectedTemplateId = "none"
            selectedStyleId = "classic"
        }
    }

    LaunchedEffect(vmCustomWatermark) {
        if (vmCustomWatermark.isNotBlank()) {
            customWatermarkInput = vmCustomWatermark
        }
    }

    // Sync input variables with live flow values
    LaunchedEffect(selectedTopic) {
        topicInput = selectedTopic
    }
    LaunchedEffect(generatedText) {
        draftEditableText = generatedText
    }

    // Platform selection switches initialized with LinkedIn as default connected
    var postToLinkedIn by remember { mutableStateOf(true) }
    var postToFacebook by remember { mutableStateOf(true) }
    var postToInstagram by remember { mutableStateOf(false) }

    // Scheduling options
    var isScheduled by remember { mutableStateOf(false) }
    var scheduleOptionDays by remember { mutableStateOf(1) } // Default 1 day delay

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (customGeminiKey.isBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Demo Fallback Active: Tap the top 'SyncPost AI' brand banner anytime to configure your real Gemini API key!",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Select Topic & Compose",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Type any business topic, technology update, or career announcement. Gemini will compile a professional post for you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI SMART COMPOSER",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(100.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Ready",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = { topicInput = it },
                        label = { Text("Topic or Announcement", fontSize = 12.sp) },
                        placeholder = { Text("e.g. Scaling Jetpack Compose in enterprise", fontSize = 13.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_topic_field"),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.createAIPostDraft(topicInput, "LinkedIn")
                            },
                            enabled = topicInput.isNotBlank() && !isGenerating,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("btn_generate_linkedin"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isGenerating && selectedTopic == topicInput) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("LinkedIn Draft", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        ElevatedButton(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.createAIPostDraft(topicInput, "Facebook/Instagram")
                            },
                            enabled = topicInput.isNotBlank() && !isGenerating,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("btn_generate_facebook"),
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 1.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Celebration, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Casual Draft", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Draft Review & Edit
        item {
            Text(
                text = "Review & Refine Draft",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (isGenerating) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "Musing professional content via Gemini...",
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = draftEditableText,
                            onValueChange = {
                                draftEditableText = it
                                viewModel.updateGeneratedText(it)
                            },
                            placeholder = { Text("Your professional post draft will populate here. Customize or refine it anytime.", fontSize = 12.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp)
                                .testTag("draft_editing_field"),
                            textStyle = TextStyle(fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }

        // 2.5 Visual Templates & Watermark overlays
        item {
            Text(
                text = "Dynamic Visual Card Template",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Visual Image Generators",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Turn your written draft into a stunning styled graphic card with a custom watermark overlay.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Custom Watermark Input for this specific post
                    Text(
                        text = "Custom Watermark Overlay:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = customWatermarkInput,
                        onValueChange = { customWatermarkInput = it },
                        placeholder = { Text("e.g. @MyBrand", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("custom_watermark_input"),
                        textStyle = TextStyle(fontSize = 12.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Horizontal templates list
                    Text(
                        text = "Select Graphic Theme Gradient:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val templates = listOf(
                        Pair("none", "Standard (No Image)"),
                        Pair("oceanic", "Oceanic (Teal)"),
                        Pair("sunset", "Sunset (Orange)"),
                        Pair("cosmic", "Cosmic (Purple)"),
                        Pair("forest", "Forest (Green)"),
                        Pair("slate", "Slate (Metal)")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            var dropdownExpanded by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                    .clickable { dropdownExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val currentName = templates.find { it.first == selectedTemplateId }?.second ?: "Standard"
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (selectedTemplateId != "none") {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(
                                                            when (selectedTemplateId) {
                                                                "oceanic" -> listOf(Color(0xFF004B49), Color(0xFF0F2027))
                                                                "sunset" -> listOf(Color(0xFFF12711), Color(0xFFF5AF19))
                                                                "cosmic" -> listOf(Color(0xFF430089), Color(0xFF1E0038))
                                                                "forest" -> listOf(Color(0xFF114B3E), Color(0xFF071F19))
                                                                "slate" -> listOf(Color(0xFF3A3D40), Color(0xFF181B1C))
                                                                else -> listOf(Color.Gray, Color.Gray)
                                                            }
                                                        )
                                                    )
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(currentName, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }

                                DropdownMenu(
                                    expanded = dropdownExpanded,
                                    onDismissRequest = { dropdownExpanded = false }
                                ) {
                                    templates.forEach { temp ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (temp.first != "none") {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    Brush.linearGradient(
                                                                        when (temp.first) {
                                                                            "oceanic" -> listOf(Color(0xFF004B49), Color(0xFF0F2027))
                                                                            "sunset" -> listOf(Color(0xFFF12711), Color(0xFFF5AF19))
                                                                            "cosmic" -> listOf(Color(0xFF430089), Color(0xFF1E0038))
                                                                            "forest" -> listOf(Color(0xFF114B3E), Color(0xFF071F19))
                                                                            "slate" -> listOf(Color(0xFF3A3D40), Color(0xFF181B1C))
                                                                            else -> listOf(Color.Gray, Color.Gray)
                                                                        }
                                                                    )
                                                                )
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                    }
                                                    Text(temp.second, fontSize = 12.sp)
                                                }
                                            },
                                            onClick = {
                                                selectedTemplateId = temp.first
                                                dropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedTemplateId != "none") {
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Select Infographic Layout Style:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val styles = listOf(
                            Pair("classic", "Classic (Spheres Backdrop)"),
                            Pair("graph", "Growth Graph Infographic Overlay"),
                            Pair("slider", "Metric Progress Slider Overlay"),
                            Pair("quote", "Minimalist Quote Frame"),
                            Pair("network", "Tech Grid Network Dots")
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            var styleDropdownExpanded by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                    .clickable { styleDropdownExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val currentStyleName = styles.find { it.first == selectedStyleId }?.second ?: "Classic"
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val icon = when (selectedStyleId) {
                                            "graph" -> Icons.Default.BarChart
                                            "slider" -> Icons.Default.Timeline
                                            "quote" -> Icons.Default.FormatQuote
                                            "network" -> Icons.Default.Grid3x3
                                            else -> Icons.Default.Palette
                                        }
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(currentStyleName, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }

                                DropdownMenu(
                                    expanded = styleDropdownExpanded,
                                    onDismissRequest = { styleDropdownExpanded = false }
                                ) {
                                    styles.forEach { styleOpt ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    val icon = when (styleOpt.first) {
                                                        "graph" -> Icons.Default.BarChart
                                                        "slider" -> Icons.Default.Timeline
                                                        "quote" -> Icons.Default.FormatQuote
                                                        "network" -> Icons.Default.Grid3x3
                                                        else -> Icons.Default.Palette
                                                    }
                                                    Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(styleOpt.second, fontSize = 12.sp)
                                                }
                                            },
                                            onClick = {
                                                selectedStyleId = styleOpt.first
                                                styleDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Live Image Card Preview (No Gemini branding):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Live preview card!
                        VisualPostCard(
                            approvedText = draftEditableText,
                            templateId = "$selectedTemplateId:$selectedStyleId",
                            watermarkText = customWatermarkInput
                        )
                    }
                }
            }
        }

        // 3. Selection & Publishing Destinations
        item {
            Text(
                text = "Select Channels & Timeline",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Cross-Platform Cross-Posting",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Toggle the platforms where this post should publish.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val linkedinProfile = profiles.find { it.platformId == "linkedin" }
                    val facebookProfile = profiles.find { it.platformId == "facebook" }
                    val instagramProfile = profiles.find { it.platformId == "instagram" }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Toggle all connected:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    if (linkedinProfile?.isConnected == true) postToLinkedIn = true
                                    if (facebookProfile?.isConnected == true) postToFacebook = true
                                    if (instagramProfile?.isConnected == true) postToInstagram = true
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Select All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = {
                                    postToLinkedIn = false
                                    postToFacebook = false
                                    postToInstagram = false
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Clear All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    // LinkedIn Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = {}, colors = IconButtonDefaults.iconButtonColors(contentColor = LinkedInColor)) {
                                Icon(Icons.Default.Business, contentDescription = "LinkedIn", modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("LinkedIn Account", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (linkedinProfile?.isConnected == true) "Active: ${linkedinProfile.handle}" else "Disconnected",
                                    fontSize = 11.sp,
                                    color = if (linkedinProfile?.isConnected == true) SuccessColor else Color.Gray
                                )
                            }
                        }
                        Switch(
                            checked = postToLinkedIn,
                            onCheckedChange = { postToLinkedIn = it },
                            enabled = linkedinProfile?.isConnected == true,
                            modifier = Modifier.testTag("toggle_dest_linkedin")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                    // Facebook Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = {}, colors = IconButtonDefaults.iconButtonColors(contentColor = FacebookColor)) {
                                Icon(Icons.Default.Facebook, contentDescription = "Facebook", modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Facebook Page", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (facebookProfile?.isConnected == true) "Active: ${facebookProfile.handle}" else "No Account (Link in profiles tab)",
                                    fontSize = 11.sp,
                                    color = if (facebookProfile?.isConnected == true) SuccessColor else Color.Gray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Switch(
                            checked = postToFacebook,
                            onCheckedChange = { postToFacebook = it },
                            enabled = facebookProfile?.isConnected == true,
                            modifier = Modifier.testTag("toggle_dest_facebook")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                    // Instagram Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = {}, colors = IconButtonDefaults.iconButtonColors(contentColor = InstagramColor)) {
                                Icon(Icons.Default.CameraAlt, contentDescription = "Instagram", modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Instagram Profile", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (instagramProfile?.isConnected == true) "Active: ${instagramProfile.handle}" else "No Account (Link in profiles tab)",
                                    fontSize = 11.sp,
                                    color = if (instagramProfile?.isConnected == true) SuccessColor else Color.Gray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Switch(
                            checked = postToInstagram,
                            onCheckedChange = { postToInstagram = it },
                            enabled = instagramProfile?.isConnected == true,
                            modifier = Modifier.testTag("toggle_dest_instagram")
                        )
                    }
                }
            }
        }

        // Scheduling and Dispatch Configuration
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = "Schedule", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Schedule for Future Date", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Checkbox(
                            checked = isScheduled,
                            onCheckedChange = { isScheduled = it },
                            modifier = Modifier.testTag("checkbox_schedule")
                        )
                    }

                    AnimatedVisibility(visible = isScheduled) {
                        Column {
                            Text(
                                "Publish delay configuration:",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(1, 3, 7).forEach { dayValue ->
                                        FilterChip(
                                            selected = scheduleOptionDays == dayValue,
                                            onClick = { scheduleOptionDays = dayValue },
                                            label = { Text("+$dayValue day" + if (dayValue > 1) "s" else "", fontSize = 11.sp) }
                                        )
                                    }
                                }
                                Text(
                                    text = "Timer: $scheduleOptionDays day(s) later",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            if (isScheduled) {
                Button(
                    onClick = {
                        val finalSchedule = System.currentTimeMillis() + (scheduleOptionDays * 24L * 3600L * 1000L)
                        viewModel.saveDraft(
                            topic = topicInput,
                            text = draftEditableText,
                            toLinkedIn = postToLinkedIn,
                            toFacebook = postToFacebook,
                            toInstagram = postToInstagram,
                            scheduleTime = finalSchedule,
                            visualTemplateId = if (selectedTemplateId != "none") "$selectedTemplateId:$selectedStyleId" else null,
                            watermarkText = if (selectedTemplateId != "none") customWatermarkInput else null
                        )
                    },
                    enabled = draftEditableText.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_publish_post_draft"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add to Scheduled Queue",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.publishInstantly(
                                topic = topicInput,
                                text = draftEditableText,
                                toLinkedIn = postToLinkedIn,
                                toFacebook = postToFacebook,
                                toInstagram = postToInstagram,
                                visualTemplateId = if (selectedTemplateId != "none") "$selectedTemplateId:$selectedStyleId" else null,
                                watermarkText = if (selectedTemplateId != "none") customWatermarkInput else null
                            )
                        },
                        enabled = draftEditableText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_publish_post_draft"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Publish Instantly with One-Click",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.saveToLibrary(
                                topic = topicInput,
                                text = draftEditableText,
                                toLinkedIn = postToLinkedIn,
                                toFacebook = postToFacebook,
                                toInstagram = postToInstagram,
                                visualTemplateId = if (selectedTemplateId != "none") "$selectedTemplateId:$selectedStyleId" else null,
                                watermarkText = if (selectedTemplateId != "none") customWatermarkInput else null
                            )
                        },
                        enabled = draftEditableText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("btn_save_to_library"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save Draft to Library (Reuse Later)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        item {
            val localContext = LocalContext.current
            OutlinedButton(
                onClick = {
                    viewModel.shareTextToDeviceApps(localContext, draftEditableText)
                },
                enabled = draftEditableText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_publish_via_local_share"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Publish via Local App (Share Sheet)",
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// ==========================================
// SCREEN 2: ACTIVE QUEUE FEED PANEL
// ==========================================
@Composable
fun QueuePanel(
    posts: List<Post>,
    profiles: List<Profile>,
    onPublishNow: (Post) -> Unit,
    onDelete: (Int) -> Unit,
    onReusePost: (Post) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredPosts = remember(posts, selectedFilter) {
        when (selectedFilter) {
            "SAVED_LIBRARY" -> posts.filter { it.status == "SAVED_LIBRARY" || it.status == "DRAFT" }
            "SCHEDULED" -> posts.filter { it.status == "SCHEDULED" }
            "PUBLISHED" -> posts.filter { it.status == "PUBLISHED" }
            else -> posts
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Social Post Dispatch Queue & Library",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Manage saved drafts, reusable visual templates, and scheduled postings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                listOf(
                    Pair("ALL", "All (${posts.size})"),
                    Pair("SAVED_LIBRARY", "Library (${posts.count { it.status == "SAVED_LIBRARY" || it.status == "DRAFT" }})"),
                    Pair("SCHEDULED", "Scheduled (${posts.count { it.status == "SCHEDULED" }})"),
                    Pair("PUBLISHED", "Published (${posts.count { it.status == "PUBLISHED" }})")
                ).forEach { (filterType, label) ->
                    FilterChip(
                        selected = selectedFilter == filterType,
                        onClick = { selectedFilter = filterType },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }

        if (filteredPosts.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Grid3x3,
                        contentDescription = "Empty",
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No posts found in this section",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Use the AI Assistant tab to compose new posts and save them to your library.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(filteredPosts) { post ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Status Chips
                            val isLibrary = post.status == "SAVED_LIBRARY" || post.status == "DRAFT"
                            val displayStatus = if (isLibrary) "LIBRARY DRAFT" else post.status

                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = when {
                                    post.status == "PUBLISHED" -> SuccessColor.copy(alpha = 0.12f)
                                    post.status == "SCHEDULED" -> ScheduleColor.copy(alpha = 0.12f)
                                    isLibrary -> Color(0xFF007A78).copy(alpha = 0.12f)
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    val statusDotColor = when {
                                        post.status == "PUBLISHED" -> SuccessColor
                                        post.status == "SCHEDULED" -> ScheduleColor
                                        isLibrary -> Color(0xFF007A78)
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(statusDotColor)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = displayStatus,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusDotColor
                                    )
                                }
                            }

                            // Icons of targeted channels
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (post.postToLinkedIn) {
                                    Icon(Icons.Default.Business, contentDescription = "LinkedIn", tint = LinkedInColor, modifier = Modifier.size(15.dp))
                                }
                                if (post.postToFacebook) {
                                    Icon(Icons.Default.Facebook, contentDescription = "Facebook", tint = FacebookColor, modifier = Modifier.size(15.dp))
                                }
                                if (post.postToInstagram) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Instagram", tint = InstagramColor, modifier = Modifier.size(15.dp))
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDelete(post.id) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Topic Tag
                        Text(
                            text = "TOPIC: ${post.topic.uppercase()}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.5.sp
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Text or Visual Card Content
                        if (!post.visualTemplateId.isNullOrBlank()) {
                            VisualPostCard(
                                approvedText = post.approvedText,
                                templateId = post.visualTemplateId,
                                watermarkText = post.watermarkText ?: ""
                            )
                        } else {
                            Text(
                                text = post.approvedText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Detail timestamp & CTA Publish buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                if (post.status == "SCHEDULED" && post.scheduledTime > 0) {
                                    val sdf = SimpleDateFormat("MMM d, hh:mm a", Locale.US)
                                    Text(
                                        text = "📅 Auto-posts at: ${sdf.format(Date(post.scheduledTime))}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ScheduleColor
                                    )
                                } else {
                                    val sdf = SimpleDateFormat("MMM d, hh:mm a", Locale.US)
                                    Text(
                                        text = "Created: ${sdf.format(Date(post.createdTime))}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onReusePost(post) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reuse & Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                if (post.status != "PUBLISHED") {
                                    Button(
                                        onClick = { onPublishNow(post) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .testTag("one_click_publish_${post.id}")
                                    ) {
                                        Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Publish Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessColor, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Already Live", color = SuccessColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 3: DYNAMIC ACCOUNT BINDINGS & OAUTH
// ==========================================
@Composable
fun ChannelsPanel(
    profiles: List<Profile>,
    viewModel: SocialViewModel
) {
    var showOAuthWebView by remember { mutableStateOf(false) }
    var oauthUrlToLoad by remember { mutableStateOf("") }
    var oauthPlatformId by remember { mutableStateOf("") }

    val facebookPages by viewModel.facebookPages.collectAsState()
    val oauthError by viewModel.oauthError.collectAsState()
    val isOAuthProcessing by viewModel.isOAuthProcessing.collectAsState()

    val redirectUri = when (oauthPlatformId) {
        "linkedin" -> try { com.example.BuildConfig.LINKEDIN_REDIRECT_URI } catch (e: Exception) { "com.aistudio.socialpublisher://oauth" }
        else -> try { com.example.BuildConfig.FACEBOOK_REDIRECT_URI } catch (e: Exception) { "com.aistudio.socialpublisher://oauth" }
    }

    // Overlay dialogs
    if (showOAuthWebView && oauthUrlToLoad.isNotEmpty()) {
        OAuthWebViewDialog(
            url = oauthUrlToLoad,
            redirectUri = redirectUri,
            onCodeReceived = { code, state ->
                showOAuthWebView = false
                viewModel.handleAuthCode(oauthPlatformId, code, state)
            },
            onCancel = {
                showOAuthWebView = false
                oauthUrlToLoad = ""
                viewModel.clearOAuthError()
            }
        )
    }

    if (facebookPages.isNotEmpty()) {
        FacebookPageSelectorDialog(
            pages = facebookPages,
            onPageSelected = { page ->
                viewModel.selectFacebookPage(page)
            },
            onCancel = {
                viewModel.clearFacebookPages()
            }
        )
    }

    oauthError?.let { errorMsg ->
        OAuthErrorDialog(
            errorMsg = errorMsg,
            onDismiss = { viewModel.clearOAuthError() }
        )
    }

    if (isOAuthProcessing) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text("Processing Authentication...", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Exchanging tokens & updating profile...", fontSize = 13.sp)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Dynamic Account Bindings & OAuth",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Link actual professional channels via OAuth, configure real API credentials, or switch to simulated demo profiles in one click.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            val context = LocalContext.current
            val allConnected = profiles.all { it.isConnected }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (allConnected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (allConnected) Icons.Default.CloudDone else Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (allConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (allConnected) "Accounts Synced & Active!" else "1-Click Connect All Profiles",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (allConnected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (allConnected) "All channels are bound and ready for instant one-click cross-publishing." else "Connect LinkedIn, Facebook, and Instagram instantly with a single touch.",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (allConnected) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    if (!allConnected) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.connectAllProfiles(context) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp).testTag("btn_connect_all_profiles")
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Connect All Channels Now", fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        items(profiles) { profile ->
            val brandColor = when (profile.platformId) {
                "linkedin" -> LinkedInColor
                "facebook" -> FacebookColor
                else -> InstagramColor
            }
            val platformLogo = when (profile.platformId) {
                "linkedin" -> Icons.Default.Business
                "facebook" -> Icons.Default.Facebook
                else -> Icons.Default.CameraAlt
            }

            var showOAuthSettings by remember { mutableStateOf(false) }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (profile.isConnected) brandColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            // Avatar Picture
                            AsyncImage(
                                model = profile.avatarUrl,
                                contentDescription = "Avatar",
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentScale = ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = platformLogo,
                                        contentDescription = null,
                                        tint = brandColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = profile.platformId.replaceFirstChar { it.uppercase() },
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        color = brandColor
                                    )
                                }
                                Text(
                                    text = profile.displayName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = profile.handle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Connection Status Pill + Mode
                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = if (profile.isConnected) SuccessColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (profile.isConnected) "CONNECTED" else "MUTED",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (profile.isConnected) SuccessColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = if (profile.isRealMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (profile.isRealMode) "🔒 REAL OAUTH" else "🎮 DEMO MODE",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (profile.isRealMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Individual Platform Stats
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Audience", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (profile.isConnected) String.format("%,d", profile.followersCount) else "--",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Posts", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (profile.isConnected) profile.postsCount.toString() else "--",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Engagement", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (profile.isConnected) "${profile.engagementRate}%" else "--",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = brandColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action buttons (Toggle & Configure)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.toggleConnection(profile.platformId, profile.isConnected) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (profile.isConnected) MaterialTheme.colorScheme.errorContainer else brandColor,
                                contentColor = if (profile.isConnected) MaterialTheme.colorScheme.onErrorContainer else Color.White
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(38.dp)
                                .testTag("one_click_toggle_${profile.platformId}"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            val labelText = if (profile.isConnected) {
                                "Unsync Channel"
                            } else {
                                "1-Click Connect"
                            }
                            Text(text = labelText, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = { showOAuthSettings = !showOAuthSettings },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                if (showOAuthSettings) "Hide OAuth" else "Configure OAuth",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // --- Official OAuth 2.0 Direct Connection Buttons ---
                    if (profile.isConnected && profile.isRealMode) {
                        Button(
                            onClick = { viewModel.disconnectPlatform(profile.platformId) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .testTag("btn_disconnect_${profile.platformId}"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Disconnect & Clear Credentials", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    } else {
                        Button(
                            onClick = {
                                val url = viewModel.initiateOAuth(profile.platformId)
                                if (url.isNotEmpty()) {
                                    oauthUrlToLoad = url
                                    oauthPlatformId = profile.platformId
                                    showOAuthWebView = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brandColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .testTag("btn_connect_${profile.platformId}"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (profile.platformId) {
                                    "facebook" -> "Connect Facebook"
                                    "instagram" -> "Connect Instagram"
                                    else -> "Connect LinkedIn"
                                },
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Device App Integration controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val localContext = LocalContext.current
                        Button(
                            onClick = { viewModel.bindLocalDeviceApp(profile.platformId, localContext) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Android,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Detect & Connect App", fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }

                        OutlinedButton(
                            onClick = { viewModel.launchLocalDeviceApp(profile.platformId, localContext) },
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Launch,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Launch Device App", fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                    }

                    AnimatedVisibility(visible = showOAuthSettings) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                "Secure OAuth Configuration",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = brandColor
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            // Is Real Mode Switch
                            var isRealChecked by remember(profile.isRealMode) { mutableStateOf(profile.isRealMode) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Enable Real OAuth posting:", fontSize = 11.sp)
                                Switch(
                                    checked = isRealChecked,
                                    onCheckedChange = { isRealChecked = it }
                                )
                            }

                            if (isRealChecked) {
                                Spacer(modifier = Modifier.height(8.dp))

                                var displayNameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
                                var handleInput by remember(profile.handle) { mutableStateOf(profile.handle) }
                                var tokenInput by remember(profile.accessToken) { mutableStateOf(profile.accessToken ?: "") }
                                var pageIdInput by remember(profile.customPageId) { mutableStateOf(profile.customPageId ?: "") }

                                Text("Custom Display Name:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = displayNameInput,
                                    onValueChange = { displayNameInput = it },
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    textStyle = TextStyle(fontSize = 11.sp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text("Custom Handle / Username:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = handleInput,
                                    onValueChange = { handleInput = it },
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    textStyle = TextStyle(fontSize = 11.sp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text("Real OAuth Access Token Key:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = tokenInput,
                                    onValueChange = { tokenInput = it },
                                    placeholder = { Text("Paste User/Page Access Token...", fontSize = 10.sp) },
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    textStyle = TextStyle(fontSize = 11.sp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text("Real Page ID / Audience ID (Optional):", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = pageIdInput,
                                    onValueChange = { pageIdInput = it },
                                    placeholder = { Text("e.g. 1024567293", fontSize = 10.sp) },
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    textStyle = TextStyle(fontSize = 11.sp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = {
                                        viewModel.updateProfileOAuth(
                                            platformId = profile.platformId,
                                            isRealMode = true,
                                            accessToken = tokenInput,
                                            customHandle = handleInput,
                                            customDisplayName = displayNameInput
                                        )
                                        showOAuthSettings = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = brandColor),
                                    modifier = Modifier.fillMaxWidth().height(36.dp),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("Apply & Bind Credentials", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.updateProfileOAuth(
                                            platformId = profile.platformId,
                                            isRealMode = false,
                                            accessToken = null,
                                            customHandle = null,
                                            customDisplayName = null
                                        )
                                        showOAuthSettings = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.fillMaxWidth().height(36.dp),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("Revert to Mock Demo Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// OAUTH DIALOGS & OVERLAYS
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OAuthWebViewDialog(
    url: String,
    redirectUri: String,
    onCodeReceived: (code: String, state: String) -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Social Platform Authorization",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onCancel) {
                    Icon(Icons.Default.Close, contentDescription = "Close Dialog")
                }
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                AndroidView(
                    factory = { context ->
                        WebView(context).apply {
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                supportZoom()
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val currentUrl = request?.url?.toString() ?: ""
                                    if (currentUrl.startsWith(redirectUri)) {
                                        val uri = request?.url
                                        val code = uri?.getQueryParameter("code")
                                        val state = uri?.getQueryParameter("state")
                                        if (code != null) {
                                            onCodeReceived(code, state ?: "")
                                            return true
                                        }
                                    }
                                    return super.shouldOverrideUrlLoading(view, request)
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    val currentUrl = url ?: ""
                                    if (currentUrl.startsWith(redirectUri)) {
                                        val uri = android.net.Uri.parse(currentUrl)
                                        val code = uri.getQueryParameter("code")
                                        val state = uri.getQueryParameter("state")
                                        if (code != null) {
                                            onCodeReceived(code, state ?: "")
                                        }
                                    }
                                }
                            }
                            loadUrl(url)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        },
        confirmButton = {}
    )
}

@Composable
fun FacebookPageSelectorDialog(
    pages: List<com.example.data.api.OAuthClient.FacebookPage>,
    onPageSelected: (com.example.data.api.OAuthClient.FacebookPage) -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Column {
                Text(
                    text = "Select Facebook Page",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Select a Page to link with. If an Instagram Business/Creator account is connected, it will sync automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pages) { page ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPageSelected(page) }
                            .testTag("fb_page_option_${page.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pages,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = page.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "ID: ${page.id}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun OAuthErrorDialog(
    errorMsg: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Authentication Error",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 15.sp
                )
            }
        },
        text = {
            Text(
                text = errorMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Dismiss", fontWeight = FontWeight.Bold)
            }
        }
    )
}

// ==========================================
// SCREEN 4: PLATFORM ANALYTICS DASHBOARD
// ==========================================
@Composable
fun AnalyticsPanel(
    profiles: List<Profile>,
    analytics: List<AnalyticsSnapshot>,
    posts: List<Post>
) {
    val connectedProfiles = profiles.filter { it.isConnected }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Cross-Platform Insights",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Cross-profile reporting metrics based on live schedules and interactive posts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (connectedProfiles.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "No profiles connected! Connect your LinkedIn, Facebook, or Instagram accounts to unlock deep scheduled statistics.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        } else {
            // Aggregate totals cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activePlatformIds = connectedProfiles.map { it.platformId }
                    val activeAnalytics = analytics.filter { it.platformId in activePlatformIds }

                    val totalViews = activeAnalytics.sumOf { it.views }
                    val totalLikes = activeAnalytics.sumOf { it.likes }
                    val totalComments = activeAnalytics.sumOf { it.comments }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(10.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Total Views", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format("%,d", totalViews),
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(10.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Total Likes", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format("%,d", totalLikes),
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = SuccessColor
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(10.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Comments", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format("%,d", totalComments),
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Beautiful Custom Chart Visualizer
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Engagement Trend (Views & Reach)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = SuccessColor, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        // Custom drawn column bars
                        for (profile in connectedProfiles) {
                            val platformColor = when (profile.platformId) {
                                "linkedin" -> LinkedInColor
                                "facebook" -> FacebookColor
                                else -> InstagramColor
                            }
                            val platformSnaps = analytics.filter { it.platformId == profile.platformId }
                            val maxSnapViews = platformSnaps.maxOfOrNull { it.views } ?: 500

                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = profile.platformId.replaceFirstChar { it.uppercase() },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = platformColor
                                    )
                                    Text(
                                        text = "${platformSnaps.lastOrNull()?.views ?: 0} current views",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))

                                // Visual bar row representation
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(6.dp)
                                        )
                                ) {
                                    val currentViews = platformSnaps.lastOrNull()?.views ?: 0
                                    val percent = if (maxSnapViews > 0) currentViews.toFloat() / maxSnapViews.toFloat() else 0f
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(percent.coerceIn(0.1f, 1.0f))
                                            .background(platformColor, RoundedCornerShape(6.dp))
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Timestamps row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri").forEach { day ->
                                Text(day, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Platform Performance Comparison Cards
            item {
                Text(
                    text = "Profile Scorecards",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(connectedProfiles) { profile ->
                val platformColor = when (profile.platformId) {
                    "linkedin" -> LinkedInColor
                    "facebook" -> FacebookColor
                    else -> InstagramColor
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = platformColor.copy(alpha = 0.12f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                val platformIcon = when (profile.platformId) {
                                    "linkedin" -> Icons.Default.Business
                                    "facebook" -> Icons.Default.Facebook
                                    else -> Icons.Default.CameraAlt
                                }
                                Icon(
                                    platformIcon,
                                    contentDescription = null,
                                    tint = platformColor,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(profile.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${profile.handle} • Average conversion", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                             }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${profile.engagementRate}%",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = platformColor
                            )
                            Text("Engagement", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

fun splitTextForCards(text: String, maxCharsPerPage: Int = 180): List<String> {
    if (text.isBlank()) return listOf("")
    // Split by paragraphs first
    val paragraphs = text.split("\n").filter { it.isNotBlank() }
    val pages = mutableListOf<String>()
    var currentPage = StringBuilder()
    
    for (para in paragraphs) {
        if (currentPage.isNotEmpty() && currentPage.length + para.length > maxCharsPerPage) {
            pages.add(currentPage.toString().trim())
            currentPage = StringBuilder()
        }
        if (para.length > maxCharsPerPage) {
            // Split by sentences if a single paragraph is too long
            val sentences = para.split(Regex("(?<=[.!?])\\s+"))
            for (sentence in sentences) {
                if (currentPage.isNotEmpty() && currentPage.length + sentence.length > maxCharsPerPage) {
                    pages.add(currentPage.toString().trim())
                    currentPage = StringBuilder()
                }
                if (sentence.length > maxCharsPerPage) {
                    var index = 0
                    while (index < sentence.length) {
                        val end = minOf(index + maxCharsPerPage, sentence.length)
                        pages.add(sentence.substring(index, end).trim())
                        index = end
                    }
                } else {
                    if (currentPage.isNotEmpty()) currentPage.append(" ")
                    currentPage.append(sentence)
                }
            }
        } else {
            if (currentPage.isNotEmpty()) currentPage.append("\n")
            currentPage.append(para)
        }
    }
    if (currentPage.isNotEmpty()) {
        pages.add(currentPage.toString().trim())
    }
    return if (pages.isEmpty()) listOf("") else pages
}

@Composable
fun VisualPostCard(
    approvedText: String,
    templateId: String,
    watermarkText: String,
    modifier: Modifier = Modifier
) {
    val pages = remember(approvedText) { splitTextForCards(approvedText) }
    var activePage by remember { mutableStateOf(0) }
    if (activePage >= pages.size) {
        activePage = 0
    }
    
    val textToShow = pages.getOrNull(activePage) ?: ""
    
    // Parse combined packed template format "gradientTheme:styleLayout"
    val parts = templateId.split(":")
    val realTemplateId = parts.getOrNull(0) ?: "none"
    val styleId = parts.getOrNull(1) ?: "classic"
    
    val gradientColors = when (realTemplateId) {
        "oceanic" -> listOf(Color(0xFF004B49), Color(0xFF0F2027))
        "sunset" -> listOf(Color(0xFFF12711), Color(0xFFF5AF19))
        "cosmic" -> listOf(Color(0xFF430089), Color(0xFF1E0038))
        "forest" -> listOf(Color(0xFF114B3E), Color(0xFF071F19))
        "slate" -> listOf(Color(0xFF3A3D40), Color(0xFF181B1C))
        else -> listOf(Color(0xFF23262B), Color(0xFF1B1E23))
    }

    Column(modifier = modifier) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp, max = 260.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(gradientColors))
                    .padding(16.dp)
            ) {
                // Background Vector Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (styleId) {
                        "network" -> {
                            val dots = listOf(
                                Offset(size.width * 0.15f, size.height * 0.25f),
                                Offset(size.width * 0.35f, size.height * 0.75f),
                                Offset(size.width * 0.75f, size.height * 0.35f),
                                Offset(size.width * 0.88f, size.height * 0.82f),
                                Offset(size.width * 0.52f, size.height * 0.52f)
                            )
                            // Draw connecting lines
                            drawLine(Color.White.copy(alpha = 0.15f), dots[0], dots[4], strokeWidth = 2f)
                            drawLine(Color.White.copy(alpha = 0.15f), dots[1], dots[4], strokeWidth = 2f)
                            drawLine(Color.White.copy(alpha = 0.15f), dots[2], dots[4], strokeWidth = 2f)
                            drawLine(Color.White.copy(alpha = 0.15f), dots[3], dots[4], strokeWidth = 2f)
                            drawLine(Color.White.copy(alpha = 0.15f), dots[0], dots[1], strokeWidth = 2f)
                            drawLine(Color.White.copy(alpha = 0.15f), dots[2], dots[3], strokeWidth = 2f)
                            
                            // Draw nodes
                            dots.forEach { dot ->
                                drawCircle(Color.White.copy(alpha = 0.5f), radius = 8f, center = dot)
                                drawCircle(Color.White.copy(alpha = 0.18f), radius = 16f, center = dot)
                            }
                        }
                        "quote" -> {
                            // Draw elegant quotes frame boundaries
                            drawLine(
                                color = Color.White.copy(alpha = 0.2f),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 3f
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.2f),
                                start = Offset(0f, size.height),
                                end = Offset(size.width, size.height),
                                strokeWidth = 3f
                            )
                        }
                        else -> {
                            // Default "classic" backdrop
                            drawCircle(
                                color = Color.White.copy(alpha = 0.04f),
                                radius = this.size.minDimension * 0.4f,
                                center = Offset(this.size.width * 0.85f, this.size.height * 0.2f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.03f),
                                radius = this.size.minDimension * 0.55f,
                                center = Offset(this.size.width * 0.15f, this.size.height * 0.8f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (pages.size > 1) "SYNCOUT CAROUSEL CARD • PART ${activePage + 1}" else "SYNCOUT CREATIVE GRAPHIC",
                            style = TextStyle(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.6f),
                                letterSpacing = 1.sp
                            )
                        )
                        Icon(
                            imageVector = Icons.Default.FormatQuote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = textToShow.ifBlank { "Type or generate your professional draft above..." },
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 18.sp
                        ),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )

                    // Render Style-specific visual widgets
                    when (styleId) {
                        "graph" -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val stats = listOf(
                                    Pair("Reach", 0.85f),
                                    Pair("Likes", 0.65f),
                                    Pair("Shares", 0.45f),
                                    Pair("Growth", 0.90f)
                                )
                                stats.forEach { (label, ratio) ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .height(20.dp * ratio)
                                                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color(0xFFFFD700), Color(0xFFFF8C00))
                                                    )
                                                )
                                        )
                                        Text(
                                            text = label,
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        "slider" -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timeline,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD700),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "KPI Target Status",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(72.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(5.dp)
                                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(100.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(0.85f)
                                            .background(Color(0xFF81C784), RoundedCornerShape(100.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "85%",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Diamond,
                                contentDescription = null,
                                tint = Color(0xFFFFD700),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (watermarkText.isNotBlank()) watermarkText else "@MyBrand",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp
                                )
                            )
                        }

                        Surface(
                            color = Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = if (pages.size > 1) "Slide ${activePage + 1}/${pages.size}" else "Brand Verified",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
        
        if (pages.size > 1) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (activePage > 0) activePage-- },
                    enabled = activePage > 0,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Previous Card",
                        tint = if (activePage > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in pages.indices) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i == activePage) MaterialTheme.colorScheme.primary 
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                )
                        )
                    }
                }
                
                IconButton(
                    onClick = { if (activePage < pages.size - 1) activePage++ },
                    enabled = activePage < pages.size - 1,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Next Card",
                        tint = if (activePage < pages.size - 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    viewModel: SocialViewModel,
    onDismiss: () -> Unit
) {
    val customGeminiKey by viewModel.customGeminiKey.collectAsState()
    val defaultWatermarkText by viewModel.defaultWatermark.collectAsState()
    
    var tempKey by remember(customGeminiKey) { mutableStateOf(customGeminiKey) }
    var tempWatermark by remember(defaultWatermarkText) { mutableStateOf(defaultWatermarkText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "System Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Configure your API credentials and default brand watermark settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                // Gemini Key
                Text(
                    "Your Custom Gemini API Key:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = tempKey,
                    onValueChange = { tempKey = it },
                    placeholder = { Text("Paste your API key here...", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 12.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    singleLine = true
                )
                Text(
                    "This key is saved locally on your device and enables high-speed, direct Gemini AI generations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Default Watermark
                Text(
                    "Global Default Watermark / Handle:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = tempWatermark,
                    onValueChange = { tempWatermark = it },
                    placeholder = { Text("e.g. @MyBrand", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 12.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    singleLine = true
                )
                Text(
                    "Define your standard brand tag (e.g. @MyBrand) to display automatically on generated visual cards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.saveGeminiKey(tempKey.trim())
                    viewModel.saveDefaultWatermark(tempWatermark.trim())
                    onDismiss()
                }
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}
