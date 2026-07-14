package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LoginScreen(
    tenantName: String,
    colors: AppColors,
    onRoleSelected: (AppRole) -> Unit
) {
    var selectedRole by remember { mutableStateOf(AppRole.PARENT) }
    var emailValue by remember { mutableStateOf("") }
    var passwordValue by remember { mutableStateOf("") }
    var pinValue by remember { mutableStateOf("") }
    var otpValue by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isRememberMeChecked by remember { mutableStateOf(true) }
    var activeMethodIndex by remember { mutableStateOf(0) } // 0 = Credentials, 1 = PIN, 2 = Biometrics / OTP

    var isLoggingIn by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Set sample credentials based on role for easy testing
    LaunchedEffect(selectedRole) {
        if (selectedRole == AppRole.TEACHER) {
            emailValue = "harrison@springdale.edu"
            passwordValue = "teacher123"
            pinValue = "4321"
            otpValue = "98231"
        } else {
            emailValue = "robert.anderson@gmail.com"
            passwordValue = "parent123"
            pinValue = "8893"
            otpValue = "11043"
        }
    }

    // Animation states for Background Orbitals
    val infiniteTransition = rememberInfiniteTransition(label = "orbitals")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        // High-fidelity background graphics drawn on canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Background subtle gradients
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.08f), Color.Transparent),
                    radius = width * 0.75f,
                    center = Offset(width * 0.2f, height * 0.1f)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ColorAmberLate.copy(alpha = 0.05f), Color.Transparent),
                    radius = width * 0.6f,
                    center = Offset(width * 0.8f, height * 0.9f)
                )
            )

            // Orbiting system
            val centerX = width * 0.5f
            val centerY = height * 0.25f
            val rad = angle * (Math.PI / 180f).toFloat()

            // Orbit Path
            drawCircle(
                color = colors.border.copy(alpha = 0.15f),
                radius = 120.dp.toPx(),
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.dp.toPx())
            )

            // Planet Node
            val orbitX = centerX + cos(rad) * 120.dp.toPx()
            val orbitY = centerY + sin(rad) * 120.dp.toPx()
            drawCircle(
                color = colors.accentLight,
                radius = 8.dp.toPx(),
                center = Offset(orbitX, orbitY)
            )
            drawCircle(
                color = colors.accentLight.copy(alpha = 0.3f),
                radius = 16.dp.toPx(),
                center = Offset(orbitX, orbitY)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Logo & Branding
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 40.dp)
            ) {
                SchoolLogoView(appColors = colors, size = 72.dp)
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Smart School",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        fontFamily = FontFamily.SansSerif
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Connect",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Light,
                        color = colors.accentLight,
                        fontFamily = FontFamily.SansSerif
                    )
                }
                Text(
                    text = "Enterprise Educational Ecosystem",
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Main Credential Card
            Card(
                colors = CardDefaults.cardColors(containerColor = colors.cardBg),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                    .shadow(12.dp, RoundedCornerShape(24.dp), clip = false)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Authorized Access Console",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )

                    // Role Selector Toggle Sliding Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.bg)
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedRole == AppRole.PARENT) colors.accent else Color.Transparent)
                                .clickable { selectedRole = AppRole.PARENT }
                                .testTag("role_parent_tab"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Parent Portal",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedRole == AppRole.PARENT) Color.White else colors.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedRole == AppRole.TEACHER) colors.accent else Color.Transparent)
                                .clickable { selectedRole = AppRole.TEACHER }
                                .testTag("role_teacher_tab"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Teacher Console",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedRole == AppRole.TEACHER) Color.White else colors.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Login method TabRow (Credentials, PIN, OTP / Biometric)
                    val methods = listOf("Credentials", "Smart PIN", "Biometric / OTP")
                    TabRow(
                        selectedTabIndex = activeMethodIndex,
                        containerColor = Color.Transparent,
                        contentColor = colors.accentLight,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[activeMethodIndex]),
                                color = colors.accentLight
                            )
                        },
                        divider = { Divider(color = colors.divider) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        methods.forEachIndexed { idx, title ->
                            Tab(
                                selected = activeMethodIndex == idx,
                                onClick = { activeMethodIndex = idx },
                                modifier = Modifier.testTag("method_tab_$idx")
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeMethodIndex == idx) colors.accentLight else colors.textSecondary,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Dynamic Login Input Fields
                    AnimatedContent(
                        targetState = activeMethodIndex,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                        },
                        label = "methods_content"
                    ) { index ->
                        when (index) {
                            0 -> { // Credentials
                                Column {
                                    PremiumTextField(
                                        value = emailValue,
                                        onValueChange = { emailValue = it },
                                        label = "Academic Email or Username",
                                        appColors = colors,
                                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = colors.textSecondary) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                        modifier = Modifier.testTag("username_input")
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    PremiumTextField(
                                        value = passwordValue,
                                        onValueChange = { passwordValue = it },
                                        label = "Security Password",
                                        appColors = colors,
                                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = colors.textSecondary) },
                                        trailingIcon = {
                                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                    contentDescription = null,
                                                    tint = colors.textSecondary
                                                )
                                            }
                                        },
                                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                                        modifier = Modifier.testTag("password_input")
                                    )
                                }
                            }
                            1 -> { // Smart PIN
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Enter your 4-digit system access PIN", fontSize = 11.sp, color = colors.textSecondary, modifier = Modifier.padding(bottom = 12.dp))
                                    PremiumTextField(
                                        value = pinValue,
                                        onValueChange = { if (it.length <= 4) pinValue = it },
                                        label = "System PIN (4 Digits)",
                                        appColors = colors,
                                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = colors.textSecondary) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                                        modifier = Modifier
                                            .width(200.dp)
                                            .testTag("pin_input")
                                    )
                                }
                            }
                            2 -> { // Biometric / OTP
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.bg)
                                            .border(0.5.dp, colors.border, RoundedCornerShape(12.dp))
                                            .clickable {
                                                coroutineScope.launch {
                                                    isLoggingIn = true
                                                    delay(1200)
                                                    isLoggingIn = false
                                                    onRoleSelected(selectedRole)
                                                }
                                            }
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = colors.accentLight, modifier = Modifier.size(32.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text("Simulate Biometric Login", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                            Text("Scan Face / Fingerprint", fontSize = 11.sp, color = colors.textSecondary)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("OR enter active system OTP sent via SMS", fontSize = 11.sp, color = colors.textSecondary, modifier = Modifier.padding(bottom = 8.dp))

                                    PremiumTextField(
                                        value = otpValue,
                                        onValueChange = { otpValue = it },
                                        label = "OTP Code",
                                        appColors = colors,
                                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = colors.textSecondary) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                                        modifier = Modifier.width(200.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Remember Me & Forgot Password Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isRememberMeChecked,
                                onCheckedChange = { isRememberMeChecked = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.accent,
                                    uncheckedColor = colors.textSecondary
                                ),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remember Me", fontSize = 12.sp, color = colors.textSecondary)
                        }

                        Text(
                            text = "Forgot Password?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentLight,
                            modifier = Modifier.clickable { /* action */ }
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Sign In Button
                    PremiumButton(
                        onClick = {
                            keyboardController?.hide()
                            coroutineScope.launch {
                                isLoggingIn = true
                                delay(1500) // Beautiful simulated sync/login delays
                                isLoggingIn = false
                                onRoleSelected(selectedRole)
                            }
                        },
                        text = if (selectedRole == AppRole.TEACHER) "Launch Teacher Console" else "Enter Student/Parent Hub",
                        appColors = colors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_button"),
                        isLoading = isLoggingIn,
                        icon = Icons.Default.Login
                    )
                }
            }

            // Footer Tenant Info & Sync Engine Details
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                Text(
                    text = "Connected Workspace:",
                    fontSize = 10.sp,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = tenantName,
                    fontSize = 11.sp,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Local offline sync engine ACTIVE (Version 4.2.1)",
                    fontSize = 9.sp,
                    color = ColorGreenPresent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
