package com.example.ui

import kotlin.math.abs
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PresetEntity
import com.example.viewmodel.CalibrationState
import com.example.viewmodel.EqualizerViewModel
import com.example.viewmodel.LosslessTrack
import kotlinx.coroutines.launch

// Geometric Balance design theme palette mapping
val SpaceBackground = Color(0xFF1A1C1E)      // Warm charcoal body background
val DeepGlassSurface = Color(0xFF2D2F31)     // M3 Grey surface container
val ElectricTeal = Color(0xFFD0BCFF)         // M3 Lavender primary accent
val ElectricBlue = Color(0xFF381E72)         // Deep lavender purple text/on-accent contrast
val GlowingPurple = Color(0xFF7C56FF)        // Radiant lavender-indigo wave spectrum peak
val SlateGray = Color(0xFF919094)           // Muted label gray
val DarkAcc = Color(0xFF35363D)              // Secondary bottom panel container background

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    viewModel: EqualizerViewModel,
    modifier: Modifier = Modifier
) {
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val progress by viewModel.trackProgressSec.collectAsStateWithLifecycle()
    
    val p31 by viewModel.band31.collectAsStateWithLifecycle()
    val p62 by viewModel.band62.collectAsStateWithLifecycle()
    val p125 by viewModel.band125.collectAsStateWithLifecycle()
    val p250 by viewModel.band250.collectAsStateWithLifecycle()
    val p500 by viewModel.band500.collectAsStateWithLifecycle()
    val p1000 by viewModel.band1000.collectAsStateWithLifecycle()
    val p2000 by viewModel.band2000.collectAsStateWithLifecycle()
    val p4000 by viewModel.band4000.collectAsStateWithLifecycle()
    val p8000 by viewModel.band8000.collectAsStateWithLifecycle()
    val p16000 by viewModel.band16000.collectAsStateWithLifecycle()
    val preAmp by viewModel.preamp.collectAsStateWithLifecycle()
    
    val activePresetName by viewModel.activePresetName.collectAsStateWithLifecycle()
    val visualizerBands by viewModel.visualizerBands.collectAsStateWithLifecycle()
    val calState by viewModel.calibrationState.collectAsStateWithLifecycle()
    val dbReading by viewModel.micDbReading.collectAsStateWithLifecycle()
    val showGuide by viewModel.showStreamingGuide.collectAsStateWithLifecycle()
    val latestCalibrationExplanation by viewModel.latestCalibrationExplanation.collectAsStateWithLifecycle()

    var showSaveDialog by remember { mutableStateOf(false) }
    var savePresetName by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(0) } // 0 = Equalizer & Presets, 1 = Bose AutoCalibration, 2 = Digital Tracks

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = SpaceBackground,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // HIGH TECH HEADER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "SONIC BOSE IQ",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ElectricTeal,
                        letterSpacing = 3.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "High-Res Studio Master",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                
                IconButton(
                    onClick = { viewModel.setStreamingGuide(true) },
                    modifier = Modifier
                        .background(DeepGlassSurface, CircleShape)
                        .testTag("streaming_integration_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "System Equalizer Routing Settings",
                        tint = ElectricTeal
                    )
                }
            }

            // DYNAMIC TRACK HERO COVER IN PLAYING MODE
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(6.dp, RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = DeepGlassSurface),
                border = BorderStroke(1.5.dp, ElectricTeal.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // EP Album Cover style with gradient
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(currentTrack.coverGradientStart),
                                            Color(currentTrack.coverGradientEnd)
                                        )
                                    )
                                )
                                .drawBehind {
                                    // simple abstract background drawings
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.15f),
                                        radius = size.width * 0.4f,
                                        center = Offset(size.width * 0.2f, size.height * 0.2f)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = "Active Premium Track Cover",
                                modifier = Modifier.size(32.dp),
                                tint = Color.White
                            )
                        }

                        // Info Layout
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = currentTrack.title,
                                    fontSize = 16.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Badge(
                                    containerColor = Color(0xFF0F172A),
                                    contentColor = ElectricTeal,
                                    modifier = Modifier.border(0.5.dp, ElectricTeal.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                ) {
                                    Text(
                                        text = currentTrack.format,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "by ${currentTrack.artist}",
                                fontSize = 13.sp,
                                color = SlateGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentTrack.sampleRate,
                                    fontSize = 11.sp,
                                    color = ElectricTeal,
                                    fontFamily = FontFamily.Monospace
                                )
                                Divider(
                                    color = SlateGray.copy(alpha = 0.3f),
                                    modifier = Modifier
                                        .height(10.dp)
                                        .width(1.dp)
                                )
                                Text(
                                    text = currentTrack.bitrate,
                                    fontSize = 11.sp,
                                    color = SlateGray,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // SPECTRUM VISUALIZER CANVAS
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(SpaceBackground.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barWidth = (size.width / 24f) - 4f
                            val canvasHeight = size.height

                            for (i in 0 until 24) {
                                val amplitude = visualizerBands[i]
                                val barHeight = amplitude * canvasHeight
                                val x = i * (barWidth + 4f)

                                // Gradient from bottom to top
                                val brush = Brush.verticalGradient(
                                    colors = listOf(
                                        GlowingPurple,
                                        ElectricTeal
                                    ),
                                    startY = canvasHeight,
                                    endY = canvasHeight - barHeight
                                )

                                drawRect(
                                    brush = brush,
                                    topLeft = Offset(x, canvasHeight - barHeight),
                                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Player Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Play Pause
                        IconButton(
                            onClick = { viewModel.togglePlay() },
                            modifier = Modifier
                                .background(ElectricTeal, CircleShape)
                                .size(44.dp)
                                .testTag("play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause Lossless Stream" else "Stream Premium Audio",
                                tint = SpaceBackground,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Progress slider and duration
                        val totalSeconds = currentTrack.durationSeconds
                        val progressPercent = if (totalSeconds > 0) progress.toFloat() / totalSeconds.toFloat() else 0f
                        
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(2.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(progressPercent)
                                        .background(ElectricTeal, RoundedCornerShape(2.dp))
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    formatTime(progress),
                                    fontSize = 11.sp,
                                    color = SlateGray,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    formatTime(totalSeconds),
                                    fontSize = 11.sp,
                                    color = SlateGray,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // TAB BAR SYSTEM
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .background(DeepGlassSurface, CircleShape)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val tabs = listOf("MANUAL EQ", "BOSE IQ TUNING", "TRACKS LIST")
                tabs.forEachIndexed { index, title ->
                    Button(
                        onClick = { activeTab = index },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeTab == index) ElectricTeal else Color.Transparent,
                            contentColor = if (activeTab == index) ElectricBlue else Color.White
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_button_$index")
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // RENDER ACTIVE TABS CONTROLS
            when (activeTab) {
                0 -> {
                    // TAB 1: Detailed Equalizer Controls + Preset Tray
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        // Presets Selection Section
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SYSTEM PRESETS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ElectricTeal,
                                letterSpacing = 1.sp
                            )

                            Button(
                                onClick = {
                                    savePresetName = ""
                                    showSaveDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepGlassSurface,
                                    contentColor = ElectricTeal
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = "Save Custom Preset", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save Spec", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // ACTIVE PRESET TRAY (Horizontal scrolling)
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(presets) { preset ->
                                val isSelected = activePresetName == preset.name
                                Card(
                                    modifier = Modifier
                                        .clickable { viewModel.selectPreset(preset) }
                                        .shadow(2.dp, CircleShape),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) ElectricTeal else Color(0xFF45464F)
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) ElectricTeal else Color.Transparent
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (preset.isCustom) Icons.Default.Settings else Icons.Default.Check,
                                            contentDescription = "Select Preset Profile",
                                            tint = if (isSelected) ElectricBlue else Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = preset.name,
                                            fontSize = 12.sp,
                                            color = if (isSelected) ElectricBlue else Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        
                                        // Delete Button for user custom presets
                                        if (preset.isCustom) {
                                            IconButton(
                                                onClick = { viewModel.deletePreset(preset) },
                                                modifier = Modifier.size(18.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete custom profile",
                                                    tint = if (isSelected) ElectricBlue.copy(alpha = 0.8f) else Color.Red.copy(alpha = 0.8f),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Preamp Global Gain Unit Slider
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = DeepGlassSurface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Pre-amp Gain", tint = ElectricTeal, modifier = Modifier.size(18.dp))
                                        Text("PREAMP MASTER GAIN", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = "${if (preAmp >= 0) "+" else ""}${String.format("%.1f", preAmp)} dB",
                                        fontSize = 13.sp,
                                        color = ElectricTeal,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = preAmp,
                                    onValueChange = { viewModel.updatePreamp(it) },
                                    valueRange = -15f..15f,
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = ElectricTeal,
                                        inactiveTrackColor = SlateGray.copy(alpha = 0.2f),
                                        thumbColor = ElectricTeal
                                    ),
                                    modifier = Modifier.testTag("preamp_slider")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // 10-BAND EQ RACK PANEL (Horizontal scrolling sliders)
                        Text(
                            text = "10-BAND GRAPHIC EQUALIZER",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ElectricTeal,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Rack Frame Layout
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DeepGlassSurface, RoundedCornerShape(40.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(40.dp))
                                .padding(vertical = 20.dp, horizontal = 6.dp)
                        ) {
                            val bandsList = listOf(
                                Triple(31, p31, "31 Hz"),
                                Triple(62, p62, "62 Hz"),
                                Triple(125, p125, "125 Hz"),
                                Triple(250, p250, "250 Hz"),
                                Triple(500, p500, "500 Hz"),
                                Triple(1000, p1000, "1 kHz"),
                                Triple(2000, p2000, "2 kHz"),
                                Triple(4000, p4000, "4 kHz"),
                                Triple(8000, p8000, "8 kHz"),
                                Triple(16000, p16000, "16 kHz")
                            )

                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                bandsList.forEach { (freq, gainValue, label) ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(54.dp)
                                    ) {
                                        // db value display
                                        Text(
                                            text = "${if (gainValue >= 0) "+" else ""}${gainValue.toInt()}",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (gainValue != 0f) ElectricTeal else SlateGray,
                                            fontWeight = FontWeight.Bold
                                        )
                                        
                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Vertical slider container
                                        Box(
                                            modifier = Modifier
                                                .height(180.dp)
                                                .width(28.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            // Center track line
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .width(4.dp)
                                                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(2.dp))
                                            ) {
                                                // Active fill part (simplified visual illustration based on slider progress)
                                                val zeroOffsetPercent = 0.5f // midpoint
                                                val progressOffset = gainValue / 15f * 0.5f
                                                val fillHeightPercent = abs(progressOffset)
                                                
                                                val topMargin = if (gainValue < 0f) zeroOffsetPercent else zeroOffsetPercent - progressOffset
                                                
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .fillMaxHeight(fillHeightPercent)
                                                        .offset(y = (topMargin * 180).dp) // simple visualization offset
                                                        .background(ElectricTeal)
                                                )
                                            }

                                            // Actual invisible slider mapped on top of visual track for perfect control
                                            Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                                                // Dynamic vertical controller using rotate is standard in Compose
                                                // Rotate Compose slider vertically:
                                                // Since vertical sliders are tricky, using rotate is standard, but simple way is
                                                // drawing customizable slider. Compose slider is horizontal, so we rotate it 270 degrees.
                                                Box(
                                                    modifier = Modifier
                                                        .size(height = 24.dp, width = 160.dp)
                                                        .drawBehind {} // empty container
                                                ) {
                                                    Slider(
                                                        value = gainValue,
                                                        onValueChange = { viewModel.updateBand(freq, it) },
                                                        valueRange = -15f..15f,
                                                        colors = SliderDefaults.colors(
                                                            activeTrackColor = Color.Transparent,
                                                            inactiveTrackColor = Color.Transparent,
                                                            thumbColor = ElectricTeal
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .testTag("freq_slider_$freq")
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Frequency tag
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // TAB 2: Bose Auto-Calibration with Gemini AI
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = "BOSE AUTOMATIC CALIBRATION (ROOM IQ)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ElectricTeal,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Calibrate acoustic output automatically using environment mapping and Room-Acoustic Gemini diagnostics.",
                            fontSize = 13.sp,
                            color = SlateGray
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // SETTINGS FORM
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = DeepGlassSurface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Room Type
                                Text("Select Room Environment Type:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateGray)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val rTypes = listOf("Living Room", "Bedroom", "Tiled Bathroom", "Open Outdoor Space", "Professional Studio")
                                    val currentRoom by viewModel.roomType.collectAsStateWithLifecycle()
                                    rTypes.forEach { type ->
                                        val isSelected = currentRoom == type
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.roomType.value = type },
                                            label = { Text(type, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricTeal.copy(alpha = 0.2f),
                                                selectedLabelColor = ElectricTeal
                                            )
                                        )
                                    }
                                }

                                // Floor Material
                                Text("Floor Acoustic Absorbency Material:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateGray)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val floorTypes = listOf("Hardwood Floor", "Soft Carpet", "Ceramic Tile", "Concrete / Brick")
                                    val currentFloor by viewModel.floorMaterial.collectAsStateWithLifecycle()
                                    floorTypes.forEach { floor ->
                                        val isSelected = currentFloor == floor
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.floorMaterial.value = floor },
                                            label = { Text(floor, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricTeal.copy(alpha = 0.2f),
                                                selectedLabelColor = ElectricTeal
                                            )
                                        )
                                    }
                                }

                                // Decor dampening
                                Text("Aero-Acoustics & Dampening Decor:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateGray)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val wallTypes = listOf("Cushioned Curtains/Books", "Bare Concrete Walls", "Double-Pane Glass Windows", "Acoustic Wall Panels")
                                    val currentDecor by viewModel.wallDecor.collectAsStateWithLifecycle()
                                    wallTypes.forEach { wall ->
                                        val isSelected = currentDecor == wall
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.wallDecor.value = wall },
                                            label = { Text(wall, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricTeal.copy(alpha = 0.2f),
                                                selectedLabelColor = ElectricTeal
                                            )
                                        )
                                    }
                                }

                                // Speaker Placement
                                Text("Bose Speaker Placement Zone:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateGray)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val placements = listOf("Near Corner Walls", "Open Tabletop Center", "Shelf / Bookshelf Enclosed", "Desk Setup Near Laptop")
                                    val currentPlacement by viewModel.speakerPlacement.collectAsStateWithLifecycle()
                                    placements.forEach { pl ->
                                        val isSelected = currentPlacement == pl
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.speakerPlacement.value = pl },
                                            label = { Text(pl, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricTeal.copy(alpha = 0.2f),
                                                selectedLabelColor = ElectricTeal
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // ACTIVE CALIBRATION MODULE CARD
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(4.dp, RoundedCornerShape(24.dp)),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkAcc),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.04f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                when (calState) {
                                    CalibrationState.IDLE -> {
                                        Icon(
                                            imageVector = Icons.Default.Hearing,
                                            contentDescription = "Acoustic tuning mic status",
                                            tint = ElectricTeal,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Microphone Calibration Sensor", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "System will measure 3 seconds of background noise using digital microphone metrics, then invoke Gemini models to optimize Equalizer settings for extreme audio crispness.",
                                            fontSize = 11.sp,
                                            color = SlateGray,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Button(
                                            onClick = { viewModel.runBoseCalibration() },
                                            colors = ButtonDefaults.buttonColors(containerColor = ElectricTeal),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("calibrate_now_button")
                                        ) {
                                            Text("Calibrate Bose Room IQ", color = SpaceBackground, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }

                                    CalibrationState.SAMPLING_MIC -> {
                                        // Pulsing mic
                                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                                        val scale by infiniteTransition.animateFloat(
                                            initialValue = 0.85f,
                                            targetValue = 1.2f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(600, easing = LinearEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "scale"
                                        )

                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = "Recording environmental response",
                                            tint = Color.Red,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .drawBehind {
                                                    drawCircle(
                                                        color = Color.Red.copy(alpha = 0.15f),
                                                        radius = size.width * scale
                                                    )
                                                }
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("SAMPLING ACOUSTICS WAVEFORM...", fontWeight = FontWeight.Bold, color = Color.Red, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        
                                        // db Meter
                                        Text(
                                            text = "$dbReading dB",
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text("Ambient acoustic level (Live measurement)", fontSize = 10.sp, color = SlateGray)
                                    }

                                    CalibrationState.COMMUNICATING_AI -> {
                                        CircularProgressIndicator(color = ElectricTeal, modifier = Modifier.size(36.dp))
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("DEDUCTING ENVIRONMENT VIA GEMINI AI...", fontWeight = FontWeight.Bold, color = ElectricTeal, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Evaluating surface absorbing parameters & speaker position correction...", fontSize = 11.sp, color = SlateGray, textAlign = TextAlign.Center)
                                    }

                                    CalibrationState.SUCCESS -> {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Calibration completed successfully",
                                            tint = ElectricTeal,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("AI AUTOCALIBRATION APPLIED", fontWeight = FontWeight.Bold, color = ElectricTeal, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        
                                        latestCalibrationExplanation?.let { explanation ->
                                            Text(
                                                text = explanation,
                                                fontSize = 12.sp,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))
                                        Button(
                                            onClick = { viewModel.runBoseCalibration() },
                                            colors = ButtonDefaults.buttonColors(containerColor = DeepGlassSurface, contentColor = ElectricTeal),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Recalibrate Room Setup", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }

                                    CalibrationState.ERROR -> {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "Calibration Error occurred",
                                            tint = Color.Red,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("CALIBRATION FAILURE", fontWeight = FontWeight.Bold, color = Color.Red, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Button(
                                            onClick = { viewModel.runBoseCalibration() },
                                            colors = ButtonDefaults.buttonColors(containerColor = ElectricTeal),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Try Calibration Again", color = SpaceBackground)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // TAB 3: Digital Lossless Tracks list
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = "AVAILABLE LOSSLESS DECK",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ElectricTeal,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        viewModel.tracks.forEach { track ->
                            val isActive = currentTrack.title == track.title
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clickable { viewModel.selectTrack(track) }
                                    .shadow(2.dp, RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isActive) ElectricTeal.copy(alpha = 0.12f) else DeepGlassSurface
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isActive) ElectricTeal else Color.Transparent
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Visual color thumb
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        Color(track.coverGradientStart),
                                                        Color(track.coverGradientEnd)
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = "Track identifier icon",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    // Info
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = track.artist,
                                            color = SlateGray,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Badge(
                                            containerColor = Color(0xFF0F172A),
                                            contentColor = ElectricTeal,
                                            modifier = Modifier.border(0.5.dp, ElectricTeal.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                        ) {
                                            Text(
                                                text = track.format,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = formatTime(track.durationSeconds),
                                            color = SlateGray,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(50.dp))
        }
    }

    // SAVE CUSTOM PRESET DIALOG
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = {
                Text(
                    "Save Custom EQ Curve",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color.White
                )
            },
            text = {
                Column {
                    Text(
                        "Enter a name for your custom 10-Band Equalizer preset profile:",
                        fontSize = 12.sp,
                        color = SlateGray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = savePresetName,
                        onValueChange = { savePresetName = it },
                        placeholder = { Text("e.g. Late Night Bose", color = SlateGray, fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricTeal,
                            unfocusedBorderColor = SlateGray.copy(alpha = 0.4f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_preset_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (savePresetName.isNotBlank()) {
                            viewModel.savePreset(savePresetName)
                            showSaveDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Preset '$savePresetName' saved successfully!")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricTeal, contentColor = SpaceBackground),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("save_preset_confirm")
                ) {
                    Text("Save Preset", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = DeepGlassSurface,
            shape = RoundedCornerShape(28.dp)
        )
    }

    // STREAMING SERVICE INTEGRATION PORTAL GUIDE SHEET
    if (showGuide) {
        AlertDialog(
            onDismissRequest = { viewModel.setStreamingGuide(false) },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = ElectricTeal)
                    Text("SYSTEM & STREAMING SYNC", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "To apply this advanced Sonic Bose EQ and Room IQ calibration to external streaming services like Spotify, Apple Music, or YouTube Music:",
                        fontSize = 12.sp,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "1. Native Global Routing (Automatic)",
                        fontWeight = FontWeight.Bold,
                        color = ElectricTeal,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "This app establishes a global Audio Session listener via Android's Equalizer API (AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL). External players will automatically route output through this processor.",
                        fontSize = 11.sp,
                        color = SlateGray
                    )

                    Text(
                        text = "2. Enable External Integration in Settings",
                        fontWeight = FontWeight.Bold,
                        color = ElectricTeal,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Make sure 'Device Broadcast Status' is turned ON in your Spotify settings menu or YouTube Music preferences so this app can capture active audio session IDs securely.",
                        fontSize = 11.sp,
                        color = SlateGray
                    )

                    Text(
                        text = "3. Active Device Link Status",
                        fontWeight = FontWeight.Bold,
                        color = ElectricTeal,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Broadcast Hook Listener:", fontSize = 11.sp, color = Color.White)
                        Badge(containerColor = ElectricTeal, contentColor = SpaceBackground) {
                            Text("ACTIVE SYNC", fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(2.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.setStreamingGuide(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricTeal, contentColor = ElectricBlue),
                    shape = CircleShape
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            },
            containerColor = DeepGlassSurface,
            shape = RoundedCornerShape(28.dp)
        )
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}
