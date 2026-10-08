package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Post
import com.example.data.model.TrendingPostItem
import com.example.data.model.TrendingPostsRepository
import com.example.data.model.VisualPostType
import com.example.notification.NotificationHelper
import com.example.ui.components.VisualPostCardRenderer
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SocialViewModel
import com.example.ui.viewmodel.VisualRecommendation
import com.example.util.ImageShareUtil

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.createNotificationChannels(this)
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

sealed class NavigationTab(val route: String, val title: String, val icon: ImageVector, val outlinedIcon: ImageVector) {
    object PostMaker : NavigationTab("maker", "Post Maker", Icons.Default.Create, Icons.Outlined.Create)
    object Trending : NavigationTab("trending", "Trending", Icons.Default.Whatshot, Icons.Outlined.Whatshot)
    object Library : NavigationTab("saved", "30d Saved", Icons.Default.Bookmark, Icons.Outlined.BookmarkBorder)
    object Notifications : NavigationTab("reminders", "Daily Alerts", Icons.Default.Notifications, Icons.Outlined.Notifications)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen() {
    val context = LocalContext.current
    val viewModel: SocialViewModel = viewModel()

    val currentProfileType by viewModel.currentProfileType.collectAsState()
    val freelanceWatermark by viewModel.freelanceWatermark.collectAsState()
    val learningWatermark by viewModel.learningWatermark.collectAsState()
    val visualType by viewModel.visualType.collectAsState()
    val selectedTopic by viewModel.selectedTopic.collectAsState()
    val generatedText by viewModel.generatedText.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val postEvent by viewModel.postResultEvent.collectAsState()
    val posts by viewModel.posts.collectAsState()

    var activeTab by remember { mutableStateOf<NavigationTab>(NavigationTab.PostMaker) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Request notification permission on Android 13+
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(context, "🔔 Daily post suggestions enabled!", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(postEvent) {
        postEvent?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearPostResultEvent()
        }
    }

    Scaffold(
        topBar = {
            // Sleek, compact top bar responsive to tall aspect ratios (Redmi 13)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Logo & Brand
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A66C2))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "PostMaker",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "LinkedIn • Insta/FB",
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Right: Compact Profile Pill & Settings
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            ) {
                                Row(modifier = Modifier.padding(2.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = if (currentProfileType == "FREELANCING") Color(0xFF0A66C2) else Color.Transparent,
                                        modifier = Modifier.clickable { viewModel.setProfileType("FREELANCING") }
                                    ) {
                                        Text(
                                            text = "💼 LinkedIn",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (currentProfileType == "FREELANCING") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = if (currentProfileType == "LEARNING") Color(0xFF9333EA) else Color.Transparent,
                                        modifier = Modifier.clickable { viewModel.setProfileType("LEARNING") }
                                    ) {
                                        Text(
                                            text = "🎓 Insta/FB",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (currentProfileType == "LEARNING") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier.size(36.dp).testTag("btn_settings")
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = "Watermarks & Settings", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), thickness = 0.5.dp)
                }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), thickness = 0.5.dp)
                NavigationBar(
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    val tabs = listOf(
                        NavigationTab.PostMaker,
                        NavigationTab.Trending,
                        NavigationTab.Library,
                        NavigationTab.Notifications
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
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("nav_item_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (activeTab) {
                NavigationTab.PostMaker -> CreatorScreen(
                    viewModel = viewModel,
                    currentProfileType = currentProfileType,
                    activeWatermark = viewModel.getActiveWatermark(),
                    visualType = visualType,
                    selectedTopic = selectedTopic,
                    generatedText = generatedText,
                    isGenerating = isGenerating,
                    onOpenSettings = { showSettingsDialog = true }
                )
                NavigationTab.Trending -> TrendingScreen(
                    onUseTemplate = { item ->
                        viewModel.useTrendingTemplate(item)
                        activeTab = NavigationTab.PostMaker
                    }
                )
                NavigationTab.Library -> SavedPostsScreen(
                    viewModel = viewModel,
                    posts = posts,
                    onReuse = { post ->
                        viewModel.updateSelectedTopic(post.topic)
                        viewModel.updateGeneratedText(post.approvedText)
                        viewModel.setVisualType(VisualPostType.fromKey(post.visualType))
                        viewModel.setProfileType(post.profileType)
                        activeTab = NavigationTab.PostMaker
                    }
                )
                NavigationTab.Notifications -> NotificationSettingsScreen(viewModel = viewModel)
            }
        }
    }

