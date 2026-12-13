package com.kel5.magangyuk.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kel5.magangyuk.ui.dosen.beranda.BerandaDosenRoute
import com.kel5.magangyuk.ui.dosen.bimbingan.BimbinganRoute
import com.kel5.magangyuk.ui.dosen.penilaian.DetailPenilaianRoute
import com.kel5.magangyuk.ui.dosen.penilaian.DosenPenilaianRoutes
import com.kel5.magangyuk.ui.dosen.penilaian.PenilaianRoute

fun NavGraphBuilder.dosenGraph(navController: NavController) {
    composable(Routes.Dosen.BERANDA) {
        BerandaDosenRoute(
            onDetail = { id -> navController.navigate(DosenPenilaianRoutes.detail(id)) },
            // "Lihat Semua" pindah ke tab Bimbingan (navigateToTab ada di RoleScaffold.kt, satu package)
            onLihatSemua = { navController.navigateToTab(Routes.Dosen.BIMBINGAN) }
        )
    }
    composable(Routes.Dosen.BIMBINGAN) { BimbinganRoute() }
    composable(Routes.Dosen.PENILAIAN) {
        PenilaianRoute(
            onDetail = { id -> navController.navigate(DosenPenilaianRoutes.detail(id)) },
            // "Beri Nilai" di kartu: buka detail dengan form nilai langsung terbuka
            onBeriNilai = { id -> navController.navigate(DosenPenilaianRoutes.detail(id, bukaFormNilai = true)) }
        )
    }
    composable(
        route = DosenPenilaianRoutes.DETAIL,
        arguments = listOf(
            navArgument(DosenPenilaianRoutes.ARG_MAGANG_ID) { type = NavType.LongType },
            navArgument(DosenPenilaianRoutes.ARG_BUKA_FORM) {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    ) { entry ->
        val magangId = entry.arguments?.getLong(DosenPenilaianRoutes.ARG_MAGANG_ID) ?: return@composable
        val bukaForm = entry.arguments?.getBoolean(DosenPenilaianRoutes.ARG_BUKA_FORM) ?: false
        DetailPenilaianRoute(
            magangId = magangId,
            bukaFormNilai = bukaForm,
            onBack = { navController.popBackStack() }
        )
    }
}