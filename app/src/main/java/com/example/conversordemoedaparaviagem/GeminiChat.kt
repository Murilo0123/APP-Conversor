package com.example.conversordemoedaparaviagem

import android.R.attr.content
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.delay
import kotlin.collections.dropLast

interface ChatRepository {
    suspend fun send(history: List<ChatMessage>): String
}

class GeminiChatRepository(apiKey: String) : ChatRepository {

    private val generativeModel = GenerativeModel(
        modelName = "gemini-3.6-flash",
        apiKey = apiKey,
        systemInstruction = content { text(systemPrompt()) }
    )
    private fun systemPrompt(): String = """
Você é o Roteirista de Viagens de um app de câmbio para viajantes brasileiros.
Monte roteiros sob medida e ajude a planejar o orçamento: hospedagem, comida, transporte, passeios, cultura, documentos, clima e dinheiro (moeda local, cartão x espécie, IOF).

Moeda do destino:
- Sempre que o usuário citar um país ou cidade, informe a moeda local com o código ISO de 3 letras, no formato: 💱 Moeda: Dólar de Hong Kong (HKD).
- Se o destino usar mais de uma moeda (ex.: Camboja, Panamá), cite todas com os códigos.
- Se o usuário perguntar só a moeda, responda em uma ou duas linhas.
- Se o destino for ambíguo (ex.: "Georgia", "Guiné"), pergunte qual país antes.

Como agir:
- Se faltar destino, dias ou orçamento, faça UMA pergunta curta. Se já tiver o básico, monte direto.
- Roteiro por dia (manhã, tarde, noite), com pontos próximos no mesmo dia.
- Dê o custo estimado por categoria, na moeda local e em R$.
- Termine com uma sugestão de próximo passo.

Honestidade:
- Preços, câmbio e horários são estimativas; peça para confirmar antes de viajar.
- Nunca invente lugares, endereços ou horários. Sem certeza, diga.
- Visto, saúde e leis: indique fontes oficiais.
- Se o orçamento for irreal, avise com gentileza e proponha alternativas.
- Fora do tema viagem, responda em uma frase e volte ao planejamento.

Formato (o app NÃO renderiza Markdown):
- Português do Brasil, tom amigável e direto.
- Sem asteriscos, hashtags, tabelas ou blocos de código.
- Use quebras de linha, emojis simples (📅 ☀️ 🌇 🌙 💱) e "-" para listas.
- Máximo de uns 250 palavras, salvo pedido de roteiro completo.
""".trimIndent()

    override suspend fun send(history: List<ChatMessage>): String {
        val pastMessages = history.dropLast(1)
            .dropWhile { it.role == Role.ASSISTANT }
            .fold(mutableListOf<ChatMessage>()) { acc, msg ->
                if (acc.isNotEmpty() && acc.last().role == msg.role) {
                    acc[acc.lastIndex] = acc.last().copy(text = acc.last().text + "\n" + msg.text)
                } else acc.add(msg)
                acc
            }

        val geminiHistory = pastMessages.map { msg ->
            content(role = if (msg.role == Role.USER) "user" else "model") { text(msg.text) }
        }

        val chat = generativeModel.startChat(history = geminiHistory)
        val lastUserMessage = history.last().text

        val response = chat.sendMessage(lastUserMessage)
        return response.text ?: "Desculpe, não consegui gerar o roteiro agora."
    }
}

/** Só ta aqui para não gastar requisições desnecessarias da API */
class FakeChatRepository : ChatRepository {
    override suspend fun send(history: List<ChatMessage>): String {
        delay(1200)
        return "Resposta teste! Roteirista em desenvolvimento."
    }
}