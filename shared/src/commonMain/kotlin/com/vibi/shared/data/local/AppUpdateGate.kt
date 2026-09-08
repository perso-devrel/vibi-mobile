package com.vibi.shared.data.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * "이 버전은 더 이상 지원하지 않음" 전역 상태.
 *
 * BFF 가 `X-App-Version` 을 보고 최소 지원 버전 미만이면 426 Upgrade Required 를 반환한다.
 * HTTP 레이어([com.vibi.shared.data.remote.createBffHttpClient])가 이를 포착해 [markUpdateRequired]
 * 를 호출하고, App 루트가 구독해 업데이트 안내 화면으로 전체를 덮는다 — 한 번 켜지면 앱을
 * 다시 띄울 때까지 내려가지 않는다(구버전으로는 어떤 요청도 통과하지 못하므로).
 */
class AppUpdateGate {
    private val _updateRequired = MutableStateFlow(false)
    val updateRequired: StateFlow<Boolean> = _updateRequired.asStateFlow()

    fun markUpdateRequired() {
        _updateRequired.value = true
    }
}
