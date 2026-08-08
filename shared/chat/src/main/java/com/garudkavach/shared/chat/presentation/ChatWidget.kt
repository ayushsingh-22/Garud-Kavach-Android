package com.garudkavach.shared.chat.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.network.model.ChatAction
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Floating chatbot entry point, meant to be passed as a scaffold's `floatingActionButton` slot
 * on every role shell. [onNavigateToBooking], when supplied, lets the "Start a new booking"
 * quick-reply chip jump straight to the host's booking flow instead of just chatting about it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatFab(modifier: Modifier = Modifier, onNavigateToBooking: (() -> Unit)? = null) {
    var open by remember { mutableStateOf(false) }
    val pulse by rememberInfiniteTransition(label = "fabPulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "fabPulse",
    )

    FloatingActionButton(
        onClick = { open = true },
        modifier = modifier.scale(if (open) 1f else pulse),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = "Open assistant")
    }

    if (open) {
        ChatSheet(onDismiss = { open = false }, onNavigateToBooking = onNavigateToBooking)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatSheet(
    onDismiss: () -> Unit,
    onNavigateToBooking: (() -> Unit)?,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var showNewChatConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.messages.size, state.sending) {
        val target = state.messages.size - 1 + if (state.sending) 1 else 0
        if (target >= 0) listState.animateScrollToItem(target)
    }

    if (showNewChatConfirm) {
        AlertDialog(
            onDismissRequest = { showNewChatConfirm = false },
            title = { Text("Start a new chat?") },
            text = { Text("This will clear your current conversation with the assistant.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.startNewChat()
                    showNewChatConfirm = false
                }) { Text("Start new chat") }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatConfirm = false }) { Text("Cancel") }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().height(560.dp).imePadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
            ChatHeader(hasMessages = state.messages.isNotEmpty(), onNewChat = { showNewChatConfirm = true })

            LazyColumn(
                Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.messages.isEmpty()) {
                    item {
                        Text(
                            "Hi! How can I help you today?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.messages, key = { it.id }) { message ->
                    var visible by remember(message.id) { mutableStateOf(false) }
                    LaunchedEffect(message.id) { visible = true }
                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 },
                    ) {
                        ChatBubble(
                            message,
                            onActionClick = { action ->
                                if (action.type == "book_service" && onNavigateToBooking != null) {
                                    onNavigateToBooking()
                                    onDismiss()
                                } else {
                                    viewModel.send(quickReplyText(action))
                                }
                            },
                        )
                    }
                }
                if (state.sending) {
                    item { TypingIndicator() }
                }
                state.error?.let { message ->
                    item {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(
                                message,
                                Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.input,
                    onValueChange = viewModel::updateInput,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask me anything…") },
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true,
                )
                Spacer(Modifier.width(8.dp))
                val sendScale by animateFloatAsState(if (state.canSend) 1f else 0.9f, label = "sendScale")
                FilledIconButton(
                    onClick = { viewModel.send() },
                    enabled = state.canSend,
                    modifier = Modifier.scale(sendScale),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
private fun ChatHeader(hasMessages: Boolean, onNewChat: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        AvatarBadge(
            icon = Icons.Filled.AutoAwesome,
            background = MaterialTheme.colorScheme.primaryContainer,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            size = 44.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Garud Kavach Assistant", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(7.dp).background(StatusOnDuty, CircleShape))
                Text("Online now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = { if (hasMessages) onNewChat() }, enabled = hasMessages) {
            Icon(Icons.Filled.AddComment, contentDescription = "Start new chat")
        }
    }
}

@Composable
private fun AvatarBadge(icon: ImageVector, background: Color, tint: Color, size: Dp = 30.dp) {
    Surface(shape = CircleShape, color = background) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage, onActionClick: (ChatAction) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
        if (!message.fromUser) {
            AvatarBadge(Icons.Filled.AutoAwesome, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(8.dp))
        }
        Column(horizontalAlignment = if (message.fromUser) Alignment.End else Alignment.Start) {
            val bubbleShape = if (message.fromUser) {
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
            } else {
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
            }
            Surface(
                shape = bubbleShape,
                color = if (message.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    formatChatText(message.text),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    color = if (message.fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (message.actions.isNotEmpty()) {
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.actions.forEach { action ->
                        AssistChip(
                            onClick = { onActionClick(action) },
                            label = { Text(actionLabel(action), style = MaterialTheme.typography.labelMedium) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        )
                    }
                }
            }
            if (message.timestamp > 0) {
                Text(
                    formatTimestamp(message.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp),
                )
            }
        }
        if (message.fromUser) {
            Spacer(Modifier.width(8.dp))
            AvatarBadge(Icons.Filled.Person, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun TypingIndicator() {
    Row(verticalAlignment = Alignment.Bottom) {
        AvatarBadge(Icons.Filled.AutoAwesome, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { index ->
                    val offsetY by rememberInfiniteTransition(label = "dot$index").animateFloat(
                        initialValue = 0f,
                        targetValue = -6f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(300, delayMillis = index * 120, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "dotOffset$index",
                    )
                    Box(
                        Modifier
                            .size(7.dp)
                            .offset(y = offsetY.dp)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                    )
                }
            }
        }
    }
}

private fun actionLabel(action: ChatAction): String = when (action.type) {
    "book_service" -> "Start a new booking"
    "contact_request" -> "Request a callback"
    else -> action.type
}

private fun quickReplyText(action: ChatAction): String = when (action.type) {
    "book_service" -> "Yes, I'd like to start a new booking."
    "contact_request" -> "Please have someone contact me."
    else -> actionLabel(action)
}

private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")

private fun formatTimestamp(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(timeFormatter)

private val bulletLinePrefix = Regex("^\\s*[-*]\\s+")
private val inlineToken = Regex("\\*\\*(.+?)\\*\\*|`(.+?)`|\\*(.+?)\\*")

/**
 * The chat backend replies with lightweight markdown (bold, italics, inline code, bullet
 * lists) but the widget only ever rendered the raw string, so `**like this**` showed up
 * literally. This renders the common subset directly to an [AnnotatedString] instead of
 * pulling in a full markdown dependency for a floating widget.
 */
private fun formatChatText(raw: String): AnnotatedString = buildAnnotatedString {
    val lines = raw.split("\n")
    lines.forEachIndexed { index, rawLine ->
        appendFormattedLine(bulletLinePrefix.replace(rawLine, "• "))
        if (index != lines.lastIndex) append("\n")
    }
}

private fun AnnotatedString.Builder.appendFormattedLine(line: String) {
    var lastIndex = 0
    for (match in inlineToken.findAll(line)) {
        if (match.range.first > lastIndex) append(line.substring(lastIndex, match.range.first))
        val bold = match.groups[1]
        val code = match.groups[2]
        val italic = match.groups[3]
        when {
            bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold.value) }
            code != null -> withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, background = Color.Black.copy(alpha = 0.08f)),
            ) { append(code.value) }
            italic != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(italic.value) }
        }
        lastIndex = match.range.last + 1
    }
    if (lastIndex < line.length) append(line.substring(lastIndex))
}
