package com.minigpt.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    private var modelReady by mutableStateOf(false)
    private var status by mutableStateOf("Choose a GGUF model to get started")
    private var modelFile: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val existing = File(filesDir, "model.gguf")
        if (existing.exists() && existing.length() > 100_000_000L) modelFile = existing
        setContent { MiniGPTScreen() }
    }

    @Composable
    private fun MiniGPTScreen() {
        var messages by remember { mutableStateOf(loadMessages()) }
        var input by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                busy = true
                status = "Importing model…"
                lifecycleScope.launch {
                    try {
                        val target = File(filesDir, "model.gguf")
                        withContext(Dispatchers.IO) {
                            contentResolver.openInputStream(uri)?.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
                                ?: error("Unable to read selected file")
                        }
                        modelFile = target
                        status = "Loading model into memory…"
                        val loaded = withContext(Dispatchers.IO) { NativeLlama.loadModel(target.absolutePath, 4096) }
                        modelReady = loaded
                        status = if (loaded) "Model ready · Offline" else "Model failed to load. Check available RAM and model format."
                    } catch (e: Exception) { status = "Model import failed: ${e.message}" }
                    busy = false
                }
            }
        }

        MaterialTheme(colorScheme = darkColorScheme(
            primary = Color(0xFF8AB4F8), background = Color(0xFF101318), surface = Color(0xFF191E26),
            onBackground = Color(0xFFE7EAF0), onSurface = Color(0xFFE7EAF0)
        )) {
            Scaffold(containerColor = MaterialTheme.colorScheme.background,
                topBar = { TopAppBarMini(status) { picker.launch(arrayOf("application/octet-stream", "*/*")) } },
                bottomBar = {
                    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("Message MiniGPT…") }, maxLines = 4, enabled = !busy)
                        Spacer(Modifier.width(8.dp))
                        IconButton(enabled = input.isNotBlank() && !busy && modelReady, onClick = {
                            val question = input.trim(); input = ""
                            messages = messages + ChatMessage(question, true)
                            saveMessages(messages)
                            busy = true
                            lifecycleScope.launch {
                                val history = messages.takeLast(12).joinToString("\n") { if (it.fromUser) "<|im_start|>user\n${it.text}<|im_end|>" else "<|im_start|>assistant\n${it.text}<|im_end|>" }
                                val prompt = "<|im_start|>system\nYou are MiniGPT, a helpful, accurate, friendly offline assistant. Answer clearly.\n<|im_end|>\n" + history + "\n<|im_start|>assistant\n"
                                val answer = withContext(Dispatchers.IO) { NativeLlama.generate(prompt, 384, 0.7f) }
                                messages = messages + ChatMessage(answer.ifBlank { "I couldn't generate a response. Try a shorter prompt." }, false)
                                saveMessages(messages)
                                busy = false
                            }
                        }) { Icon(Icons.Default.Send, contentDescription = "Send") }
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    if (!modelReady) Card(Modifier.fillMaxWidth().padding(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Your AI. Your phone.", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Import a GGUF model once. After that, chats run on your device without Wi-Fi or mobile data.", style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { picker.launch(arrayOf("application/octet-stream", "*/*")) }, enabled = !busy) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Choose model file") }
                            Text("Recommended: Qwen3-4B Q5_K_M · about 2.9 GB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(messages) { msg ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start) {
                                Surface(color = if (msg.fromUser) Color(0xFF263D5C) else MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), modifier = Modifier.widthIn(max = 320.dp)) {
                                    Text(msg.text, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                        if (busy) item { Text("MiniGPT is thinking…", Modifier.padding(8.dp), color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
    }

    private fun loadMessages(): List<ChatMessage> {
        val raw = getSharedPreferences("minigpt", MODE_PRIVATE).getString("messages", null) ?: return listOf(ChatMessage("Hi! I'm MiniGPT. Load an AI model to start chatting offline.", false))
        return try {
            val array = org.json.JSONArray(raw)
            (0 until array.length()).map { i -> val item = array.getJSONObject(i); ChatMessage(item.getString("text"), item.getBoolean("user")) }
        } catch (_: Exception) { listOf(ChatMessage("Hi! I'm MiniGPT. Load an AI model to start chatting offline.", false)) }
    }

    private fun saveMessages(items: List<ChatMessage>) {
        val array = org.json.JSONArray()
        items.takeLast(60).forEach { item -> array.put(org.json.JSONObject().put("text", item.text).put("user", item.fromUser)) }
        getSharedPreferences("minigpt", MODE_PRIVATE).edit().putString("messages", array.toString()).apply()
    }

    override fun onDestroy() {
        if (modelReady) NativeLlama.unloadModel()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopAppBarMini(status: String, onModelClick: () -> Unit) {
    TopAppBar(title = { Column { Text("MiniGPT", fontWeight = FontWeight.Bold); Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) } },
        actions = { IconButton(onClick = onModelClick) { Icon(Icons.Default.Settings, contentDescription = "Model settings") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF101318)))
}
