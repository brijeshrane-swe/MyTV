package com.mrappmaker.mytv.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Card
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text

// TV Cosmic Gradient Colors (aligned with mobile ecosystem)
val TvCosmicDeepSpace = Color(0xFF07050C)
val TvCosmicMidnight = Color(0xFF100D1E)
val TvExpressiveNeonCyan = Color(0xFF00FFCC)
val TvExpressiveNeonPurple = Color(0xFF9933FF)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onWebsiteClick: (String) -> Unit
) {
    val websites by viewModel.websites.collectAsStateWithLifecycle()

    // LISTEN FOR REMOTE COMMANDS (from Mobile App via UDP)
    LaunchedEffect(Unit) {
        com.mrappmaker.mytv.mouse.UdpCommandService.remoteCommands.collect { command ->
            when (command) {
                is com.mrappmaker.mytv.mouse.UdpCommandService.RemoteCommand.AddLink -> {
                    viewModel.addWebsite(command.title, command.url)
                }
                is com.mrappmaker.mytv.mouse.UdpCommandService.RemoteCommand.DeleteLink -> {
                    viewModel.deleteWebsiteByUrl(command.url)
                }
                is com.mrappmaker.mytv.mouse.UdpCommandService.RemoteCommand.EditLink -> {
                    viewModel.editWebsiteByUrl(command.oldUrl, command.newTitle, command.newUrl)
                }
                is com.mrappmaker.mytv.mouse.UdpCommandService.RemoteCommand.OpenLink -> {
                    onWebsiteClick(command.url)
                }
            }
        }
    }
    
    // Responsiveness: Adjust columns based on screen width
    val configuration = LocalConfiguration.current
    val columns = when {
        configuration.screenWidthDp < 1000 -> 3 // 720p approx
        configuration.screenWidthDp < 2000 -> 4 // 1080p approx
        else -> 6 // 4k approx
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(TvCosmicDeepSpace, TvCosmicMidnight)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 32.dp)
        ) {
            // Premium Expressive Header
            Text(
                text = "MY TV WEB LINKS",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                color = Color.White,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Text(
                text = "Cast links from your phone or control the cursor over Wi-Fi",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.5f)
            )

            Spacer(modifier = Modifier.height(28.dp))

            if (websites.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .focusGroup()
                ) {
                    items(websites) { website ->
                        var isFocused by remember { mutableStateOf(false) }
                        
                        // Elastic Spring Animation
                        val scale by animateFloatAsState(
                            targetValue = if (isFocused) 1.15f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "focusedScale"
                        )
                        
                        val focusedGlow by animateColorAsState(
                            targetValue = if (isFocused) TvExpressiveNeonCyan else Color.Transparent,
                            animationSpec = tween(400),
                            label = "glow"
                        )

                        val shape = RoundedCornerShape(
                            topStart = 24.dp,
                            bottomEnd = 24.dp,
                            topEnd = 6.dp,
                            bottomStart = 6.dp
                        )

                        Card(
                            onClick = { onWebsiteClick(website.url) },
                            modifier = Modifier
                                .height(120.dp)
                                .onFocusChanged { isFocused = it.isFocused }
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(shape)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = if (isFocused) {
                                            listOf(TvExpressiveNeonPurple.copy(alpha = 0.25f), TvExpressiveNeonCyan.copy(alpha = 0.25f))
                                        } else {
                                            listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.02f))
                                        }
                                    )
                                )
                                .border(
                                    width = if (isFocused) 2.5.dp else 1.dp,
                                    brush = Brush.linearGradient(
                                        colors = if (isFocused) {
                                            listOf(TvExpressiveNeonCyan, TvExpressiveNeonPurple)
                                        } else {
                                            listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.03f))
                                        }
                                    ),
                                    shape = shape
                                )
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = website.title,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        onClick = {},
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(160.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.02f))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "No Web Links Added",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Connect your mobile remote to beam links instantly!",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}
