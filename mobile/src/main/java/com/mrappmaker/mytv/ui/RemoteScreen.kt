package com.mrappmaker.mytv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RemoteScreen(
    viewModel: RemoteViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 48.dp, top = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Title + Wi-Fi Status ──
            Text(
                "MyTV Wi-Fi Remote",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                color = Color(0xFF4CAF50).copy(alpha = 0.15f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    "🟢 Network Active",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4CAF50)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Add Link Section (Expandable) ──
            var showAddLink by remember { mutableStateOf(false) }
            TextButton(onClick = { showAddLink = !showAddLink }) {
                Text(if (showAddLink) "▲ Hide Configuration" else "▼ TV Configuration")
            }

            if (showAddLink) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // IP Config row
                        Text("TV IP Address (Required):", style = MaterialTheme.typography.labelSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val octets = viewModel.getIpOctets()
                            IpOctetField(octets.getOrElse(0) { "" }) { viewModel.updateIpOctet(0, it) }
                            Text(".")
                            IpOctetField(octets.getOrElse(1) { "" }) { viewModel.updateIpOctet(1, it) }
                            Text(".")
                            IpOctetField(octets.getOrElse(2) { "" }) { viewModel.updateIpOctet(2, it) }
                            Text(".")
                            IpOctetField(octets.getOrElse(3) { "" }) { viewModel.updateIpOctet(3, it) }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Send Link to TV:", style = MaterialTheme.typography.labelSmall)
                        OutlinedTextField(
                            value = uiState.title, onValueChange = { viewModel.updateTitle(it) },
                            label = { Text("Site Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = uiState.url, onValueChange = { viewModel.updateUrl(it) },
                            label = { Text("URL") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Button(
                            onClick = { viewModel.sendLink() },
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(top = 8.dp),
                            enabled = uiState.title.isNotBlank() && uiState.url.isNotBlank()
                        ) {
                            Text("Add to TV")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.3f))

            // ── Controller Toggle & View ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { viewModel.toggleTrackpadMode() }) {
                    Text(if (uiState.isTrackpadMode) "Switch to D-Pad 🎮" else "Switch to Trackpad 👆")
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))

            if (uiState.isTrackpadMode) {
                TrackpadController(
                    onMouseMove = { dx, dy -> viewModel.onTrackpadMove(dx, dy) },
                    onMouseClick = { viewModel.onTrackpadClick() }
                )
            } else {
                DPadController(
                    onDirectionClick = { dx, dy -> viewModel.onDpadMove(dx.toInt(), dy.toInt()) },
                    onCenterClick = { viewModel.onDpadClick() }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // ── Air Mouse Toggle ──
            Button(
                onClick = { viewModel.toggleMouseMode() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.isMouseActive)
                        MaterialTheme.colorScheme.error
                    else
                        MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    if (uiState.isMouseActive) "⏹ Stop Air Mouse" else "🖱 Start Air Mouse",
                    fontSize = 16.sp
                )
            }
        }

        // ── Edge Scroll Strip (right side) ──
        EdgeScrollStrip(
            modifier = Modifier.align(Alignment.CenterEnd),
            onScroll = { amount -> viewModel.onScroll(amount) }
        )
    }
}

@Composable
fun EdgeScrollStrip(modifier: Modifier = Modifier, onScroll: (Int) -> Unit) {
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val scrollThreshold = 40f

    Box(
        modifier = modifier
            .width(40.dp)
            .fillMaxHeight()
            .padding(vertical = 32.dp)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                ),
                shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount
                        while (dragAccumulator > scrollThreshold) {
                            onScroll(1)
                            dragAccumulator -= scrollThreshold
                        }
                        while (dragAccumulator < -scrollThreshold) {
                            onScroll(-1)
                            dragAccumulator += scrollThreshold
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("▲", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("⇕", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 20.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("▼", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), fontSize = 14.sp)
        }
    }
}

@Composable
fun DPadController(onDirectionClick: (Float, Float) -> Unit, onCenterClick: () -> Unit) {
    val step = 30f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DPadButton(Icons.Default.KeyboardArrowUp) { onDirectionClick(0f, -step) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            DPadButton(Icons.Default.KeyboardArrowLeft) { onDirectionClick(-step, 0f) }
            Button(
                onClick = onCenterClick,
                modifier = Modifier.size(110.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Text(
                    "OK",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            DPadButton(Icons.AutoMirrored.Default.KeyboardArrowRight) { onDirectionClick(step, 0f) }
        }
        DPadButton(Icons.Default.KeyboardArrowDown) { onDirectionClick(0f, step) }
    }
}

@Composable
fun DPadButton(icon: ImageVector, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(72.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(48.dp))
    }
}

@Composable
fun IpOctetField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 3) onValueChange(it) },
        modifier = Modifier.width(65.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center)
    )
}

@Composable
fun TrackpadController(onMouseMove: (Float, Float) -> Unit, onMouseClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onMouseMove(dragAmount.x, dragAmount.y)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onMouseClick() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            "Trackpad\nSwipe to move, Tap to click",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
