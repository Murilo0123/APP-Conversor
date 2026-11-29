package com.example.conversordemoedaparaviagem

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Cores
private val BgDark = Color(0xFF0D1B22)
private val CardDark = Color(0xFF16303A)
private val CardDarker = Color(0xFF11252D)
private val Accent = Color(0xFF7FD3E6)
private val OnAccent = Color(0xFF062029)
private val TextPrimary = Color(0xFFE8F4F8)
private val TextSecondary = Color(0xFF9DB7C1)
enum class Role { USER, ASSISTANT }

data class ChatMessage(
    val id: Long = System.nanoTime(),
    val role: Role,
    val text: String,
    val isError: Boolean = false
)

data class ChatUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            role = Role.ASSISTANT,
            text = "Oi! Sou seu roteirista de viagens. Me diga o destino, quantos dias e " +
                    "seu orçamento que eu monto o roteiro. Posso considerar seus gastos do app também."
        )
    ),
    val isLoading: Boolean = false
)

// ViewModel
class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _state.value.isLoading) return

        _state.update {
            it.copy(messages = it.messages + ChatMessage(role = Role.USER, text = clean), isLoading = true)
        }

        viewModelScope.launch {
            // Histórico sem mensagens de erro
            val history = _state.value.messages.filterNot { it.isError }
            val result = runCatching { repository.send(history) }
            _state.update { s ->
                val reply = result.fold(
                    onSuccess = { ChatMessage(role = Role.ASSISTANT, text = it) },
//                    onFailure = {
//                        ChatMessage(
//                            role = Role.ASSISTANT,
//                            text = "Não consegui responder agora. Verifique sua conexão e tente de novo.",
//                            isError = true
//                        )
//                    }
                    onFailure = { e ->
                        android.util.Log.e("Roteirista", "Falha ao chamar o Gemini", e)
                        val causas = generateSequence<Throwable>(e) { it.cause }
                            .joinToString("\n↳ ") { "${it.javaClass.simpleName}: ${it.message?.take(200)}" }
                        ChatMessage(
                            role = Role.ASSISTANT,
                            text = "Erro:\n$causas",   // temporário
                            isError = true
                        )
                    }
                )
                s.copy(messages = s.messages + reply, isLoading = false)
            }
        }
    }

    fun clear() = _state.update { ChatUiState() }

    class Factory(private val repository: ChatRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ChatViewModel(repository) as T
    }
}

/**
  Coloca esse composable em cima da tela (dentro de um Box com fillMaxSize).
  [bottomBarHeight] é a altura da barra inferior, tem que ajustar pra não ficar sobrepondo e trocar a cor tambem.
 */

@Composable
fun RoteiristaChatOverlay(
    repository: ChatRepository,
    modifier: Modifier = Modifier,
    bottomBarHeight: androidx.compose.ui.unit.Dp = 64.dp
) {
    val vm: ChatViewModel = viewModel(factory = ChatViewModel.Factory(repository))
    val state by vm.state.collectAsState()
    var open by rememberSaveable { mutableStateOf(false) }

    // Altura real do teclado (0.dp quando fechado)
    val density = LocalDensity.current
    val imeHeight = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val imeOpen = imeHeight > 0.dp

    // Margem de baixo: grande com teclado fechado, mínima com ele aberto
    val popupBottom by animateDpAsState(
        targetValue = if (imeOpen) 8.dp else bottomBarHeight + 80.dp,
        label = "popupBottom"
    )

    Box(
        modifier
            .fillMaxSize()
            .imePadding()   // o Box termina exatamente no topo do teclado
    ) {
        AnimatedVisibility(
            visible = open,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 16.dp, end = 16.dp, bottom = popupBottom, top = 8.dp),
            enter = fadeIn() + scaleIn(transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.9f, 1f)),
            exit = fadeOut() + scaleOut(transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.9f, 1f))
        ) {
            ChatPopup(
                state = state,
                imeOpen = imeOpen,
                onSend = vm::send,
                onClear = vm::clear,
                onClose = { open = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(if (imeOpen) 1f else 0.80f)
            )
        }

        if (!imeOpen) {
            FloatingActionButton(
                onClick = { open = !open },
                containerColor = Accent,
                contentColor = OnAccent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = bottomBarHeight + 12.dp)
            ) {
                Icon(
                    imageVector = if (open) Icons.Filled.Close else Icons.Filled.Chat,
                    contentDescription = if (open) "Fechar roteirista" else "Abrir roteirista de viagens"
                )
            }
        }
    }
}

// ───────────────────────── Pop-up ─────────────────────────
@Composable
private fun ChatPopup(
    state: ChatUiState,
    imeOpen: Boolean,          // NOVO
    onSend: (String) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var input by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.messages.size, state.isLoading, imeOpen) {
        val last = state.messages.size + if (state.isLoading) 1 else 0
        if (last > 0) listState.animateScrollToItem(last - 1)
    }

    Column(
        modifier
            .shadow(16.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(BgDark)
    ) {
        // Cabeçalho
        Row(
            Modifier
                .fillMaxWidth()
                .background(CardDark)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Chat, contentDescription = null, tint = Accent)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Roteirista de Viagens", color = TextPrimary, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text("Roteiros sob medida", color = TextSecondary, fontSize = 12.sp)
            }
            TextButton(onClick = onClear) { Text("Limpar", color = Accent, fontSize = 13.sp) }

        }

        // Mensagens
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.messages, key = { it.id }) { MessageBubble(it) }
            if (state.isLoading) item { TypingIndicator() }
        }

        // Sugestões rápidas (só no começo da conversa)
        if (state.messages.size <= 1 && !imeOpen) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    listOf(
                        "Roteiro de 3 dias no Rio",
                        "Viagem barata na Europa",
                        "Fim de semana em Gramado"
                    )
                ) { s ->
                    AssistChip(
                        onClick = { onSend(s) },
                        label = { Text(s, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = CardDark,
                            labelColor = Accent
                        ),
                        border = null,
                        shape = RoundedCornerShape(50)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Campo de texto
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Para onde vamos?", color = TextSecondary) },
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = CardDark,
                    unfocusedContainerColor = CardDark,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Accent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    onSend(input); input = ""
                })
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = { onSend(input); input = "" },
                enabled = input.isNotBlank() && !state.isLoading,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Accent,
                    contentColor = OnAccent,
                    disabledContainerColor = CardDark,
                    disabledContentColor = TextSecondary
                )
            ) { Icon(Icons.Filled.Send, contentDescription = "Enviar") }
        }
    }
}

// ───────────────────────── Balões ─────────────────────────
@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == Role.USER
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp, topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(
                    when {
                        isUser -> Accent
                        msg.isError -> Color(0xFF3A1F24)
                        else -> CardDark
                    }
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                msg.text,
                color = if (isUser) OnAccent else TextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun TypingIndicator() {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CardDarker)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        repeat(3) { i ->
            val a by transition.animateFloat(
                initialValue = 0.25f, targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(600, delayMillis = i * 150), RepeatMode.Reverse
                ), label = "dot$i"
            )
            Box(
                Modifier
                    .size(7.dp)
                    .alpha(a)
                    .background(Accent, CircleShape)
            )
        }
    }
}