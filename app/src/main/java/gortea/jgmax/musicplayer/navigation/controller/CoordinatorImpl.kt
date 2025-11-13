package gortea.jgmax.musicplayer.navigation.controller

import androidx.navigation.NavController
import gortea.jgmax.musicplayer.R
import gortea.jgmax.musicplayer.navigation.NavStorage
import javax.inject.Inject

class CoordinatorImpl @Inject constructor(private val navStorage: NavStorage) : Coordinator {
    private val navController: NavController?
        get() = navStorage.navController

    override fun navigateToPlayer() {
        navController?.navigate(R.id.fragment_player)
    }

    override fun popBackStack() {
        navController?.popBackStack()
    }

    override fun navigateToPlaylist() {
        //todo implement playlist (future)
    }
}