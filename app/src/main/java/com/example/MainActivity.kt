package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.ThemeMode
import com.example.ui.ExpenseViewModel
import com.example.ui.WhereDidItGoApp
import com.example.ui.theme.WhereDidItGoTheme
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    private val viewModel: ExpenseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var showIntro by rememberSaveable { mutableStateOf(true) }
            val progress = remember { Animatable(0f) }
            val darkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(darkTheme, showIntro) {
                val darkBars = showIntro || darkTheme
                enableEdgeToEdge(
                    statusBarStyle = if (darkBars) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                    navigationBarStyle = if (darkBars) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                )
            }
            LaunchedEffect(Unit) {
                if (showIntro) {
                    progress.animateTo(0.64f, tween(200, easing = FastOutSlowInEasing))
                    snapshotFlow { uiState.isLoading }.first { !it }
                    progress.animateTo(1f, tween(160, easing = FastOutSlowInEasing))
                    showIntro = false
                }
            }
            WhereDidItGoTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize()) {
                    WhereDidItGoApp(viewModel = viewModel, uiState = uiState)
                    if (showIntro) LaunchIntro(progress.value)
                }
            }
        }
    }
}

private fun easedSegment(value: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(((value - start) / (end - start)).coerceIn(0f, 1f))

@Composable
private fun LaunchIntro(progress: Float) {
    val logoIn = easedSegment(progress, 0.04f, 0.34f)
    val exit = easedSegment(progress, 0.64f, 1f)
    val background = lerp(Color(0xFF252B91), MaterialTheme.colorScheme.background, exit)
    Box(
        modifier = Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - exit }
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_app_logo_vector),
            contentDescription = null,
            modifier = Modifier.size(96.dp).graphicsLayer {
                alpha = logoIn
                val scale = 0.91f + 0.09f * logoIn + 0.035f * exit
                scaleX = scale
                scaleY = scale
            }
        )
    }
}
