package com.africapoa.hubi.ui.screens

import android.content.BroadcastReceiver
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.africapoa.hubi.R
import com.africapoa.hubi.utils.SMSHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Wave shape with smooth bezier curve - matching LoginScreen
private val WaveShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height

    moveTo(0f, 0f)
    lineTo(width, 0f)
    lineTo(width, height)

    // Create smooth bezier curve wave
    cubicTo(
        width * 0.75f, height - 60f,  // Control point 1
        width * 0.25f, height + 60f,  // Control point 2
        0f, height                     // End point
    )

    close()
}

@Composable
fun OTPVerificationScreen(
    phoneNumber: String,
    onVerifyOTP: (String) -> Unit,
    onResendOTP: () -> Unit,
    onBack: () -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    var otpCode by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf<String?>(null) }
    var canResend by remember { mutableStateOf(false) }
    var resendTimer by remember { mutableStateOf(60) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var smsReceiver by remember { mutableStateOf<BroadcastReceiver?>(null) }

    // Start SMS Retriever when screen loads
    LaunchedEffect(Unit) {
        // Start SMS retriever
        SMSHelper.startSMSRetriever(context)

        // Register broadcast receiver for SMS
        smsReceiver = SMSHelper.registerSMSBroadcastReceiver(context) { otp ->
            // SECURITY: Only auto-fill the OTP field, don't auto-submit
            // The backend will validate the OTP when user clicks verify button
            // This prevents accepting OTP from untrusted senders
            otpCode = otp
            otpError = null
            // User must manually click "Thibitisha" button to verify
        }
    }

    // Cleanup SMS receiver when screen is disposed
    DisposableEffect(Unit) {
        onDispose {
            smsReceiver?.let { receiver ->
                try {
                    context.unregisterReceiver(receiver)
                } catch (e: Exception) {
                    // Receiver might not be registered
                }
            }
        }
    }

    // Countdown timer for resend
    LaunchedEffect(Unit) {
        scope.launch {
            while (resendTimer > 0) {
                delay(1000)
                resendTimer--
            }
            canResend = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)) // Light gray background - matching LoginScreen
    ) {
        // Gradient wave section at top - matching LoginScreen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.48f)
                .padding(bottom = 20.dp)
                .graphicsLayer {
                    shadowElevation = 8.dp.toPx()
                    shape = WaveShape
                    clip = true
                }
                .clip(WaveShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2196F3), // Blue500 - matches app theme
                            Color(0xFF1976D2)  // Blue600 - slightly darker
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = 40.dp)
            ) {
                Spacer(modifier = Modifier.weight(1f))

                // Logo in wave section - with white circular background
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.hubi),
                        contentDescription = "Hubi Logo",
                        modifier = Modifier.size(92.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Title in wave - larger with shadow
                Text(
                    text = "Thibitisha",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.offset(y = 2.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Subtitle - elegant and subtle
                Text(
                    text = "Weka msimbo uliotumwa",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Light,
                    color = Color.White.copy(alpha = 0.9f),
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Back button - now on white background
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart)
                .statusBarsPadding()
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Rudi nyuma",
                tint = Color.White
            )
        }

        // Subtle decorative circles in white area
        Box(
            modifier = Modifier
                .size(120.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 40.dp, y = (-150).dp)
                .clip(CircleShape)
                .background(Color(0xFF2196F3).copy(alpha = 0.04f))
        )
        Box(
            modifier = Modifier
                .size(80.dp)
                .align(Alignment.CenterStart)
                .offset(x = (-20).dp, y = 100.dp)
                .clip(CircleShape)
                .background(Color(0xFF2196F3).copy(alpha = 0.03f))
        )

        // White content area
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.fillMaxHeight(0.60f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp), // Limit max width for centering
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Phone number display
                Text(
                    text = "Tumekutumia msimbo kwa",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF757575),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = phoneNumber,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF424242),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // OTP input with elevation - matching LoginScreen style
                Box(
                    modifier = Modifier.widthIn(max = 340.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        TextField(
                            value = otpCode,
                            onValueChange = {
                                if (it.all { char -> char.isDigit() } && it.length <= 6) {
                                    otpCode = it
                                    otpError = null
                                    // SECURITY: Don't auto-submit, let user verify manually
                                    // This ensures the OTP is validated against backend
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            placeholder = {
                                Text(
                                    "123456",
                                    color = Color(0xFFBDBDBD),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                letterSpacing = 4.sp // Spaced out for OTP
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (otpCode.length == 6) {
                                        onVerifyOTP(otpCode)
                                    } else {
                                        otpError = "Msimbo lazima uwe na tarakimu 6"
                                    }
                                }
                            ),
                            singleLine = true,
                            isError = otpError != null || errorMessage != null,
                            shape = RoundedCornerShape(12.dp),
                            colors = TextFieldDefaults.colors(
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                errorIndicatorColor = Color.Transparent,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                errorContainerColor = Color.White,
                            )
                        )
                    }

                    // Label on border
                    Text(
                        text = "Msimbo wa OTP",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2196F3),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .offset(x = 20.dp, y = (-8).dp)
                            .background(Color.White)
                            .padding(horizontal = 4.dp)
                    )

                    // Error message below card
                    if (otpError != null || errorMessage != null) {
                        Text(
                            text = otpError ?: errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Verify button with shadow - matching LoginScreen
                Card(
                    modifier = Modifier.widthIn(max = 340.dp),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Button(
                        onClick = {
                            when {
                                otpCode.isEmpty() -> {
                                    otpError = "Tafadhali weka msimbo wa OTP"
                                }
                                otpCode.length != 6 -> {
                                    otpError = "Msimbo lazima uwe na tarakimu 6"
                                }
                                else -> {
                                    otpError = null
                                    onVerifyOTP(otpCode)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2196F3),
                            disabledContainerColor = Color(0xFF64B5F6)
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Thibitisha",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Resend OTP
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hukupata msimbo? ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF757575)
                    )

                    if (canResend) {
                        TextButton(
                            onClick = {
                                canResend = false
                                resendTimer = 60
                                otpCode = ""
                                otpError = null
                                onResendOTP()

                                // Restart timer
                                scope.launch {
                                    while (resendTimer > 0) {
                                        delay(1000)
                                        resendTimer--
                                    }
                                    canResend = true
                                }
                            }
                        ) {
                            Text(
                                text = "Tuma tena",
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2196F3)
                            )
                        }
                    } else {
                        Text(
                            text = "Tuma tena baada ya ${resendTimer}s",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF9E9E9E)
                        )
                    }
                }
            }
        }
    }
}
