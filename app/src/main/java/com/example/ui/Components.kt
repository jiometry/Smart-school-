package com.example.ui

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun getAppColors(darkTheme: Boolean): AppColors {
    return remember(darkTheme) {
        if (darkTheme) {
            AppColors(
                bg = ColorSlateDarkBg,
                cardBg = ColorCardBgDark,
                accent = ColorAccentIndigoLight,       // Antique Gold for buttons & active states in dark theme
                accentLight = Color(0xFF4EA37D),        // Soft vibrant sage green for highlights/borders in dark theme
                textPrimary = ColorTextLight,
                textSecondary = ColorTextMutedDark,
                border = ColorSecondarySlateDark.copy(alpha = 0.3f),
                divider = ColorSecondarySlateDark.copy(alpha = 0.15f),
                isDark = true
            )
        } else {
            AppColors(
                bg = ColorSlateLightBg,
                cardBg = ColorCardBgLight,
                accent = ColorAccentIndigo,            // Deep Forest Spruce for buttons & active states in light theme
                accentLight = ColorAccentIndigoLight,  // Antique Gold for highlights/borders in light theme
                textPrimary = ColorTextDark,
                textSecondary = ColorTextMutedLight,
                border = ColorSecondarySlateLight,
                divider = ColorSecondarySlateLight.copy(alpha = 0.5f),
                isDark = false
            )
        }
    }
}

@Composable
fun SchoolLogoView(appColors: AppColors, size: Dp = 64.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(appColors.accent, appColors.accentLight)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.School,
            contentDescription = "App Logo Logo",
            tint = Color.White,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    appColors: AppColors,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 14.sp) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = appColors.accentLight,
            unfocusedBorderColor = appColors.border,
            focusedLabelColor = appColors.accentLight,
            unfocusedLabelColor = appColors.textSecondary,
            focusedTextColor = appColors.textPrimary,
            unfocusedTextColor = appColors.textPrimary,
            focusedContainerColor = appColors.cardBg,
            unfocusedContainerColor = appColors.cardBg
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun PremiumButton(
    onClick: () -> Unit,
    text: String,
    appColors: AppColors,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    containerColor: Color? = null
) {
    val buttonColor = containerColor ?: appColors.accent
    val contentColor = if (containerColor == null && appColors.isDark) Color(0xFF0D1210) else Color.White

    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = buttonColor
        ),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        modifier = modifier.height(52.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(imageVector = icon, contentDescription = null, tint = contentColor)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
fun StatusChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .border(0.5.dp, color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun InteractiveCircularProgress(
    progress: Float,
    percentageText: String,
    subtitle: String,
    appColors: AppColors,
    size: Dp = 120.dp,
    strokeWidth: Dp = 12.dp,
    progressColor: Color = ColorAccentIndigoLight
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Background arc
            drawArc(
                color = appColors.border.copy(alpha = 0.15f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
            // Animated progress arc
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = progress * 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = percentageText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = appColors.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = appColors.textSecondary
            )
        }
    }
}

@Composable
fun CustomBarChart(
    data: List<Pair<String, Float>>,
    appColors: AppColors,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val maxVal = 100f
        val barCount = data.size
        val spacing = 20.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = (width - totalSpacing) / barCount

        data.forEachIndexed { idx, pair ->
            val barHeight = (pair.second / maxVal) * (height - 30.dp.toPx())
            val x = idx * (barWidth + spacing)
            val y = height - 20.dp.toPx() - barHeight

            // Draw single bar
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(appColors.accentLight, appColors.accent)
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )

            // Draw score text above the bar
            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    color = if (appColors.isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
                    textSize = 10.dp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                drawText(
                    "${pair.second.toInt()}%",
                    x + barWidth / 2f,
                    y - 6.dp.toPx(),
                    paint
                )

                // Draw label text below the bar
                val labelPaint = android.graphics.Paint().apply {
                    color = if (appColors.isDark) android.graphics.Color.GRAY else android.graphics.Color.DKGRAY
                    textSize = 9.dp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                drawText(
                    pair.first,
                    x + barWidth / 2f,
                    height - 4.dp.toPx(),
                    labelPaint
                )
            }
        }
    }
}

