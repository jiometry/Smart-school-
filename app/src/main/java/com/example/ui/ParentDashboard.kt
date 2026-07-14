package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentHubScreen(
    tenantName: String,
    colors: AppColors,
    chatMessages: List<ChatMessage>,
    isFeePaid: Boolean,
    darkTheme: Boolean,
    onDarkThemeToggle: (Boolean) -> Unit,
    onPayFee: () -> Unit,
    onBack: () -> Unit
) {
    var activeBottomTab by remember { mutableStateOf(ParentBottomTab.HOME) }
    var activeAcademicsSubTab by remember { mutableStateOf(AcademicsSubTab.HOMEWORK) }
    var activeNotificationsSubTab by remember { mutableStateOf(NotificationsSubTab.ANNOUNCEMENTS) }

    // Dialog simulations
    var showStudyMaterialDialog by remember { mutableStateOf(false) }
    var showLibraryCardDialog by remember { mutableStateOf(false) }
    var showTimetableDialog by remember { mutableStateOf(false) }
    var showDownloadsDialog by remember { mutableStateOf(false) }
    var showCalendarDialog by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.cardBg,
                modifier = Modifier.width(280.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        // Brand Drawer Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 20.dp, top = 8.dp)
                        ) {
                            SchoolLogoView(appColors = colors, size = 42.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Smart School", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text("Connect Portal", fontSize = 11.sp, color = colors.textSecondary)
                            }
                        }

                        Divider(color = colors.divider, modifier = Modifier.padding(bottom = 16.dp))

                        val drawerItems = listOf(
                            Triple("Dashboard", Icons.Default.Dashboard, { activeBottomTab = ParentBottomTab.HOME }),
                            Triple("Attendance Register", Icons.Default.CheckCircle, { activeBottomTab = ParentBottomTab.ACADEMICS; activeAcademicsSubTab = AcademicsSubTab.ATTENDANCE }),
                            Triple("Homework Hub", Icons.Default.Book, { activeBottomTab = ParentBottomTab.ACADEMICS; activeAcademicsSubTab = AcademicsSubTab.HOMEWORK }),
                            Triple("Weekly Timetable", Icons.Default.Schedule, { showTimetableDialog = true }),
                            Triple("Academic Progress", Icons.Default.Poll, { activeBottomTab = ParentBottomTab.ACADEMICS; activeAcademicsSubTab = AcademicsSubTab.RESULTS }),
                            Triple("Online Fees Portal", Icons.Default.AccountBalanceWallet, { activeBottomTab = ParentBottomTab.HOME }),
                            Triple("Bus Route Live", Icons.Default.DirectionsBus, { activeBottomTab = ParentBottomTab.TRANSPORT }),
                            Triple("School Library ID", Icons.Default.LibraryBooks, { showLibraryCardDialog = true }),
                            Triple("Study Material Archive", Icons.Default.Download, { showStudyMaterialDialog = true }),
                            Triple("Helpdesk Chat", Icons.Default.QuestionAnswer, { activeBottomTab = ParentBottomTab.NOTIFICATIONS; activeNotificationsSubTab = NotificationsSubTab.TEACHER_CHAT }),
                            Triple("Notice Board Alerts", Icons.Default.Campaign, { activeBottomTab = ParentBottomTab.NOTIFICATIONS; activeNotificationsSubTab = NotificationsSubTab.ANNOUNCEMENTS }),
                            Triple("Downloads Tracker", Icons.Default.CloudDownload, { showDownloadsDialog = true }),
                            Triple("School Calendar", Icons.Default.CalendarMonth, { showCalendarDialog = true }),
                            Triple("Settings Console", Icons.Default.Settings, { activeBottomTab = ParentBottomTab.PROFILE })
                        )

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(drawerItems) { item ->
                                NavigationDrawerItem(
                                    label = { Text(item.first, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                    icon = { Icon(item.second, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                    selected = false,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        item.third()
                                    },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        unselectedContainerColor = Color.Transparent,
                                        unselectedIconColor = colors.textSecondary,
                                        unselectedTextColor = colors.textPrimary
                                    ),
                                    modifier = Modifier.height(44.dp).testTag("drawer_item_${item.first.replace(" ", "_").lowercase()}")
                                )
                            }
                        }
                    }

                    // Logout item
                    Column {
                        Divider(color = colors.divider, modifier = Modifier.padding(bottom = 12.dp))
                        NavigationDrawerItem(
                            label = { Text("Sign Out Session", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ColorRedAbsent) },
                            icon = { Icon(Icons.Default.ExitToApp, contentDescription = null, tint = ColorRedAbsent, modifier = Modifier.size(20.dp)) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onBack()
                            },
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color.Transparent),
                            modifier = Modifier.height(44.dp).testTag("drawer_logout")
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = when (activeBottomTab) {
                                    ParentBottomTab.HOME -> "Student Hub"
                                    ParentBottomTab.ACADEMICS -> "Academic Desk"
                                    ParentBottomTab.TRANSPORT -> "Bus Route Radar"
                                    ParentBottomTab.NOTIFICATIONS -> "Notice Board"
                                    ParentBottomTab.PROFILE -> "Student Profile"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                "Ava Anderson • Grade 10-A",
                                fontSize = 10.sp,
                                color = colors.accentLight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("menu_drawer_button")
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Open Navigation Menu", tint = colors.textPrimary)
                        }
                    },
                    actions = {
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            IconButton(onClick = { activeBottomTab = ParentBottomTab.NOTIFICATIONS; activeNotificationsSubTab = NotificationsSubTab.ANNOUNCEMENTS }) {
                                Icon(Icons.Default.Notifications, contentDescription = "View alerts", tint = colors.textPrimary)
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = 4.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(ColorRedAbsent)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = colors.cardBg,
                        titleContentColor = colors.textPrimary
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = colors.cardBg,
                    tonalElevation = 8.dp,
                    modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                ) {
                    val tabs = listOf(
                        Triple(ParentBottomTab.HOME, Icons.Default.Home, "Home"),
                        Triple(ParentBottomTab.ACADEMICS, Icons.Default.Book, "Academics"),
                        Triple(ParentBottomTab.TRANSPORT, Icons.Default.DirectionsBus, "Transport"),
                        Triple(ParentBottomTab.NOTIFICATIONS, Icons.Default.Campaign, "Notices"),
                        Triple(ParentBottomTab.PROFILE, Icons.Default.Person, "Profile")
                    )

                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = activeBottomTab == tab.first,
                            onClick = { activeBottomTab = tab.first },
                            icon = { Icon(tab.second, contentDescription = tab.third) },
                            label = { Text(tab.third, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = colors.accentLight,
                                indicatorColor = colors.accent,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary
                            ),
                            modifier = Modifier.testTag("bottom_tab_${tab.third.lowercase()}")
                        )
                    }
                }
            },
            containerColor = colors.bg
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                // Dynamic tab content
                when (activeBottomTab) {
                    ParentBottomTab.HOME -> ParentDashboardView(
                        appColors = colors,
                        isFeePaid = isFeePaid,
                        onPayFee = onPayFee,
                        onQuickAction = { tab, subTab ->
                            activeBottomTab = tab
                            if (subTab != null) {
                                if (subTab is AcademicsSubTab) activeAcademicsSubTab = subTab
                                if (subTab is NotificationsSubTab) activeNotificationsSubTab = subTab
                            }
                        }
                    )
                    ParentBottomTab.ACADEMICS -> AcademicsView(
                        appColors = colors,
                        activeTab = activeAcademicsSubTab,
                        onTabChanged = { activeAcademicsSubTab = it }
                    )
                    ParentBottomTab.TRANSPORT -> BusTrackingView(
                        appColors = colors
                    )
                    ParentBottomTab.NOTIFICATIONS -> NotificationsView(
                        appColors = colors,
                        chatMessages = chatMessages,
                        activeTab = activeNotificationsSubTab,
                        onTabChanged = { activeNotificationsSubTab = it }
                    )
                    ParentBottomTab.PROFILE -> ProfileAndSettingsView(
                        appColors = colors,
                        darkTheme = darkTheme,
                        onDarkThemeToggle = onDarkThemeToggle,
                        onBack = onBack
                    )
                }
            }
        }
    }

    // Modal Simulation Dialog triggers
    if (showStudyMaterialDialog) StudyMaterialDialog(colors, onDismiss = { showStudyMaterialDialog = false })
    if (showLibraryCardDialog) LibraryCardDialog(colors, onDismiss = { showLibraryCardDialog = false })
    if (showTimetableDialog) TimetableDialog(colors, onDismiss = { showTimetableDialog = false })
    if (showDownloadsDialog) DownloadsDialog(colors, onDismiss = { showDownloadsDialog = false })
    if (showCalendarDialog) CalendarDialog(colors, onDismiss = { showCalendarDialog = false })
}

