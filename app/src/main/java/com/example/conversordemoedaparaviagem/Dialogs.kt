package com.example.conversordemoedaparaviagem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DialogAdicionarGasto(
    moeda: String,
    onDismiss: () -> Unit,
    onConfirmar: (descricao: String, valor: Double) -> Unit
) {
    var descricao by remember { mutableStateOf("") }
    var valor by remember { mutableStateOf("") }
    val valorNumerico = valor.paraDoubleOuNull()
    val valido = descricao.isNotBlank() && valorNumerico != null && valorNumerico > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar gasto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = descricao, onValueChange = { descricao = it },
                    label = { Text("Descrição") }, singleLine = true
                )
                OutlinedTextField(
                    value = valor, onValueChange = { valor = it },
                    label = { Text("Valor ($moeda)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valido,
                onClick = { valorNumerico?.let { onConfirmar(descricao.trim(), it) } }
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun DialogAdicionarViagem(
    salvando: Boolean,
    erro: String?,
    onDismiss: () -> Unit,
    onConfirmar: (pais: String, moeda: String) -> Unit
) {
    var pais by remember { mutableStateOf("") }
    var moeda by remember { mutableStateOf("") }
    val valido = pais.isNotBlank() && moeda.length == 3 && !salvando

    AlertDialog(
        onDismissRequest = { if (!salvando) onDismiss() },
        title = { Text("Adicionar viagem") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pais, onValueChange = { pais = it },
                    label = { Text("País") }, singleLine = true
                )
                OutlinedTextField(
                    value = moeda, onValueChange = { moeda = it.uppercase().take(3) },
                    label = { Text("Moeda (ex.: USD)") }, singleLine = true
                )
                Text(
                    "A cotação é buscada automaticamente.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (erro != null) {
                    Text(erro, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valido, onClick = { onConfirmar(pais.trim(), moeda) }) {
                Text(if (salvando) "Buscando..." else "Salvar")
            }
        },
        dismissButton = { TextButton(enabled = !salvando, onClick = onDismiss) { Text("Cancelar") } }
    )
}