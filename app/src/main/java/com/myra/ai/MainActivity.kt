package com.myra.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                var spokenText by remember { mutableStateOf("नमस्ते! मैं Myra हूँ।") }
                var status by remember { mutableStateOf("माइक्रोफोन दबाकर बोलिए") }

                val context = this
                val tts = remember {
                    TextToSpeech(context) {}.apply {
                        language = Locale("hi", "IN")
                    }
                }

                val recognizer = remember {
                    if (SpeechRecognizer.isRecognitionAvailable(context))
                        SpeechRecognizer.createSpeechRecognizer(context)
                    else null
                }

                fun speak(message: String) {
                    tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "myra")
                }

                fun openPage(url: String) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }

                fun handleCommand(command: String) {
                    spokenText = command
                    val text = command.lowercase(Locale.ROOT)

                    when {
                        text.contains("google") ->
                            openPage("https://www.google.com")

                        text.contains("youtube") ->
                            openPage("https://www.youtube.com")

                        text.contains("समय") || text.contains("टाइम") ->
                            speak("अभी समय है " +
                                java.text.SimpleDateFormat("hh:mm a", Locale("hi", "IN"))
                                    .format(java.util.Date()))

                        text.contains("नमस्ते") || text.contains("hello") ->
                            speak("नमस्ते! मैं Myra हूँ। बताइए, मैं आपकी क्या मदद करूँ?")

                        else -> speak("आपने कहा $command। अभी मैं यह कमांड सीख रही हूँ।")
                    }
                }

                val permissionLauncher =
                    rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        if (granted) {
                            status = "अब बोलिए..."
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                            }

                            if (recognizer != null) {
                                recognizer.setRecognitionListener(object : RecognitionListener {
                                    override fun onReadyForSpeech(params: Bundle?) {
                                        status = "मैं सुन रही हूँ..."
                                    }
                                    override fun onResults(results: Bundle?) {
                                        val words = results?.getStringArrayList(
                                            SpeechRecognizer.RESULTS_RECOGNITION
                                        )
                                        if (!words.isNullOrEmpty()) {
                                            handleCommand(words[0])
                                            status = "आपकी बात सुन ली"
                                        }
                                    }
                                    override fun onError(error: Int) {
                                        status = "आवाज़ नहीं समझ आई। फिर कोशिश करें।"
                                    }
                                    override fun onBeginningOfSpeech() {}
                                    override fun onRmsChanged(rmsdB: Float) {}
                                    override fun onBufferReceived(buffer: ByteArray?) {}
                                    override fun onEndOfSpeech() {}
                                    override fun onPartialResults(partialResults: Bundle?) {}
                                    override fun onEvent(eventType: Int, params: Bundle?) {}
                                })
                                recognizer.startListening(intent)
                            } else {
                                status = "इस फोन में Speech Recognition उपलब्ध नहीं है"
                            }
                        } else {
                            status = "माइक्रोफोन अनुमति नहीं मिली"
                        }
                    }

                DisposableEffect(Unit) {
                    onDispose {
                        recognizer?.destroy()
                        tts.shutdown()
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("MYRA AI", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(16.dp))
                    Text("नमस्ते! मैं Myra हूँ।")
                    Text("आपकी AI Assistant")
                    Spacer(Modifier.height(24.dp))
                    Text(status)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = {
                        if (ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }) {
                        Text("🎤 बोलिए")
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("आपने कहा: $spokenText")
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { openPage("https://www.google.com") }) {
                        Text("Google खोलें")
                    }
                    Button(onClick = { openPage("https://www.youtube.com") }) {
                        Text("YouTube खोलें")
                    }
                }
            }
        }
    }
}
