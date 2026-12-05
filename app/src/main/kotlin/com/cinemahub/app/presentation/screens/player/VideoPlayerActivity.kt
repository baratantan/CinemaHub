package com.cinemahub.app.presentation.screens.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.ui.localization.AppLanguage
import com.cinemahub.app.ui.localization.CinemaHubLocalizedRoot
import com.cinemahub.app.ui.theme.CinemaHubTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class VideoPlayerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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