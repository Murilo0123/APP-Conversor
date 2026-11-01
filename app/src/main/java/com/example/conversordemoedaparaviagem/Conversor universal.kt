package com.example.conversordemoedaparaviagem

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.conversordemoedaparaviagem.data.AppDatabase
import com.example.conversordemoedaparaviagem.data.MoedaEntity
import com.example.conversordemoedaparaviagem.ui.theme.AmbarMoeda
import com.example.conversordemoedaparaviagem.ui.theme.AzulProfundo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class ConversorUniversalViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).dao()

    var valorUniversal by mutableStateOf("")
        private set

    fun onValorChange(novo: String) {
        valorUniversal = novo
    }

    val moedas: StateFlow<List<MoedaEntity>> = dao.observarMoedas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val codigoSelecionado = MutableStateFlow<String?>(null)

    val moedaSelecionada: StateFlow<MoedaEntity?> =
        combine(moedas, codigoSelecionado) { lista, codigo ->
            lista.firstOrNull { it.codigo == codigo } ?: lista.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selecionarMoeda(codigo: String) {
        codigoSelecionado.value = codigo
    }
}
@Composable
fun ConversorUniversal(modifier: Modifier = Modifier, onTelaInicial: () -> Unit, onConversorUniversal: () -> Unit, viewModel: ConversorUniversalViewModel = viewModel()){
    val valorUniversal = viewModel.valorUniversal
    val moedas by viewModel.moedas.collectAsState()
    val moedaSelecionada by viewModel.moedaSelecionada.collectAsState()

    val cotacao = moedaSelecionada?.cotacao
    val resultado = valorUniversal.paraDoubleOuNull()?.let { digitado -> cotacao?.let { digitado * it } }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = AzulProfundo)
                .padding(16.dp). padding(top = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Conversor Universal".uppercase(),
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .padding(vertical = 100.dp, horizontal = 16.dp)
                .weight(1f)
                .background(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp)
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Moeda:")
            if (moedas.isEmpty()) {
                Text(
                    "Nenhuma moeda cadastrada.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(moedas, key = { it.codigo }) { moeda ->
                        val selecionada = moeda.codigo == moedaSelecionada?.codigo
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.selecionarMoeda(moeda.codigo) }
                                .background(
                                    color = if (selecionada) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selecionada) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                moeda.codigo,
                                color = if (selecionada) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Valor:")
            TextField(
                value = valorUniversal,
                onValueChange = { viewModel.onValorChange(it) },
                placeholder = { Text("Digite o valor") },
                shape = RoundedCornerShape(12.dp)
            )
            Text(
                text = if (cotacao != null) {
                    "Cotação: ≈ ${formatarReal(cotacao)}"
                } else {
                    "Cotação indisponível"
                },
                fontSize = 12.sp
            )
            Spacer(Modifier.height(16.dp))
            Text("Valor convertido:")
            Text(
                text = formatarReal(resultado ?: 0.0),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary
            )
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
                        tint = Color.White
                    )
                }

                IconButton(onClick = {onConversorUniversal()}){
                    Icon(
                        imageVector = Icons.Filled.Calculate,
                        contentDescription = "Conversor",
                        tint = AmbarMoeda
                    )
                }
            }
        }
    }
}