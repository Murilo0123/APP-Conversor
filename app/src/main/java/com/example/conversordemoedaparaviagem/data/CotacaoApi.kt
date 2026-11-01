package com.example.conversordemoedaparaviagem.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object CotacaoApi {

    suspend fun buscarCotacao(codigo: String): Double? = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://economia.awesomeapi.com.br/json/last/$codigo-BRL")
            val conexao = url.openConnection() as HttpURLConnection
            try {
                conexao.connectTimeout = 8_000
                conexao.readTimeout = 8_000
                val texto = conexao.inputStream.bufferedReader().use { it.readText() }
                // Resposta: {"USDBRL": {"code":"USD", ..., "bid":"5.07", ...}}
                JSONObject(texto)
                    .getJSONObject("${codigo}BRL")
                    .getString("bid")
                    .toDouble()
            } finally {
                conexao.disconnect()
            }
        } catch (e: Exception) {
            Log.w("CotacaoApi", "Falha ao buscar cotação de $codigo", e)
            null
        }
    }
}