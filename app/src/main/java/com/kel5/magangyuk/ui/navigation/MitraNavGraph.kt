package com.kel5.magangyuk.ui.navigation

import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.ui.mitra.beranda.BerandaMitraScreen
import com.kel5.magangyuk.ui.mitra.beranda.BerandaMitraViewModel
import com.kel5.magangyuk.ui.mitra.beranda.BerandaMitraViewModelFactory
import com.kel5.magangyuk.ui.mitra.lowongan.FormLowonganScreen
import com.kel5.magangyuk.ui.mitra.lowongan.FormLowonganViewModel
import com.kel5.magangyuk.ui.mitra.lowongan.FormLowonganViewModelFactory
import com.kel5.magangyuk.ui.mitra.lowongan.LowonganMitraScreen
import com.kel5.magangyuk.ui.mitra.lowongan.LowonganMitraViewModel
import com.kel5.magangyuk.ui.mitra.lowongan.LowonganMitraViewModelFactory
import com.kel5.magangyuk.ui.mitra.lowongan.LowonganRoutes
import com.kel5.magangyuk.ui.mitra.pelamar.PelamarScreen
import com.kel5.magangyuk.ui.mitra.pelamar.DetailPelamarScreen
import com.kel5.magangyuk.ui.mitra.pelamar.PelamarRoutes
import com.kel5.magangyuk.ui.mitra.magang.MagangMitraScreen
import com.kel5.magangyuk.ui.mitra.magang.MagangMitraViewModel
import com.kel5.magangyuk.ui.mitra.magang.MagangMitraViewModelFactory
import com.kel5.magangyuk.ui.mitra.magang.DetailMagangScreen
import com.kel5.magangyuk.ui.mitra.magang.MagangRoutes

fun NavGraphBuilder.mitraGraph(navController: NavController) {
    composable(Routes.Mitra.BERANDA) {
        val app = LocalContext.current.applicationContext as MagangYukApp
        val viewModel: BerandaMitraViewModel = viewModel(factory = BerandaMitraViewModelFactory(app))
        BerandaMitraScreen(
            viewModel = viewModel,
            // "Lihat semua" pindah ke tab Pelamar / Magang.
            // launchSingleTop mencegah layar yang sama menumpuk kalau diketuk berkali-kali.
            onLihatSemuaPelamar = {
                navController.navigate(Routes.Mitra.PELAMAR) { launchSingleTop = true }
            },
            onLihatSemuaMagang = {
                navController.navigate(Routes.Mitra.MAGANG) { launchSingleTop = true }
            }
        )
    }

    composable(Routes.Mitra.LOWONGAN) {
        val app = LocalContext.current.applicationContext as MagangYukApp
        val viewModel: LowonganMitraViewModel = viewModel(factory = LowonganMitraViewModelFactory(app))
        LowonganMitraScreen(
            viewModel = viewModel,
            onTambahClick = { navController.navigate(LowonganRoutes.form(0L)) },
            onSuntingClick = { id -> navController.navigate(LowonganRoutes.form(id)) }
        )
    }

    composable(
        route = LowonganRoutes.FORM,
        arguments = listOf(navArgument("id") { type = NavType.LongType })
    ) { entry ->
        val app = LocalContext.current.applicationContext as MagangYukApp
        val id = entry.arguments?.getLong("id") ?: 0L
        val viewModel: FormLowonganViewModel = viewModel(factory = FormLowonganViewModelFactory(app, id))
        FormLowonganScreen(
            viewModel = viewModel,
            onBack = { navController.popBackStack() },
            onSelesai = { navController.popBackStack() }
        )
    }

    composable(Routes.Mitra.PELAMAR) {
        PelamarScreen(onDetail = { id -> navController.navigate(PelamarRoutes.detail(id)) })
    }

    composable(
        route = PelamarRoutes.DETAIL,
        arguments = listOf(navArgument("id") { type = NavType.LongType })
    ) { entry ->
        val id = entry.arguments?.getLong("id") ?: 0L
        DetailPelamarScreen(
            lamaranId = id,
            onBack = { navController.popBackStack() }
        )
    }
    composable(Routes.Mitra.MAGANG) {
        val app = LocalContext.current.applicationContext as MagangYukApp
        val viewModel: MagangMitraViewModel = viewModel(factory = MagangMitraViewModelFactory(app))
        MagangMitraScreen(
            viewModel = viewModel,
            onDetail = { id -> navController.navigate(MagangRoutes.detail(id)) }
        )
    }

    composable(
        route = MagangRoutes.DETAIL,
        arguments = listOf(navArgument("id") { type = NavType.LongType })
    ) { entry ->
        val id = entry.arguments?.getLong("id") ?: 0L
        DetailMagangScreen(
            magangId = id,
            onBack = { navController.popBackStack() }
        )
    }
}