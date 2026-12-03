package com.vibi.cmp.platform

import androidx.compose.runtime.Composable

@Composable
internal actual fun AndroidBackHandler(onBack: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onBack)
}
