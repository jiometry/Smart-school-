package com.example.ui

import androidx.compose.ui.graphics.Color

enum class AppRole {
    ROLE_SELECTION,
    TEACHER,
    PARENT
}

enum class ParentBottomTab {
    HOME,
    ACADEMICS,
    TRANSPORT,
    NOTIFICATIONS,
    PROFILE
}

enum class AcademicsSubTab {
    HOMEWORK,
    ATTENDANCE,
    RESULTS
}

enum class NotificationsSubTab {
    ANNOUNCEMENTS,
    TEACHER_CHAT
}

data class StudentItem(
    val id: String,
    val rollNo: Int,
    val name: String,
    var status: String = "PRESENT", // PRESENT, ABSENT, LATE
    var remarks: String = ""
)

data class ChatMessage(
    val id: String,
    val isParent: Boolean,
    val messageText: String,
    val timestamp: String
)

data class HomeworkItem(
    val id: String,
    val subject: String,
    val title: String,
    val description: String,
    val priority: String, // HIGH, MEDIUM, LOW
    val dueDate: String,
    val teacherName: String,
    val attachmentName: String,
    var isSubmitted: Boolean = false,
    var submissionDate: String = ""
)

data class ExamResultItem(
    val subject: String,
    val score: Int,
    val maxScore: Int = 100,
    val grade: String,
    val remarks: String
)

// Dynamic Color Tokens based on Theme State
data class AppColors(
    val bg: Color,
    val cardBg: Color,
    val accent: Color,
    val accentLight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val divider: Color,
    val isDark: Boolean
)

// Constant Premium Color Definitions
val ColorSlateDarkBg = Color(0xFF0D1210)
val ColorCardBgDark = Color(0xFF161E1A)
val ColorAccentIndigo = Color(0xFF1B4332)
val ColorAccentIndigoLight = Color(0xFFB18F4D)
val ColorSecondarySlateDark = Color(0xFF2D3B33)
val ColorTextLight = Color(0xFFF1F5F2)
val ColorTextMutedDark = Color(0xFF8AA394)

val ColorSlateLightBg = Color(0xFFF4F7F5)
val ColorCardBgLight = Color(0xFFFFFFFF)
val ColorSecondarySlateLight = Color(0xFFDFE4E0)
val ColorTextDark = Color(0xFF101D16)
val ColorTextMutedLight = Color(0xFF53665B)

val ColorGreenPresent = Color(0xFF2D6A4F)
val ColorRedAbsent = Color(0xFFB84A39)
val ColorAmberLate = Color(0xFFD48D2A)
val ColorPurpleLeave = Color(0xFF7A6B8F)
val ColorBlueNeutral = Color(0xFF457B9D)
