package com.example.conversordemoedaparaviagem

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.conversordemoedaparaviagem.data.AppDatabase
import com.example.conversordemoedaparaviagem.data.CotacaoApi
import com.example.conversordemoedaparaviagem.data.GastoEntity
import com.example.conversordemoedaparaviagem.data.MoedaEntity
import com.example.conversordemoedaparaviagem.data.ViagemComMoeda
import com.example.conversordemoedaparaviagem.ui.theme.AmbarMoeda
import com.example.conversordemoedaparaviagem.ui.theme.AzulProfundo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ViagemViewModel(app: Application, savedStateHandle: SavedStateHandle) : AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).dao()
    private val viagemId: Long = checkNotNull(savedStateHandle.get<Long>("viagemId"))

    val gastos: StateFlow<List<GastoEntity>> = dao.observarGastos(viagemId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val total: StateFlow<Double> = dao.observarTotalGastos(viagemId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    init {
        atualizarCotacao()
    }

    private fun atualizarCotacao() {
        viewModelScope.launch {
            val codigo = dao.moedaDaViagem(viagemId) ?: return@launch
            val cotacao = CotacaoApi.buscarCotacao(codigo) ?: return@launch
            dao.salvarMoeda(MoedaEntity(codigo, cotacao, System.currentTimeMillis()))
        }
    }
    val viagem: StateFlow<ViagemComMoeda?> = dao.observarViagem(viagemId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun adicionarGasto(descricao: String, valor: Double) {
        viewModelScope.launch {
            dao.inserirGasto(GastoEntity(viagemId = viagemId, descricao = descricao, valorMoeda = valor))
        }
    }

    fun excluirGasto(gasto: GastoEntity) {
        viewModelScope.launch { dao.excluirGasto(gasto) }
    }

}
@Composable
fun Viagem(
    modifier: Modifier = Modifier,
    onTelaInicial: () -> Unit, onConversor: () -> Unit,
    onAbrirViagem: () -> Unit,
    viewModel: ViagemViewModel = viewModel()
) {
    val gastos by viewModel.gastos.collectAsState()
    val total by viewModel.total.collectAsState()
    var mostrarDialogo by remember { mutableStateOf(false) }
    val viagem by viewModel.viagem.collectAsState()
    val moeda = viagem?.moedaCodigo ?: ""
    val cotacao = viagem?.cotacao ?: 0.0
    val totalReal = total * cotacao

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AzulProfundo)
                .padding(16.dp, 32.dp, 16.dp, 0.dp)
        ) {
            Text(
                text = "Gastos da Viagem".uppercase(),
                modifier = Modifier.align(Alignment.Center),
                textAlign = TextAlign.Center,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            IconButton(
                onClick = { onTelaInicial() },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = "Voltar",
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text("Total gasto em Real:")
            Text(formatarReal(totalReal),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary
            )
            if (moeda.isNotEmpty()) {
            Text("${formatarMoeda(total, moeda)}  •  cotação ${formatarReal(cotacao)}", fontSize = 12.sp)
        }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(gastos, key = { it.id }) { gasto ->
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp, 8.dp,8.dp,8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(gasto.descricao, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Column(

                        ) {
                            Text(formatarMoeda(gasto.valorMoeda, moeda))
                            Text(
                                "≈ ${formatarReal(gasto.valorMoeda * cotacao)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.excluirGasto(gasto) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Excluir gasto")
                        }
                    }
                }
            }
        }

        Button(
            onClick = {mostrarDialogo = true},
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
                Text("Adicionar gasto")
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
                IconButton(onClick = {onAbrirViagem()}) {
                    Icon(
                        imageVector = Icons.Filled.Luggage,
                        contentDescription = "Viagens",
                        tint = AmbarMoeda
                    )
                }

                IconButton(onClick = {onConversor()}) {
                    Icon(
                        imageVector = Icons.Filled.Calculate,
                        contentDescription = "Conversor",
                        tint = Color.White
                    )
                }
            }
        }
    }
    if (mostrarDialogo) {
        DialogAdicionarGasto(
            moeda = moeda,
            onDismiss = { mostrarDialogo = false },
            onConfirmar = { descricao, valor ->
                viewModel.adicionarGasto(descricao, valor)
                mostrarDialogo = false
            }
        )
    }
}
