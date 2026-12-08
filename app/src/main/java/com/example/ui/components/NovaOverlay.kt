package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VehicleCatalog
import com.example.model.Vehicle
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GraphiteBlue
import com.example.ui.theme.GraphiteBlueDeep
import com.example.ui.theme.MetallicGrey
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.SoftSteelTint
import com.example.ui.theme.StatusAlertRust
import com.example.ui.theme.SteelBlue
import com.example.viewmodel.NovaMessage
import com.example.viewmodel.NovaStatus
import com.example.viewmodel.NovaUiState
import java.util.Locale

/**
 * NOVA — Intelligent Voice Automation Overlay.
 * Floats cleanly above the active DRIVORA screen with an animated metallic steel-blue orb,
 * live speech transcription, native Android SpeechRecognizer + interruptible TTS,
 * inline vehicle recommendation cards displaying the approved Tesla Model 3 PNG asset,
 * and Level 3 confirmation controls.
 */
@Composable
fun NovaAssistantOverlay(
    state: NovaUiState,
    preferredLanguage: String,
    onDismiss: () -> Unit,
    onSubmitQuery: (String) -> Unit,
    onListeningChange: (Boolean, String) -> Unit,
    onSpeakingChange: (Boolean) -> Unit,
    onSpeechConsumed: () -> Unit,
    onSelectRecommendedVehicle: (String) -> Unit,
    onConfirmPending: () -> Unit,
    onDismissPending: () -> Unit
) {
    val context = LocalContext.current
    var textInput by remember { mutableStateOf("") }
    var ttsMuted by remember { mutableStateOf(false) }

    // Interruptible Android TextToSpeech
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val loc = when (preferredLanguage) {
                    "Hindi" -> Locale("hi", "IN")
                    "Kannada" -> Locale("kn", "IN")
                    else -> Locale("en", "IN")
                }
                instance?.language = loc
            }
        }
        instance
    }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(Unit) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onListeningChange(true, "Listening...")
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                onListeningChange(false, state.liveTranscript)
            }
            override fun onError(error: Int) {
                onListeningChange(false, "")
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                onListeningChange(false, spoken ?: "")
                if (!spoken.isNullOrBlank()) {
                    onSubmitQuery(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    onListeningChange(true, partial)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
            tts.stop()
            tts.shutdown()
        }
    }

    // Speak NOVA's reply when ready (interruptible)
    LaunchedEffect(state.pendingSpeechText, ttsMuted) {
        val text = state.pendingSpeechText
        if (!text.isNullOrBlank() && !ttsMuted) {
            val loc = when (preferredLanguage) {
                "Hindi" -> Locale("hi", "IN")
                "Kannada" -> Locale("kn", "IN")
                else -> Locale("en", "IN")
            }
            tts.language = loc
            onSpeakingChange(true)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nova_reply_${System.currentTimeMillis()}")
            onSpeechConsumed()
        } else if (!text.isNullOrBlank()) {
            onSpeechConsumed()
        }
    }

    val startVoiceListening = {
        tts.stop()
        if (speechRecognizer != null) {
            val langTag = when (preferredLanguage) {
                "Hindi" -> "hi-IN"
                "Kannada" -> "kn-IN"
                else -> "en-IN"
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            onListeningChange(true, "Listening...")
            speechRecognizer.startListening(intent)
        } else {
            onListeningChange(false, "Voice recognizer unavailable on this device — type below.")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            onListeningChange(false, "Microphone permission denied. Type a command for NOVA.")
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "nova_orb")
    val orbScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (state.status in listOf(NovaStatus.LISTENING, NovaStatus.UNDERSTANDING, NovaStatus.EXECUTING, NovaStatus.SPEAKING)) 1.12f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    // Dim scrim + floating metallic Graphite Blue / Frost White overlay sheet
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonBlack.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss)
            .testTag("nova_overlay_backdrop"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = GraphiteBlue,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("nova_overlay_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Header: Metallic Orb + State Badge + Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .scale(orbScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFFA7CBD9), SteelBlue, GraphiteBlueDeep)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "NOVA orb",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "NOVA",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = FrostWhite
                            )
                            Text(
                                text = "${state.status.label} · $preferredLanguage",
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostWhite.copy(alpha = 0.78f)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            ttsMuted = !ttsMuted
                            if (ttsMuted) tts.stop()
                        }) {
                            Icon(
                                imageVector = if (ttsMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = if (ttsMuted) "Unmute voice" else "Mute voice",
                                tint = FrostWhite
                            )
                        }
                        IconButton(onClick = {
                            tts.stop()
                            speechRecognizer?.stopListening()
                            onDismiss()
                        }, modifier = Modifier.testTag("nova_close_button")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close NOVA", tint = FrostWhite)
                        }
                    }
                }

                if (state.liveTranscript.isNotBlank() && state.status == NovaStatus.LISTENING) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "“${state.liveTranscript}”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD5E6ED)
                    )
                }

                if (state.errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusAlertRust,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Conversation & Action Preview Cards (with real approved Tesla PNG when recommended!)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.messages.takeLast(6), key = { it.id }) { msg ->
                        NovaMessageBubble(
                            message = msg,
                            onSelectVehicle = { vehicleId ->
                                onDismiss()
                                onSelectRecommendedVehicle(vehicleId)
                            }
                        )
                    }
                }

                // Level 3 Explicit Confirmation Gate
                state.pendingConfirmation?.let { confirm ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = FrostWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(confirm.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = CarbonBlack)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(confirm.description, style = MaterialTheme.typography.bodySmall, color = GraphiteBlue)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onConfirmPending,
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusAlertRust),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Confirm", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = onDismissPending,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Keep Booking", color = GraphiteBlue)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Voice Command Chips
                val quickCommands = listOf(
                    "Show me an electric car",
                    "360 view of Tesla Model 3",
                    "Compare Tesla Model 3 and IONIQ 5",
                    "Switch to Out of Station to Coorg",
                    "Remind me 2 hours before return"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickCommands) { cmd ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GraphiteBlueDeep,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    tts.stop()
                                    onSubmitQuery(cmd)
                                }
                        ) {
                            Text(
                                text = cmd,
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostWhite.copy(alpha = 0.92f),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Compact Input + Voice Mic Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("Ask NOVA anything...", color = MetallicGrey) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = FrostWhite,
                            unfocusedContainerColor = FrostWhite,
                            focusedTextColor = CarbonBlack,
                            unfocusedTextColor = CarbonBlack,
                            focusedBorderColor = SteelBlue,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nova_text_input")
                    )

                    if (textInput.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = SteelBlue,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val q = textInput
                                    textInput = ""
                                    tts.stop()
                                    onSubmitQuery(q)
                                }
                                .testTag("nova_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to NOVA", tint = Color.White)
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = if (state.status == NovaStatus.LISTENING) StatusAlertRust else SteelBlue,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (state.status == NovaStatus.LISTENING) {
                                        speechRecognizer?.stopListening()
                                        onListeningChange(false, "")
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                .testTag("nova_voice_mic_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.status == NovaStatus.LISTENING) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = "Speak to NOVA",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaMessageBubble(
    message: NovaMessage,
    onSelectVehicle: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (message.fromUser) SteelBlue else FrostWhite,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (message.actionBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SoftSteelTint,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = message.actionBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GraphiteBlue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.fromUser) Color.White else CarbonBlack
                )

                // NOVA Vehicle Recommendation Cards (displays approved Tesla Model 3 PNG asset when recommended!)
                if (message.recommendedVehicles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(message.recommendedVehicles, key = { it.id }) { vehicle ->
                            NovaVehicleCard(
                                vehicle = vehicle,
                                onClick = { onSelectVehicle(vehicle.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaVehicleCard(
    vehicle: Vehicle,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PearlWhite,
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("nova_rec_${vehicle.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            VehicleAssetImage(
                resId = vehicle.images.sideProfileRes,
                contentDescription = vehicle.fullName,
                transparentPng = vehicle.images.transparentPng,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = vehicle.fullName,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = CarbonBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${VehicleCatalog.formatInr(vehicle.dailyRatePaise)}/day · ${vehicle.rangeOrMileageValue}",
                style = MaterialTheme.typography.labelSmall,
                color = GraphiteBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
