package com.cinemahub.app.presentation.screens.player

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.ui.localization.AppLanguage
import com.cinemahub.app.ui.localization.CinemaHubLocalizedRoot
import com.cinemahub.app.ui.theme.CinemaHubTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class VideoPlayerActivity : ComponentActivity(), PipHost {
    private var onPipRequested: (() -> Unit)? = null
    private var onPipModeChanged: ((Boolean) -> Unit)? = null

    override fun setPictureInPictureCallbacks(
        onPipRequested: (() -> Unit)?,
        onPipModeChanged: ((Boolean) -> Unit)?
    ) {
        this.onPipRequested = onPipRequested
        this.onPipModeChanged = onPipModeChanged
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun enterVideoPictureInPicture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        enterPictureInPictureMode(params)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        onPipRequested?.invoke()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        onPipModeChanged?.invoke(isInPictureInPictureMode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        val videoUrl = intent.getStringExtra("video_url") ?: ""
        val movieTitle = intent.getStringExtra("movie_title") ?: ""

        setContent {
            val languageCode by CinemaHubPreferences.observeAppLanguage(this)
                .collectAsState(initial = CinemaHubPreferences.cachedLanguageCode)
            CinemaHubTheme {
                CinemaHubLocalizedRoot(language = AppLanguage.fromCode(languageCode)) {
                    VideoPlayerScreen(
                        videoUrl = videoUrl,
                        movieTitle = movieTitle,
                        onBackClick = { finish() }
                    )
                }
            }
        }
    }
}