package com.mrappmaker.mytv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import androidx.tv.material3.Card
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.mrappmaker.mytv.data.WebsiteEntry

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onWebsiteClick: (String) -> Unit
) {
    val websites by viewModel.websites.collectAsStateWithLifecycle()
    var showDialog by remember { mutableStateOf(false) }

    // LISTEN FOR REMOTE COMMANDS (from Mobile App via UDP)
    LaunchedEffect(Unit) {
        com.mrappmaker.mytv.mouse.UdpCommandService.remoteCommands.collect { command ->
            if (command is com.mrappmaker.mytv.mouse.UdpCommandService.RemoteCommand.AddLink) {
                viewModel.addWebsite(command.title, command.url)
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

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.padding(32.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My TV Web Links", 
                    style = MaterialTheme.typography.headlineLarge, 
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(websites) { website ->
                    Card(
                        onClick = { onWebsiteClick(website.url) },
                        modifier = Modifier.height(100.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(), 
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = website.title)
                        }
                    }
                }
            }
        }

    }
}
