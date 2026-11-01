package com.example.conversordemoedaparaviagem.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "moedas")
data class MoedaEntity(
    @PrimaryKey val codigo: String,
    val cotacao: Double,
    val atualizadaEm: Long = 0L
)

@Entity(
    tableName = "viagens",
    foreignKeys = [ForeignKey(MoedaEntity::class, ["codigo"], ["moedaCodigo"])],
    indices = [Index("moedaCodigo")]
)
data class ViagemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pais: String,
    val moedaCodigo: String
)

@Entity(
    tableName = "gastos",
    foreignKeys = [ForeignKey(ViagemEntity::class, ["id"], ["viagemId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("viagemId")]
)
data class GastoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val viagemId: Long,
    val descricao: String,
    val valorMoeda: Double,
)

data class ViagemComMoeda(
    val id: Long,
    val pais: String,
    val moedaCodigo: String,
    val cotacao: Double
)
