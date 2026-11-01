package com.example.conversordemoedaparaviagem.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // ---------- Moedas ----------
    @Query("SELECT * FROM moedas ORDER BY codigo")
    fun observarMoedas(): Flow<List<MoedaEntity>>
    @Upsert
    suspend fun salvarMoeda(moeda: MoedaEntity)

    @Query("SELECT * FROM moedas WHERE codigo = :codigo")
    suspend fun buscarMoeda(codigo: String): MoedaEntity?

    // ---------- Viagens ----------
    // plural: lista, usada na tela Local
    @Query(
        "SELECT v.id AS id, v.pais AS pais, v.moedaCodigo AS moedaCodigo, m.cotacao AS cotacao " +
                "FROM viagens v INNER JOIN moedas m ON m.codigo = v.moedaCodigo " +
                "ORDER BY v.id DESC"
    )
    fun observarViagens(): Flow<List<ViagemComMoeda>>

    // singular: uma viagem só, usada na tela Viagem
    @Query(
        "SELECT v.id AS id, v.pais AS pais, v.moedaCodigo AS moedaCodigo, m.cotacao AS cotacao " +
                "FROM viagens v INNER JOIN moedas m ON m.codigo = v.moedaCodigo " +
                "WHERE v.id = :viagemId"
    )
    fun observarViagem(viagemId: Long): Flow<ViagemComMoeda?>

    @Query("SELECT moedaCodigo FROM viagens WHERE id = :viagemId")
    suspend fun moedaDaViagem(viagemId: Long): String?

    @Insert
    suspend fun inserirViagem(viagem: ViagemEntity): Long

    @Query("DELETE FROM viagens WHERE id = :viagemId")
    suspend fun excluirViagem(viagemId: Long)

    @Transaction
    suspend fun criarViagem(pais: String, moeda: MoedaEntity) {
        salvarMoeda(moeda)
        inserirViagem(ViagemEntity(pais = pais, moedaCodigo = moeda.codigo))
    }

    // ---------- Gastos ----------
    @Query("SELECT * FROM gastos WHERE viagemId = :viagemId ORDER BY id DESC")
    fun observarGastos(viagemId: Long): Flow<List<GastoEntity>>

    @Query("SELECT COALESCE(SUM(valorMoeda), 0.0) FROM gastos WHERE viagemId = :viagemId")
    fun observarTotalGastos(viagemId: Long): Flow<Double>

    @Insert
    suspend fun inserirGasto(gasto: GastoEntity)

    @Delete
    suspend fun excluirGasto(gasto: GastoEntity)
}