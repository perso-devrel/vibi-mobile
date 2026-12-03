package com.vibi.cmp.platform

import androidx.compose.runtime.Composable

/** 편집 화면에서 Android 시스템 뒤로가기 버튼과 제스처를 같은 동작에 연결한다. */
@Composable
internal expect fun AndroidBackHandler(onBack: () -> Unit)