// 1. HOME TAB: DASHBOARD
@Composable
fun ParentDashboardView(
    appColors: AppColors,
    isFeePaid: Boolean,
    onPayFee: () -> Unit,
    onQuickAction: (ParentBottomTab, Any?) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isProcessingPayment by remember { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)
    ) {
        // A. Student Profile Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, appColors.border, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(54.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(2.dp, ColorAmberLate, CircleShape)
                                .background(appColors.accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("AA", fontSize = 16.sp, fontWeight = FontWeight.Black, color = appColors.accentLight)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(ColorGreenPresent)
                                .border(1.5.dp, appColors.cardBg, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ava Anderson", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        Text("Reg No: #REG-8893-2026", fontSize = 11.sp, color = appColors.textSecondary)
                        Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusChip("Grade 10-A", appColors.accentLight)
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusChip("Bus Route 4", ColorAmberLate)
                        }
                    }
                }
            }
        }

        // B. Attendance Summary + Score Graph Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Radial Attendance %
                Card(
                    colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .border(1.dp, appColors.border, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Attendance Rate", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        InteractiveCircularProgress(
                            progress = 0.925f,
                            percentageText = "92.5%",
                            subtitle = "Annual Overall",
                            appColors = appColors,
                            size = 80.dp,
                            strokeWidth = 8.dp,
                            progressColor = ColorGreenPresent
                        )
                    }
                }

                // Bar charts overview
                Card(
                    colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1.8f)
                        .border(1.dp, appColors.border, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Academic Overview", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        CustomBarChart(
                            data = listOf("Eng" to 94f, "Math" to 88f, "Sci" to 91f, "Hist" to 92f),
                            appColors = appColors,
                            modifier = Modifier.fillMaxWidth().height(80.dp)
                        )
                    }
                }
            }
        }

        // C. Quick Actions Row Grid
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, appColors.border, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Interactive Quick Actions", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val actions = listOf(
                            Quad("Calendar", Icons.Default.CalendarMonth, ParentBottomTab.ACADEMICS, AcademicsSubTab.ATTENDANCE),
                            Quad("Homework", Icons.Default.Book, ParentBottomTab.ACADEMICS, AcademicsSubTab.HOMEWORK),
                            Quad("Bus Live", Icons.Default.DirectionsBus, ParentBottomTab.TRANSPORT, null),
                            Quad("Chat Desk", Icons.Default.QuestionAnswer, ParentBottomTab.NOTIFICATIONS, NotificationsSubTab.TEACHER_CHAT),
                            Quad("Report Card", Icons.Default.Poll, ParentBottomTab.ACADEMICS, AcademicsSubTab.RESULTS)
                        )
                        actions.forEach { act ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { onQuickAction(act.tab, act.subTab) }
                                    .testTag("quick_${act.label.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(appColors.accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(act.icon, contentDescription = act.label, tint = appColors.accentLight, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(act.label, fontSize = 10.sp, color = appColors.textPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        // D. Financial Outstanding Fee Status Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, appColors.border, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = appColors.accentLight, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Q3 Extracurricular Tuition", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        }
                        StatusChip(
                            label = if (isFeePaid) "PAID SUCCESS" else "PAYMENT DUE",
                            color = if (isFeePaid) ColorGreenPresent else ColorRedAbsent
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Invoice No: #INV-2026-089 • Due: July 28, 2026", fontSize = 11.sp, color = appColors.textSecondary)

                    Divider(color = appColors.divider, modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Amount Owed", fontSize = 10.sp, color = appColors.textSecondary)
                            Text("$120.00", fontSize = 22.sp, fontWeight = FontWeight.Black, color = appColors.textPrimary)
                        }

                        if (!isFeePaid) {
                            PremiumButton(
                                onClick = {
                                    coroutineScope.launch {
                                        isProcessingPayment = true
                                        delay(1500)
                                        isProcessingPayment = false
                                        onPayFee()
                                    }
                                },
                                text = "Instant Pay Now",
                                appColors = appColors,
                                isLoading = isProcessingPayment,
                                icon = Icons.Default.Payment,
                                modifier = Modifier.testTag("pay_now_button")
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ColorGreenPresent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Settled Receipt Ready", fontSize = 12.sp, color = ColorGreenPresent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // E. Today's Timetable Row
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, appColors.border, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Today's Timetable (Active)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))

                    val schedule = listOf(
                        Triple("08:30 AM", "English Lit • Mr. Harrison", "Room A-402"),
                        Triple("10:00 AM", "Mathematics • Mrs. Davis", "Room A-205"),
                        Triple("11:30 AM", "Science Lab • Dr. Foster", "Chem Lab")
                    )

                    schedule.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(appColors.bg, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(row.first, fontSize = 11.sp, fontWeight = FontWeight.Black, color = appColors.accentLight)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(row.second, fontSize = 12.sp, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                            }
                            Text(row.third, fontSize = 10.sp, color = appColors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

// 2. ACADEMICS TAB: HOMEWORK, ATTENDANCE & RESULTS
@Composable
fun AcademicsView(
    appColors: AppColors,
    activeTab: AcademicsSubTab,
    onTabChanged: (AcademicsSubTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)) {
        // Sub chips row
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AcademicsSubTab.values().forEach { tab ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeTab == tab) appColors.accent else appColors.cardBg)
                        .border(1.dp, if (activeTab == tab) appColors.accentLight else appColors.border, RoundedCornerShape(10.dp))
                        .clickable { onTabChanged(tab) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (tab) {
                            AcademicsSubTab.HOMEWORK -> "Homework"
                            AcademicsSubTab.ATTENDANCE -> "Attendance"
                            AcademicsSubTab.RESULTS -> "Report Cards"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeTab == tab) Color.White else appColors.textSecondary
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeTab,
            label = "academics_views"
        ) { tabState ->
            when (tabState) {
                AcademicsSubTab.HOMEWORK -> HomeworkSubView(appColors)
                AcademicsSubTab.ATTENDANCE -> AttendanceSubView(appColors)
                AcademicsSubTab.RESULTS -> ResultsSubView(appColors)
            }
        }
    }
}

@Composable
fun HomeworkSubView(appColors: AppColors) {
    var showSubmissionModalByItem by remember { mutableStateOf<HomeworkItem?>(null) }
    var isUploadingDoc by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0f) }
    val coroutineScope = rememberCoroutineScope()

    val homeworkList = remember {
        mutableStateListOf(
            HomeworkItem("hw-1", "English Literature", "Macbeth Essay Writing", "Sit with Ava tonight and read Scene 2 together. Complete a 500-word analysis essay on Lady Macbeth's monologue.", "HIGH", "July 24, 2026", "Mr. Harrison", "Macbeth_Rubric.pdf"),
            HomeworkItem("hw-2", "Mathematics", "Trigonometric Proofs Part 2", "Solve exercise problems 10 to 22. Focus on double angle formula transformations and proofs.", "MEDIUM", "July 26, 2026", "Mrs. Davis", "Trig_Formulas.pdf"),
            HomeworkItem("hw-3", "Science Lab", "Atomic Resonance Report", "Complete the chemistry experiments documentation regarding resonance vibrations in atomic groupings.", "LOW", "July 28, 2026", "Dr. Foster", "Resonance_Rubric.docx")
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text("Active Home Assignment Work", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary, modifier = Modifier.padding(bottom = 8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(homeworkList) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, appColors.border, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.subject, fontSize = 11.sp, fontWeight = FontWeight.Black, color = appColors.accentLight)
                            StatusChip(
                                label = if (item.isSubmitted) "SUBMITTED" else "${item.priority} PRIORITY",
                                color = if (item.isSubmitted) ColorGreenPresent else if (item.priority == "HIGH") ColorRedAbsent else ColorAmberLate
                            )
                        }

                        Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary, modifier = Modifier.padding(vertical = 4.dp))
                        Text(item.description, fontSize = 12.sp, color = appColors.textSecondary, lineHeight = 16.sp)

                        Spacer(modifier = Modifier.height(10.dp))

                        // Attachment preview indicator
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(appColors.bg, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AttachFile, contentDescription = null, tint = appColors.textSecondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(item.attachmentName, fontSize = 11.sp, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                            }
                            Text("PDF Preview", fontSize = 9.sp, color = appColors.accentLight, fontWeight = FontWeight.Bold)
                        }

                        Divider(color = appColors.divider, modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Assigned By: ${item.teacherName}", fontSize = 10.sp, color = appColors.textSecondary)
                                Text("Due Date: ${item.dueDate}", fontSize = 11.sp, color = appColors.textPrimary, fontWeight = FontWeight.Bold)
                            }

                            if (!item.isSubmitted) {
                                PremiumButton(
                                    onClick = { showSubmissionModalByItem = item },
                                    text = "Turn In Essay",
                                    appColors = appColors,
                                    modifier = Modifier.height(36.dp).testTag("turn_in_${item.id}")
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ColorGreenPresent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Turned In", fontSize = 12.sp, color = ColorGreenPresent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubmissionModalByItem != null) {
        val hw = showSubmissionModalByItem!!
        Dialog(onDismissRequest = { showSubmissionModalByItem = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.border(1.dp, appColors.border, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = appColors.accentLight, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Turn In Homework", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Text(hw.title, fontSize = 12.sp, color = appColors.textSecondary, modifier = Modifier.padding(bottom = 16.dp))

                    if (!isUploadingDoc) {
                        // File chooser row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(appColors.bg, RoundedCornerShape(12.dp))
                                .border(1.dp, appColors.border, RoundedCornerShape(12.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        isUploadingDoc = true
                                        // Simulate mock uploading progress
                                        for (i in 1..10) {
                                            uploadProgress = i / 10f
                                            delay(150)
                                        }
                                        isUploadingDoc = false
                                        hw.isSubmitted = true
                                        showSubmissionModalByItem = null
                                    }
                                }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, tint = appColors.accentLight)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Choose PDF/Word File...", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        }
                    } else {
                        // Uploading progress
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LinearProgressIndicator(
                                progress = uploadProgress,
                                color = appColors.accentLight,
                                trackColor = appColors.border,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Uploading file... ${(uploadProgress * 100).toInt()}%", fontSize = 11.sp, color = appColors.textSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedButton(
                        onClick = { showSubmissionModalByItem = null },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.textPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceSubView(appColors: AppColors) {
    var selectedDayByDetails by remember { mutableStateOf<Pair<Int, String>?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("July 2026 Academic Calendar", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
            Text("Select a day to view detail log", fontSize = 10.sp, color = appColors.textSecondary)
        }

        // Attendance Stats summary chips
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val stats = listOf(
                Triple("Present", "22 Days", ColorGreenPresent),
                Triple("Absent", "1 Day", ColorRedAbsent),
                Triple("Late", "2 Days", ColorAmberLate),
                Triple("Leave", "1 Day", ColorPurpleLeave)
            )
            stats.forEach { stat ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).border(0.5.dp, appColors.border, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stat.first, fontSize = 9.sp, color = appColors.textSecondary)
                        Text(stat.second, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = stat.third)
                    }
                }
            }
        }

        // July 2026 Calendar Grid
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, appColors.border, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Header Weekdays
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { day ->
                        Text(
                            text = day,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // July 1st 2026 is a Wednesday. Empty columns = 2 (Mon, Tue)
                val totalDays = 31
                val offset = 2
                val rows = 6

                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        for (c in 0 until 7) {
                            val dayNum = r * 7 + c - offset + 1
                            if (dayNum in 1..totalDays) {
                                val isWeekend = c == 5 || c == 6
                                val status = when {
                                    isWeekend -> "WEEKEND"
                                    dayNum == 3 -> "ABSENT"
                                    dayNum == 14 || dayNum == 21 -> "LATE"
                                    dayNum == 8 -> "LEAVE"
                                    dayNum > 14 -> "FUTURE"
                                    else -> "PRESENT"
                                }

                                val circleBg = when (status) {
                                    "PRESENT" -> ColorGreenPresent
                                    "ABSENT" -> ColorRedAbsent
                                    "LATE" -> ColorAmberLate
                                    "LEAVE" -> ColorPurpleLeave
                                    "WEEKEND" -> appColors.divider
                                    else -> Color.Transparent
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(circleBg.copy(alpha = 0.15f))
                                        .border(
                                            width = if (status == "FUTURE") 0.5.dp else 1.dp,
                                            color = if (status == "FUTURE") appColors.border else circleBg,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            if (status != "FUTURE") {
                                                selectedDayByDetails = dayNum to status
                                            }
                                        }
                                        .testTag("calendar_day_$dayNum"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (status == "FUTURE") appColors.textSecondary else appColors.textPrimary
                                    )
                                }
                            } else {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedDayByDetails != null) {
        val detail = selectedDayByDetails!!
        Dialog(onDismissRequest = { selectedDayByDetails = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.border(1.dp, appColors.border, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Daily Attendance Detail", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Date: July ${detail.first}, 2026", fontSize = 13.sp, color = appColors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))

                    val desc = when (detail.second) {
                        "PRESENT" -> "On-time arrival registered at 08:15 AM via Route 4 Bus."
                        "ABSENT" -> "Excused absence. Sick leave filed regarding medical checkup."
                        "LATE" -> "Late arrival recorded at 08:42 AM. Cause reported: Highway traffic congestion."
                        "LEAVE" -> "Pre-approved administrative leave registered."
                        else -> "Saturday/Sunday school closed weekend."
                    }
                    Text(desc, fontSize = 12.sp, color = appColors.textSecondary, textAlign = TextAlign.Center)

                    Spacer(modifier = Modifier.height(20.dp))
                    PremiumButton(onClick = { selectedDayByDetails = null }, text = "Close", appColors = appColors, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun ResultsSubView(appColors: AppColors) {
    val scores = listOf(
        ExamResultItem("English Literature", 94, 100, "A", "Outstanding monograph writing."),
        ExamResultItem("Mathematics", 88, 100, "B+", "Strong trigonometric scores."),
        ExamResultItem("Science Laboratory", 91, 100, "A-", "Brilliant resonance experiment notes."),
        ExamResultItem("World History", 92, 100, "A-", "Superb historical analysis summaries."),
        ExamResultItem("Civics & PE", 85, 100, "B", "Steady physical test ratios.")
    )

    var isDownloadingPdf by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, appColors.border, RoundedCornerShape(20.dp))
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Academic Performance Report", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Text("Mid-Term Cumulative GPA", fontSize = 11.sp, color = appColors.textSecondary)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    InteractiveCircularProgress(
                        progress = 0.955f,
                        percentageText = "3.82",
                        subtitle = "CGPA / 4.0",
                        appColors = appColors,
                        size = 64.dp,
                        strokeWidth = 6.dp,
                        progressColor = appColors.accentLight
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Subject-Wise Grades Matrix", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)

            IconButton(
                onClick = {
                    coroutineScope.launch {
                        isDownloadingPdf = true
                        delay(2000)
                        isDownloadingPdf = false
                    }
                }
            ) {
                if (isDownloadingPdf) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = appColors.accentLight, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Download, contentDescription = "Download Report Card PDF", tint = appColors.accentLight)
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(scores) { score ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(0.5.dp, appColors.border, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(score.subject, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                            Text("Note: ${score.remarks}", fontSize = 10.sp, color = appColors.textSecondary)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${score.score} / ${score.maxScore}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = appColors.textPrimary,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            StatusChip(score.grade, if (score.score >= 90) ColorGreenPresent else ColorBlueNeutral)
                        }
                    }
                }
            }
        }
    }
}

// 3. TRANSPORT TAB: LIVE BUS TRACKING
@Composable
fun BusTrackingView(appColors: AppColors) {
    val stopsList = listOf("School Portal", "Oakwood", "Hillview", "Central Blvd", "Your Stop")
    var currentStopIndex by remember { mutableStateOf(2) }
    var tickProgress by remember { mutableStateOf(0.42f) }

    // Tick trajectory animation timer
    LaunchedEffect(Unit) {
        while (true) {
            delay(120)
            tickProgress += 0.005f
            if (tickProgress > 1f) {
                tickProgress = 0f
            }
            currentStopIndex = when {
                tickProgress < 0.25f -> 0
                tickProgress < 0.5f -> 1
                tickProgress < 0.75f -> 2
                tickProgress < 0.95f -> 3
                else -> 4
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, appColors.border, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Route 4 Transit Tracker", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Text(
                    text = "Approaching Stop: ${stopsList[(currentStopIndex + 1).coerceAtMost(stopsList.size - 1)]}",
                    fontSize = 11.sp,
                    color = appColors.accentLight,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // High fidelity roadmap representation on canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(appColors.bg, RoundedCornerShape(16.dp))
                        .border(1.dp, appColors.border, RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height

                        // Bezier trackroad
                        val path = Path().apply {
                            moveTo(width * 0.15f, height * 0.5f)
                            cubicTo(
                                width * 0.35f, height * 0.2f,
                                width * 0.65f, height * 0.8f,
                                width * 0.85f, height * 0.5f
                            )
                        }

                        // Drawing Asphalt Road
                        drawPath(
                            path = path,
                            color = appColors.border.copy(alpha = 0.5f),
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Dashed divider center lines
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.6f),
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                            )
                        )

                        // Checkpoint stop coordinates
                        val stops = listOf(
                            getTrajectoryOffset(0f, width, height),
                            getTrajectoryOffset(0.25f, width, height),
                            getTrajectoryOffset(0.5f, width, height),
                            getTrajectoryOffset(0.75f, width, height),
                            getTrajectoryOffset(1.0f, width, height)
                        )

                        stops.forEachIndexed { idx, point ->
                            val isPassed = idx <= currentStopIndex
                            drawCircle(
                                color = if (idx == stopsList.size - 1) appColors.accentLight else if (isPassed) ColorGreenPresent else appColors.textSecondary,
                                radius = if (idx == currentStopIndex) 9.dp.toPx() else 5.dp.toPx(),
                                center = point
                            )
                        }

                        // Vehicle coordinates
                        val busPos = getTrajectoryOffset(tickProgress, width, height)

                        // Pulse glow aura
                        drawCircle(
                            color = ColorAmberLate.copy(alpha = 0.3f),
                            radius = 18.dp.toPx() + (sin(tickProgress * 100f) * 4f).dp.toPx(),
                            center = busPos
                        )
                        drawCircle(
                            color = ColorAmberLate,
                            radius = 9.dp.toPx(),
                            center = busPos
                        )
                    }

                    // Floating GPS telemetry card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = appColors.cardBg.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .width(150.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(ColorGreenPresent)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Telemetry LIVE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ColorGreenPresent)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Velocity: 42 km/h", fontSize = 10.sp, color = appColors.textPrimary)
                            Text("GPS coordinates details", fontSize = 10.sp, color = appColors.textSecondary)
                            Text("ETA: 4 Mins", fontSize = 10.sp, color = appColors.accentLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Mr. Joseph driver info panel
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, appColors.border, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(appColors.accent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("JD", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.accentLight)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Joseph Dsouza", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        Text("Driver • Bus Route #4 (KA-03-F-1204)", fontSize = 11.sp, color = appColors.textSecondary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { /* call */ },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ColorGreenPresent.copy(alpha = 0.12f))
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = "Call Mr. Joseph", tint = ColorGreenPresent)
                    }
                }
            }
        }
    }
}

// 4. NOTIFICATIONS TAB: NOTICE BOARD & CHAT
@Composable
fun NotificationsView(
    appColors: AppColors,
    chatMessages: List<ChatMessage>,
    activeTab: NotificationsSubTab,
    onTabChanged: (NotificationsSubTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NotificationsSubTab.values().forEach { tab ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeTab == tab) appColors.accent else appColors.cardBg)
                        .border(1.dp, if (activeTab == tab) appColors.accentLight else appColors.border, RoundedCornerShape(10.dp))
                        .clickable { onTabChanged(tab) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (tab) {
                            NotificationsSubTab.ANNOUNCEMENTS -> "Notice Board"
                            NotificationsSubTab.TEACHER_CHAT -> "Teacher Direct Chat"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activeTab == tab) Color.White else appColors.textSecondary
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeTab,
            label = "notif_tabs"
        ) { tabState ->
            when (tabState) {
                NotificationsSubTab.ANNOUNCEMENTS -> NoticeBoardView(appColors)
                NotificationsSubTab.TEACHER_CHAT -> DirectChatView(appColors, chatMessages)
            }
        }
    }
}

@Composable
fun NoticeBoardView(appColors: AppColors) {
    val notices = listOf(
        NoticeItem("Parent-Teacher Council Meet", "Please schedule your slots with class teachers for the upcoming review this Friday. Slots open on the portal.", "Principal's Office", "3 hours ago"),
        NoticeItem("Summer Field Trip Approval", "Grade 10 field trip forms are sent home. Kindly approve and submit before July 20th.", "Science Dept", "1 day ago"),
        NoticeItem("Roster Update Confirmation", "Your local tenant setup is active. Welcome to Smart School Connect offline synchronization engine.", "IT Admin Services", "3 days ago")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Text("Broadcast Updates", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary, modifier = Modifier.padding(bottom = 8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(notices) { notice ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, appColors.border, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(notice.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.accentLight)
                            Text(notice.time, fontSize = 9.sp, color = appColors.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(notice.body, fontSize = 12.sp, color = appColors.textPrimary, lineHeight = 16.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Author: ${notice.author}", fontSize = 10.sp, color = appColors.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DirectChatView(
    appColors: AppColors,
    chatMessages: List<ChatMessage>
) {
    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(chatMessages) } }
    var chatInputValue by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    var isTeacherTyping by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, appColors.border, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Partner header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ColorGreenPresent))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mr. Harrison (English Lit Instructor)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                }

                Divider(color = appColors.divider, modifier = Modifier.padding(bottom = 10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages) { msg ->
                        val align = if (msg.isParent) Alignment.End else Alignment.Start
                        val bubbleBg = if (msg.isParent) appColors.accent else appColors.divider.copy(alpha = 0.5f)

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = align
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = bubbleBg),
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (msg.isParent) 16.dp else 2.dp,
                                    bottomEnd = if (msg.isParent) 2.dp else 16.dp
                                ),
                                modifier = Modifier.widthIn(max = 240.dp)
                            ) {
                                Text(
                                    text = msg.messageText,
                                    fontSize = 12.sp,
                                    color = if (msg.isParent) Color.White else appColors.textPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Text(msg.timestamp, fontSize = 8.sp, color = appColors.textSecondary, modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp))
                        }
                    }

                    if (isTeacherTyping) {
                        item {
                            Text("Mr. Harrison is typing analytical reply...", fontSize = 10.sp, color = appColors.textSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Input tray
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = chatInputValue,
                onValueChange = { chatInputValue = it },
                placeholder = { Text("Ask regarding Ava's monologue essay...", fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = appColors.accentLight,
                    unfocusedBorderColor = appColors.border,
                    focusedTextColor = appColors.textPrimary,
                    unfocusedTextColor = appColors.textPrimary,
                    focusedContainerColor = appColors.cardBg,
                    unfocusedContainerColor = appColors.cardBg
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (chatInputValue.isNotEmpty()) {
                        val input = chatInputValue
                        messages.add(ChatMessage("user-${System.currentTimeMillis()}", true, input, "Just now"))
                        chatInputValue = ""

                        coroutineScope.launch {
                            isTeacherTyping = true
                            delay(1800)
                            isTeacherTyping = false

                            val resp = when {
                                input.contains("attendance", ignoreCase = true) -> "I've filed her attendance records for July. She's on track."
                                input.contains("homework", ignoreCase = true) || input.contains("essay", ignoreCase = true) -> "The Macbeth Scene 2 monologues review is due this coming Friday morning."
                                else -> "I will review your message regarding Ava and update her register profile files."
                            }
                            messages.add(ChatMessage("teach-${System.currentTimeMillis()}", false, resp, "Just now"))
                        }
                    }
                }),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("chat_input_field")
            )

            Button(
                onClick = {
                    if (chatInputValue.isNotEmpty()) {
                        val input = chatInputValue
                        messages.add(ChatMessage("user-${System.currentTimeMillis()}", true, input, "Just now"))
                        chatInputValue = ""

                        coroutineScope.launch {
                            isTeacherTyping = true
                            delay(1800)
                            isTeacherTyping = false

                            val resp = when {
                                input.contains("attendance", ignoreCase = true) -> "I've filed her attendance records for July. She's on track."
                                input.contains("homework", ignoreCase = true) || input.contains("essay", ignoreCase = true) -> "The Macbeth Scene 2 monologues review is due this coming Friday morning."
                                else -> "I will review your message regarding Ava and update her register profile files."
                            }
                            messages.add(ChatMessage("teach-${System.currentTimeMillis()}", false, resp, "Just now"))
                        }
                    }
                },
                modifier = Modifier.size(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = appColors.accent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send Message", tint = Color.White)
            }
        }
    }
}

// 5. PROFILE & SETTINGS TAB
@Composable
fun ProfileAndSettingsView(
    appColors: AppColors,
    darkTheme: Boolean,
    onDarkThemeToggle: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    var screenPinValue by remember { mutableStateOf("") }
    var isBiometricsEnabled by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)
    ) {
        // Bio Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, appColors.border, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(appColors.accent.copy(alpha = 0.2f))
                            .border(2.dp, appColors.accentLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("AA", fontSize = 24.sp, fontWeight = FontWeight.Black, color = appColors.accentLight)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Ava Anderson", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Text("Roll: 107 • Grade 10-A • Sec: A", fontSize = 11.sp, color = appColors.textSecondary)

                    Divider(color = appColors.divider, modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("Father", fontSize = 10.sp, color = appColors.textSecondary)
                            Text("Robert Anderson", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("Blood Group", fontSize = 10.sp, color = appColors.textSecondary)
                            Text("O- Positive", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        }
                    }
                }
            }
        }

        // Settings items
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, appColors.border, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Settings Console", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Dark Mode
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = appColors.accentLight)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Premium Dark Theme", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                                Text("Toggle Cosmic Dark / Soft Lavender", fontSize = 10.sp, color = appColors.textSecondary)
                            }
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = onDarkThemeToggle,
                            colors = SwitchDefaults.colors(checkedThumbColor = appColors.accentLight)
                        )
                    }

                    Divider(color = appColors.divider, modifier = Modifier.padding(vertical = 12.dp))

                    // PIN lock Setup
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPinSetupDialog = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = appColors.accentLight)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Credential PIN lock", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                                Text(
                                    text = if (screenPinValue.isNotEmpty()) "System PIN lock configured" else "PIN not configured yet",
                                    fontSize = 10.sp,
                                    color = appColors.textSecondary
                                )
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = appColors.textSecondary)
                    }

                    Divider(color = appColors.divider, modifier = Modifier.padding(vertical = 12.dp))

                    // Biometrics Setup
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = appColors.accentLight)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Biometric Authentication", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                                Text("Authorize locks via face/thumb print", fontSize = 10.sp, color = appColors.textSecondary)
                            }
                        }
                        Switch(
                            checked = isBiometricsEnabled,
                            onCheckedChange = { isBiometricsEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = appColors.accentLight)
                        )
                    }
                }
            }
        }

        // Emergency Contacts
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, appColors.border, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Emergency Contacts Desk", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(appColors.bg, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Main Administrator Desk", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                            Text("+91 98802 88901", fontSize = 10.sp, color = appColors.textSecondary)
                        }
                        Icon(Icons.Default.Phone, contentDescription = "Call Admin", tint = ColorGreenPresent)
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        var pinInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showPinSetupDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.border(1.dp, appColors.border, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Setup Access PIN lock", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4) pinInput = it },
                        label = { Text("4 Digits Code") },
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        modifier = Modifier.width(160.dp).testTag("dialog_pin_input")
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { showPinSetupDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (pinInput.length == 4) {
                                    screenPinValue = pinInput
                                    showPinSetupDialog = false
                                    Toast.makeText(context, "Access PIN lock successfully set!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = appColors.accent)
                        ) {
                            Text("Save PIN")
                        }
                    }
                }
            }
        }
    }
}

data class NoticeItem(val title: String, val body: String, val author: String, val time: String)

data class Quad<A, B, C, D>(val label: A, val icon: B, val tab: C, val subTab: D)

fun getTrajectoryOffset(t: Float, w: Float, h: Float): Offset {
    val x0 = w * 0.15f
    val y0 = h * 0.5f
    val x1 = w * 0.35f
    val y1 = h * 0.2f
    val x2 = w * 0.65f
    val y2 = h * 0.8f
    val x3 = w * 0.85f
    val y3 = h * 0.5f

    val mt = 1f - t
    val x = mt * mt * mt * x0 + 3 * mt * mt * t * x1 + 3 * mt * t * t * x2 + t * t * t * x3
    val y = mt * mt * mt * y0 + 3 * mt * mt * t * y1 + 3 * mt * t * t * y2 + t * t * t * y3
    return Offset(x, y)
}
