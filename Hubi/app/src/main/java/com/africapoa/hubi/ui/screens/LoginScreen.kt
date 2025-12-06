package com.africapoa.hubi.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.africapoa.hubi.R
import com.africapoa.hubi.ui.theme.AuthGradient
import kotlin.math.PI
import kotlin.math.sin

// Wave shape with smooth bezier curve for elegant transition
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
fun LoginScreen(
    onRequestOTP: (String) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    var phoneNumber by remember { mutableStateOf("") }
    var phoneError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)) // Light gray background
    ) {
        // Gradient wave section at top - taller for better visibility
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
                    .padding(bottom = 40.dp) // Add more padding at bottom to push content up
            ) {
                Spacer(modifier = Modifier.weight(1f))

                // Logo in wave section - with white circular background
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.hubi),
                        contentDescription = "Hubi Logo",
                        modifier = Modifier.size(92.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Welcome text in wave - larger with shadow
                Text(
                    text = "Karibu!",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.offset(y = 2.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Tagline - elegant and subtle
                Text(
                    text = "Kwa Huduma na Bidhaa bora",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Light,
                    color = Color.White.copy(alpha = 0.9f),
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.weight(1f))
            }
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
                // Phone number input with elevation
                Box(
                    modifier = Modifier.widthIn(max = 340.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        TextField(
                            value = phoneNumber,
                            onValueChange = {
                                if (it.all { char -> char.isDigit() } && it.length <= 9) {
                                    phoneNumber = it
                                    phoneError = null
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            placeholder = {
                                Text(
                                    "712345678",
                                    color = Color(0xFFBDBDBD),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            leadingIcon = {
                                Text(
                                    text = "+255 ",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFF424242),
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (phoneNumber.length == 9) {
                                        onRequestOTP("+255$phoneNumber")
                                    } else {
                                        phoneError = "Namba ya simu lazima iwe na tarakimu 9"
                                    }
                                }
                            ),
                            singleLine = true,
                            isError = phoneError != null || errorMessage != null,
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
                        text = "Simu",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2196F3),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .offset(x = 20.dp, y = (-8).dp)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 4.dp)
                    )

                    // Error message below card
                    if (phoneError != null || errorMessage != null) {
                        Text(
                            text = phoneError ?: errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Submit button with shadow and larger size
                Card(
                    modifier = Modifier.widthIn(max = 340.dp),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Button(
                        onClick = {
                            when {
                                phoneNumber.isEmpty() -> {
                                    phoneError = "Tafadhali weka namba yako ya simu"
                                }
                                phoneNumber.length != 9 -> {
                                    phoneError = "Namba ya simu lazima iwe na tarakimu 9"
                                }
                                else -> {
                                    phoneError = null
                                    onRequestOTP("+255$phoneNumber")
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
                                text = "Endelea",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Info text - larger and more readable
                Text(
                    text = "Tutakutumia ujumbe wa SMS wenye msimbo wa uthibitisho",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF757575),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