    if (showSettingsDialog) {
        WatermarkAndSettingsDialog(
            viewModel = viewModel,
            freelanceWatermark = freelanceWatermark,
            learningWatermark = learningWatermark,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

// ==========================================
// 1. POST MAKER WITH VISUAL CARDS & SHARING
// ==========================================
@Composable
fun CreatorScreen(
    viewModel: SocialViewModel,
    currentProfileType: String,
    activeWatermark: String,
    visualType: VisualPostType,
    selectedTopic: String,
    generatedText: String,
    isGenerating: Boolean,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var topicInput by remember { mutableStateOf(selectedTopic) }
    var draftText by remember { mutableStateOf(generatedText) }

    // State for Image Style Selector & Recommendation Dialog
    var showStyleSelectionDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTopic) { topicInput = selectedTopic }
    LaunchedEffect(generatedText) { draftText = generatedText }

    // Dynamic AI recommendation based on current topic & profile
    val recommendation: VisualRecommendation = remember(topicInput, currentProfileType) {
        viewModel.getRecommendation(topicInput, currentProfileType)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Slim status indicator row (compact, saves height on Redmi 13)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (currentProfileType == "FREELANCING") Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFA855F7).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, if (currentProfileType == "FREELANCING") Color(0xFF10B981).copy(alpha = 0.35f) else Color(0xFFA855F7).copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (currentProfileType == "FREELANCING") "💼 LinkedIn (Clients & MVPs)" else "🎓 Insta & FB (Teach Followers)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (currentProfileType == "FREELANCING") Color(0xFF059669) else Color(0xFF9333EA),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.clickable { onOpenSettings() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = activeWatermark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Topic Suggestions
        item {
            Text(
                text = if (currentProfileType == "FREELANCING") "🔥 Trending Client Topics:" else "💡 Trending Educational Topics for Followers:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            val suggestions = if (currentProfileType == "FREELANCING") {
                listOf(
                    "Delivering Web & AI MVP for client in 12 days",
                    "Why hourly billing loses you web dev clients",
                    "Modern client tech stack: Next.js + FastAPI",
                    "3 AI automations that save clients $4k/month"
                )
            } else {
                listOf(
                    "Full-Stack Web Dev & AI Engineer 2025 Roadmap",
                    "How AI Agent tool calling works (Swipe to Learn)",
                    "Learning Rust as a TypeScript/Python Developer",
                    "Daily Project Breakdown: How I built a SaaS MVP"
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(suggestions) { sug ->
                    SuggestionChip(
                        onClick = {
                            topicInput = sug
                            viewModel.updateSelectedTopic(sug)
                        },
                        label = { Text(sug, fontSize = 10.sp, maxLines = 1) }
                    )
                }
            }
        }

        // Topic Input Card
        item {
            OutlinedTextField(
                value = topicInput,
                onValueChange = {
                    topicInput = it
                    viewModel.updateSelectedTopic(it)
                },
                label = {
                    Text(
                        if (currentProfileType == "FREELANCING") "Client Project, Case Study or Value Offer" else "Concept, Daily Project or Roadmap to Teach Followers",
                        fontSize = 11.sp
                    )
                },
                placeholder = {
                    Text(
                        if (currentProfileType == "FREELANCING") "e.g. Shipped Next.js MVP in 12 days, value pricing vs hourly..." else "e.g. Explaining AI Agents in 4 steps, Fullstack roadmap for beginners...",
                        fontSize = 11.sp
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("input_topic"),
                maxLines = 2,
                shape = RoundedCornerShape(10.dp)
            )
        }

        // AI Trending Recommendation Highlight Card
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (currentProfileType == "FREELANCING") Color(0xFF0F2B23) else Color(0xFF26123D)
                ),
                border = BorderStroke(1.dp, if (currentProfileType == "FREELANCING") Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFFA855F7).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("💡", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Top Recommended Visual:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = Color(0xFF0EA5E9).copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = "⭐ ${recommendation.visualType.displayName}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = recommendation.reason,
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 15.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔥 ${recommendation.engagementTip}",
                            fontSize = 10.sp,
                            color = Color(0xFFFDE047),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )

                        if (visualType != recommendation.visualType) {
                            TextButton(
                                onClick = { viewModel.setVisualType(recommendation.visualType) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Apply Style", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                            }
                        }
                    }
                }
            }
        }

        // Visual Diagram Format Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Image Style:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Current: ${visualType.displayName}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(VisualPostType.entries) { type ->
                    val isSelected = visualType == type
                    val isRecommended = type == recommendation.visualType
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setVisualType(type) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isRecommended) {
                                    Text("⭐ ", fontSize = 10.sp)
                                }
                                Text(type.displayName.split(" ").first(), fontSize = 11.sp)
                            }
                        },
                        leadingIcon = {
                            if (isSelected) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp))
                        }
                    )
                }
            }
        }

        // Primary Generate Button & Style Selector Flow
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Button to open style chooser dialog with recommendation
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        showStyleSelectionDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(44.dp).testTag("btn_choose_style")
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Choose Style", fontSize = 11.sp)
                }

                // Main Generate Post + Image Button
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        showStyleSelectionDialog = true
                    },
                    enabled = topicInput.isNotBlank() && !isGenerating,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("btn_generate_post"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Creating Post + Image...", fontSize = 12.sp)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate Post + Image", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Live Visual Card Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Generated Image Preview:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "1080x1080 High-Res",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            VisualPostCardRenderer(
                visualType = visualType,
                title = topicInput,
                watermark = activeWatermark,
                profileType = currentProfileType
            )
        }

        // Action Buttons Row: Save to Device + Share + Copy
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // SAVE TO DEVICE BUTTON
                Button(
                    onClick = {
                        ImageShareUtil.saveImageToGallery(
                            context = context,
                            visualType = visualType,
                            title = topicInput,
                            watermark = activeWatermark,
                            profileType = currentProfileType
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("btn_save_image")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save to Device", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // SHARE READY POST BUTTON
                Button(
                    onClick = {
                        val shareCopy = if (draftText.isNotBlank()) draftText else topicInput
                        ImageShareUtil.sharePostWithImage(
                            context = context,
                            postText = shareCopy,
                            visualType = visualType,
                            title = topicInput,
                            watermark = activeWatermark,
                            profileType = currentProfileType
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A66C2)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("btn_share_linkedin")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Post", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // COPY TEXT BUTTON
                OutlinedButton(
                    onClick = {
                        val copyText = if (draftText.isNotBlank()) draftText else topicInput
                        ImageShareUtil.copyToClipboard(context, copyText)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(44.dp).testTag("btn_copy_post")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            }
        }

        // Generated Post Script / Copy Review
        if (draftText.isNotBlank()) {
            item {
                Text(
                    text = if (currentProfileType == "FREELANCING") "LinkedIn Post Copy (Client Acquisition):" else "Instagram & Facebook Post Copy (Educational):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedTextField(
                    value = draftText,
                    onValueChange = {
                        draftText = it
                        viewModel.updateGeneratedText(it)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }
    }

    // Interactive Style Selection & Recommendation Dialog
    if (showStyleSelectionDialog) {
        SelectImageStyleDialog(
            topic = topicInput,
            currentProfileType = currentProfileType,
            activeWatermark = activeWatermark,
            currentVisualType = visualType,
            recommendation = recommendation,
            onDismiss = { showStyleSelectionDialog = false },
            onConfirm = { chosenType ->
                viewModel.generatePostWithSelectedType(chosenType)
                showStyleSelectionDialog = false
            }
        )
    }
}

// ==========================================
// STYLE SELECTION & RECOMMENDATION DIALOG
// ==========================================
@Composable
fun SelectImageStyleDialog(
    topic: String,
    currentProfileType: String,
    activeWatermark: String,
    currentVisualType: VisualPostType,
    recommendation: VisualRecommendation,
    onDismiss: () -> Unit,
    onConfirm: (VisualPostType) -> Unit
) {
    var selectedType by remember { mutableStateOf(currentVisualType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("What kind of image do you want?", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (currentProfileType == "FREELANCING") "Optimized for LinkedIn Client Inquiries" else "Optimized for Instagram & Facebook Followers to Learn",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Top Recommendation Banner
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (currentProfileType == "FREELANCING") Color(0xFF0F2B23) else Color(0xFF26123D)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (currentProfileType == "FREELANCING") Color(0xFF10B981) else Color(0xFFA855F7))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("⭐", fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Top Recommended: ${recommendation.headline}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = recommendation.reason,
                            fontSize = 10.sp,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 14.sp
                        )
                    }
                }

                Text("Choose Visual Format:", fontSize = 11.sp, fontWeight = FontWeight.Bold)

                // Selectable Visual Options
                val options = listOf(
                    Triple(VisualPostType.FLOWCHART, "🔀 Flowchart", "Step-by-step logic, workflow & pipeline"),
                    Triple(VisualPostType.GRAPH, "📊 Graph / Stats", "Benchmark comparisons, metrics & ROI"),
                    Triple(VisualPostType.ROADMAP, "🗺️ Tech Roadmap", "Milestones, phases & learning path"),
                    Triple(VisualPostType.INFOGRAPHIC, "💡 Infographic", "Key takeaways & carousel highlights"),
                    Triple(VisualPostType.CHEATSHEET, "📑 Cheat Sheet", "DOs vs AVOIDs rules & syntax guide")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (type, label, desc) ->
                        val isSelected = selectedType == type
                        val isTopRec = type == recommendation.visualType
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedType = type }
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        if (isTopRec) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0xFFF59E0B).copy(alpha = 0.2f)
                                            ) {
                                                Text("TOP CHOICE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706), modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                            }
                                        }
                                    }
                                    Text(desc, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedType = type },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Watermark Notice
                Text(
                    text = "🏷️ Stamped with watermark: $activeWatermark",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedType) },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Generate Post + ${selectedType.displayName}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// ==========================================
// 2. TOP TRENDING POSTS PAGE
// ==========================================
@Composable
fun TrendingScreen(
    onUseTemplate: (TrendingPostItem) -> Unit
) {
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    val categories = listOf("All", "Client Attention", "Web Dev Trends", "Roadmaps", "AI & Agents", "Language Learning", "Daily Projects")

    val allTrending = TrendingPostsRepository.items
    val filtered = allTrending.filter { item ->
        if (selectedCategoryFilter == "All") true else item.category == selectedCategoryFilter
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "🔥 Top Trending Post Templates",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "High-performing viral hooks for LinkedIn clients and Instagram/FB audience learning.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategoryFilter == cat,
                    onClick = { selectedCategoryFilter = cat },
                    label = { Text(cat, fontSize = 11.sp) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered) { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = if (item.profileType == "FREELANCING") Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFA855F7).copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (item.profileType == "FREELANCING") "💼 LinkedIn (Clients)" else "🎓 Insta/FB (Audience)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.profileType == "FREELANCING") Color(0xFF059669) else Color(0xFF9333EA),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = item.engagementBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF59E0B)
                            )
                        }

                        Text(
                            text = item.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "💡 Viral Hook: \"${item.hookText}\"",
                                fontSize = 10.sp,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                modifier = Modifier.padding(6.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF0EA5E9).copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "📊 Visual: ${item.recommendedVisualType.displayName}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0284C7),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Button(
                                onClick = { onUseTemplate(item) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Use Template", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. SAVED POSTS (30-DAY AUTO RETENTION & BATCH DELETION)
// ==========================================
@Composable
fun SavedPostsScreen(
    viewModel: SocialViewModel,
    posts: List<Post>,
    onReuse: (Post) -> Unit
) {
    val context = LocalContext.current
    val isBatchMode by viewModel.isBatchSelectMode.collectAsState()
    val selectedIds by viewModel.selectedPostIds.collectAsState()

    var profileFilter by remember { mutableStateOf("ALL") }

    val filteredPosts = posts.filter {
        if (profileFilter == "ALL") true else it.profileType == profileFilter
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "📁 Saved Posts (30-Day Auto Purge)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${filteredPosts.size} posts saved locally",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = { viewModel.toggleBatchSelectMode() },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(34.dp).testTag("btn_toggle_batch")
            ) {
                Text(if (isBatchMode) "Done" else "Select Multiple", fontSize = 10.sp)
            }
        }

        // Filter Pills
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = profileFilter == "ALL",
                onClick = { profileFilter = "ALL" },
                label = { Text("All", fontSize = 11.sp) }
            )
            FilterChip(
                selected = profileFilter == "FREELANCING",
                onClick = { profileFilter = "FREELANCING" },
                label = { Text("💼 LinkedIn", fontSize = 11.sp) }
            )
            FilterChip(
                selected = profileFilter == "LEARNING",
                onClick = { profileFilter = "LEARNING" },
                label = { Text("🎓 Insta/FB", fontSize = 11.sp) }
            )
        }

        // Batch Action Bar
        if (isBatchMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedIds.size} Selected",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = { viewModel.selectAllPosts(filteredPosts.map { it.id }) },
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Select All", fontSize = 10.sp)
                        }
                        Button(
                            onClick = { viewModel.deleteSelectedPosts() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(6.dp),
                            enabled = selectedIds.isNotEmpty(),
                            modifier = Modifier.height(30.dp).testTag("btn_delete_batch")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete (${selectedIds.size})", fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        if (filteredPosts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No saved posts yet. Generate or use a trending template to save automatically for 30 days!",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredPosts) { post ->
                    val daysLeft = post.daysUntilExpiration()
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isBatchMode) {
                                        Checkbox(
                                            checked = selectedIds.contains(post.id),
                                            onCheckedChange = { viewModel.togglePostSelection(post.id) },
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (post.profileType == "FREELANCING") Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFA855F7).copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = if (post.profileType == "FREELANCING") "💼 LinkedIn" else "🎓 Insta/FB",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (post.profileType == "FREELANCING") Color(0xFF059669) else Color(0xFF9333EA),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = if (daysLeft < 5) Color(0xFFEF4444).copy(alpha = 0.15f) else Color(0xFF3B82F6).copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "⏳ Expires in $daysLeft days",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (daysLeft < 5) Color(0xFFEF4444) else Color(0xFF3B82F6),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = post.topic,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = post.approvedText,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Save to Device button on each saved post card
                                IconButton(
                                    onClick = {
                                        ImageShareUtil.saveImageToGallery(
                                            context = context,
                                            visualType = VisualPostType.fromKey(post.visualType),
                                            title = post.topic,
                                            watermark = post.watermarkText ?: "@MyProfile",
                                            profileType = post.profileType
                                        )
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = "Save to Device", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                }

                                IconButton(
                                    onClick = {
                                        ImageShareUtil.sharePostWithImage(
                                            context = context,
                                            postText = post.approvedText,
                                            visualType = VisualPostType.fromKey(post.visualType),
                                            title = post.topic,
                                            watermark = post.watermarkText ?: "@MyProfile",
                                            profileType = post.profileType
                                        )
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                                }
                                TextButton(onClick = { onReuse(post) }, modifier = Modifier.height(32.dp)) {
                                    Text("Edit / Load", fontSize = 10.sp)
                                }
                                IconButton(onClick = { viewModel.deletePost(post.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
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
// 4. DAILY NOTIFICATION SETTINGS (24H REMINDERS)
// ==========================================
@Composable
fun NotificationSettingsScreen(viewModel: SocialViewModel) {
    val freelanceHour by viewModel.freelanceNotifHour.collectAsState()
    val freelanceMinute by viewModel.freelanceNotifMinute.collectAsState()
    val freelanceEnabled by viewModel.freelanceNotifEnabled.collectAsState()

    val learningHour by viewModel.learningNotifHour.collectAsState()
    val learningMinute by viewModel.learningNotifMinute.collectAsState()
    val learningEnabled by viewModel.learningNotifEnabled.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "🔔 24-Hour Daily Post Reminders",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Receive 2 daily suggestions at your chosen times: one for client acquisition (LinkedIn) and one for audience teaching (Instagram/FB).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Notification 1: Freelancing (LinkedIn)
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("💼", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("LinkedIn Client Outreach Alert", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Client case studies, retainers & velocity", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = freelanceEnabled,
                            onCheckedChange = { viewModel.updateFreelanceNotificationSettings(it, freelanceHour, freelanceMinute) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Time: %02d:%02d".format(freelanceHour, freelanceMinute),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val nextHour = (freelanceHour + 1) % 24
                                    viewModel.updateFreelanceNotificationSettings(freelanceEnabled, nextHour, freelanceMinute)
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("+1 Hr", fontSize = 10.sp)
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.testNotification("FREELANCING") },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth().height(34.dp)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send Test LinkedIn Notification Now", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Notification 2: Learning (Instagram & Facebook)
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.4f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🎓", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Insta & FB Audience Learning Alert", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Web Dev roadmaps, tutorials & project breakdowns", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = learningEnabled,
                            onCheckedChange = { viewModel.updateLearningNotificationSettings(it, learningHour, learningMinute) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Time: %02d:%02d".format(learningHour, learningMinute),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val nextHour = (learningHour + 1) % 24
                                    viewModel.updateLearningNotificationSettings(learningEnabled, nextHour, learningMinute)
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("+1 Hr", fontSize = 10.sp)
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.testNotification("LEARNING") },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth().height(34.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send Test Insta/FB Notification Now", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. DUAL WATERMARK & SETTINGS DIALOG
// ==========================================
@Composable
fun WatermarkAndSettingsDialog(
    viewModel: SocialViewModel,
    freelanceWatermark: String,
    learningWatermark: String,
    onDismiss: () -> Unit
) {
    var fwInput by remember { mutableStateOf(freelanceWatermark) }
    var lwInput by remember { mutableStateOf(learningWatermark) }
    val customKey by viewModel.customGeminiKey.collectAsState()
    var geminiKeyInput by remember { mutableStateOf(customKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Watermarks & Branding Settings", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Configure independent watermarks for your two accounts:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = fwInput,
                    onValueChange = { fwInput = it },
                    label = { Text("💼 LinkedIn Watermark (Clients)", fontSize = 10.sp) },
                    placeholder = { Text("@FreelanceDev.Studio", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = lwInput,
                    onValueChange = { lwInput = it },
                    label = { Text("🎓 Insta & FB Watermark (Audience)", fontSize = 10.sp) },
                    placeholder = { Text("@CodeWithSubhan", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it },
                    label = { Text("Gemini API Key (Optional)", fontSize = 10.sp) },
                    placeholder = { Text("Enter key or leave blank for local templates", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.saveFreelanceWatermark(fwInput)
                    viewModel.saveLearningWatermark(lwInput)
                    if (geminiKeyInput.isNotBlank()) {
                        viewModel.saveGeminiKey(geminiKeyInput)
                    }
                    onDismiss()
                }
            ) {
                Text("Save Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
