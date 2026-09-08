package com.vibi.shared.platform

import com.vibi.shared.data.local.db.applicationContext

actual fun appVersionName(): String =
    runCatching {
        applicationContext.packageManager
            .getPackageInfo(applicationContext.packageName, 0)
            .versionName
    }.getOrNull() ?: APP_VERSION_UNKNOWN

actual fun appStoreUrl(): String =
    "https://play.google.com/store/apps/details?id=${applicationContext.packageName}"
