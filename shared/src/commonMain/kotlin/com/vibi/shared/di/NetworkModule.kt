package com.vibi.shared.di

import com.vibi.shared.data.local.AppUpdateGate
import com.vibi.shared.data.local.AuthEventBus
import com.vibi.shared.data.local.AuthTokenStore
import com.vibi.shared.data.remote.api.BffApi
import com.vibi.shared.data.remote.createBffHttpClient
import com.vibi.shared.data.remote.createR2HttpClient
import io.ktor.client.HttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module

val BffBaseUrlKey = named("bffBaseUrl")
private val R2ClientKey = named("r2Client")

val networkModule = module {
    // 세션 만료 이벤트 버스 — HTTP 레이어(생산) ↔ 내비게이션(소비) 공유.
    single { AuthEventBus() }
    // 강제 업데이트 게이트 — HTTP 레이어(생산) ↔ App 루트(소비) 공유.
    single { AppUpdateGate() }
    single<HttpClient> {
        val baseUrl = getProperty<String>("bffBaseUrl")
        val tokenStore = get<AuthTokenStore>()
        val authEventBus = get<AuthEventBus>()
        val appUpdateGate = get<AppUpdateGate>()
        createBffHttpClient(
            baseUrl = baseUrl,
            tokenProvider = { tokenStore.getValidToken() },
            // 401(만료) → 로컬 토큰 폐기 후 만료 신호. 인메모리 캐시까지 clear 되어 이후 요청은
            // 무토큰 → hasValidSession=false. UI 가 로그인으로 라우팅한다.
            onUnauthorized = {
                tokenStore.clear()
                authEventBus.notifySessionExpired()
            },
            // 426 → 최소 지원 버전 미만. 재시도로 풀리지 않으므로 UI 전체를 업데이트 안내로 덮는다.
            onUpgradeRequired = { appUpdateGate.markUpdateRequired() },
        )
    }
    // R2 presigned PUT 전용 — auth/baseUrl default 없음. BFF client 와 graph 상 분리.
    single<HttpClient>(R2ClientKey) { createR2HttpClient() }
    single { BffApi(client = get(), r2Client = get(R2ClientKey)) }
}
