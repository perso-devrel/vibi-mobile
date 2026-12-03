package com.vibi.cmp.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vibi.cmp.legal.LegalUrls
import com.vibi.cmp.legal.appendLegalLink
import com.vibi.cmp.platform.isIosPlatform
import com.vibi.shared.ui.auth.LoginViewModel
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    viewModel: LoginViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val loadingProvider = (state as? LoginViewModel.UiState.Loading)?.provider
    val anyLoading = loadingProvider != null
    var showDemo by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.navigateToHome.collect { onSignedIn() }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyColumn(
        state = listState,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 40.dp),
            ) {
                Text(
                    text = "VIBI",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                )
                Text("영상에서 원하는 소리만 남기세요", textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = { showDemo = true }, enabled = !anyLoading) {
                    Text("10초 소리 비교 듣기")
                }
            }
        }
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().padding(bottom = 24.dp),
            ) {
                Text("내 영상을 편집하려면 로그인하세요", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                (state as? LoginViewModel.UiState.Error)?.let { err ->
                    Text(
                        text = err.message,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(16.dp))
                }

                GoogleSignInButton(
                    onClick = viewModel::signInWithGoogle,
                    enabled = !anyLoading,
                    loading = loadingProvider == LoginViewModel.Provider.Google,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Apple 로그인은 iOS 한정 — Android 엔 Apple 네이티브 SDK 가 없어 버튼 자체를 숨긴다.
                if (isIosPlatform) {
                    Spacer(Modifier.height(12.dp))

                    AppleSignInButton(
                        onClick = viewModel::signInWithApple,
                        enabled = !anyLoading,
                        loading = loadingProvider == LoginViewModel.Provider.Apple,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(20.dp))
                // App Store 가이드라인 5.1.1 데이터 수집 고지 — ToS/개인정보 클릭 가능 링크.
                val linkColor = MaterialTheme.colorScheme.primary
                val agreement = buildAnnotatedString {
                    append("로그인하면 ")
                    appendLegalLink("이용약관", LegalUrls.TERMS, linkColor)
                    append("과 ")
                    appendLegalLink("개인정보 처리방침", LegalUrls.PRIVACY, linkColor)
                    append("에 동의하게 됩니다.")
                }
                Text(
                    text = agreement,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    if (showDemo) {
        SoundDemoSheet(
            onDismiss = { showDemo = false },
            onEditVideo = {
                showDemo = false
                scope.launch { listState.animateScrollToItem(1) }
            },
        )
    }
}
