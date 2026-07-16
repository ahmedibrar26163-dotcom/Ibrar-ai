package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.database.ChatMessageEntity
import com.example.data.database.ChatSessionEntity
import com.example.ui.theme.CyberGray
import com.example.ui.theme.NeonGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppNavigation(
    viewModel: ChatViewModel,
    ttsHelper: TextToSpeechHelper,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = viewModel.currentScreen,
        transitionSpec = {
            fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
        },
        label = "ScreenTransition"
    ) { screen ->
        when (screen) {
            Screen.Splash -> SplashScreen(
                onSplashComplete = {
                    viewModel.navigateTo(Screen.Chat)
                }
            )
            Screen.Chat -> ChatHomeScreen(
                viewModel = viewModel,
                ttsHelper = ttsHelper
            )
            Screen.Settings -> SettingsScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo(Screen.Chat) }
            )
        }
    }
}

// ==========================================
// 1. SPLASH SCREEN
// ==========================================
@Composable
fun SplashScreen(onSplashComplete: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2200) // Beautiful splash showing the brand
        onSplashComplete()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "LogoPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ScaleAnimation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020503))
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonGreen.copy(alpha = 0.15f), Color.Transparent),
                        center = center,
                        radius = size.width * 0.6f
                    ),
                    radius = size.width * 0.6f,
                    center = center
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(pulseScale)
                    .background(
                        Brush.linearGradient(
                            listOf(NeonGreen, Color(0xFF006622))
                        ),
                        shape = CircleShape
                    )
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF050B06), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "I",
                        fontSize = 68.sp,
                        fontWeight = FontWeight.Black,
                        color = NeonGreen,
                        style = TextStyle(
                            shadow = Shadow(
                                color = NeonGreen,
                                offset = Offset(0f, 0f),
                                blurRadius = 20f
                            )
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "IBRAR AI",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 4.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "😎 Ibrar ki Public Kya Boltey?",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = NeonGreen,
                style = TextStyle(
                    shadow = Shadow(
                        color = NeonGreen.copy(alpha = 0.4f),
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                )
            )

            Spacer(modifier = Modifier.height(120.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = NeonGreen,
                    strokeWidth = 2.dp
                )
                Text(
                    text = "System Tayyar ho raha hai...",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ==========================================
// 2. CHAT SCREEN (HOME)
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatHomeScreen(
    viewModel: ChatViewModel,
    ttsHelper: TextToSpeechHelper
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var inputText by remember { mutableStateOf("") }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val isDark = viewModel.isDarkTheme

    LaunchedEffect(activeMessages.size) {
        if (activeMessages.isNotEmpty()) {
            listState.animateScrollToItem(activeMessages.size - 1)
        }
    }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (data != null) {
            val results = data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            if (!results.isNullOrEmpty()) {
                inputText = viewModel.setSpeechInputResult(results[0], inputText)
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri)
            viewModel.setAttachedImage(uri, mimeType)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.speechToTextEvent.collect {
            val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Bolo Ibrar AI sun raha hai...")
            }
            try {
                speechRecognizerLauncher.launch(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "Voice input support exists natively.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = if (isDark) Color(0xFF070C08) else Color(0xFFF0F5F1),
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "History & Search",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) NeonGreen else Color(0xFF0A5C2C)
                        )
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.close() } }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Drawer",
                                tint = if (isDark) Color.White else Color.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            viewModel.createNewChat()
                            coroutineScope.launch { drawerState.close() }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_chat_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "New Chat")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Naya Chat", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = viewModel.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = { Text("Purane chats dhoondho...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon", tint = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonGreen,
                            unfocusedBorderColor = Color.Gray.copy(alpha = 0.5f)
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (viewModel.searchQuery.trim().length >= 2) "Found Messages" else "Conversations",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    if (viewModel.searchQuery.trim().length >= 2) {
                        val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
                        if (searchResults.isEmpty()) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text("No results found!", color = Color.Gray, fontSize = 13.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(searchResults) { msg ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectSession(msg.sessionId)
                                                viewModel.updateSearchQuery("")
                                                coroutineScope.launch { drawerState.close() }
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isDark) Color(0xFF131D15) else Color(0xFFE2EFE5)
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = if (msg.sender == "user") "Tum: ${msg.text}" else "Ibrar: ${msg.text}",
                                                fontSize = 13.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (isDark) Color.White else Color.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (sessions.isEmpty()) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text("Sari conversations khali hain!", color = Color.Gray, fontSize = 13.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(sessions) { session ->
                                    val isSelected = session.id == viewModel.activeSessionId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) {
                                                    if (isDark) Color(0xFF1B2F20) else Color(0xFFD3E7D8)
                                                } else {
                                                    Color.Transparent
                                                }
                                            )
                                            .clickable {
                                                viewModel.selectSession(session.id)
                                                coroutineScope.launch { drawerState.close() }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChatBubbleOutline,
                                            contentDescription = "Session",
                                            tint = if (isSelected) NeonGreen else Color.Gray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = session.title,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isDark) Color.White else Color.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteSession(session.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Session",
                                                tint = Color.Red.copy(alpha = 0.6f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "IBRAR AI",
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                color = if (isDark) Color.White else Color(0xFF0A5C2C),
                                fontSize = 18.sp
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(NeonGreen, shape = CircleShape)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("menu_button")
                        ) {
                            Icon(imageVector = Icons.Default.Menu, contentDescription = "Open Chat Menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.toggleTheme() }) {
                            Icon(
                                imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Theme"
                            )
                        }
                        IconButton(onClick = { viewModel.navigateTo(Screen.Settings) }) {
                            Icon(imageVector = Icons.Default.Settings, contentDescription = "Open Settings")
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (activeMessages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyWelcomeView(
                                isDark = isDark,
                                onQuickPromptSelected = { prompt ->
                                    inputText = prompt
                                }
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp)
                        ) {
                            items(activeMessages) { msg ->
                                MessageItem(
                                    message = msg,
                                    isDark = isDark,
                                    ttsHelper = ttsHelper,
                                    viewModel = viewModel
                                )
                            }

                            if (viewModel.isLoading) {
                                item {
                                    IbrarTypingLoader()
                                }
                            }
                        }
                    }

                    // Input keyboard bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 10.dp)
                            .padding(bottom = 10.dp, top = 6.dp)
                            .navigationBarsPadding()
                    ) {
                        viewModel.selectedImageUri?.let { uri ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                                    .background(
                                        if (isDark) Color(0xFF131D15) else Color(0xFFE6F3EB),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Attached photo preview",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.DarkGray),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Photo Sanlagna (Attached)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color.White else Color(0xFF0B2915)
                                    )
                                    Text(
                                        text = "Ibrar AI isse analyze karega",
                                        fontSize = 10.sp,
                                        color = Color.Gray
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.clearImageAttachment() },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cancel,
                                        contentDescription = "Remove photo",
                                        tint = Color.Red.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { imagePickerLauncher.launch("image/*") },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isDark) CyberGray else Color.LightGray.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .testTag("attach_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Photo,
                                    contentDescription = "Attach photo",
                                    tint = if (isDark) NeonGreen else Color(0xFF0B2915)
                                )
                            }

                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text(
                                        text = "Kuch bhi poocho, Ibrar se...",
                                        fontSize = 13.sp
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(max = 100.dp)
                                    .testTag("chat_input"),
                                shape = RoundedCornerShape(20.dp),
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Send
                                ),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (inputText.trim().isNotEmpty() || viewModel.selectedImageBase64 != null) {
                                            keyboardController?.hide()
                                            val text = inputText
                                            inputText = ""
                                            viewModel.sendMessage(text, onAiResponse = { response ->
                                                if (viewModel.isTtsEnabled) {
                                                    ttsHelper.speak(response, viewModel.ttsLanguage)
                                                }
                                            })
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonGreen,
                                    unfocusedBorderColor = if (isDark) CyberGray else Color.LightGray
                                )
                            )

                            IconButton(
                                onClick = { viewModel.triggerSpeechToText() },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isDark) CyberGray else Color.LightGray.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .testTag("voice_input_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Voice Input",
                                    tint = if (isDark) NeonGreen else Color(0xFF0B2915)
                                )
                            }

                            val isClickable = inputText.trim().isNotEmpty() || viewModel.selectedImageBase64 != null
                            IconButton(
                                onClick = {
                                    if (isClickable) {
                                        keyboardController?.hide()
                                        val text = inputText
                                        inputText = ""
                                        viewModel.sendMessage(text, onAiResponse = { response ->
                                            if (viewModel.isTtsEnabled) {
                                                ttsHelper.speak(response, viewModel.ttsLanguage)
                                            }
                                        })
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isClickable) NeonGreen else if (isDark) CyberGray else Color.LightGray.copy(alpha = 0.2f),
                                        shape = CircleShape
                                    )
                                    .testTag("send_button"),
                                enabled = isClickable
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send Message",
                                    tint = if (isClickable) Color.Black else Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 2A. EMPTY WELCOME VIEW
// ==========================================
@Composable
fun EmptyWelcomeView(
    isDark: Boolean,
    onQuickPromptSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    Brush.linearGradient(
                        listOf(NeonGreen, Color(0xFF015511))
                    ),
                    shape = CircleShape
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isDark) Color(0xFF060C07) else Color.White, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "I",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeonGreen
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "IBRAR AI",
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            color = if (isDark) Color.White else Color(0xFF0B2915),
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Confident, witty, and slightly roasting AI companion.\nHam sabka pyara cyber-gunda. 🕶️",
            fontSize = 13.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Mujhse ye poocho:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = NeonGreen,
            modifier = Modifier.align(Alignment.Start).padding(bottom = 10.dp)
        )

        val starters = listOf(
            "Explain photosynthesis in conversational Hinglish 🧪",
            "Mera ek mazedaar light roast karo! 🔥",
            "Help with writing clean Kotlin loops 💻",
            "Solve standard linear equation x + 5 = 12 📐"
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            starters.forEach { suggestion ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onQuickPromptSelected(suggestion) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isDark) CyberGray else Color.LightGray),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF0F1511) else Color(0xFFEBF3EE)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = suggestion,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color.White else Color(0xFF0B2915),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Go",
                            tint = NeonGreen,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// 2B. MESSAGE ITEM WRAPPER
// ==========================================
@Composable
fun MessageItem(
    message: ChatMessageEntity,
    isDark: Boolean,
    ttsHelper: TextToSpeechHelper,
    viewModel: ChatViewModel
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isUser = message.sender == "user"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(NeonGreen, shape = CircleShape)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "I",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonGreen
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        Column(
            modifier = Modifier.weight(1f, fill = false),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            Card(
                shape = RoundedCornerShape(
                    topStart = 14.dp,
                    topEnd = 14.dp,
                    bottomStart = if (isUser) 14.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 14.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isUser) {
                        if (isDark) Color(0xFF132D15) else Color(0xFFD6EDDC)
                    } else {
                        if (isDark) Color(0xFF141A15) else Color(0xFFF9F9F9)
                    }
                ),
                border = if (!isUser) BorderStroke(1.dp, if (isDark) CyberGray else Color.LightGray) else null
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    message.imageUrl?.let { imgUriString ->
                        AsyncImage(
                            model = Uri.parse(imgUriString),
                            contentDescription = "User attached photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .padding(bottom = 6.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    MessageBody(
                        text = message.text,
                        textColor = if (isDark) Color.White else Color(0xFF0B2915)
                    )
                }
            }

            if (!isUser) {
                Row(
                    modifier = Modifier
                        .padding(top = 2.dp, start = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(message.text))
                            Toast.makeText(context, "Copied response to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy message",
                            tint = Color.Gray,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            ttsHelper.speak(message.text, viewModel.ttsLanguage)
                        },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Play response voice",
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, message.text)
                            }
                            context.startActivity(Intent.createChooser(intent, "Ibrar AI reply share karo"))
                        },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share message",
                            tint = Color.Gray,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.regenerateLastResponse(onAiResponse = { res ->
                                if (viewModel.isTtsEnabled) {
                                    ttsHelper.speak(res, viewModel.ttsLanguage)
                                }
                            })
                        },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Regenerate message",
                            tint = Color.Gray,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// 2C. IBRAR TYPING ANIMATED LOADER
// ==========================================
@Composable
fun IbrarTypingLoader() {
    val infiniteTransition = rememberInfiniteTransition(label = "DotsLoader")
    
    val dot1Scale by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = 0, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Dot1"
    )
    val dot2Scale by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = 200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Dot2"
    )
    val dot3Scale by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = 400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Dot3"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(NeonGreen, shape = CircleShape)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("I", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NeonGreen)
            }
        }
        Spacer(modifier = Modifier.width(6.dp))

        Card(
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF141A15)),
            border = BorderStroke(1.dp, CyberGray)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ibrar soch raha hai",
                    fontSize = 13.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(modifier = Modifier.size(5.dp).scale(dot1Scale).background(NeonGreen, CircleShape))
                Box(modifier = Modifier.size(5.dp).scale(dot2Scale).background(NeonGreen, CircleShape))
                Box(modifier = Modifier.size(5.dp).scale(dot3Scale).background(NeonGreen, CircleShape))
            }
        }
    }
}