// Dialogs for Drawer Menu simulation
@Composable
fun StudyMaterialDialog(appColors: AppColors, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.border(1.dp, appColors.border, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Book, contentDescription = null, tint = appColors.accentLight, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Study Materials Library", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Select a folder to download syllabus papers and reference questions compiled by class teachers.", fontSize = 12.sp, color = appColors.textSecondary, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(16.dp))

                val items = listOf("Term 1 Reading Rubric.docx", "Physics Mechanics Guide.pdf", "Macbeth Study Guide.pdf")
                items.forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .background(appColors.bg, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(file, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                        Icon(Icons.Default.Download, contentDescription = "Download", tint = ColorGreenPresent, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                PremiumButton(onClick = onDismiss, text = "Done", appColors = appColors, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun LibraryCardDialog(appColors: AppColors, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.border(1.dp, appColors.border, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.LibraryBooks, contentDescription = null, tint = appColors.accentLight, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Digital Library ID", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(modifier = Modifier.height(16.dp))

                // Virtual library card visual
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF1B4332), Color(0xFF0D1210))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("SPRINGDALE ACADEMY", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White)
                            Text("LIBRARY", fontSize = 10.sp, color = ColorGreenPresent, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Ava Anderson", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Card ID: #LIB-88902-X", fontSize = 11.sp, color = Color.LightGray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                PremiumButton(onClick = onDismiss, text = "Close Card", appColors = appColors, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun TimetableDialog(appColors: AppColors, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.border(1.dp, appColors.border, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = appColors.accentLight, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Full Weekly Timetable", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(modifier = Modifier.height(16.dp))

                val schedule = listOf(
                    "Monday" to "English • Math • Physics • Lab",
                    "Tuesday" to "History • Math • Science • PE",
                    "Wednesday" to "Civics • Science • Library • Art",
                    "Thursday" to "Math • English • Physics • Drama",
                    "Friday" to "Chemistry • History • Lab • Club"
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(240.dp)
                ) {
                    items(schedule) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(appColors.bg, RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.first, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = appColors.accentLight)
                            Text(item.second, fontSize = 11.sp, color = appColors.textPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                PremiumButton(onClick = onDismiss, text = "Done", appColors = appColors, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun DownloadsDialog(appColors: AppColors, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.border(1.dp, appColors.border, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = appColors.accentLight, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Downloads Ledger", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Saved documents on your local offline storage engine.", fontSize = 12.sp, color = appColors.textSecondary, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(16.dp))

                val files = listOf("Q2 Report Card.pdf", "School Circular - Bus Route 4.pdf", "Fees_Receipt_INV089.pdf")
                files.forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .background(appColors.bg, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(file, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = appColors.textPrimary)
                        Icon(Icons.Default.CheckCircle, contentDescription = "Ready", tint = ColorGreenPresent, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                PremiumButton(onClick = onDismiss, text = "Close", appColors = appColors, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun CalendarDialog(appColors: AppColors, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = appColors.cardBg),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.border(1.dp, appColors.border, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = appColors.accentLight, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("School Circular Calendar", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = appColors.textPrimary)
                Spacer(modifier = Modifier.height(16.dp))

                val events = listOf(
                    "Jul 14" to "Active Roster Local Sync",
                    "Jul 18" to "Mid-Term Projects Due",
                    "Jul 24" to "Parent Teacher Meeting",
                    "Aug 12" to "Independence Day Holiday",
                    "Aug 20" to "Science Exhibition Setup"
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(200.dp)
                ) {
                    items(events) { event ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(appColors.bg, RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = event.first,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = ColorAmberLate,
                                modifier = Modifier.width(60.dp)
                            )
                            Text(
                                text = event.second,
                                fontSize = 11.sp,
                                color = appColors.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                PremiumButton(onClick = onDismiss, text = "Close Calendar", appColors = appColors, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
