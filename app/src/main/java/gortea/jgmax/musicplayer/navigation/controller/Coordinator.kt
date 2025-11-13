package gortea.jgmax.musicplayer.navigation.controller

interface Coordinator {
    fun navigateToPlayer()
    fun popBackStack()
    fun navigateToPlaylist()
}