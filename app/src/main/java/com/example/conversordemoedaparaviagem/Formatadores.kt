package com.example.conversordemoedaparaviagem

import java.util.Locale

private val localePtBr: Locale = Locale.forLanguageTag("pt-BR")

fun formatarReal(valor: Double): String = "R$ " + "%,.2f".format(localePtBr, valor)
fun formatarMoeda(valor: Double, codigo: String): String = "$codigo " + "%,.2f".format(localePtBr, valor)

fun String.paraDoubleOuNull(): Double? = trim().replace(",", ".").toDoubleOrNull()