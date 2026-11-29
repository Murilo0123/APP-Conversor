package com.example.conversordemoedaparaviagem

import android.R
import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.conversordemoedaparaviagem.data.AppDatabase
import com.example.conversordemoedaparaviagem.data.CotacaoApi
import com.example.conversordemoedaparaviagem.data.MoedaEntity
import com.example.conversordemoedaparaviagem.data.ViagemComMoeda
import com.example.conversordemoedaparaviagem.ui.theme.AmbarMoeda
import com.example.conversordemoedaparaviagem.ui.theme.AzulProfundo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.collections.emptyList

class LocalViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).dao()

    val viagens: StateFlow<List<ViagemComMoeda>> = dao.observarViagens()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var salvando by mutableStateOf(false)
        private set
    var erro by mutableStateOf<String?>(null)
        private set

    fun limparErro() { erro = null }

    fun adicionarViagem(pais: String, codigo: String, aoSalvar: () -> Unit) {
        viewModelScope.launch {
            salvando = true
            erro = null
            // Tenta a API; se falhar, usa a cotação que já estiver salva (se a moeda já existir).
            val daApi = CotacaoApi.buscarCotacao(codigo)
                ?.let { MoedaEntity(codigo, it, System.currentTimeMillis()) }
            val moeda = daApi ?: dao.buscarMoeda(codigo)

            if (moeda == null) {
                erro = "Não consegui obter a cotação de $codigo. Confira o código da moeda e a conexão."
            } else {
                dao.criarViagem(pais, moeda)
                aoSalvar()
            }
            salvando = false
        }
    }

    fun excluirViagem(id: Long) {
        viewModelScope.launch { dao.excluirViagem(id) }
    }
}
@Composable
fun Local(
    modifier: Modifier = Modifier,
    onAbrirViagem: (Long) -> Unit,
    onConversorUniversal: () -> Unit,
    onTelaInicial: () -> Unit,
    chatRepository: ChatRepository,
    viewModel: LocalViewModel = viewModel()
) {
    val viagens by viewModel.viagens.collectAsState()
    var mostrarDialogo by remember { mutableStateOf(false) }
    var viagemParaExcluir by remember { mutableStateOf<ViagemComMoeda?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(color = AzulProfundo)
                    .padding(16.dp). padding(top = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Conversor de Viagem".uppercase(), fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(32.dp))

            Column(
                Modifier
                    .padding(start = 16.dp, end = 16.dp)
                    .weight(1f)
            ) {
                Text("Viagens:", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))

                if (viagens.isEmpty()) {
                    Text(
                        "Nenhuma viagem cadastrada ainda.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(viagens, key = { it.id }) { viagem ->
                            CartaoViagem(
                                viagem = viagem,
                                onAbrir = { onAbrirViagem(viagem.id) },
                                onExcluir = { viagemParaExcluir = viagem }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { viewModel.limparErro(); mostrarDialogo = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(shape = RoundedCornerShape(12.dp))
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Adicionar viagem"
                    )
                    Text("Adicionar viagem")
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .background(color = AzulProfundo)
                    .padding(16.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    IconButton(onClick = {onTelaInicial()}) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = "Home",
                            tint = AmbarMoeda
                        )
                    }

                    IconButton(onClick = {onConversorUniversal()}){
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = "Conversor",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        RoteiristaChatOverlay(
            repository = chatRepository,
            bottomBarHeight = 135.dp
        )
    }

    if (mostrarDialogo) {
        DialogAdicionarViagem(
            salvando = viewModel.salvando,
            erro = viewModel.erro,
            onDismiss = { mostrarDialogo = false },
            onConfirmar = { pais, moeda ->
                viewModel.adicionarViagem(pais, moeda) { mostrarDialogo = false }
            }
        )
    }

    viagemParaExcluir?.let { viagem ->
        AlertDialog(
            onDismissRequest = { viagemParaExcluir = null },
            title = { Text("Excluir viagem?") },
            text = { Text("A viagem para ${viagem.pais} e todos os gastos dela serão excluídos.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.excluirViagem(viagem.id)
                    viagemParaExcluir = null
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { viagemParaExcluir = null }) { Text("Cancelar") } }
        )
    }

}

@Composable
private fun CartaoViagem(viagem: ViagemComMoeda, onAbrir: () -> Unit, onExcluir: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onAbrir() }
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(viagem.moedaCodigo, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(viagem.pais.uppercase(), fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onExcluir) {
                Icon(Icons.Filled.Delete, contentDescription = "Excluir viagem")
            }
            IconButton(onClick = onAbrir) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Abrir viagem")
            }
        }
    }
}