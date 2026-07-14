package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var darkTheme by remember { mutableStateOf(true) }
            
            MyApplicationTheme(darkTheme = darkTheme) {
                val colors = getAppColors(darkTheme = darkTheme)
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = colors.bg
                ) {
                    MainAppContent(
                        darkTheme = darkTheme,
                        onDarkThemeToggle = { darkTheme = it }
                    )
                }
            }
        }
    }
}

@Composable
fun MainAppContent(
    darkTheme: Boolean,
    onDarkThemeToggle: (Boolean) -> Unit
) {
    var currentRole by remember { mutableStateOf(AppRole.ROLE_SELECTION) }
    val selectedTenant by remember { mutableStateOf("Springdale Academy (ID: tnt-8893)") }
    
    // State for Teacher module
    var syncPendingCount by remember { mutableStateOf(0) }
    val studentsList = remember {
        mutableStateListOf(
            StudentItem("stu-101", 1, "Liam Anderson"),
            StudentItem("stu-102", 2, "Emma Watson"),
            StudentItem("stu-103", 3, "Olivia Bennett", "ABSENT", "Excused: Sick"),
            StudentItem("stu-104", 4, "Noah Ramirez"),
            StudentItem("stu-105", 5, "Sophia Patel"),
            StudentItem("stu-106", 6, "Jackson Thorne", "LATE", "Traffic congestion"),
            StudentItem("stu-107", 7, "Ava Jenkins"),
            StudentItem("stu-108", 8, "Lucas Vance")
        )
    }

    // State for Parent Chat module
    val chatMessages = remember {
        mutableStateListOf(
            ChatMessage("1", false, "Hello Robert, Ava arrived on time today. I noticed her homework wasn't turned in yesterday. Please help her complete it.", "Yesterday, 04:30 PM"),
            ChatMessage("2", true, "Thanks for the heads up, Mr. Harrison. I will sit with her tonight and get it done.", "Yesterday, 05:15 PM"),
            ChatMessage("3", false, "Perfect. Thank you for your support!", "Yesterday, 05:30 PM")
        )
    }

    // State for Parent Invoice module
    var isActivityFeePaid by remember { mutableStateOf(false) }

    val colors = getAppColors(darkTheme = darkTheme)

    when (currentRole) {
        AppRole.ROLE_SELECTION -> {
            LoginScreen(
                tenantName = selectedTenant,
                colors = colors,
                onRoleSelected = { role -> currentRole = role }
            )
        }
        AppRole.TEACHER -> {
            TeacherWorkspaceScreen(
                tenantName = selectedTenant,
                students = studentsList,
                syncCount = syncPendingCount,
                colors = colors,
                onBack = { currentRole = AppRole.ROLE_SELECTION },
                onSync = { syncPendingCount = 0 },
                onAttendanceChanged = { studentId, newStatus ->
                    studentsList.find { it.id == studentId }?.let { student ->
                        if (student.status != newStatus) {
                            student.status = newStatus
                            syncPendingCount++
                        }
                    }
                }
            )
        }
        AppRole.PARENT -> {
            ParentHubScreen(
                tenantName = selectedTenant,
                colors = colors,
                chatMessages = chatMessages,
                isFeePaid = isActivityFeePaid,
                darkTheme = darkTheme,
                onDarkThemeToggle = onDarkThemeToggle,
                onPayFee = { isActivityFeePaid = true },
                onBack = { currentRole = AppRole.ROLE_SELECTION }
            )
        }
    }
}
