package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GraphiteBlue
import com.example.ui.theme.MetallicGrey
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.StatusAlertRust
import com.example.ui.theme.SteelBlue

/**
 * Auth Gate Screen using Jetpack Credential Manager (Google Sign-In exclusively).
 * Preserves DRIVORA's exact Pearl White, Graphite Blue & silver Tesla Model 3 identity.
 */
@Composable
fun DrivoraAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Show interactive Sign in with Google button */ },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
    ) {
        // Curved Graphite Blue foundation echoing Reference 01
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, h * 0.28f)
                cubicTo(
                    w * 0.25f, -h * 0.05f,
                    w * 0.55f, h * 0.42f,
                    w, h * 0.14f
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = path, color = GraphiteBlue)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.padding(top = 28.dp)) {
                Text(
                    text = "DRIVORA",
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 2.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = SteelBlue
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Rent A Ride",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp
                    ),
                    color = CarbonBlack
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Voice-first self-drive rentals powered by NOVA.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = GraphiteBlue
                )
            }

            // Original approved transparent Tesla Model 3 onboarding hero asset
            Image(
                painter = painterResource(id = R.drawable.tesla_onboarding),
                contentDescription = "Silver Tesla Model 3",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = FrostWhite.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                        Text("NOVA Voice AI", style = MaterialTheme.typography.labelMedium, color = FrostWhite.copy(alpha = 0.9f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = FrostWhite.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                        Text("Cloud Synced", style = MaterialTheme.typography.labelMedium, color = FrostWhite.copy(alpha = 0.9f))
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (errorMessage != null) {
                    Surface(
                        color = StatusAlertRust.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FrostWhite,
                        contentColor = CarbonBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = GraphiteBlue,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = "Google account",
                            tint = SteelBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Sign in with Google",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact reproduction of Reference 01 Screen 1 — Onboarding:
 * - Pearl-white background (#E8E8EC)
 * - Upper-left bold heading "Rent A Ride" + supporting text "Easy, reliable and affordable car rentals."
 * - Original transparent Tesla Model 3 onboarding PNG occupying ~98% width centered horizontally
 * - Graphite-blue (#35434C) organic curved bottom section via Canvas Bezier path
 * - Circular "Start Booking" button with thick Frost-white (#F8F8FA) ring
 */
@Composable
fun OnboardingScreen(
    onStartBooking: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PearlWhite)
            .testTag("onboarding_screen")
    ) {
        // Graphite Blue organic wave curve matching Reference 01
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(370.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val curvePath = Path().apply {
                moveTo(0f, h * 0.24f)
                cubicTo(
                    w * 0.18f, -h * 0.04f,
                    w * 0.44f, -h * 0.02f,
                    w * 0.62f, h * 0.26f
                )
                cubicTo(
                    w * 0.74f, h * 0.42f,
                    w * 0.90f, h * 0.38f,
                    w, h * 0.30f
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = curvePath, color = GraphiteBlue)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Upper-left heading and supporting text
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 26.dp, end = 26.dp, top = 34.dp)
            ) {
                Text(
                    text = "Rent A Ride",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 36.sp,
                        letterSpacing = (-0.8).sp
                    ),
                    color = CarbonBlack
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Easy, reliable and\naffordable car rentals.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 18.sp,
                        lineHeight = 25.sp
                    ),
                    color = GraphiteBlue
                )
            }

            // Image 1 — Original approved Tesla Model 3 transparent PNG (98% width, centered, no container/border)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.tesla_onboarding),
                    contentDescription = "Tesla Model 3 Onboarding Hero",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(235.dp)
                        .testTag("onboarding_tesla_image")
                )
            }

            // Circular "Start Booking" button positioned cleanly inside the Graphite Blue curve
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .padding(start = 34.dp, bottom = 36.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .border(width = 7.dp, color = FrostWhite, shape = CircleShape)
                        .background(GraphiteBlue)
                        .clickable(onClick = onStartBooking)
                        .testTag("start_booking_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Start\nBooking",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 22.sp,
                            lineHeight = 28.sp
                        ),
                        color = FrostWhite,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
