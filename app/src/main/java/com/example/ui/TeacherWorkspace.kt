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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TeacherWorkspaceScreen(
    tenantName: String,
    students: List<StudentItem>,
    syncCount: Int,
    colors: AppColors,
    onBack: () -> Unit,
    onSync: () -> Unit,
    onAttendanceChanged: (String, String) -> Unit // studentId, newStatus
) {
    var activeSubTabIndex by remember { mutableStateOf(0) } // 0 = Register, 1 = Homework
    var showRemarksDialogForStudent by remember { mutableStateOf<StudentItem?>(null) }
    var remarksValue by remember { mutableStateOf("") }
    var isSyncingData by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Homework states
    var hwSubject by remember { mutableStateOf("English Literature") }
    var hwTitle by remember { mutableStateOf("") }
    var hwDesc by remember { mutableStateOf("") }
    var hwDate by remember { mutableStateOf("July 24, 2026") }
    var hwPriority by remember { mutableStateOf("HIGH") }
    var isBroadcastSmsChecked by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Teacher Console", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(tenantName.split("(").first().trim(), fontSize = 10.sp, color = colors.textSecondary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Sign Out", tint = colors.textPrimary)
                    }
                },
                actions = {
                    // Sync badge button
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        IconButton(
                            onClick = {
                                if (syncCount > 0 && !isSyncingData) {
                                    coroutineScope.launch {
                                        isSyncingData = true
                                        delay(1800) // Beautiful simulated REST/Database sync
                                        isSyncingData = false
                                        onSync()
                                        Toast.makeText(context, "Successfully synchronized local attendance register!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            if (isSyncingData) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = colors.accentLight, strokeWidth = 2f.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CloudSync,
                                    contentDescription = "Sync Data",
                                    tint = if (syncCount > 0) ColorAmberLate else colors.textPrimary
                                )
                            }
                        }
                        if (syncCount > 0 && !isSyncingData) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(ColorRedAbsent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = syncCount.toString(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colors.cardBg,
                    titleContentColor = colors.textPrimary
                )
            )
        },
        containerColor = colors.bg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Dashboard quick status bar
            Card(
                colors = CardDefaults.cardColors(containerColor = colors.cardBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Active Group: Grade 10-A", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Text("Class Room: #A-402 • Total Students: ${students.size}", fontSize = 11.sp, color = colors.textSecondary)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ColorGreenPresent.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "OFFLINE SYNC READY",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = ColorGreenPresent
                        )
                    }
                }
            }

            // Material 3 sub tabs
            val subTabs = listOf("Daily Register", "Assign Homework")
            TabRow(
                selectedTabIndex = activeSubTabIndex,
                containerColor = colors.cardBg,
                contentColor = colors.accentLight,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[activeSubTabIndex]),
                        color = colors.accentLight
                    )
                },
                divider = { Divider(color = colors.divider) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            ) {
                subTabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeSubTabIndex == idx,
                        onClick = { activeSubTabIndex = idx },
                        modifier = Modifier.testTag("teacher_tab_$idx")
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeSubTabIndex == idx) colors.accentLight else colors.textSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sub Tab switching
            AnimatedVisibility(
                visible = activeSubTabIndex == 0,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                // Register List Screen
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Student Roster Grid", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Text(
                            "Tap status to change • Hold for remarks",
                            fontSize = 10.sp,
                            color = colors.textSecondary
                        )
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(students) { student ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = colors.cardBg),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            // Click alternates states PRESENT -> ABSENT -> LATE -> PRESENT
                                            val nextStatus = when (student.status) {
                                                "PRESENT" -> "ABSENT"
                                                "ABSENT" -> "LATE"
                                                else -> "PRESENT"
                                            }
                                            onAttendanceChanged(student.id, nextStatus)
                                        },
                                        onLongClick = {
                                            remarksValue = student.remarks
                                            showRemarksDialogForStudent = student
                                        }
                                    )
                                    .border(0.5.dp, colors.border, RoundedCornerShape(14.dp))
                                    .testTag("student_item_${student.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(colors.accent.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                student.rollNo.toString(),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                color = colors.accentLight
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                student.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary
                                            )
                                            if (student.remarks.isNotEmpty()) {
                                                Text(
                                                    "Note: ${student.remarks}",
                                                    fontSize = 10.sp,
                                                    color = ColorAmberLate,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    "ID: ${student.id}",
                                                    fontSize = 10.sp,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                    }

                                    // Dynamic attendance chips
                                    val statusColor = when (student.status) {
                                        "PRESENT" -> ColorGreenPresent
                                        "ABSENT" -> ColorRedAbsent
                                        else -> ColorAmberLate
                                    }
                                    StatusChip(label = student.status, color = statusColor)
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = activeSubTabIndex == 1,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                // Assign Homework Screen
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Broadcast New Task", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))

                    PremiumTextField(
                        value = hwSubject,
                        onValueChange = { hwSubject = it },
                        label = "Subject Group",
                        appColors = colors,
                        leadingIcon = { Icon(Icons.Default.Book, contentDescription = null, tint = colors.textSecondary) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    PremiumTextField(
                        value = hwTitle,
                        onValueChange = { hwTitle = it },
                        label = "Homework Title / Heading",
                        appColors = colors,
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = colors.textSecondary) },
                        modifier = Modifier.testTag("homework_title_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    PremiumTextField(
                        value = hwDesc,
                        onValueChange = { hwDesc = it },
                        label = "Work Requirements / Rubric Detail",
                        appColors = colors,
                        leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null, tint = colors.textSecondary) },
                        modifier = Modifier.height(100.dp).testTag("homework_desc_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Priority Group", fontSize = 11.sp, color = colors.textSecondary, modifier = Modifier.padding(bottom = 6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("HIGH", "MEDIUM", "LOW").forEach { level ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (hwPriority == level) colors.accent else colors.cardBg)
                                            .border(0.5.dp, colors.border, RoundedCornerShape(8.dp))
                                            .clickable { hwPriority = level }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            level,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (hwPriority == level) Color.White else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            PremiumTextField(
                                value = hwDate,
                                onValueChange = { hwDate = it },
                                label = "Submission Date",
                                appColors = colors,
                                leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = colors.textSecondary) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isBroadcastSmsChecked,
                            onCheckedChange = { isBroadcastSmsChecked = it },
                            colors = CheckboxDefaults.colors(checkedColor = colors.accent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Broadcast automated SMS notice and circular update", fontSize = 11.sp, color = colors.textSecondary)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    PremiumButton(
                        onClick = {
                            if (hwTitle.isNotEmpty()) {
                                Toast.makeText(context, "Successfully broadcasted '$hwTitle' homework task!", Toast.LENGTH_LONG).show()
                                hwTitle = ""
                                hwDesc = ""
                            } else {
                                Toast.makeText(context, "Please enter a homework title first.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        text = "Assign and Broadcast Task",
                        appColors = colors,
                        modifier = Modifier.fillMaxWidth().testTag("homework_submit_button"),
                        icon = Icons.Default.Campaign
                    )
                }
            }
        }
    }

    // Remarks editing popup dialog
    if (showRemarksDialogForStudent != null) {
        val student = showRemarksDialogForStudent!!
        Dialog(onDismissRequest = { showRemarksDialogForStudent = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = colors.cardBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.RateReview,
                        contentDescription = null,
                        tint = colors.accentLight,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Add Roll ${student.rollNo} Remarks",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = student.name,
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    PremiumTextField(
                        value = remarksValue,
                        onValueChange = { remarksValue = it },
                        label = "Excused note, illness details, late reason",
                        appColors = colors,
                        modifier = Modifier.testTag("remarks_input_field")
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showRemarksDialogForStudent = null },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Dismiss", fontSize = 13.sp)
                        }

                        PremiumButton(
                            onClick = {
                                student.remarks = remarksValue
                                showRemarksDialogForStudent = null
                                // Force status trigger
                                onAttendanceChanged(student.id, student.status)
                            },
                            text = "Save",
                            appColors = colors,
                            modifier = Modifier.weight(1f).testTag("remarks_save_button")
                        )
                    }
                }
            }
        }
    }
}
