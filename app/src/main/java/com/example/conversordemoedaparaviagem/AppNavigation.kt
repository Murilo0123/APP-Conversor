package com.example.conversordemoedaparaviagem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun AppNavigation(chatRepository: ChatRepository) {
    val navController = rememberNavController()


    NavHost(
        navController = navController,
        startDestination = "local"
    ) {
        composable("local") {
            Local(
                chatRepository = chatRepository,
                onAbrirViagem = { id -> navController.irParaViagem("viagem/$id") },
                onConversorUniversal = { navController.irPara("conversorUniversal") },
                onTelaInicial = { navController.popBackStack("local", inclusive = false) }
            )
        }

        composable(
            route = "viagem/{viagemId}",
            arguments = listOf(navArgument("viagemId") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("viagemId") ?: return@composable
            Viagem(
                onTelaInicial = { navController.popBackStack("local", inclusive = false) },
                onConversor = { navController.irParaViagem("conversor/$id") },
                onAbrirViagem = { navController.irParaViagem("viagem/$id") },
            )
        }

        composable(
            route = "conversor/{viagemId}",
            arguments = listOf(navArgument("viagemId") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("viagemId") ?: return@composable
            Conversor(
                onTelaInicial = { navController.popBackStack("local", inclusive = false) },
                onAbrirViagem = { navController.irParaViagem("viagem/$id") },
                onConversor = { navController.irParaViagem("conversor/$id") }
            )
        }

        composable("conversorUniversal") {
            ConversorUniversal(
                onTelaInicial = { navController.popBackStack("local", inclusive = false) },
                onConversorUniversal = { navController.irPara("conversorUniversal") }
            )
        }
    }
}
fun NavController.irPara(rota: String) = navigate(rota) {
    popUpTo("local") {saveState = true}
    launchSingleTop = true
    restoreState = true
}

fun NavController.irParaViagem(rota: String) = navigate(rota) {
    popUpTo("local")
    launchSingleTop = true
}
