package com.cinemahub.app

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.presentation.navigation.CinemaHubApp
import com.cinemahub.app.presentation.screens.CinemaHubSplashScreen
import com.cinemahub.app.presentation.screens.player.PipHost
import com.cinemahub.app.security.AppIntegrityGuard
import com.cinemahub.app.ui.localization.AppLanguage
import com.cinemahub.app.ui.localization.CinemaHubLocalizedRoot
import com.cinemahub.app.ui.theme.CinemaHubTheme
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

@AndroidEntryPoint
class MainActivity : ComponentActivity(), PipHost {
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
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        if (AppIntegrityGuard.evaluate(this).shouldBlockExecution) {
            finishAffinity()
            return
        }
        setContent {
            val languageCode by CinemaHubPreferences.observeAppLanguage(this)
                .collectAsState(initial = CinemaHubPreferences.cachedLanguageCode)
            CinemaHubTheme {
                CinemaHubLocalizedRoot(language = AppLanguage.fromCode(languageCode)) {
                    val systemUiController = rememberSystemUiController()
                    SideEffect {
                        systemUiController.setStatusBarColor(color = Color.Transparent, darkIcons = false)
                        systemUiController.setNavigationBarColor(color = Color.Transparent, darkIcons = false)
                    }
                    var showBrandSplash by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        delay(700L)
                        showBrandSplash = false
                    }
                    Surface(modifier = Modifier.background(Color(0xFF07080D))) {
                        Box(Modifier.fillMaxSize()) {
                            CinemaHubApp()
                            CinemaHubSplashScreen(
                                visible = showBrandSplash,
                                onFinished = { showBrandSplash = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
