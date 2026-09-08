package com.vibi.cmp.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vibi.cmp.ui.components.VibiPrimaryButton
import com.vibi.cmp.theme.LocalVibiColors
import com.vibi.cmp.theme.LocalVibiTypography
import com.vibi.shared.platform.appStoreUrl

/**
 * 강제 업데이트 화면. BFF 가 426(최소 지원 버전 미만)을 반환하면 App 루트가 이 화면으로 전체를
 * 덮는다 — 이 버전으로는 어떤 API 도 통과하지 못하므로 닫기/뒤로가기를 제공하지 않는다.
 */
@Composable
fun UpdateRequiredScreen() {
    val tokens = LocalVibiColors.current
    val typo = LocalVibiTypography.current
    val uriHandler = LocalUriHandler.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundPrimary)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Update required",
                style = typo.titleLg,
                color = tokens.onBackgroundPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "This version of VIBI is no longer supported. " +
                    "Update to the latest version to keep editing.",
                style = typo.bodyMd,
                color = tokens.mutedText,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            VibiPrimaryButton(
                text = "Update now",
                onClick = { uriHandler.openUri(appStoreUrl()) },
            )
        }
    }
}
