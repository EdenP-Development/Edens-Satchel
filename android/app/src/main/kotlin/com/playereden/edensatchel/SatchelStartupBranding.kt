package com.playereden.edensatchel

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

// Standalone presentation: approved Sector Rebound pacing, hub v1.0 artwork.
internal const val STARTUP_FADE_MS = 250
internal const val STARTUP_HOLD_MS = 2000

@Composable
internal fun SatchelStartupBranding(onFinished: () -> Unit) {
    val finish by rememberUpdatedState(onFinished)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    val available = remember(context) {
        runCatching { context.resources.getDrawable(R.drawable.spudacus_v1_full_transparent, context.theme) }.isSuccess
    }
    val opacity = remember { Animatable(0f) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) finish()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    BackHandler { finish() }
    LaunchedEffect(available) {
        if (!available || !ValueAnimator.areAnimatorsEnabled()) {
            finish()
            return@LaunchedEffect
        }
        opacity.animateTo(1f, tween(STARTUP_FADE_MS, easing = LinearEasing))
        delay(STARTUP_HOLD_MS.toLong())
        opacity.animateTo(0f, tween(STARTUP_FADE_MS, easing = LinearEasing))
        finish()
    }
    Box(
        Modifier.fillMaxSize().background(Color(0xFFFAE7CD))
            .clickable(onClickLabel = "Skip startup") { finish() }
            .testTag("startup_branding"),
        contentAlignment = Alignment.Center
    ) {
        if (available) Image(
            painter = painterResource(R.drawable.spudacus_v1_full_transparent),
            contentDescription = "Spudacus",
            contentScale = ContentScale.Fit,
            modifier = Modifier.safeDrawingPadding().padding(24.dp)
                .widthIn(max = 420.dp).fillMaxWidth(.82f)
                .heightIn(max = 260.dp).alpha(opacity.value)
        )
    }
}
