package com.cinemahub.app.presentation.screens.player

interface PipHost {
    fun setPictureInPictureCallbacks(
        onPipRequested: (() -> Unit)?,
        onPipModeChanged: ((Boolean) -> Unit)?
    )

    fun enterVideoPictureInPicture()
}
