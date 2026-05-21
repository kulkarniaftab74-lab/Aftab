package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
            
            MyApplicationTheme(darkTheme = isDarkTheme) {
                GsebStudyApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun GsebStudyApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val backstackSize by viewModel.backstackSize.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Material 3 ModalNavigationDrawer
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentScreen is Screen.Dashboard,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .width(320.dp)
                    .fillMaxHeight(),
                drawerContainerColor = MaterialTheme.colorScheme.background
            ) {
                GsebDrawerContent(
                    viewModel = viewModel,
                    onCloseDrawer = {
                        scope.launch {
                            drawerState.close()
                        }
                    }
                )
            }
        }
    ) {
        // Safe navigation handling for Android native back gestures
        BackHandler(enabled = backstackSize > 1) {
            viewModel.navigateBack()
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                GsebTopAppBar(
                    viewModel = viewModel,
                    currentScreen = currentScreen,
                    onMenuClick = {
                        scope.launch {
                            drawerState.open()
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "ScreenTransition"
                ) { screen ->
                    when (screen) {
                        is Screen.Dashboard -> {
                            DashboardScreen(viewModel = viewModel)
                        }
                        is Screen.AdminPanel -> {
                            AdminPanelScreen(viewModel = viewModel)
                        }
                        is Screen.Bookmarks -> {
                            BookmarksScreen(viewModel = viewModel)
                        }
                        is Screen.ClassSelection -> {
                            ClassSelectionScreen(
                                viewModel = viewModel,
                                category = screen.category,
                                medium = screen.medium
                            )
                        }
                        is Screen.SubjectSelection -> {
                            SubjectSelectionScreen(
                                viewModel = viewModel,
                                category = screen.category,
                                medium = screen.medium,
                                classNum = screen.classNum
                            )
                        }
                        is Screen.ResourceList -> {
                            ResourceListScreen(
                                viewModel = viewModel,
                                category = screen.category,
                                medium = screen.medium,
                                classNum = screen.classNum,
                                subjectId = screen.subjectId
                            )
                        }
                        is Screen.PdfReader -> {
                            PdfReaderScreen(
                                viewModel = viewModel,
                                item = screen.item,
                                category = screen.category,
                                medium = screen.medium,
                                classNum = screen.classNum,
                                subjectId = screen.subjectId
                            )
                        }
                        is Screen.VideoPlayer -> {
                            VideoPlayerScreen(
                                viewModel = viewModel,
                                item = screen.item
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------- APP BAR ----------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GsebTopAppBar(
    viewModel: MainViewModel,
    currentScreen: Screen,
    onMenuClick: () -> Unit
) {
    val context = LocalContext.current
    var showNotifDialog by remember { mutableStateOf(false) }

    val titleText = when (currentScreen) {
        is Screen.Dashboard -> "GSEB Books & Solutions"
        is Screen.Bookmarks -> "My Saved Resources"
        is Screen.AdminPanel -> "Admin Panel & Sync"
        is Screen.ClassSelection -> {
            if (currentScreen.category == "Papers") "GSEB Board Papers"
            else "GSEB Books (${currentScreen.medium})"
        }
        is Screen.SubjectSelection -> "Class ${currentScreen.classNum} Subjects"
        is Screen.ResourceList -> {
            val subjectName = GsebStaticData.subjects.find { it.id == currentScreen.subjectId }?.name ?: "Syllabus"
            "$subjectName (${currentScreen.category})"
        }
        is Screen.PdfReader -> "PDF Reader"
        is Screen.VideoPlayer -> "Video Lectures"
    }

    val isRoot = currentScreen is Screen.Dashboard

    TopAppBar(
        title = {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground
        ),
        navigationIcon = {
            if (isRoot) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("hamburger_menu")
                ) {
                    Icon(imageVector = Icons.Default.Menu, contentDescription = "Menu")
                }
            } else {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("app_bar_back")
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = {
            if (isRoot) {
                IconButton(
                    onClick = { viewModel.navigateTo(Screen.Bookmarks) },
                    modifier = Modifier.testTag("bookmarks_nav")
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmarks"
                    )
                }
                IconButton(
                    onClick = { showNotifDialog = true },
                    modifier = Modifier.testTag("notification_bell")
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications"
                        )
                        // Vibrant yellow indicator
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD54F))
                                .align(Alignment.TopEnd)
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = { viewModel.resetToDashboard() },
                    modifier = Modifier.testTag("home_nav")
                ) {
                    Icon(imageVector = Icons.Default.Home, contentDescription = "Home")
                }
            }
        }
    )

    if (showNotifDialog) {
        Dialog(onDismissRequest = { showNotifDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Announcement,
                        contentDescription = "Notif Icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Notifications & News",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Live notifications
                    NotificationItem(
                        title = "GSEB Board Results 2026",
                        desc = "March 2026 Board examination results will be declared online tomorrow at 8:00 AM."
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NotificationItem(
                        title = "syllabus updates",
                        desc = "Revised books & chapters for Gujarati Medium Classes 9-12 successfully imported."
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NotificationItem(
                        title = "March Previous Papers Added!",
                        desc = "GSEB 10th and 12th Board examinations question papers for year 2025 are live."
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { showNotifDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Okay, close")
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationItem(title: String, desc: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                RoundedCornerShape(8.dp)
            )
            .padding(10.dp)
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = desc,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            lineHeight = 16.sp
        )
    }
}

// ---------------------- DRAWER CONTENT ----------------------

@Composable
fun GsebDrawerContent(
    viewModel: MainViewModel,
    onCloseDrawer: () -> Unit
) {
    val context = LocalContext.current
    val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val feedbacks by viewModel.feedbacks.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()

    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showOtherAppsDialog by remember { mutableStateOf(false) }
    var showInbuiltReaderDialog by remember { mutableStateOf(false) }

    var secretTapCount by remember { mutableStateOf(0) }
    var showAdminPasscodeDialog by remember { mutableStateOf(false) }

    if (showAdminPasscodeDialog) {
        var inputPasscode by remember { mutableStateOf("") }
        val adminPasscodeVal by viewModel.adminPasscode.collectAsStateWithLifecycle()
        
        AlertDialog(
            onDismissRequest = { showAdminPasscodeDialog = false },
            title = { Text("Secure Admin Portal PIN") },
            text = {
                Column {
                    Text("This section is restricted to administrators and material content creators only. Please enter the secure admin PIN:")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputPasscode,
                        onValueChange = { inputPasscode = it },
                        label = { Text("Enter Admin Code") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputPasscode == adminPasscodeVal) {
                            showAdminPasscodeDialog = false
                            viewModel.isAdminUnlocked.value = true
                            Toast.makeText(context, "Access Granted. Admin unlocked!", Toast.LENGTH_SHORT).show()
                            onCloseDrawer()
                            viewModel.navigateTo(Screen.AdminPanel)
                        } else {
                            Toast.makeText(context, "Incorrect PIN. Access Denied.", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdminPasscodeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Navigation header (Matches colors and logo of NCERT Screenshot)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                    )
                )
                .padding(top = 40.dp, bottom = 24.dp, start = 20.dp, end = 20.dp)
        ) {
            Column {
                // Book badge icon
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                        .wrapContentSize(Alignment.Center)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = "App Logo",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "GSEB Books\n& Solutions",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = Color.White,
                    lineHeight = 28.sp
                )
                Text(
                    text = "Aftab Gujarat Educational Companion",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = if (com.example.ui.MainViewModel.IS_ADMIN_BUILD) {
                        Modifier.clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            secretTapCount++
                            if (secretTapCount >= 7) {
                                secretTapCount = 0
                                showAdminPasscodeDialog = true
                            }
                        }
                    } else Modifier
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main Tools Options
        Text(
            text = "Resources & Settings",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        // Dark Mode Toggle Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.toggleDarkTheme() }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Brightness4,
                    contentDescription = "Theme Icon",
                    tint = Color(0xFFFFB74D)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text("Dark Mode", fontWeight = FontWeight.Medium)
            }
            Switch(
                checked = isDarkTheme,
                onCheckedChange = { viewModel.toggleDarkTheme() },
                modifier = Modifier.testTag("dark_mode_toggle"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
        
        if (isAdminUnlocked) {
            DrawerItem(
                icon = Icons.Default.CloudSync,
                title = "Admin Panel & Cloud Sync",
                onClick = {
                    onCloseDrawer()
                    viewModel.navigateTo(Screen.AdminPanel)
                }
            )
        }

        DrawerItem(
            icon = Icons.Default.ChromeReaderMode,
            title = "Inbuilt Reader Instructions",
            onClick = {
                onCloseDrawer()
                showInbuiltReaderDialog = true
            }
        )

        DrawerItem(
            icon = Icons.Default.Share,
            title = "Share This App",
            onClick = {
                onCloseDrawer()
                val sendIntent: Intent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, "Accelerate your GSEB study preparation! Download the GSEB Books & Solutions app now for textbooks, past board papers, notes and video lectures.")
                    type = "text/plain"
                }
                val shareIntent = Intent.createChooser(sendIntent, "Share App via")
                context.startActivity(shareIntent)
            }
        )

        DrawerItem(
            icon = Icons.Default.RateReview,
            title = "Feedback for Improvement",
            onClick = {
                onCloseDrawer()
                showFeedbackDialog = true
            }
        )

        DrawerItem(
            icon = Icons.Default.PrivacyTip,
            title = "Privacy Policy",
            onClick = {
                onCloseDrawer()
                showPrivacyDialog = true
            }
        )

        DrawerItem(
            icon = Icons.Default.StarRate,
            title = "Rate It! It Motivate Us",
            onClick = {
                onCloseDrawer()
                showRatingDialog = true
            }
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))

        // Our Apps Section (Matches NCERT structure from drawer screen)
        Text(
            text = "Other Useful Study Apps",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
        )

        DrawerItem(
            icon = Icons.Default.CollectionsBookmark,
            title = "NCERT Hindi Books",
            onClick = {
                onCloseDrawer()
                showOtherAppsDialog = true
            }
        )

        DrawerItem(
            icon = Icons.Default.LibraryBooks,
            title = "NEET Solved Papers",
            onClick = {
                onCloseDrawer()
                showOtherAppsDialog = true
            }
        )

        DrawerItem(
            icon = Icons.Default.School,
            title = "All UPSC Papers Prelims & Mains",
            onClick = {
                onCloseDrawer()
                showOtherAppsDialog = true
            }
        )

        DrawerItem(
            icon = Icons.Default.Storefront,
            title = "More Android Books Apps",
            onClick = {
                onCloseDrawer()
                showOtherAppsDialog = true
            }
        )

        Spacer(modifier = Modifier.height(30.dp))
    }

    // ------------------- DRAWER DIALOG IMPLEMENTATIONS -------------------

    if (showInbuiltReaderDialog) {
        Dialog(onDismissRequest = { showInbuiltReaderDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.ChromeReaderMode, contentDescription = "Reader", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Inbuilt PDF Reader", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "This app features an ultra-responsive inbuilt PDF reader that allows GSEB students to easily read and review files on minor devices.\n\n" +
                                "• Full screen scrolling\n" +
                                "• Smart Night Mode filter for stress-free learning\n" +
                                "• Instant offline support after bookmarking\n" +
                                "• Page indicators with smart progress bookmarking",
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { showInbuiltReaderDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Awesome")
                    }
                }
            }
        }
    }

    if (showFeedbackDialog) {
        var reviewerName by remember { mutableStateOf("") }
        var reviewText by remember { mutableStateOf("") }
        var selectedRating by remember { mutableIntStateOf(5) }

        Dialog(onDismissRequest = { showFeedbackDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Share Feedback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = reviewerName,
                        onValueChange = { reviewerName = it },
                        label = { Text("Your Name") },
                        placeholder = { Text("E.g. Aftab") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = reviewText,
                        onValueChange = { reviewText = it },
                        label = { Text("How can we improve?") },
                        placeholder = { Text("Please write suggestions for books or features") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Primary Rating", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        for (star in 1..5) {
                            IconButton(onClick = { selectedRating = star }) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Star $star",
                                    tint = if (star <= selectedRating) Color(0xFFFFC107) else Color.LightGray,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showFeedbackDialog = false }) {
                            Text("Cancel", color = Color.Gray)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                viewModel.submitFeedback(reviewerName, reviewText, selectedRating)
                                Toast.makeText(context, "Thank you for supporting Gseb Board studies!", Toast.LENGTH_SHORT).show()
                                showFeedbackDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Submit feedback")
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        Dialog(onDismissRequest = { showPrivacyDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Privacy Policy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "We cherish your educational privacy. This application:\n\n" +
                                "1. Does NOT harvest or collect personal coordinates or data.\n" +
                                "2. Saves bookmarks, ratings, and themes strictly locally in the local SQLite database.\n" +
                                "3. Downloads textbooks and papers locally into system cache for super quick load times without redundant internet consumption.\n" +
                                "4. Adheres fully to General Data Protection rules.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { showPrivacyDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Read and Accept")
                    }
                }
            }
        }
    }

    if (showRatingDialog) {
        Dialog(onDismissRequest = { showRatingDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.ThumbUpAlt,
                        contentDescription = "Motivate Board Logo",
                        tint = Color(0xFFFFB74D),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Rate Our App!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "We are dedicated to providing FREE study materials to Gujarat GSEB Board students. Please support us with a nice stellar rating on the Play Store!",
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        repeat(5) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Active Star",
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Row {
                        TextButton(onClick = { showRatingDialog = false }) {
                            Text("Later", color = Color.Gray)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = {
                                Toast.makeText(context, "Thanks! Redirecting to App Rating Store...", Toast.LENGTH_SHORT).show()
                                showRatingDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Stellar 5 Stars!")
                        }
                    }
                }
            }
        }
    }

    if (showOtherAppsDialog) {
        Dialog(onDismissRequest = { showOtherAppsDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.AppShortcut,
                        contentDescription = "Stores Apps",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Other Outstanding Apps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Get our companion apps directly on Google Play! Complete packages for CBSE, NEET Solved exam preparation, UPSC archives, and Hindi translation study textbooks.",
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { showOtherAppsDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Explore on Play Store")
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
        )
    }
}

// ---------------------- MAIN DASHBOARD SCREEN ----------------------

@Composable
fun DashboardScreen(viewModel: MainViewModel) {
    val feedbacks by viewModel.feedbacks.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        val width = maxWidth
        // Responsive columns depending on screen size (Portrait mobile: 2 cols, Landscape/Tablets: 3-4 cols)
        val columns = if (width > 600.dp) GridCells.Fixed(3) else GridCells.Fixed(2)

        LazyVerticalGrid(
            columns = columns,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Live Banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                DashboardBanner()
            }

            // Grid Items (Same exact structured sequence as screenshot)
            item {
                DashboardGridCard(
                    title = "GSEB Books\n(Gujarati Medium)",
                    subTitle = "માધ્યમ પુસ્તકો",
                    iconType = "guj_books",
                    backgroundColor = Color(0xFFE3F2FD),
                    onClick = {
                        viewModel.navigateTo(Screen.ClassSelection(category = "Books", medium = "Gujarati"))
                    },
                    tag = "guj_books_card"
                )
            }

            item {
                DashboardGridCard(
                    title = "GSEB Books\n(English Medium)",
                    subTitle = "English textbooks",
                    iconType = "eng_books",
                    backgroundColor = Color(0xFFFFF3E0),
                    onClick = {
                        viewModel.navigateTo(Screen.ClassSelection(category = "Books", medium = "English"))
                    },
                    tag = "eng_books_card"
                )
            }

            item {
                DashboardGridCard(
                    title = "GSEB Solutions",
                    subTitle = "Exercise guides",
                    iconType = "solutions",
                    backgroundColor = Color(0xFFEDE7F6),
                    onClick = {
                        // Default English medium for solutions
                        viewModel.navigateTo(Screen.ClassSelection(category = "Solutions", medium = "English"))
                    },
                    tag = "solutions_card"
                )
            }

            item {
                DashboardGridCard(
                    title = "GSEB Notes",
                    subTitle = "Quick revision",
                    iconType = "notes",
                    backgroundColor = Color(0xFFF1F8E9),
                    onClick = {
                        viewModel.navigateTo(Screen.ClassSelection(category = "Notes", medium = "English"))
                    },
                    tag = "notes_card"
                )
            }

            item {
                DashboardGridCard(
                    title = "GSEB Videos",
                    subTitle = "Online lectures",
                    iconType = "videos",
                    backgroundColor = Color(0xFFFFEBEE),
                    onClick = {
                        viewModel.navigateTo(Screen.ClassSelection(category = "Videos", medium = "English"))
                    },
                    tag = "videos_card"
                )
            }

            item {
                DashboardGridCard(
                    title = "GSEB Previous\nYear Papers",
                    subTitle = "Added board papers!",
                    iconType = "papers",
                    backgroundColor = Color(0xFFE0F2F1),
                    onClick = {
                        viewModel.navigateTo(Screen.ClassSelection(category = "Papers", medium = "English"))
                    },
                    tag = "papers_card"
                )
            }

            // Reviews list in Dashboard if they exist to show offline reactive feature
            if (feedbacks.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = "My Reviews & Notes",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        feedbacks.take(3).forEach { feed ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(feed.reviewerName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(feed.comment, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                    }
                                    Row {
                                        repeat(feed.rating) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = "Rating",
                                                tint = Color(0xFFFFC107),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Standard space at bottom
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Gujarat GSEB Board • Powered by Aftab Craft",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardBanner() {
    val isDarkTheme = MaterialTheme.colorScheme.primary == Color(0xFFD0BCFF)
    val cardBg = if (isDarkTheme) Color(0xFF2E2A36) else Color(0xFFEADDFF)
    val cardOnBg = if (isDarkTheme) Color(0xFFEADDFF) else Color(0xFF21005D)
    val badgeBg = if (isDarkTheme) Color(0xFFD0BCFF).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.5f)
    val buttonBg = if (isDarkTheme) Color(0xFFD0BCFF) else Color(0xFF6750A4)
    val buttonText = if (isDarkTheme) Color(0xFF21005D) else Color.White

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Decorative right blurry shape
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 10.dp)
                    .background(
                        color = if (isDarkTheme) Color(0xFF4F378B).copy(alpha = 0.3f) else Color(0xFFD0BCFF).copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .background(badgeBg, RoundedCornerShape(100.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "2026 Exam Prep",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cardOnBg
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Master Your\nBoard Finals",
                        color = cardOnBg,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 26.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Complete study materials & solutions compiled offline for GSEB preparation.",
                        color = cardOnBg.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(buttonBg)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Get Started",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = buttonText
                        )
                    }
                }
                
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = "Board Icon",
                    tint = cardOnBg.copy(alpha = 0.1f),
                    modifier = Modifier
                        .size(80.dp)
                        .padding(start = 8.dp)
                )
            }
        }
    }
}

// Custom Grid Card design mimicking screen 1 screenshot
@Composable
fun DashboardGridCard(
    title: String,
    subTitle: String,
    iconType: String,
    backgroundColor: Color,
    onClick: () -> Unit,
    tag: String
) {
    val isDarkTheme = MaterialTheme.colorScheme.primary == Color(0xFFD0BCFF)
    val isPapers = iconType == "papers"
    val cardBg = if (isDarkTheme) Color(0xFF211F26) else {
        if (isPapers) Color(0xFFF7F2FA) else Color(0xFFF3EDF7)
    }
    val borderColor = if (isDarkTheme) {
        if (isPapers) Color(0xFFD0BCFF) else Color(0xFF35333B)
    } else {
        if (isPapers) Color(0xFF6750A4) else Color(0xFFE6E0E9)
    }
    val borderWidth = if (isPapers) 2.dp else 1.dp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .shadow(if (isPapers) 4.dp else 1.dp, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(borderWidth, borderColor),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Elegant custom Canvas icons to match screenshots
                GsebCanvasIcon(
                    type = iconType,
                    backgroundColor = backgroundColor,
                    modifier = Modifier.size(54.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isPapers) FontWeight.ExtraBold else FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = if (isPapers && !isDarkTheme) Color(0xFF21005D) else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                Text(
                    text = subTitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center
                )
            }

            // Top-right "New" Tag for PY Papers
            if (isPapers) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 8.dp)
                        .background(Color(0xFFB3261E), RoundedCornerShape(100.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "NEW",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

// ---------------------- CUSTOM CANVAS ICONS ----------------------

@Composable
fun GsebCanvasIcon(
    type: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            when (type) {
                "guj_books" -> {
                    // Overlapping multi-colored books
                    // Draw red book spine
                    drawRect(
                        color = Color(0xFFD32F2F),
                        topLeft = Offset(width * 0.15f, height * 0.2f),
                        size = Size(width * 0.18f, height * 0.7f)
                    )
                    // Draw blue book spine
                    drawRect(
                        color = Color(0xFF1976D2),
                        topLeft = Offset(width * 0.38f, height * 0.1f),
                        size = Size(Size(width * 0.2f, height * 0.8f).width, Size(width * 0.2f, height * 0.8f).height)
                    )
                    // Draw green book spine tilted
                    drawRect(
                        color = Color(0xFF388E3C),
                        topLeft = Offset(width * 0.65f, height * 0.15f),
                        size = Size(width * 0.18f, height * 0.75f)
                    )
                    // White binding lines
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(width * 0.38f, height * 0.25f),
                        size = Size(width * 0.2f, height * 0.06f)
                    )
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(width * 0.38f, height * 0.65f),
                        size = Size(width * 0.2f, height * 0.06f)
                    )
                }
                "eng_books" -> {
                    // Tilted books stack
                    val path1 = Path().apply {
                        moveTo(width * 0.1f, height * 0.3f)
                        lineTo(width * 0.8f, height * 0.3f)
                        lineTo(width * 0.8f, height * 0.45f)
                        lineTo(width * 0.1f, height * 0.45f)
                        close()
                    }
                    drawPath(path1, Color(0xFFE64A19))

                    val path2 = Path().apply {
                        moveTo(width * 0.2f, height * 0.5f)
                        lineTo(width * 0.9f, height * 0.5f)
                        lineTo(width * 0.9f, height * 0.65f)
                        lineTo(width * 0.2f, height * 0.65f)
                        close()
                    }
                    drawPath(path2, Color(0xFF00796B))
                }
                "solutions" -> {
                    // Ideas/Pencil drawing and small bulb
                    drawCircle(
                        color = Color(0xFFFFA000),
                        radius = width * 0.22f,
                        center = Offset(width * 0.5f, height * 0.44f)
                    )
                    drawRect(
                        color = Color(0xFFB0BEC5),
                        topLeft = Offset(width * 0.42f, height * 0.66f),
                        size = Size(width * 0.16f, height * 0.14f)
                    )
                    // Drawing glowing streaks
                    drawLine(
                        color = Color(0xFFFFA000),
                        start = Offset(width * 0.15f, height * 0.2f),
                        end = Offset(width * 0.3f, height * 0.3f),
                        strokeWidth = 3f
                    )
                    drawLine(
                        color = Color(0xFFFFA000),
                        start = Offset(width * 0.85f, height * 0.2f),
                        end = Offset(width * 0.7f, height * 0.3f),
                        strokeWidth = 3f
                    )
                    drawLine(
                        color = Color(0xFFFFA000),
                        start = Offset(width * 0.5f, height * 0.08f),
                        end = Offset(width * 0.5f, height * 0.18f),
                        strokeWidth = 3f
                    )
                }
                "notes" -> {
                    // Notepad with page rules clipboard
                    drawRoundRect(
                        color = Color(0xFFD1C4E9),
                        topLeft = Offset(width * 0.15f, height * 0.22f),
                        size = Size(width * 0.7f, height * 0.66f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Clip outline
                    drawRect(
                        color = Color(0xFF512DA8),
                        topLeft = Offset(width * 0.35f, height * 0.1f),
                        size = Size(width * 0.3f, height * 0.12f)
                    )
                    // Rules lines
                    drawLine(Color(0xFF512DA8), Offset(width * 0.25f, height * 0.38f), Offset(width * 0.75f, height * 0.38f), 3f)
                    drawLine(Color(0xFF512DA8), Offset(width * 0.25f, height * 0.52f), Offset(width * 0.75f, height * 0.52f), 3f)
                    drawLine(Color(0xFF512DA8), Offset(width * 0.25f, height * 0.66f), Offset(width * 0.75f, height * 0.66f), 3f)
                }
                "videos" -> {
                    // Play icon inside round button
                    drawCircle(
                        color = Color(0xFFD32F2F),
                        radius = width * 0.44f,
                        center = Offset(width * 0.5f, height * 0.5f)
                    )
                    // Triangle play button
                    val playPath = Path().apply {
                        moveTo(width * 0.4f, height * 0.33f)
                        lineTo(width * 0.7f, height * 0.5f)
                        lineTo(width * 0.4f, height * 0.67f)
                        close()
                    }
                    drawPath(playPath, Color.White)
                }
                "papers" -> {
                    // CBSE board checklist document card
                    drawRoundRect(
                        color = Color(0xFFB2DFDB),
                        topLeft = Offset(width * 0.16f, height * 0.16f),
                        size = Size(width * 0.68f, height * 0.68f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Checkbox 1
                    drawRect(
                        color = Color(0xFF004D40),
                        topLeft = Offset(width * 0.26f, height * 0.32f),
                        size = Size(width * 0.12f, height * 0.12f)
                    )
                    drawLine(Color(0xFF004D40), Offset(width * 0.44f, height * 0.38f), Offset(width * 0.78f, height * 0.38f), 4f)
                    // Checkbox 2
                    drawRect(
                        color = Color(0xFF004D40),
                        topLeft = Offset(width * 0.26f, height * 0.56f),
                        size = Size(width * 0.12f, height * 0.12f)
                    )
                    drawLine(Color(0xFF004D40), Offset(width * 0.44f, height * 0.62f), Offset(width * 0.78f, height * 0.62f), 4f)
                }
            }
        }
    }
}

// ---------------------- CLASS SELECTION SCREEN ----------------------

@Composable
fun ClassSelectionScreen(
    viewModel: MainViewModel,
    category: String,
    medium: String
) {
    val classes = GsebStaticData.classes

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        val width = maxWidth
        val columns = if (width > 600.dp) GridCells.Fixed(3) else GridCells.Fixed(2)

        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "${if (category == "Papers") "Add Previous Year Paper" else "Choose GSEB Textbook"}: $medium Medium",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyVerticalGrid(
                columns = columns,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(classes) { gsebClass ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .shadow(1.dp, RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.navigateTo(
                                    Screen.SubjectSelection(
                                        category = category,
                                        medium = medium,
                                        classNum = gsebClass.num
                                    )
                                )
                            }
                            .testTag("class_${gsebClass.num}_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // High contrast circular badge mimicking screen 3
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(gsebClass.badgeColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = gsebClass.num.toString(),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = gsebClass.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Syllabus, Papers & Chs",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------- SUBJECT SELECTION SCREEN ----------------------

@Composable
fun SubjectSelectionScreen(
    viewModel: MainViewModel,
    category: String,
    medium: String,
    classNum: Int
) {
    val subjects = GsebStaticData.subjects

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        val width = maxWidth
        val columns = if (width > 600.dp) GridCells.Fixed(3) else GridCells.Fixed(2)

        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Class $classNum Subjects - $medium Medium",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyVerticalGrid(
                columns = columns,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(subjects) { subject ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .shadow(1.dp, RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.navigateTo(
                                    Screen.ResourceList(
                                        category = category,
                                        medium = medium,
                                        classNum = classNum,
                                        subjectId = subject.id
                                    )
                                )
                            }
                            .testTag("subject_${subject.id}_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Circular Initial-letter badge mimicking screen 4
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(subject.color.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = subject.letter,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = subject.color,
                                    fontSize = 22.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = subject.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Click to open chapters",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------- RESOURCE LIST SCREEN ----------------------

@Composable
fun ResourceListScreen(
    viewModel: MainViewModel,
    category: String,
    medium: String,
    classNum: Int,
    subjectId: String
) {
    val customItemsList by viewModel.customItems.collectAsStateWithLifecycle()
    val items = remember(category, medium, classNum, subjectId, customItemsList) {
        val staticList = GsebStaticData.getSyllabusItems(category, medium, classNum, subjectId)
        val filteredCustom = customItemsList.filter {
            it.category == category &&
            it.medium == medium &&
            it.classNum == classNum &&
            it.subjectId == subjectId
        }.map {
            SyllabusItem(
                id = it.id,
                title = it.title,
                size = it.size,
                pages = it.pages,
                category = it.category,
                extraDescription = it.extraDescription,
                downloadPath = it.downloadPath
            )
        }
        staticList + filteredCustom
    }

    val downloadedItems by viewModel.downloadedItems.collectAsStateWithLifecycle()
    val progresses by viewModel.downloadProgresses.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    val filteredItems = items.filter { it.title.lowercase().contains(searchQuery.lowercase()) }

    val subjectName = GsebStaticData.subjects.find { it.id == subjectId }?.name ?: "Subject"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Upper Subject header summary
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "$medium Medium • Class $classNum • $subjectName",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${if (category == "Papers") "Board Exam Papers" else "Curated $category"} Study Archive",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Fully responsive searchbar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by title/year...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_field"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Main List
        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudQueue,
                            contentDescription = "Coming Soon",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Uploading Soon...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "We are continuously compiling and uploading GSEB $category materials for Class $classNum ($medium Medium $subjectName). Stay tuned, these are uploading soon!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No study items found matching '$searchQuery'.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredItems) { item ->
                    val isDownloaded = downloadedItems.contains(item.id)
                    val progress = progresses[item.id] ?: 0

                    val bookmarked by viewModel.isBookmarked(
                        category = category,
                        medium = medium,
                        className = "Class $classNum",
                        subjectName = subjectName,
                        item = item
                    ).collectAsStateWithLifecycle(initialValue = false)

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(1.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (category == "Videos") "Duration: ${item.size}" else "Size: ${item.size} • Pages: ${item.pages}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }

                                Row {
                                    // Bookmark button
                                    IconButton(
                                        onClick = {
                                            viewModel.toggleBookmark(
                                                category = category,
                                                medium = medium,
                                                className = "Class $classNum",
                                                subjectName = subjectName,
                                                item = item
                                            )
                                        },
                                        modifier = Modifier.testTag("bookmark_btn_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "Save Resource",
                                            tint = if (bookmarked) MaterialTheme.colorScheme.primary else Color.Gray
                                        )
                                    }

                                    // Download or Action icon
                                    if (category != "Videos") {
                                        if (isDownloaded) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Downloaded Offline",
                                                tint = Color(0xFF4CAF50),
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        } else if (progress > 0) {
                                            CircularProgressIndicator(
                                                progress = { progress / 100f },
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .padding(12.dp),
                                                color = MaterialTheme.colorScheme.primary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            IconButton(
                                                onClick = { viewModel.performSimulatedDownload(item.id) },
                                                modifier = Modifier.testTag("download_btn_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.FileDownload,
                                                    contentDescription = "Download Item",
                                                    tint = Color.Gray
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.extraDescription,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Action buttons (Match beautiful education apps)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (category == "Videos") {
                                    Button(
                                        onClick = { viewModel.navigateTo(Screen.VideoPlayer(item, category, medium, classNum, subjectId)) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Play")
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Play Lecture")
                                    }
                                } else {
                                    if (isDownloaded) {
                                        Button(
                                            onClick = { viewModel.navigateTo(Screen.PdfReader(item, category, medium, classNum, subjectId)) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Read Offline")
                                        }
                                    } else {
                                        Button(
                                            onClick = { viewModel.navigateTo(Screen.PdfReader(item, category, medium, classNum, subjectId)) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Read Online")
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
}

// ---------------------- SAVED BOOKMARKS SCREEN ----------------------

@Composable
fun BookmarksScreen(viewModel: MainViewModel) {
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    var searchBookmark by remember { mutableStateOf("") }
    val filteredBookmarks = bookmarks.filter {
        it.itemName.lowercase().contains(searchBookmark.lowercase()) ||
        it.subjectName.lowercase().contains(searchBookmark.lowercase())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Text(
            text = "My Saved Study Material",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        OutlinedTextField(
            value = searchBookmark,
            onValueChange = { searchBookmark = it },
            placeholder = { Text("Search saved materials...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        if (filteredBookmarks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = "Empty",
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (bookmarks.isEmpty()) "You haven't bookmarked any materials yet." else "No matches found.",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredBookmarks) { bookmark ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = bookmark.category,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${bookmark.medium} Medium",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = bookmark.itemName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${bookmark.className} • ${bookmark.subjectName}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }

                            IconButton(
                                onClick = {
                                    // Construct the mock resource to let toggle remove it
                                    val mockItem = SyllabusItem(
                                        id = bookmark.id.substringAfterLast("_"), // Extract original item ID safely
                                        title = bookmark.itemName,
                                        size = bookmark.extraInfo,
                                        pages = 0,
                                        category = bookmark.category
                                    )
                                    viewModel.toggleBookmark(
                                        category = bookmark.category,
                                        medium = bookmark.medium,
                                        className = bookmark.className,
                                        subjectName = bookmark.subjectName,
                                        item = mockItem
                                    )
                                },
                                modifier = Modifier.testTag("bookmark_remove_${bookmark.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = "Unsave",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------- INBUILT PDF READER SCREEN ----------------------

@Composable
fun PdfReaderScreen(
    viewModel: MainViewModel,
    item: SyllabusItem,
    category: String,
    medium: String,
    classNum: Int,
    subjectId: String
) {
    var currentPage by remember { mutableIntStateOf(1) }
    val totalPages = if (item.pages > 0) item.pages else 10
    var isNightModeEnabled by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }

    // Dummy authentic-feeling curriculum content depending on subject and page
    val textbookText = remember(subjectId, currentPage) {
        when (subjectId) {
            "math" -> "GSEB Class $classNum Mathematics Chapter Reference\nPage $currentPage:\n\n" +
                    "Exercise $currentPage.2: Differential Equation Formulas\n" +
                    "Let y = f(x) be a differentiable function on the domain D. The derivative dy/dx represents the instaneous rate of change of y with respect to x.\n\n" +
                    "[Formula 1.1] ∫ xⁿ dx = (xⁿ⁺¹)/(n+1) + C, for n ≠ -1\n" +
                    "[Formula 1.2] d/dx [sin(x)] = cos(x)\n\n" +
                    "Practice Problem $currentPage:\n" +
                    "Solve the equation: dy/dx + 2y = e⁻ˣ with initial condition y(0) = 1.\n\n" +
                    "Proof:\n" +
                    "Using the integrating factor I.F = e^(∫2dx) = e^(2x). Multiply both sides to solve easily. This completes board answer scheme."
            "physics" -> "GSEB Class $classNum Physics Study Curriculum\nPage $currentPage:\n\n" +
                    "Section $currentPage.3: Electrostatic Flux and Gauss's Law\n" +
                    "The net electric flux Φ through any closed surface is equal to the net charge Q enclosed by the surface divided by ε₀.\n\n" +
                    "Φ = ∮ E · dA = Q_enclosed / ε₀\n\n" +
                    "Numerical Case $currentPage:\n" +
                    "A point charge of 12 μC is placed at the center of a cubic surface of side 10 cm. Find the electric flux escaping from each face of the cube.\n\n" +
                    "Ans: Φ_face = Q / (6·ε₀) = (12 × 10⁻⁶) / (6 × 8.85 × 10⁻¹²) = 2.26 × 10⁵ N·m²/C."
            "chemistry" -> "GSEB Class $classNum Chemistry Board Notes\nPage $currentPage:\n\n" +
                    "Chapter Section: Solutions and Electrochemistry\n\n" +
                    "Let us calculate the cell potential using Nernst Equation:\n" +
                    "E_cell = E°_cell - (0.0591 / n) * log([Anode] / [Cathode])\n\n" +
                    "At room temperature (298 K), the reduction potential of hydrogen standard electrode is exactly defined as 0.00 V.\n\n" +
                    "Experiment $currentPage:\n" +
                    "Analyse the electrolysis of molten NaCl. Sodium deposits at the cathode, and Chlorine gas is evolved at the anode."
            "gujarati" -> "GSEB ધોરણ $classNum ગુજરાતી માધ્યમ પાઠ્યપુસ્તક\nપાનું $currentPage:\n\n" +
                    "મહત્વના પ્રશ્નોત્તરી (વાર્ષિક પરીક્ષા સંદર્ભ):\n\n" +
                    "૧. વૈષ્ણવજન પદ ના આધારે સાચા વૈષ્ણવજનના લક્ષણો સવિસ્તાર વર્ણવો.\n" +
                    "ઉત્તર: સાચો વૈષ્ણવજન પરદુઃખે ઉપકાર કરે છે, છતાં મનમાં કદી અભિમાન ધારણ કરતો નથી. તે સમગ્ર વિશ્વમાં સન્માનનીય હોય છે અને કોઈની નિંદા ક્યારેય કરતો નથી.\n\n" +
                    "૨. અખાના છપ્પામાં રજૂ થતો દંભી જ્ઞાનીઓ પરનો કટાક્ષ સ્પષ્ટ કરો."
            else -> "Gujarat GSEB Board official study material\nPage $currentPage:\n\n" +
                    "Section $currentPage.1: Core Chapter Concepts\n" +
                    "Prepare these topics thoroughly: board examinations focus strictly on textbook exercises, diagrams, and illustrative examples.\n\n" +
                    "Important Tip:\n" +
                    "Always outline points, state laws explicitly, write formulas in boxes, and label chemical reactions for complete scoring."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isNightModeEnabled) Color(0xFF1E1E1E) else Color(0xFFEFEFEF))
    ) {
        // PDF tool action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isNightModeEnabled) Color(0xFF2C2C2C) else Color.White)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (isNightModeEnabled) Color.White else Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(180.dp)
                )
                Text(
                    text = "Page $currentPage of $totalPages",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Night mode filter
                IconButton(onClick = { isNightModeEnabled = !isNightModeEnabled }) {
                    Icon(
                        imageVector = if (isNightModeEnabled) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = "Night Mode",
                        tint = if (isNightModeEnabled) Color.Yellow else Color.DarkGray
                    )
                }

                // Zoom control
                IconButton(onClick = { zoomScale = if (zoomScale >= 2.0f) 1.0f else zoomScale + 0.5f }) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Zoom",
                        tint = if (isNightModeEnabled) Color.White else Color.Black
                    )
                }

                // Reset Home
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = if (isNightModeEnabled) Color.White else Color.Black
                    )
                }
            }
        }

        // Custom URL launcher banner if present
        if (item.downloadPath.isNotEmpty()) {
            val context = androidx.compose.ui.platform.LocalContext.current
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isNightModeEnabled) Color(0xFF2E2A36) else Color(0xFFEADDFF)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Imported Study PDF URL Connected",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isNightModeEnabled) Color(0xFFEADDFF) else Color(0xFF21005D)
                        )
                        Text(
                            text = item.downloadPath,
                            fontSize = 10.sp,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            try {
                                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(item.downloadPath))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(context, "Cannot open URL: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isNightModeEnabled) Color(0xFFD0BCFF) else Color(0xFF6750A4)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Open PDF File", fontSize = 10.sp, color = if (isNightModeEnabled) Color(0xFF21005D) else Color.White)
                    }
                }
            }
        }

        // PDF Body Paper Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isNightModeEnabled) Color.Black else Color.White)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Board seal header design
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ગુજરાત માધ્યમિક શિક્ષણ બોર્ડ",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isNightModeEnabled) Color.Gray else Color.LightGray
                    )
                    Text(
                        text = "GSEB Board PDF Print",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // Zoom scale text
                Text(
                    text = textbookText,
                    fontSize = (15 * zoomScale).sp,
                    lineHeight = (22 * zoomScale).sp,
                    color = if (isNightModeEnabled) Color.White else Color.Black
                )
            }
        }

        // Horizontal Page controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isNightModeEnabled) Color(0xFF2C2C2C) else Color.White)
                .padding(vertical = 12.dp, horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = { if (currentPage > 1) currentPage-- },
                enabled = currentPage > 1,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Previous")
            }

            Slider(
                value = currentPage.toFloat(),
                onValueChange = { currentPage = it.toInt() },
                valueRange = 1f..totalPages.toFloat(),
                steps = totalPages - 2,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                colors = SliderDefaults.colors(
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    thumbColor = MaterialTheme.colorScheme.primary
                )
            )

            Button(
                onClick = { if (currentPage < totalPages) currentPage++ },
                enabled = currentPage < totalPages,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Next")
            }
        }
    }
}

// ---------------------- VIDEO PLAYER SCREEN ----------------------

@Composable
fun VideoPlayerScreen(
    viewModel: MainViewModel,
    item: SyllabusItem
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var userVolume by remember { mutableFloatStateOf(0.8f) }
    var currentProgress by remember { mutableFloatStateOf(12.5f) } // Initial minutes representation
    val totalMins = item.size.replace(" mins", "").toIntOrNull()?.toFloat() ?: 30f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Upper Title Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "GSEB Video Lectures",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(onClick = { viewModel.navigateBack() }) {
                Icon(Icons.Default.Close, contentDescription = "Close player")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Virtual Video Display Frame
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .shadow(4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Black)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isPlaying) {
                    // Simulated active video playback (drawing graphics)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Drawing abstract digital educational blackboard
                        drawRect(Color(0xFF003020)) // Dark green academic blackboard
                        
                        // Drawing grid rules
                        for (y in 0..size.height.toInt() step 40) {
                            drawLine(Color(0xFF004030), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), 1f)
                        }
                        
                        // Draw simulated math formula animation
                        val path = Path().apply {
                            moveTo(0f, size.height * 0.5f)
                            for (x in 0..size.width.toInt() step 5) {
                                val y = size.height * 0.5f + Math.sin((x + currentProgress * 20) * 0.05).toFloat() * 50f
                                lineTo(x.toFloat(), y)
                            }
                        }
                        drawPath(path, Color(0xFFFFD54F), style = Stroke(3f))
                    }

                    // Floating animated learner label
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.Red)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("STREAMING HD", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.DarkGray),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleFilled,
                            contentDescription = "Paused",
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }

                // Controls HUD
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { isPlaying = !isPlaying }) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White
                        )
                    }

                    Text(
                        text = "${currentProgress.toInt()}m : 00s / ${totalMins.toInt()}m : 00s",
                        fontSize = 11.sp,
                        color = Color.White
                    )

                    IconButton(onClick = { userVolume = if (userVolume > 0f) 0f else 0.8f }) {
                        Icon(
                            imageVector = if (userVolume > 0f) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Volume",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Progress scrubbing timeline
        Slider(
            value = currentProgress,
            onValueChange = { currentProgress = it },
            valueRange = 0f..totalMins,
            colors = SliderDefaults.colors(
                activeTrackColor = MaterialTheme.colorScheme.primary,
                thumbColor = MaterialTheme.colorScheme.primary
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Lesson description and notes taker
        Text(
            text = "Topics Covered in this Lecture:",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${item.extraDescription}\n\n" +
                    "• Board Revision Standard Definitions Mapped\n" +
                    "• Solutions of Most Repeated Questions 2021-2025\n" +
                    "• Complete Exam Guide by Top Academic Educators",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )

        Spacer(modifier = Modifier.weight(1f))

        // Simulation Notes Taker widget
        var studentLiveNote by remember { mutableStateOf("") }
        OutlinedTextField(
            value = studentLiveNote,
            onValueChange = { studentLiveNote = it },
            label = { Text("Take personal study notes") },
            placeholder = { Text("Write formulas or pointers here...") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            maxLines = 3
        )
        Button(
            onClick = {
                if (studentLiveNote.isNotBlank()) {
                    Toast.makeText(context, "Notes saved locally!", Toast.LENGTH_SHORT).show()
                    studentLiveNote = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("Save Lecture Note")
        }
    }
}

// ---------------------- ADMIN PANEL SCREEN ----------------------

@Composable
fun AdminPanelScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val customItems by viewModel.customItems.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    
    val firebaseProj by viewModel.firebaseProjectId.collectAsStateWithLifecycle()
    val firebaseDb by viewModel.firebaseDatabaseId.collectAsStateWithLifecycle()
    val firebaseKey by viewModel.firebaseApiKey.collectAsStateWithLifecycle()
    val firebaseCol by viewModel.firebaseCollection.collectAsStateWithLifecycle()

    // Passcode lock screen if unauthorized
    if (!isAdminUnlocked || !MainViewModel.IS_ADMIN_BUILD) {
        var inputPasscode by remember { mutableStateOf("") }
        val adminPasscodeVal by viewModel.adminPasscode.collectAsStateWithLifecycle()
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (!MainViewModel.IS_ADMIN_BUILD) Icons.Default.Block else Icons.Default.Lock,
                contentDescription = "Lock",
                tint = if (!MainViewModel.IS_ADMIN_BUILD) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (!MainViewModel.IS_ADMIN_BUILD) "Student Companion Mode" else "Admin Panel Locked",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (!MainViewModel.IS_ADMIN_BUILD) {
                    "This compiled version is set to Student Companion mode for Google Play Store safety. Admin creator options are fully compiled-out."
                } else {
                    "Access is restricted to authorized educators only."
                },
                fontSize = 13.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            
            if (MainViewModel.IS_ADMIN_BUILD) {
                OutlinedTextField(
                    value = inputPasscode,
                    onValueChange = { inputPasscode = it },
                    label = { Text("Enter Passcode PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        if (inputPasscode == adminPasscodeVal) {
                            viewModel.isAdminUnlocked.value = true
                            Toast.makeText(context, "Admin Session Unlocked!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Incorrect PIN code.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.LockOpen, contentDescription = "Unlock")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlock Admin Portal")
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = { viewModel.resetToDashboard() }) {
                Text("Return to Dashboard")
            }
        }
        return
    }

    var activeTab by remember { mutableStateOf(0) } // 0: Local Creator, 1: Firestore Cloud Sync, 2: Security Settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Tab Selector Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp)
        ) {
            listOf("Manage Materials", "Firestore Cloud Sync", "Security & PIN").forEachIndexed { index, title ->
                val selected = activeTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { activeTab = index }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (activeTab == 0) {
            // Creators & Local Manager
            MaterialItemCreatorForm(viewModel = viewModel)
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Currently Uploaded Materials (${customItems.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            if (customItems.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CollectionsBookmark,
                            contentDescription = "Empty",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No custom materials uploaded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Fill the form above to add books, solutions, and paper PDFs locally, or go to Cloud Sync to load from Firestore.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                customItems.forEach { item ->
                    CustomStudyItemCard(item = item, onDelete = {
                        viewModel.deleteCustomItem(item.id)
                        Toast.makeText(context, "Deleted material: ${item.title}", Toast.LENGTH_SHORT).show()
                    })
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        } else if (activeTab == 1) {
            // Firestore Cloud Settings Panel
            FirestoreSyncPanel(
                viewModel = viewModel,
                projId = firebaseProj,
                dbId = firebaseDb,
                apiKey = firebaseKey,
                colName = firebaseCol
            )
        } else {
            // Security PIN Settings and Instantly Logout/Lock options
            SecurityLockPanel(viewModel = viewModel)
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Navigation assist back to home
        OutlinedButton(
            onClick = { viewModel.resetToDashboard() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(imageVector = Icons.Default.Home, contentDescription = "Home")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Back to Dashboard")
        }
    }
}

// ---------------------- SECURITY LOCK SETTINGS PANEL ----------------------

@Composable
fun SecurityLockPanel(viewModel: MainViewModel) {
    val context = LocalContext.current
    val currentPasscode by viewModel.adminPasscode.collectAsStateWithLifecycle()
    var newPasscodeInput by remember { mutableStateOf(currentPasscode) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Security Settings & Passcode PIN",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Text(
                text = "Change the passcode required to unlock the Admin Panel. Regular student apps cannot access this area unless unlocked.",
                fontSize = 11.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            OutlinedTextField(
                value = newPasscodeInput,
                onValueChange = { newPasscodeInput = it },
                label = { Text("Set Custom Admin Passcode / PIN") },
                placeholder = { Text("e.g. 9988 or 12345") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                singleLine = true
            )

            Button(
                onClick = {
                    val code = newPasscodeInput.trim()
                    if (code.isBlank() || code.length < 3) {
                        Toast.makeText(context, "PIN passcode must be at least 3 characters.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    viewModel.saveAdminPasscode(code)
                    Toast.makeText(context, "PIN passcode updated successfully to: $code", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Save, contentDescription = "Save PIN")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Update Admin PIN")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Spacer(
                modifier = Modifier
                    .height(1.dp)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Instant Safe-Lock Admin Mode",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Button(
                onClick = {
                    viewModel.lockAdminMode()
                    Toast.makeText(context, "Admin Session Locked Successfully!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Lock, contentDescription = "Lock")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lock Session / Logout to Student View")
            }
        }
    }
}

// ---------------------- LOCAL CREATOR FORM ----------------------

@Composable
fun MaterialItemCreatorForm(viewModel: MainViewModel) {
    val context = LocalContext.current
    
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Books") }
    var medium by remember { mutableStateOf("English") }
    var classNum by remember { mutableStateOf(12) }
    var subjectId by remember { mutableStateOf("math") }
    var downloadUrl by remember { mutableStateOf("") }
    var fileSize by remember { mutableStateOf("1.5 MB") }
    var filePages by remember { mutableStateOf("10") }
    var extraDesc by remember { mutableStateOf("") }

    // Dropdown toggle states
    var catExpanded by remember { mutableStateOf(false) }
    var medExpanded by remember { mutableStateOf(false) }
    var classExpanded by remember { mutableStateOf(false) }
    var subExpanded by remember { mutableStateOf(false) }

    val categories = listOf("Books", "Solutions", "Notes", "Videos", "Papers")
    val mediums = listOf("English", "Gujarati")
    val classes = (12 downTo 1).toList()
    val subjects = GsebStaticData.subjects

    val currentSubjectLabel = subjects.find { it.id == subjectId }?.name ?: "Select Subject"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Upload Study Resource",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Resource Title (e.g. Ch 1 Revision Guide)") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                singleLine = true
            )

            // Select Dropdowns in rows
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Category
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { catExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Category", fontSize = 9.sp, color = Color.Gray)
                            Text(category, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                // Medium
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { medExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Medium", fontSize = 9.sp, color = Color.Gray)
                            Text(medium, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    DropdownMenu(expanded = medExpanded, onDismissRequest = { medExpanded = false }) {
                        mediums.forEach { med ->
                            DropdownMenuItem(
                                text = { Text(med) },
                                onClick = {
                                    medium = med
                                    medExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Class Number
                Box(modifier = Modifier.weight(1.0f)) {
                    OutlinedButton(
                        onClick = { classExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Target Class", fontSize = 9.sp, color = Color.Gray)
                            Text("Class $classNum", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    DropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
                        classes.forEach { num ->
                            DropdownMenuItem(
                                text = { Text("Class $num") },
                                onClick = {
                                    classNum = num
                                    classExpanded = false
                                }
                            )
                        }
                    }
                }

                // Subject ID
                Box(modifier = Modifier.weight(1.3f)) {
                    OutlinedButton(
                        onClick = { subExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Subject Name", fontSize = 9.sp, color = Color.Gray)
                            Text(currentSubjectLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    DropdownMenu(expanded = subExpanded, onDismissRequest = { subExpanded = false }) {
                        subjects.forEach { sub ->
                            DropdownMenuItem(
                                text = { Text(sub.name) },
                                onClick = {
                                    subjectId = sub.id
                                    subExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // PDF/External Link URL
            OutlinedTextField(
                value = downloadUrl,
                onValueChange = { downloadUrl = it },
                label = { Text("Resource File URL (Google Drive / PDF Link / Video ID)") },
                placeholder = { Text("e.g. https://example.com/ch1.pdf") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // File Size OR video duration
                OutlinedTextField(
                    value = fileSize,
                    onValueChange = { fileSize = it },
                    label = { Text(if (category == "Videos") "Duration (mins)" else "File Size (e.g. 2.1 MB)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                // Page count if not Video
                if (category != "Videos") {
                    OutlinedTextField(
                        value = filePages,
                        onValueChange = { filePages = it },
                        label = { Text("Total Pages") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }

            // Extra Description
            OutlinedTextField(
                value = extraDesc,
                onValueChange = { extraDesc = it },
                label = { Text("Description (e.g. Supplementary material for 2026 boards.)") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                maxLines = 2
            )

            // Action Trigger Button
            Button(
                onClick = {
                    if (title.isBlank()) {
                        Toast.makeText(context, "Please enter a valid title.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val pagesInt = filePages.toIntOrNull() ?: 10
                    val uniqueId = "custom_${category.lowercase()}_${System.currentTimeMillis()}"

                    val item = CustomSyllabusItem(
                        id = uniqueId,
                        title = title.trim(),
                        size = fileSize.trim(),
                        pages = if (category == "Videos") 0 else pagesInt,
                        category = category,
                        extraDescription = extraDesc.trim().ifBlank { "Custom uploaded study resource." },
                        downloadPath = downloadUrl.trim(),
                        medium = medium,
                        classNum = classNum,
                        subjectId = subjectId
                    )

                    viewModel.addCustomItem(item)
                    Toast.makeText(context, "Uploaded to Local database successfully!", Toast.LENGTH_SHORT).show()
                    
                    // Reset fields except dropdown config
                    title = ""
                    downloadUrl = ""
                    extraDesc = ""
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Dynamic Item to App")
            }
        }
    }
}

// ---------------------- CUSTOM STUDY ITEM CARD ----------------------

@Composable
fun CustomStudyItemCard(item: CustomSyllabusItem, onDelete: () -> Unit) {
    val subjectName = GsebStaticData.subjects.find { it.id == item.subjectId }?.name ?: "General"
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.medium} Medium • Class ${item.classNum} • $subjectName",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Category: ${item.category} | Size: ${item.size}${if (item.pages > 0) " | Pages: " + item.pages else ""}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
                if (item.downloadPath.isNotEmpty()) {
                    Text(
                        text = "URI: ${item.downloadPath}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
            }
        }
    }
}

// ---------------------- FIRESTORE DATABASE SYNC PANEL ----------------------

@Composable
fun FirestoreSyncPanel(
    viewModel: MainViewModel,
    projId: String,
    dbId: String,
    apiKey: String,
    colName: String
) {
    val context = LocalContext.current
    
    var projectIdInput by remember { mutableStateOf(projId) }
    var databaseIdInput by remember { mutableStateOf(dbId) }
    var apiKeyInput by remember { mutableStateOf(apiKey) }
    var collectionInput by remember { mutableStateOf(colName) }

    var isImporting by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    // Pre-populate when state changes
    LaunchedEffect(projId, dbId, apiKey, colName) {
        projectIdInput = projId
        databaseIdInput = dbId
        apiKeyInput = apiKey
        collectionInput = colName
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Firestore Credentials Config",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Text(
                text = "Securely save your Firebase Project ID to dynamically connect, synchronize, and sync textbooks/papers to the cloud.",
                fontSize = 11.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            OutlinedTextField(
                value = projectIdInput,
                onValueChange = { projectIdInput = it },
                label = { Text("Firestore Project ID (Required)") },
                placeholder = { Text("e.g. gseb-books-db") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = collectionInput,
                onValueChange = { collectionInput = it },
                label = { Text("Firestore Collection Name (Default: study_materials)") },
                placeholder = { Text("study_materials") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("Web API Key (Optional)") },
                placeholder = { Text("AIzaSy...") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                singleLine = true
            )

            Button(
                onClick = {
                    val pid = projectIdInput.trim()
                    if (pid.isEmpty()) {
                        Toast.makeText(context, "Firebase Project ID cannot be empty.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    viewModel.saveFirebaseConfig(pid, databaseIdInput.trim(), apiKeyInput.trim(), collectionInput.trim().ifBlank { "study_materials" })
                    Toast.makeText(context, "Configurations saved locally with success!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Save, contentDescription = "Save")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Firebase Config")
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Synchronize Cloud Database",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Import from Firestore
                Button(
                    onClick = {
                        isImporting = true
                        viewModel.syncFromFirestore(
                            onSuccess = { count ->
                                isImporting = false
                                Toast.makeText(context, "Successfully downloaded $count items from Firestore!", Toast.LENGTH_LONG).show()
                            },
                            onError = { err ->
                                isImporting = false
                                Toast.makeText(context, "Import failed: $err", Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    enabled = !isImporting && !isExporting,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.Default.CloudDownload, contentDescription = "Import", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import / Sync", fontSize = 11.sp)
                    }
                }

                // Export to Firestore
                Button(
                    onClick = {
                        isExporting = true
                        viewModel.syncToFirestore(
                            onSuccess = { count ->
                                isExporting = false
                                Toast.makeText(context, "Successfully uploaded $count items to Firestore!", Toast.LENGTH_LONG).show()
                            },
                            onError = { err ->
                                isExporting = false
                                Toast.makeText(context, "Export failed: $err", Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    enabled = !isImporting && !isExporting,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.Default.CloudUpload, contentDescription = "Export", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export Pushes", fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Integration Guide Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Guideline",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Firestore Document Model Guide",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "To publish books and papers manually directly into your own Cloud Firestore Console, please create a document inside the collection '${collectionInput.ifBlank { "study_materials" }}' with the following fields:",
                        fontSize = 11.sp,
                        color = Color.DarkGray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("• title : String (e.g., \"Board Supplementary July 2025\")", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("• category : String (\"Books\",\"Solutions\",\"Notes\",\"Videos\",\"Papers\")", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("• medium : String (\"English\" or \"Gujarati\")", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("• classNum : Number (e.g., 12, 10 or 8)", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("• subjectId : String (e.g., \"math\", \"physics\")", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("• size : String (e.g., \"1.8 MB\")", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("• pages : Number (e.g., 6)", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("• downloadPath : String (e.g., fully qualified download URL)", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("• extraDescription : String (e.g., model description)", style = MaterialTheme.typography.labelSmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                }
            }
        }
    }
}
