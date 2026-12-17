package com.myra.ai

import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Purple = Color(0xFF9B35FF)
private val Blue = Color(0xFF315BFF)
private val Dark = Color(0xFF070615)
private val Panel = Color(0xFF1B1238)
private val White = Color(0xFFF8F2FF)
private val Muted = Color(0xFFC6B8E8)

class MainActivity : ComponentActivity() {

    private fun openWeb(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "App open nahi ho paya", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettings() {
        startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
    }

    private fun openAppPermissions() {
        val intent = Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun handleAppLaunchCommand(command: String): Boolean {
        val text = command.lowercase(Locale.ROOT).trim()
        val triggers = listOf("खोलो", "खोल", "open", "chalao", "चलाओ", "start")
        if (triggers.none { text.contains(it) }) return false
        val appName = text.replace("खोलो", "").replace("खोल", "").replace("open", "").replace("chalao", "").replace("चलाओ", "").replace("start", "").trim()
        if (appName.isBlank()) return false
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val match = packageManager.queryIntentActivities(launcher, 0).firstOrNull {
            it.loadLabel(packageManager).toString().lowercase(Locale.ROOT).contains(appName)
        } ?: return false
        val launch = packageManager.getLaunchIntentForPackage(match.activityInfo.packageName) ?: return false
        return try { startActivity(launch); true } catch (_: Exception) { false }
    }

    private fun handleVoiceCommand(command: String) {
        val q = Uri.encode(command)
        when {
            command.contains("youtube") || command.contains("वीडियो") ->
                openWeb("https://www.youtube.com/results?search_query=$q")
            command.contains("google") || command.contains("सर्च") || command.contains("खोजो") ->
                openWeb("https://www.google.com/search?q=$q")
            command.contains("map") || command.contains("नक्शा") ->
                openWeb("https://www.google.com/maps/search/?api=1&query=$q")
            command.contains("समय") || command.contains("time") ->
                Toast.makeText(this, SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()), Toast.LENGTH_LONG).show()
            else ->
                openWeb("https://www.google.com/search?q=$q")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var page by remember { mutableStateOf("Home") }
            var voiceText by remember { mutableStateOf("Tap to Speak") }
            var showInfo by remember { mutableStateOf(false) }
            var aiProvider by remember { mutableStateOf("Gemini") }
            var geminiKey by remember { mutableStateOf("") }
            var openAiKey by remember { mutableStateOf("") }
            var aiAnswer by remember { mutableStateOf("") }
            val myraMemory = remember {
                MyraMemory(applicationContext)
            }
            val myraAgent = remember {
                MyraAgent(myraMemory)
            }
            val myraDeviceController = remember {
                MyraDeviceController(applicationContext)
            }
            var memoryInput by remember { mutableStateOf("") }
            var memorySearch by remember { mutableStateOf("") }
            var memoryEdit by remember { mutableStateOf("") }
            var selectedMemoryId by remember { mutableStateOf<String?>(null) }
            var memoryItems by remember { mutableStateOf(myraMemory.allEntries()) }
            var memoryStatus by remember { mutableStateOf("Memory taiyar hai.") }
            var memoryRecallQuestion by remember { mutableStateOf("") }

            val memoryBackupLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    try {
                        val output = contentResolver.openOutputStream(uri)
                            ?: error("Backup file open nahi hui")
                        output.use {
                            it.write(myraMemory.exportJson().toByteArray(Charsets.UTF_8))
                        }
                        memoryStatus = "Memory backup safalta se save hua."
                    } catch (e: Exception) {
                        memoryStatus = "Backup error: ${e.message}"
                    }
                }
            }

            val memoryRestoreLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    try {
                        val backup = contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                            ?: error("Backup file read nahi hui")
                        val count = myraMemory.importJson(backup)
                        memoryItems = myraMemory.allEntries()
                        memoryStatus = "$count naye Memory records restore hue. Purane records surakshit hain."
                    } catch (e: Exception) {
                        memoryStatus = "Restore error: ${e.message}"
                    }
                }
            }
            val profilePrefs = remember {
                getSharedPreferences("myra_profile", MODE_PRIVATE)
            }
            var assistantName by remember {
                mutableStateOf(profilePrefs.getString("assistant_name", "Myra") ?: "Myra")
            }
            var userName by remember {
                mutableStateOf(profilePrefs.getString("user_name", "") ?: "")
            }

            val tts = remember {
                TextToSpeech(this) {}
            }

            DisposableEffect(tts) {
                tts.language = Locale("hi", "IN")
                onDispose {
                    tts.stop()
                    tts.shutdown()
                }
            }

            fun askMyra(question: String) {
                val key = if (aiProvider == "Gemini") geminiKey else openAiKey

                if (key.isBlank()) {
                    page = "AI Settings"
                    voiceText = "Pehle API Key daalein"
                    return
                }

                voiceText = "${assistantName.ifBlank { "Myra" }} soch rahi hai..."

                myraAgent.ask(
                    provider = aiProvider,
                    apiKey = key,
                    question = question,
                    assistantName = assistantName,
                    userName = userName
                ) { answer ->
                    aiAnswer = answer
                    voiceText = answer
                    tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "myra-answer")
                }
            }


            fun handleMemoryVoiceCommand(command: String): Boolean {
                val text = command.trim().lowercase(Locale.ROOT)

                fun after(marker: String): String {
                    val i = text.indexOf(marker.lowercase(Locale.ROOT))
                    return if (i < 0) "" else command.substring(i + marker.length)
                        .trim().trimStart(':', '-', ',', ' ')
                }

                when {
                    text.contains("हमेशा याद रखना") ||
                    text.contains("yaad rakhna") ||
                    text.contains("याद रखना") -> {
                        val fact = listOf(
                            "हमेशा याद रखना", "hamesha yaad rakhna",
                            "याद रखना", "yaad rakhna"
                        ).firstNotNullOfOrNull { marker ->
                            after(marker).takeIf { it.isNotBlank() }
                        }.orEmpty()

                        if (fact.isBlank()) {
                            page = "Memory Dashboard"
                            memoryStatus = "याद रखने वाली बात भी बोलें।"
                        } else {
                            val ok = myraMemory.addMemory(fact)
                            memoryItems = myraMemory.allEntries()
                            page = "Memory Dashboard"
                            memoryStatus = if (ok) "आपकी बात Memory में सेव हो गई।" else "Memory सेव नहीं हुई।"
                        }
                    }

                    text.contains("नई जानकारी") && text.contains("जोड़ो") ||
                    text.contains("nayi jaankari") && text.contains("jodo") -> {
                        val fact = when {
                            text.contains("memory में जोड़ो") -> after("memory में जोड़ो")
                            text.contains("memory mein jodo") -> after("memory mein jodo")
                            text.contains("memory me jodo") -> after("memory me jodo")
                            else -> {
                                val startMarker = if (text.contains("नई जानकारी")) {
                                    "नई जानकारी"
                                } else {
                                    "nayi jaankari"
                                }
                                val endMarker = if (text.contains("जोड़ो")) "जोड़ो" else "jodo"
                                val startAt = text.indexOf(startMarker)
                                val endAt = text.indexOf(endMarker)

                                if (startAt >= 0 && endAt > startAt) {
                                    command.substring(
                                        startAt + startMarker.length,
                                        endAt
                                    ).trim().trim(':', '-', ',', ' ')
                                } else {
                                    ""
                                }
                            }
                        }

                        val ok = myraMemory.addMemory(fact)
                        memoryItems = myraMemory.allEntries()
                        page = "Memory Dashboard"
                        memoryStatus = if (ok) {
                            "नई जानकारी Memory में जोड़ दी गई।"
                        } else {
                            "जानकारी स्पष्ट नहीं मिली। जानकारी जोड़ने के बाद बोलें।"
                        }
                    }

                    text.contains("पुरानी memory दिखाओ") ||
                    text.contains("पुरानी मेमोरी दिखाओ") ||
                    text.contains("purani memory dikhao") -> {
                        memorySearch = ""
                        memoryItems = myraMemory.allEntries()
                        page = "Memory Dashboard"
                        memoryStatus = "आपकी पुरानी Memory दिखाई जा रही है।"
                    }

                    text.contains("backup") || text.contains("बैकअप") -> {
                        memoryStatus = "Backup file save करने की जगह चुनें।"
                        memoryBackupLauncher.launch("Myra-Memory-Backup.json")
                    }

                    text.contains("यह बात खोजो") ||
                    text.contains("yah baat khojo") ||
                    text.contains("memory khojo") -> {
                        val q = listOf("यह बात खोजो", "yah baat khojo", "memory khojo")
                            .firstNotNullOfOrNull { after(it).takeIf(String::isNotBlank) }
                            .orEmpty()
                        memorySearch = q
                        memoryItems = myraMemory.searchMemory(q)
                        page = "Memory Dashboard"
                        memoryStatus = if (q.isBlank()) "खोजने के लिए शब्द भी बोलें।" else "Memory खोज पूरी हुई।"
                    }

                    text.contains("यह जानकारी अपडेट करो") ||
                    text.contains("memory update karo") ||
                    text.contains("memory में यह जानकारी अपडेट करो") -> {
                        memoryItems = myraMemory.allEntries()
                        memorySearch = ""
                        page = "Memory Dashboard"
                        memoryStatus = "पुरानी Memory चुनें, नया text लिखें और Update दबाएँ।"
                    }

                    text.contains("पिछली बातचीत याद करके जवाब दो") ||
                    text.contains("pichhli baatcheet yaad karke jawab do") -> {
                        val q = after("जवाब दो").ifBlank { after("jawab do") }
                        if (q.isBlank()) {
                            memoryRecallQuestion = ""
                            page = "Chat"
                            memoryStatus = "अपना सवाल लिखें। Myra उपलब्ध saved context का उपयोग करेगी।"
                        } else {
                            askMyra(q)
                        }
                    }

                    else -> return false
                }

                voiceText = memoryStatus
                tts.speak(voiceText, TextToSpeech.QUEUE_FLUSH, null, "myra-memory-command")
                return true
            }

            val voiceLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val spoken = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    voiceText = spoken
                    if (handleMemoryVoiceCommand(spoken)) {
                        // Memory command handled.
                    } else {
                        val deviceResult = myraDeviceController.execute(spoken)
                        if (deviceResult != null) {
                            voiceText = deviceResult
                            aiAnswer = deviceResult
                            tts.speak(
                                deviceResult,
                                TextToSpeech.QUEUE_FLUSH,
                                null,
                                "myra-device-command"
                            )
                        } else if (!handleAppLaunchCommand(spoken)) {
                            askMyra(spoken)
                        }
                    }
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Myra se boliye")
                    }
                    try {
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) {
                        Toast.makeText(this, "Voice recognition available nahi hai", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "Microphone permission zaroori hai", Toast.LENGTH_SHORT).show()
                }
            }

            fun startVoice() {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED
                ) {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Myra se boliye")
                    }
                    try {
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) {
                        Toast.makeText(this, "Voice recognition available nahi hai", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            MaterialTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF10052A), Dark, Color(0xFF08051B))
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(R.drawable.myra_logo),
                                    contentDescription = "Myra AI Logo",
                                    modifier = Modifier.size(58.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Myra AI", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                    Text("Your Smart AI Assistant", color = Muted, fontSize = 11.sp)
                                }
                            }
                            Row {
                                TextButton(onClick = { showInfo = true }) {
                                    Text("♛", color = Color(0xFFFFD166), fontSize = 23.sp)
                                }
                                TextButton(onClick = { page = "AI Settings" }) {
                                    Text("AI", color = Purple, fontSize = 17.sp)
                                }
                                TextButton(onClick = { page = "Settings" }) {
                                    Text("⚙", color = White, fontSize = 24.sp)
                                }
                            }
                        }

                        if (page == "Home") {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                        Spacer(Modifier.height(18.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeonCard(Modifier.weight(1f)) {
                                Text("नमस्ते! 👋", color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text("मैं हूँ Myra...", color = White)
                                Text("आपकी मदद के लिए तैयार हूँ 💜", color = Muted, fontSize = 12.sp)
                            }
                            NeonCard(Modifier.weight(1f)) {
                                Text("📅  Today", color = White, fontWeight = FontWeight.Bold)
                                Text(SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()), color = Muted, fontSize = 13.sp)
                                Text("◷  " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()), color = White)
                                Text("🟢 Online", color = Color(0xFF35E99A), fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text("QUICK ACTIONS", color = Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ActionCard("▦", "Open Apps", "YouTube, Google") {
                                openWeb("https://www.google.com")
                            }
                            ActionCard("G", "Web Search", "Search anything") {
                                openWeb("https://www.google.com")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ActionCard("▶", "Play Video", "Search & play") {
                                openWeb("https://www.youtube.com")
                            }
                            ActionCard("▣", "Phone Control", "Call, Settings") {
                                openSettings()
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ActionCard("🔧", "Smart Tools", "Useful tools") {
                                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                            }
                            ActionCard("✦", "More Features", "Explore more") {
                                page = "More"
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        NeonCard(
                            modifier = Modifier.fillMaxWidth(),
                            center = true
                        ) {
                            Text("MYRA VOICE ASSISTANT", color = Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))
                            AndroidView(
                                factory = { context ->
                                    WebView(context).apply {
                                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                        isVerticalScrollBarEnabled = false
                                        isHorizontalScrollBarEnabled = false
                                        settings.javaScriptEnabled = false
                                        isClickable = true
                                        isFocusable = false
                                        setOnTouchListener { _, event ->
                                            if (event.action == android.view.MotionEvent.ACTION_UP) {
                                                startVoice()
                                            }
                                            true
                                        }
                                        loadDataWithBaseURL(
                                            "file:///android_asset/",
                                            """
                                            <!doctype html>
                                            <html>
                                            <head>
                                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                                            <style>
                                            html, body {
                                                margin: 0;
                                                padding: 0;
                                                width: 100%;
                                                height: 100%;
                                                background: transparent;
                                                overflow: hidden;
                                            }
                                            img {
                                                width: 100%;
                                                height: 100%;
                                                object-fit: contain;
                                            }
                                            </style>
                                            </head>
                                            <body><img src="myra_voice_animation.gif"></body>
                                            </html>
                                            """.trimIndent(),
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    }
                                },
                                modifier = Modifier.size(180.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(voiceText, color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("या कहें: Hey Myra", color = Muted, fontSize = 13.sp)
                        }

                        Spacer(Modifier.height(16.dp))

                        Text("YOUR FAVOURITE APPS", color = Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            SmallShortcut("▶ YouTube", Modifier.weight(1f)) { openWeb("https://www.youtube.com") }
                            SmallShortcut("G Google", Modifier.weight(1f)) { openWeb("https://www.google.com") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            SmallShortcut("📍 Maps", Modifier.weight(1f)) { openWeb("https://maps.google.com") }
                            SmallShortcut("▶ Play Store", Modifier.weight(1f)) { openWeb("https://play.google.com/store") }
                        }

                        Spacer(Modifier.height(16.dp))

                        Text("MORE FOR YOU", color = Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FeatureCard("♫", "Music", "Play music", Modifier.weight(1f)) {
                                val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
                                try { startActivity(i) } catch (_: Exception) {
                                    openWeb("https://music.youtube.com")
                                }
                            }
                            FeatureCard("▧", "Gallery", "Open gallery", Modifier.weight(1f)) {
                                val i = Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
                                try { startActivity(Intent.createChooser(i, "Gallery")) } catch (_: Exception) {}
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FeatureCard("◎", "Camera", "Open camera", Modifier.weight(1f)) {
                                try { startActivity(Intent("android.media.action.IMAGE_CAPTURE")) } catch (_: Exception) {}
                            }
                            FeatureCard("⚙", "Settings", "Myra settings", Modifier.weight(1f)) {
                                page = "Settings"
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        }

                        }
                        }

                        if (page != "Home") {
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            ) {
                        if (page == "Memory Dashboard") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("MYRA MEMORY DASHBOARD", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("Total saved records: ${myraMemory.size()}", color = White)
                                Text(memoryStatus, color = Muted)
                                Spacer(Modifier.height(12.dp))

                                Text("1. Permanent Memory mein nayi baat jodein", color = Purple, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = memoryInput,
                                    onValueChange = { memoryInput = it },
                                    label = { Text("Myra, meri yah baat hamesha yaad rakhna") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val saved = myraMemory.addMemory(memoryInput)
                                        memoryStatus = if (saved) "Nayi Memory save ho gayi." else "Memory save nahi hui. Text check karein."
                                        memoryItems = myraMemory.allEntries()
                                        if (saved) memoryInput = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Save Permanent Memory") }

                                Spacer(Modifier.height(16.dp))
                                Text("2. Purani Memory dekhein aur khojein", color = Purple, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = memorySearch,
                                    onValueChange = {
                                        memorySearch = it
                                        memoryItems = myraMemory.searchMemory(it)
                                    },
                                    label = { Text("Memory mein yah baat khojein") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Mili hui memories: ${memoryItems.size}", color = Muted)
                                memoryItems.forEach { entry ->
                                    TextButton(
                                        onClick = {
                                            selectedMemoryId = entry.id
                                            memoryEdit = entry.content
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "${entry.type}: ${entry.content.take(180)}",
                                            color = White
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Text("3. Chuni hui Memory update karein", color = Purple, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = memoryEdit,
                                    onValueChange = { memoryEdit = it },
                                    label = { Text("Memory ka updated text") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val id = selectedMemoryId
                                        if (id == null) {
                                            memoryStatus = "Pehle list se ek Memory chunein."
                                        } else {
                                            val updated = myraMemory.updateMemory(id, memoryEdit)
                                            memoryStatus = if (updated) "Memory update ho gayi." else "Memory update nahi hui."
                                            memoryItems = myraMemory.searchMemory(memorySearch)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Update Selected Memory") }

                                Spacer(Modifier.height(16.dp))
                                Text("4. Memory Backup aur Restore", color = Purple, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { memoryBackupLauncher.launch("Myra-Memory-Backup.json") },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Backup Memory") }
                                OutlinedButton(
                                    onClick = { memoryRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Restore Memory Backup") }

                                Spacer(Modifier.height(12.dp))
                                Text("5. Pichhli baatcheet se jawab lein", color = Purple, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = memoryRecallQuestion,
                                    onValueChange = { memoryRecallQuestion = it },
                                    label = { Text("Myra, meri pichhli baat yaad karke jawab do") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (memoryRecallQuestion.isNotBlank()) {
                                            askMyra(memoryRecallQuestion)
                                            memoryRecallQuestion = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Ask Myra Using Memory") }

                                if (aiAnswer.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("Myra ka jawab:", color = Purple, fontWeight = FontWeight.Bold)
                                    Text(aiAnswer, color = White)
                                }

                                Spacer(Modifier.height(12.dp))
                                Text(
                                    "Memory app ke private storage mein rakhi jaati hai. App data clear ya uninstall hone par local data mit sakta hai; isliye backup alag jagah sambhal kar rakhein.",
                                    color = Muted,
                                    fontSize = 12.sp
                                )
                                OutlinedButton(onClick = { page = "Home" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Back to Home")
                                }
                            }
                        } else if (page == "More") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("MORE FEATURES", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { page = "Memory Dashboard" },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("🧠 Memory Dashboard") }
                                Button(
                                    onClick = { page = "Settings" },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("⚙ Myra Settings") }
                            }
                        } else if (page == "Chat") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("MYRA AI CHAT", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = memoryRecallQuestion,
                                    onValueChange = { memoryRecallQuestion = it },
                                    label = { Text("Myra se kuch poochhein") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (memoryRecallQuestion.isNotBlank()) {
                                            askMyra(memoryRecallQuestion)
                                            memoryRecallQuestion = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Send") }
                                if (aiAnswer.isNotBlank()) {
                                    Text(aiAnswer, color = White)
                                }
                                OutlinedButton(
                                    onClick = { page = "Memory Dashboard" },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Open Memory Dashboard") }
                            }
                        } else if (page == "Settings") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("MYRA SETTINGS", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { page = "AI Settings" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("👤  Profile & Personalization")
                                }
                                Button(onClick = { page = "AI Providers" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("🤖  AI Providers")
                                }
                                Button(onClick = { page = "App Permissions" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("🔐  App Permissions")
                                }
                                Button(onClick = { page = "Privacy Center" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("🛡  Privacy Center")
                                }
                                OutlinedButton(onClick = { page = "Home" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Back to Home")
                                }
                            }
                        } else if (page == "App Permissions") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("APP PERMISSIONS", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("Myra ki Microphone aur anya permissions ko Android ke official settings page par dekhein aur badlein.", color = White)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { openAppPermissions() }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Open Android App Permissions")
                                }
                                OutlinedButton(onClick = { page = "Settings" }) {
                                    Text("Back to Settings")
                                }
                            }
                        } else if (page == "Privacy Center") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("PRIVACY CENTER", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("MYRA AI — PRIVACY", color = White, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text("• Microphone permission sirf voice features ke liye hai.", color = White)
                                Text("• API keys ko GitHub par share ya commit na karein.", color = White)
                                Text("• AI providers ko bheje gaye sawalon ko unki privacy policies ke mutabik process kiya ja sakta hai.", color = White)
                                Text("• Abhi chat history aur data deletion controls poori tarah implement nahi hue hain.", color = White)
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(onClick = { page = "Settings" }) {
                                    Text("Back to Settings")
                                }
                            }
                        } else if (page == "AI Providers") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("AI PROVIDERS", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { page = "Gemini Settings" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Gemini Settings")
                                }
                                Button(onClick = { page = "OpenAI Settings" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("OpenAI Settings")
                                }
                                OutlinedButton(onClick = { page = "Settings" }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Back to Settings")
                                }
                            }
                        } else if (page == "Gemini Settings") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("GEMINI SETTINGS", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = geminiKey,
                                    onValueChange = { geminiKey = it },
                                    label = { Text("Gemini API Key") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = { aiProvider = "Gemini"; page = "AI Providers" }) {
                                    Text("Use Gemini")
                                }
                                OutlinedButton(onClick = { page = "AI Providers" }) {
                                    Text("Back")
                                }
                            }
                        } else if (page == "OpenAI Settings") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("OPENAI SETTINGS", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = openAiKey,
                                    onValueChange = { openAiKey = it },
                                    label = { Text("OpenAI API Key") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = { aiProvider = "OpenAI"; page = "AI Providers" }) {
                                    Text("Use OpenAI")
                                }
                                OutlinedButton(onClick = { page = "AI Providers" }) {
                                    Text("Back")
                                }
                            }
                        } else if (page == "AI Settings") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text("AI SETTINGS", color = Purple, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                Text("Personalization", color = Purple, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = assistantName,
                                    onValueChange = { assistantName = it },
                                    label = { Text("Assistant ka naam") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = userName,
                                    onValueChange = { userName = it },
                                    label = { Text("Aapka naam") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("AI Provider", color = White)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = aiProvider == "Gemini",
                                        onClick = { aiProvider = "Gemini" },
                                        label = { Text("Gemini") }
                                    )
                                    FilterChip(
                                        selected = aiProvider == "OpenAI",
                                        onClick = { aiProvider = "OpenAI" },
                                        label = { Text("OpenAI") }
                                    )
                                }
                                OutlinedTextField(
                                    value = geminiKey,
                                    onValueChange = { geminiKey = it },
                                    label = { Text("Gemini API Key") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = openAiKey,
                                    onValueChange = { openAiKey = it },
                                    label = { Text("OpenAI API Key") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "API keys abhi sirf is app session ki memory mein rahengi. App band hone par dobara daalni hongi. Keys ko GitHub par upload na karein.",
                                    color = Muted,
                                    fontSize = 11.sp
                                )
                                Button(onClick = {
                                    profilePrefs.edit()
                                        .putString("assistant_name", assistantName)
                                        .putString("user_name", userName)
                                        .apply()
                                    page = "Home"
                                }) {
                                    Text("Save and Back")
                                }
                            }
                        } else if (page != "Home") {
                            NeonCard(Modifier.fillMaxWidth()) {
                                Text(page.uppercase(), color = Purple, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    when (page) {
                                        "Chat" -> "AI Chat connection abhi set karna baaki hai."
                                        "History" -> "Aapki activity history yahan dikhegi."
                                        "Favorites" -> "Favourite shortcuts yahan aayenge."
                                        "App Permissions" -> "Microphone aur doosri permissions ko Android Settings mein manage karein."
                                        "Privacy Center" -> "Aapke data aur privacy controls yahan manage honge."
                                        else -> "Aur features dheere-dheere add honge."
                                    },
                                    color = White
                                )
                            }
                        }
                            }
                        }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("Home", "Chat", "History", "Favorites", "More").forEach { item ->
                                TextButton(onClick = { page = item }) {
                                    Text(
                                        item,
                                        color = if (page == item) Purple else Muted,
                                        fontSize = 10.sp,
                                        fontWeight = if (page == item) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showInfo) {
                AlertDialog(
                    onDismissRequest = { showInfo = false },
                    title = { Text("Myra AI Premium") },
                    text = { Text("Premium membership abhi configure nahi hui hai.") },
                    confirmButton = {
                        TextButton(onClick = { showInfo = false }) { Text("OK") }
                    }
                )
            }
        }
    }
}

@Composable
private fun NeonCard(
    modifier: Modifier = Modifier,
    center: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, Purple.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(13.dp).fillMaxWidth(),
            horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start,
            content = content
        )
    }
}

@Composable
private fun RowScope.ActionCard(
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.weight(1f).padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, Blue.copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(11.dp)) {
            Text(emoji, color = Purple, fontSize = 23.sp)
            Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun SmallShortcut(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.padding(vertical = 3.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = White)
    ) {
        Text(label, fontSize = 11.sp)
    }
}

@Composable
private fun FeatureCard(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.padding(vertical = 4.dp),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, Purple.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 27.sp, color = Purple)
            Text(title, color = White, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
    }
}
