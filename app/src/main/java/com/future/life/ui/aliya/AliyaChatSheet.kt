package com.future.life.ui.aliya

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.future.life.data.ai.AliyaMessage
import com.future.life.data.ai.AliyaResult
import com.future.life.data.ai.GeminiService
import com.future.life.domain.AliyaDialogue
import com.future.life.domain.AliyaEmotion
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.theme.FutureRadii
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AliyaChatSheet(
    apiKey: String,
    model: String,
    contextSummary: String,
    initialEmotion: AliyaEmotion = AliyaEmotion.NEUTRAL,
    onMoodChange: (AliyaEmotion) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val messages = remember {
        mutableStateListOf(
            AliyaMessage(fromUser = false, text = AliyaDialogue.pick(AliyaDialogue.idleLines))
        )
    }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var emotion by remember { mutableStateOf(initialEmotion) }

    fun setMood(m: AliyaEmotion) {
        emotion = m
        onMoodChange(m)
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || loading) return
        val lower = text.lowercase()
        val quickReaction = when {
            lower.contains("you do care") -> AliyaEmotion.EMBARRASSED
            lower.contains("thank") -> AliyaEmotion.FLUSTERED
            lower.contains("shut up") -> AliyaEmotion.POUTING
            lower.contains("sorry") -> AliyaEmotion.GENTLE
            lower.contains("help") || lower.contains("plan") -> AliyaEmotion.FOCUSED
            else -> AliyaEmotion.CURIOUS
        }
        input = ""
        messages.add(AliyaMessage(fromUser = true, text = text))
        loading = true
        setMood(quickReaction)
        scope.launch {
            val result = GeminiService.generateReply(
                apiKey = apiKey,
                model = model,
                contextSummary = contextSummary,
                history = messages.dropLast(1),
                userMessage = text
            )
            loading = false
            when (result) {
                is AliyaResult.Success -> {
                    messages.add(AliyaMessage(fromUser = false, text = result.text))
                    val replyMood = if (quickReaction == AliyaEmotion.FLUSTERED || quickReaction == AliyaEmotion.EMBARRASSED) {
                        quickReaction
                    } else AliyaEmotion.SMUG
                    setMood(replyMood)
                }
                is AliyaResult.Failure -> {
                    messages.add(AliyaMessage(fromUser = false, text = result.reason, isError = true))
                    setMood(AliyaEmotion.ANNOYED)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AliyaAvatar(
                        emotion = emotion,
                        accent = MaterialTheme.colorScheme.primary,
                        size = 44.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("ALIYA", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (apiKey.isBlank()) "Offline mode · add API key in Settings" else "Connected · $model",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = {
                    messages.clear()
                    messages.add(AliyaMessage(fromUser = false, text = "History cleared. Don't expect me to forget everything."))
                    emotion = AliyaEmotion.POUTING
                }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear conversation")
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { "${it.id}_${it.fromUser}_${it.text.hashCode()}" }) { msg ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            shape = RoundedCornerShape(FutureRadii.card),
                            color = when {
                                msg.isError -> MaterialTheme.colorScheme.errorContainer
                                msg.fromUser -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Text(
                                msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                                    msg.fromUser -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                if (loading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Aliya is thinking...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FutureTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = "Message Aliya",
                    placeholder = "Ask about today's plan...",
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = ::send,
                    shape = RoundedCornerShape(FutureRadii.control),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }
}