// ==========================================
// 3. SETTINGS SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val isDark = viewModel.isDarkTheme

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Poori Chat mitaana chahte hain?") },
            text = { Text("Isse aapki sabhi conversation history hamesha ke liye delete ho jayegi.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllHistory()
                        showDeleteConfirmDialog = false
                        Toast.makeText(context, "Sari chat mita di gayi!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) {
                    Text("Haan, Mitao", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Nahi, Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("IBRAR Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF131D15) else Color(0xFFEBF3EE)
                ),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isDark) CyberGray else Color.LightGray)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(NeonGreen, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🕶️",
                            fontSize = 20.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "IBRAR AI Version 1.0",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color.White else Color(0xFF0B2915)
                        )
                        Text(
                            text = "Desi Dil, Cyber Dimaag",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            Text(
                text = "Look and Feel",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = NeonGreen,
                modifier = Modifier.padding(top = 4.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, if (isDark) CyberGray else Color.LightGray),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Premium Theme Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Premium dark or classic light toggle", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = viewModel.isDarkTheme,
                            onCheckedChange = { viewModel.toggleTheme() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = NeonGreen
                            )
                        )
                    }
                }
            }

            Text(
                text = "Aawaz Settings",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = NeonGreen,
                modifier = Modifier.padding(top = 4.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, if (isDark) CyberGray else Color.LightGray),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Voice Output (TTS)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Automatic speech responses", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = viewModel.isTtsEnabled,
                            onCheckedChange = { viewModel.isTtsEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = NeonGreen
                            )
                        )
                    }

                    HorizontalDivider(color = if (isDark) CyberGray else Color.LightGray)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Output Language", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Select voice pronunciation", fontSize = 11.sp, color = Color.Gray)
                        }
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("en" to "EN", "hi" to "HI", "ur" to "UR").forEach { (code, label) ->
                                val isSelected = viewModel.ttsLanguage == code
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.Black else (if (isDark) Color.White else Color.Black),
                                    modifier = Modifier
                                        .background(
                                            if (isSelected) NeonGreen else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) NeonGreen else Color.Gray,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.ttsLanguage = code }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Data and Cleanup",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = NeonGreen,
                modifier = Modifier.padding(top = 4.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, if (isDark) CyberGray else Color.LightGray),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Button(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Red.copy(alpha = 0.85f),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.DeleteForever, contentDescription = "Clear Chats")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Poori Chat History Mitao", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
