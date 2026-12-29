package com.example.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

private const val BACKEND_URL = "" // Add your HTTPS ASP.NET Core API URL when the backend is ready
private val httpClient = OkHttpClient()

data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var onRecognized: ((String) -> Unit)? = null
    private var onSpeechStatus: ((String) -> Unit)? = null

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening() else onSpeechStatus?.invoke("Microphone permission is required.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }

        setContent {
            JarvisScreen(
                onSend = { message, callback -> askJarvis(message, callback) },
                onListen = { status, recognized ->
                    onSpeechStatus = status
                    onRecognized = recognized
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                        == PackageManager.PERMISSION_GRANTED) {
                        startListening()
                    } else {
                        micPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            )
        }
    }

    private fun startListening() {
        val recognizer = speechRecognizer ?: run {
            onSpeechStatus?.invoke("Speech recognition is unavailable on this device.")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { onSpeechStatus?.invoke("Listening…") }
            override fun onBeginningOfSpeech() { onSpeechStatus?.invoke("Hearing you…") }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { onSpeechStatus?.invoke("Processing speech…") }
            override fun onError(error: Int) { onSpeechStatus?.invoke("Could not recognize speech. Try again.") }
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) onRecognized?.invoke(text)
                onSpeechStatus?.invoke("Ready")
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    private fun askJarvis(message: String, callback: (String) -> Unit) {
        Thread {
            val result = if (BACKEND_URL.isBlank()) {
                localDemoReply(message)
            } else try {
                val json = JSONObject().put("message", message)
                val body = json.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder().url(BACKEND_URL).post(body).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    JSONObject(response.body?.string().orEmpty()).optString("reply", "I received your request.")
                }
            } catch (_: Exception) {
                "I couldn't reach the AI server. Please check the internet connection and backend URL."
            }
            runOnUiThread {
                callback(result)
                if (ttsReady) tts?.speak(result, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
            }
        }.start()
    }

    private fun localDemoReply(message: String): String {
        val q = message.lowercase(Locale.getDefault())
        return when {
            q.contains("hello") || q.contains("hi jarvis") || q == "hi" ->
                "Hello. JARVIS is online in demo mode. How can I help you?"
            q.contains("your name") -> "I am JARVIS, your personal mobile assistant."
            q.contains("time") -> "The current time is ${java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(java.util.Date())}."
            q.contains("date") || q.contains("today") -> "Today's date is ${java.text.SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(java.util.Date())}."
            q.contains("what can you do") || q.contains("help") ->
                "I can talk with you, recognize voice input, speak replies, and connect to an AI server. Advanced AI answers will be enabled when we connect your private backend."
            else ->
                "I received your message: $message. I am currently in starter demo mode. The next upgrade will connect me to a real AI brain so I can answer open-ended questions."
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) tts?.language = Locale.getDefault()
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun JarvisScreen(
    onSend: (String, (String) -> Unit) -> Unit,
    onListen: ((String) -> Unit, (String) -> Unit) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Your personal AI assistant") }
    var busy by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf(ChatMessage("Hello. I am JARVIS. How can I help you?", false)) }
    val scope = rememberCoroutineScope()
    val bg = Brush.verticalGradient(listOf(Color(0xFF071526), Color(0xFF102D48), Color(0xFF050B14)))

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF55D6FF),
        background = Color(0xFF071526),
        surface = Color(0xFF10243A)
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(bg).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(18.dp))
            Text("J.A.R.V.I.S", color = Color(0xFF70DFFF), fontSize = 30.sp)
            Text(status, color = Color(0xFFB7C9D8), fontSize = 13.sp)
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier.size(132.dp).background(
                    Brush.radialGradient(listOf(Color(0xFF1A789D), Color(0xFF102D48), Color.Transparent)),
                    CircleShape
                ),
                contentAlignment = Alignment.Center
            ) {
                Text("◉", color = Color(0xFF70DFFF), fontSize = 76.sp)
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.fromUser) Color(0xFF164C68) else Color(0xFF142B40),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Text(msg.text, color = Color.White, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ask JARVIS anything…", color = Color.LightGray) },
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        onListen({ status = it }, { recognized ->
                            input = recognized
                            status = "Voice command received"
                        })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15516B))
                ) { Text("🎙 Speak") }
                Button(
                    enabled = input.isNotBlank() && !busy,
                    onClick = {
                        val question = input.trim()
                        messages.add(ChatMessage(question, true))
                        input = ""
                        busy = true
                        status = "JARVIS is thinking…"
                        onSend(question) { reply ->
                            messages.add(ChatMessage(reply, false))
                            busy = false
                            status = "Ready"
                        }
                    }
                ) { Text(if (busy) "Thinking…" else "Send") }
            }
            Spacer(Modifier.height(8.dp))
            Text("Voice starts when you tap Speak", color = Color(0xFF8FA8BC), fontSize = 11.sp)
        }
    }
}
