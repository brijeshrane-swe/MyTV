package com.mrappmaker.mytv.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrappmaker.mytv.data.WebsiteEntry

// Cosmic Dark Gradient Colors
val CosmicDeepSpace = Color(0xFF07050C)
val CosmicMidnight = Color(0xFF100D1E)
val ExpressiveNeonCyan = Color(0xFF00FFCC)
val ExpressiveNeonPurple = Color(0xFF9933FF)
val ExpressiveNeonRed = Color(0xFFFF3366)

@Composable
fun Modifier.bounceClick(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
): Modifier {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bounce"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    isPressed = true
                    tryAwaitRelease()
                    isPressed = false
                },
                onTap = { onClick() },
                onLongPress = { onLongClick?.invoke() }
            )
        }
}

@Composable
fun RemoteScreen(viewModel: RemoteViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(CosmicDeepSpace, CosmicMidnight)
                )
            )
    ) {
        if (uiState.currentScreen == "settings") {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo("remote") }
            )
        } else {
            RemoteScreenContent(viewModel = viewModel, uiState = uiState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteScreenContent(viewModel: RemoteViewModel, uiState: RemoteUiState) {
    var selectedWebsiteForEdit by remember { mutableStateOf<WebsiteEntry?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "MYTV REMOTE",
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.navigateTo("settings") },
                        modifier = Modifier.background(Color.White.copy(alpha = 0.05f), CircleShape)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = ExpressiveNeonCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 56.dp, top = 8.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── Web Links Grid ──
                if (uiState.websites.isNotEmpty()) {
                    Text(
                        "WEB LINKS (Tap to Launch • Hold to Edit)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(bottom = 8.dp)
                    )
                    
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(2.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 145.dp)
                    ) {
                        items(uiState.websites) { website ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            bottomEnd = 16.dp,
                                            topEnd = 4.dp,
                                            bottomStart = 4.dp
                                        )
                                    )
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.08f),
                                                Color.White.copy(alpha = 0.02f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            bottomEnd = 16.dp,
                                            topEnd = 4.dp,
                                            bottomStart = 4.dp
                                        )
                                    )
                                    .bounceClick(
                                        onClick = { viewModel.openWebsiteOnTv(website.url) },
                                        onLongClick = { selectedWebsiteForEdit = website }
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(vertical = 12.dp, horizontal = 8.dp)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = website.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White.copy(alpha = 0.03f)
                        ),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = Brush.sweepGradient(listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.03f)))
                        )
                    ) {
                        Text(
                            "No links yet. Tap the Settings icon (⚙️) to save link cards.",
                            modifier = Modifier.padding(20.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.1f))

                // ── Controller Toggle Mode Button ──
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                        .bounceClick({ viewModel.toggleTrackpadMode() })
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                ) {
                    Text(
                        if (uiState.isTrackpadMode) "SWITCH TO DPAD 🎮" else "SWITCH TO TRACKPAD 👆",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp,
                        color = ExpressiveNeonCyan
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = uiState.isTrackpadMode,
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            ) { -it } + fadeIn()).togetherWith(
                                slideOutHorizontally { it } + fadeOut()
                            )
                        } else {
                            (slideInHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            ) { it } + fadeIn()).togetherWith(
                                slideOutHorizontally { -it } + fadeOut()
                            )
                        }
                    },
                    label = "controllerTransition",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.9f)
                ) { isTrackpad ->
                    if (isTrackpad) {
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
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── Air Mouse Toggle Button ──
                val mouseBtnGlow by animateColorAsState(
                    targetValue = if (uiState.isMouseActive) ExpressiveNeonRed else ExpressiveNeonPurple,
                    animationSpec = tween(400),
                    label = "glow"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = if (uiState.isMouseActive) {
                                    listOf(ExpressiveNeonRed.copy(alpha = 0.4f), ExpressiveNeonRed.copy(alpha = 0.15f))
                                } else {
                                    listOf(ExpressiveNeonPurple.copy(alpha = 0.4f), ExpressiveNeonPurple.copy(alpha = 0.15f))
                                }
                            )
                        )
                        .border(
                            width = 2.dp,
                            color = mouseBtnGlow,
                            shape = RoundedCornerShape(24.dp)
                        )
                        .bounceClick({ viewModel.toggleMouseMode() }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (uiState.isMouseActive) "⏹ STOP AIR MOUSE" else "🖱 START AIR MOUSE",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp,
                        color = Color.White
                    )
                }
            }

            // ── Edge Scroll Strip (right side) ──
            EdgeScrollStrip(
                modifier = Modifier.align(Alignment.CenterEnd),
                isScrollActive = uiState.isScrollActive,
                onScroll = { amount -> viewModel.onScroll(amount) }
            )
        }
    }

    // ── Edit/Delete Website Dialog ──
    if (selectedWebsiteForEdit != null) {
        val site = selectedWebsiteForEdit!!
        var editTitle by remember { mutableStateOf(site.title) }
        var editUrl by remember { mutableStateOf(site.url) }

        val dialogShape = RoundedCornerShape(topStart = 28.dp, bottomEnd = 28.dp, topEnd = 8.dp, bottomStart = 8.dp)
        AlertDialog(
            onDismissRequest = { selectedWebsiteForEdit = null },
            containerColor = CosmicMidnight,
            shape = dialogShape,
            modifier = Modifier.border(2.dp, ExpressiveNeonPurple, dialogShape),
            title = {
                Text(
                    "Edit Web Link",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Name", color = Color.White.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = ExpressiveNeonCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = editUrl,
                        onValueChange = { editUrl = it },
                        label = { Text("URL", color = Color.White.copy(alpha = 0.6f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = ExpressiveNeonCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editTitle.isNotBlank() && editUrl.isNotBlank()) {
                            viewModel.editLocalWebsite(site, editTitle, editUrl)
                            selectedWebsiteForEdit = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpressiveNeonCyan, contentColor = CosmicDeepSpace),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteLocalWebsite(site)
                        selectedWebsiteForEdit = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = ExpressiveNeonRed
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: RemoteViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var newTitle by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "TV CONFIGURATION",
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.background(Color.White.copy(alpha = 0.05f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp)
        ) {
            Text(
                "TV IP Address (Required):",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val octets = viewModel.getIpOctets()
                IpOctetField(octets.getOrElse(0) { "" }) { viewModel.updateIpOctet(0, it) }
                Text(".", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 20.sp)
                IpOctetField(octets.getOrElse(1) { "" }) { viewModel.updateIpOctet(1, it) }
                Text(".", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 20.sp)
                IpOctetField(octets.getOrElse(2) { "" }) { viewModel.updateIpOctet(2, it) }
                Text(".", fontWeight = FontWeight.ExtraBold, color = Color.White, fontSize = 20.sp)
                IpOctetField(octets.getOrElse(3) { "" }) { viewModel.updateIpOctet(3, it) }
            }

            Spacer(modifier = Modifier.height(32.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                "Add New Link to TV Grid:",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                label = { Text("Site Name (e.g. YouTube)", color = Color.White.copy(alpha = 0.5f)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ExpressiveNeonCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = newUrl,
                onValueChange = { newUrl = it },
                label = { Text("URL (e.g. youtube.com)", color = Color.White.copy(alpha = 0.5f)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ExpressiveNeonCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                )
            )
            Spacer(modifier = Modifier.height(24.dp))
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (newTitle.isNotBlank() && newUrl.isNotBlank()) ExpressiveNeonCyan else Color.White.copy(alpha = 0.08f))
                    .bounceClick({
                        if (newTitle.isNotBlank() && newUrl.isNotBlank()) {
                            viewModel.addLocalWebsite(newTitle, newUrl)
                            newTitle = ""
                            newUrl = ""
                            onBack()
                        }
                    }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "ADD LINK & SYNC TO TV",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = if (newTitle.isNotBlank() && newUrl.isNotBlank()) CosmicDeepSpace else Color.White.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@Composable
fun EdgeScrollStrip(
    modifier: Modifier = Modifier,
    isScrollActive: Boolean,
    onScroll: (Int) -> Unit
) {
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val scrollThreshold = 40f

    val glowColor by animateColorAsState(
        targetValue = if (isScrollActive) ExpressiveNeonCyan else Color.Transparent,
        animationSpec = tween(durationMillis = 500, easing = LinearOutSlowInEasing),
        label = "glowColor"
    )
    val glowOpacity by animateFloatAsState(
        targetValue = if (isScrollActive) 1f else 0.12f,
        animationSpec = tween(durationMillis = 500),
        label = "glowOpacity"
    )

    Box(
        modifier = modifier
            .width(44.dp)
            .fillMaxHeight()
            .padding(vertical = 32.dp)
            .alpha(glowOpacity)
            .background(
                brush = Brush.horizontalGradient(
                    colors = if (isScrollActive) {
                        listOf(Color.Transparent, glowColor.copy(alpha = 0.35f))
                    } else {
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.1f))
                    }
                ),
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
            )
            .run {
                if (isScrollActive) {
                    border(
                        width = 1.5.dp,
                        color = glowColor.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                    )
                } else this
            }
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
            Text(
                "▲",
                color = if (isScrollActive) ExpressiveNeonCyan else Color.White.copy(alpha = 0.4f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "⇕",
                color = if (isScrollActive) ExpressiveNeonCyan else Color.White.copy(alpha = 0.6f),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "▼",
                color = if (isScrollActive) ExpressiveNeonCyan else Color.White.copy(alpha = 0.4f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DPadController(
    onDirectionClick: (Float, Float) -> Unit,
    onCenterClick: () -> Unit
) {
    val step = 30f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DPadButton(Icons.Default.KeyboardArrowUp) { onDirectionClick(0f, -step) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            DPadButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft) { onDirectionClick(-step, 0f) }
            
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(ExpressiveNeonPurple.copy(alpha = 0.35f), Color.White.copy(alpha = 0.05f))
                        )
                    )
                    .border(2.dp, ExpressiveNeonPurple, CircleShape)
                    .bounceClick(onCenterClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "OK",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            
            DPadButton(Icons.AutoMirrored.Filled.KeyboardArrowRight) { onDirectionClick(step, 0f) }
        }
        DPadButton(Icons.Default.KeyboardArrowDown) { onDirectionClick(0f, step) }
    }
}

@Composable
fun DPadButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(74.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
            .bounceClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(46.dp), tint = Color.White)
    }
}

@Composable
fun IpOctetField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 3) onValueChange(it) },
        modifier = Modifier.width(76.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = ExpressiveNeonCyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
        ),
        textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    )
}

@Composable
fun TrackpadController(onMouseMove: (Float, Float) -> Unit, onMouseClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.01f))
                )
            )
            .border(
                width = 1.5.dp,
                color = ExpressiveNeonPurple.copy(alpha = 0.4f),
                shape = RoundedCornerShape(32.dp)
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
            "Trackpad\nSwipe to slide cursor • Tap to click",
            textAlign = TextAlign.Center,
            color = Color.White.copy(alpha = 0.6f),
            fontWeight = FontWeight.SemiBold,
            lineHeight = 22.sp
        )
    }
}
