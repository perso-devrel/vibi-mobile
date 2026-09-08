package com.vibi.shared.platform

import platform.Foundation.NSBundle

actual fun appVersionName(): String =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: APP_VERSION_UNKNOWN

// App Store 앱 ID — 랜딩(vibi-landing)이 배포에 쓰는 것과 동일한 상세 페이지.
actual fun appStoreUrl(): String = "https://apps.apple.com/app/id6770426755"
