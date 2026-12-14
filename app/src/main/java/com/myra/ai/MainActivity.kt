package com.myra.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Purple = Color(0xFF8B5CF6)
private val Dark = Color(0xFF100B20)
private val Panel = Color(0xFF211638)
private val White = Color(0xFFF7F2FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var page by remember { mutableStateOf("Home") }
            var message by remember { mutableStateOf("") }

            MaterialTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Dark)
                        .padding(18.dp)
                ) {
                    Image(
                        painter = painterResource(id = com.myra.ai.R.drawable.myra_logo),
                        contentDescription = "Myra AI Logo",
                        modifier = Modifier.size(110.dp)
                    )
                    Text("Your Personal AI Assistant", color = White)
                    Spacer(Modifier.height(22.dp))

                    when (page) {
                        "Home" -> {
                            Text("नमस्ते! मैं Myra हूँ।", color = White, fontSize = 24.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("आज मैं आपकी क्या मदद करूँ?", color = White)
                            Spacer(Modifier.height(24.dp))
                            PanelButton("AI Chat") { page = "Chat" }
                            PanelButton("Voice Assistant") { page = "Voice" }
                            PanelButton("Settings") { page = "Settings" }
                            PanelButton("Login / Signup") { page = "Login" }
                        }

                        "Chat" -> {
                            Text("AI CHAT", color = Purple, fontSize = 23.sp)
                            Spacer(Modifier.height(15.dp))
                            Text("AI कनेक्शन अभी सेट करना बाकी है।", color = White)
                            Spacer(Modifier.height(15.dp))
                            OutlinedTextField(
                                value = message,
                                onValueChange = { message = it },
                                label = { Text("अपना सवाल लिखें") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { }, enabled = message.isNotBlank()) {
                                Text("Send")
                            }
                        }

                        "Voice" -> {
                            Text("VOICE SETTINGS", color = Purple, fontSize = 23.sp)
                            Text("हिंदी आवाज़ और माइक्रोफोन सेटअप अगला चरण है।", color = White)
                        }

                        "Settings" -> {
                            Text("SETTINGS", color = Purple, fontSize = 23.sp)
                            Text("AI Provider: Gemini + OpenAI", color = White)
                            Text("Theme: Purple", color = White)
                            Text("Voice: Hindi", color = White)
                        }

                        "Login" -> {
                            Text("MYRA ACCOUNT", color = Purple, fontSize = 23.sp)
                            Text("Email Login", color = White)
                            var email by remember { mutableStateOf("") }
                            var password by remember { mutableStateOf("") }
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("सुरक्षित Login सेवा अभी जोड़नी बाकी है।", color = White)
                        }
                    }

                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("Home", "Chat", "Voice", "Settings").forEach { item ->
                            TextButton(onClick = { page = item }) {
                                Text(item, color = Purple, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Panel)
    ) {
        Text(label, color = White)
    }
}
