package com.vibi.cmp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.vibi.cmp.theme.VibiTheme
import com.vibi.cmp.ui.navigation.VibiNavHost
import com.vibi.cmp.ui.update.UpdateRequiredScreen
import com.vibi.shared.data.local.AppUpdateGate
import org.koin.compose.koinInject

@Composable
fun App() {
    val updateGate = koinInject<AppUpdateGate>()
    // BFF 가 426 을 한 번이라도 반환하면(= 최소 지원 버전 미만) 이후 어떤 요청도 통과하지 못하므로
    // 내비게이션 대신 업데이트 안내로 전체를 덮는다. 되돌아갈 경로 없음 — 앱 재실행 시 초기화.
    val updateRequired by updateGate.updateRequired.collectAsState()

    // 시스템 다크/라이트 모드 자동 감지.
    VibiTheme {
        if (updateRequired) {
            UpdateRequiredScreen()
        } else {
            VibiNavHost()
        }
    }
}
