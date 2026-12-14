package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.NormalizedPoint
import com.example.ai.PointAndEditViewModel
import com.example.ai.StudioPhase
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPhotoStudioScreen(
    attachEventId: Long?,
    onBack: () -> Unit,
    onAttachCoverSaved: (Long, String) -> Unit,
    studioViewModel: PointAndEditViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentBitmap by studioViewModel.currentBitmap.collectAsStateWithLifecycle()
    val originalBitmap by studioViewModel.originalBitmap.collectAsStateWithLifecycle()
    val canUndo by studioViewModel.canUndo.collectAsStateWithLifecycle()
    val selectedPoint by studioViewModel.selectedPoint.collectAsStateWithLifecycle()
    val phase by studioViewModel.phase.collectAsStateWithLifecycle()
    val isRecording by studioViewModel.isRecording.collectAsStateWithLifecycle()
    val micAmplitude by studioViewModel.micAmplitude.collectAsStateWithLifecycle()

    var instructionText by remember { mutableStateOf("") }
    var showOriginal by remember { mutableStateOf(false) }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        studioViewModel.loadSampleIfNeeded(context)
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showOriginal = false
            savedBanner = null
            studioViewModel.loadFromUri(context, uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            studioViewModel.startVoiceCapture()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "reticle_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val isBusy = phase is StudioPhase.UnderstandingPoint || phase is StudioPhase.EditingWithNanoBanana

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Point & Edit AI Studio", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Live Voice · Nano Banana 2.1",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (canUndo) {
                        IconButton(onClick = { showOriginal = !showOriginal }) {
                            Icon(
                                Icons.Filled.Compare,
                                contentDescription = "Compare original and edited",
                                tint = if (showOriginal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { studioViewModel.undo(); showOriginal = false }) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo edit")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Instructions Chip
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "1. Tap anywhere on the picture to point. 2. Tap the mic and say how to change that spot (or type below).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Interactive Point-on-Image Canvas
            val displayBitmap = if (showOriginal && originalBitmap != null) originalBitmap else currentBitmap
            val aspect = displayBitmap?.let {
                (it.width.toFloat() / it.height.toFloat()).coerceIn(0.65f, 1.85f)
            } ?: (4f / 3f)

            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .testTag("studio_image_canvas")
                        .pointerInput(isBusy) {
                            detectTapGestures { offset ->
                                if (!isBusy && size.width > 0 && size.height > 0) {
                                    studioViewModel.setPoint(
                                        NormalizedPoint(
                                            x = offset.x / size.width.toFloat(),
                                            y = offset.y / size.height.toFloat()
                                        )
                                    )
                                }
                            }
                        }
                ) {
                    if (displayBitmap != null) {
                        Image(
                            bitmap = displayBitmap.asImageBitmap(),
                            contentDescription = "Editable picture canvas — tap to point at a region",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Pinpoint reticle overlay
                    val pt = selectedPoint
                    val reticleColor = MaterialTheme.colorScheme.tertiary
                    if (pt != null && !showOriginal) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = pt.x * size.width
                            val cy = pt.y * size.height
                            val baseRadius = 26.dp.toPx()
                            drawCircle(
                                color = reticleColor.copy(alpha = 0.25f),
                                radius = baseRadius * pulseScale,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = reticleColor,
                                radius = baseRadius * 0.72f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            drawLine(
                                color = reticleColor,
                                start = Offset(cx - baseRadius * 1.15f, cy),
                                end = Offset(cx - baseRadius * 0.45f, cy),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawLine(
                                color = reticleColor,
                                start = Offset(cx + baseRadius * 0.45f, cy),
                                end = Offset(cx + baseRadius * 1.15f, cy),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawLine(
                                color = reticleColor,
                                start = Offset(cx, cy - baseRadius * 1.15f),
                                end = Offset(cx, cy - baseRadius * 0.45f),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawLine(
                                color = reticleColor,
                                start = Offset(cx, cy + baseRadius * 0.45f),
                                end = Offset(cx, cy + baseRadius * 1.15f),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 4.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    // Badge top-left
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = when {
                                showOriginal -> "ORIGINAL"
                                pt != null -> "POINTED: ${(pt.x * 100).roundToInt()}%, ${(pt.y * 100).roundToInt()}%"
                                else -> "TAP PICTURE TO POINT"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    // Active Processing Scrim (30-60s Nano Banana feedback)
                    if (isBusy) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.74f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = when (phase) {
                                        is StudioPhase.UnderstandingPoint -> "Listening & analyzing pointed object..."
                                        is StudioPhase.EditingWithNanoBanana -> "Nano Banana is editing your picture (30–60s)..."
                                        else -> "Processing..."
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }

            // Pick Photo / Attach Cover Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_pick_photo_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose Photo")
                }

                if (attachEventId != null && currentBitmap != null) {
                    Button(
                        onClick = {
                            scope.launch {
                                val savedPath = studioViewModel.saveCurrentBitmapToAppStorage(context)
                                if (savedPath != null) {
                                    onAttachCoverSaved(attachEventId, savedPath)
                                    savedBanner = "Saved as event cover!"
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_attach_cover_button")
                    ) {
                        Icon(Icons.Filled.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use as Cover")
                    }
                }
            }

            // Live Voice Capture Button
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (isRecording) 1.5.dp else 1.dp,
                    color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                if (isRecording) {
                                    studioViewModel.stopVoiceAndApplyEdit(instructionText)
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        studioViewModel.startVoiceCapture()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            enabled = !isBusy,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .size(60.dp)
                                .testTag("studio_voice_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = if (isRecording) "Stop speaking and apply edit" else "Speak how to change the pointed spot",
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRecording) "Listening Live — Tap Stop to Edit" else "Tap Mic & Say How to Change It",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isRecording) {
                                    "Voice level: ${(micAmplitude * 100).roundToInt()}% · Describing edit for pointed region"
                                } else {
                                    "Example: \"Turn this coffee mug into a glowing cyan crystal cup\""
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Text fallback / refinement input
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = instructionText,
                            onValueChange = { instructionText = it },
                            placeholder = { Text("Or type edit for the pointed spot...") },
                            singleLine = true,
                            enabled = !isBusy && !isRecording,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_text_prompt_input")
                        )
                        Button(
                            onClick = { studioViewModel.applyTextEdit(instructionText) },
                            enabled = !isBusy && !isRecording && instructionText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("studio_apply_text_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Apply edit")
                        }
                    }
                }
            }

            // Live Streamed Plan / Result / Authentic Error Display
            when (val st = phase) {
                is StudioPhase.UnderstandingPoint -> {
                    StatusCard(
                        title = "Live Multimodal Director",
                        body = st.streamedPlan,
                        isError = false
                    )
                }
                is StudioPhase.EditingWithNanoBanana -> {
                    StatusCard(
                        title = "Nano Banana Edit Plan",
                        body = st.editPlan,
                        isError = false
                    )
                }
                is StudioPhase.Success -> {
                    StatusCard(
                        title = "Edit Applied",
                        body = st.summary,
                        isError = false
                    )
                }
                is StudioPhase.Error -> {
                    StatusCard(
                        title = "AI Studio Notice",
                        body = st.message,
                        isError = true
                    )
                }
                else -> Unit
            }

            if (savedBanner != null) {
                StatusCard(title = "Cover Saved", body = savedBanner!!, isError = false)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    body: String,
    isError: Boolean
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
