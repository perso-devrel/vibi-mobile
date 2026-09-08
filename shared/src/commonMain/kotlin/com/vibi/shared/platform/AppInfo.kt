package com.vibi.shared.platform

/**
 * 앱 마케팅 버전(예 "1.1.0"). 빌드 설정(Android versionName / iOS CFBundleShortVersionString)이
 * 단일 source — 코드에 상수로 박지 않고 런타임에 번들에서 읽는다. BFF 최소 지원 버전 게이트용
 * `X-App-Version` 헤더에 실린다.
 */
expect fun appVersionName(): String

/**
 * 번들에서 버전을 읽지 못했을 때 대신 싣는 값. 숫자 버전이 아니라 BFF 의 최소버전 비교가 성립하지
 * 않지만, **헤더가 실려 있다는 사실 자체가 이 빌드가 헤더 도입(1.1.0) 이후임을 증명**하므로 BFF 는
 * 이 값을 통과시킨다. 조회 실패로 사용자가 업데이트 화면에 갇히는 fail-closed 를 피하기 위함.
 */
const val APP_VERSION_UNKNOWN = "unknown"

/** 현재 플랫폼의 스토어 상세 페이지 URL — 강제 업데이트 안내에서 열어준다. */
expect fun appStoreUrl(): String
