package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.ThemeMode
import com.example.ui.ExpenseViewModel
import com.example.ui.WhereDidItGoApp
import com.example.ui.theme.WhereDidItGoTheme
import kotlinx.coroutines.delay

private enum class LaunchPhase { BEFORE_LOGO, LOGO, TRANSACTIONS, OPEN }

class MainActivity : ComponentActivity() {
    private val viewModel: ExpenseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var launchPhase by rememberSaveable { mutableStateOf(LaunchPhase.BEFORE_LOGO) }
            val darkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(darkTheme, launchPhase) {
                val splashCover = launchPhase == LaunchPhase.BEFORE_LOGO || launchPhase == LaunchPhase.LOGO
                val darkBars = splashCover || darkTheme
                enableEdgeToEdge(
                    statusBarStyle = if (darkBars) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                    navigationBarStyle = if (darkBars) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                )
            }
            LaunchedEffect(launchPhase) {
                when (launchPhase) {
                    LaunchPhase.BEFORE_LOGO -> { delay(500); launchPhase = LaunchPhase.LOGO }
                    LaunchPhase.LOGO -> { delay(450); launchPhase = LaunchPhase.TRANSACTIONS }
                    LaunchPhase.TRANSACTIONS -> { delay(1500); launchPhase = LaunchPhase.OPEN }
                    LaunchPhase.OPEN -> Unit
                }
            }
            WhereDidItGoTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize()) {
                    WhereDidItGoApp(viewModel = viewModel, uiState = uiState)
                    when (launchPhase) {
                        LaunchPhase.BEFORE_LOGO -> LaunchIntro(showLogo = false)
                        LaunchPhase.LOGO -> LaunchIntro(showLogo = true)
                        LaunchPhase.TRANSACTIONS -> Box(
                            Modifier.fillMaxSize().clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                        )
                        LaunchPhase.OPEN -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchIntro(showLogo: Boolean) {
    val logoIn by animateFloatAsState(
        targetValue = if (showLogo) 1f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "launch_logo_fade"
    )
    val wingFlap by rememberInfiniteTransition(label = "launch_wing_flap").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(210, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "launch_wing_flap"
    )
    Box(
        modifier = Modifier.fillMaxSize()
            .background(Color(0xFF252B91)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_flying_money_logo),
            contentDescription = null,
            modifier = Modifier.size(96.dp).graphicsLayer {
                alpha = logoIn
                val scale = 0.91f + 0.09f * logoIn
                scaleX = scale
                scaleY = scale * (1f - wingFlap * 0.012f)
                rotationZ = wingFlap * 3.8f
                translationY = wingFlap * 2.5f
            }
        )
    }
}
