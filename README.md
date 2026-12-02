# vibi

A mobile AI app that removes only the sounds you don't want from a video.
**Kotlin Multiplatform** + **Compose Multiplatform** — a single codebase for Android · iOS.

> Subtitles / dubbing / lipsync have been removed from both the BFF and the mobile code. Only audio separation, BGM, and segment editing remain.

---

## 직접 빌드하기

1. [vibi-bff](https://github.com/perso-devrel/vibi-bff)의 자체 실행 안내에 따라 본인의 Perso API 키와 공간 번호를 서버의 `.env`에 설정하고 서버를 실행합니다.
2. `https://api.vibi.fm/`은 운영 서버입니다. 직접 빌드할 때는 Android의 `local.properties`와 iOS의 로컬 `.xcconfig`에서 `BFF_BASE_URL`을 본인의 서버 주소로 지정합니다.
3. Android는 `local.properties`에 `GOOGLE_WEB_CLIENT_ID`를 설정하고, Android OAuth 클라이언트에는 앱 식별자와 사용하는 서명 키의 SHA-1을 등록합니다.
4. iOS는 `iosApp/Configs/Auth.xcconfig.template`과 `Auth.release.xcconfig.template`을 각각 `Auth.xcconfig`, `Auth.release.xcconfig`로 복사합니다. 사용하는 구성에 본인의 서버 주소, `GOOGLE_OAUTH_IOS_CLIENT_ID`, `GOOGLE_OAUTH_IOS_REVERSED_CLIENT_ID`를 채웁니다.
5. 서버의 `GOOGLE_OAUTH_CLIENT_IDS`에 앱이 보내는 Google ID 토큰의 대상 클라이언트 ID를 등록합니다. Apple 로그인을 쓸 때는 실제 iOS 앱 식별자를 `APPLE_OAUTH_CLIENT_IDS`에 등록하고 Apple 개발자 계정에서 로그인 기능을 활성화합니다.
6. 아래의 빌드 명령으로 Android 또는 iOS 앱을 빌드합니다.

## Prerequisites

| Tool | Purpose | Notes |
|---|---|---|
| **JDK 17+** | run gradle | Output bytecode targets JVM 11 (`jvmTarget = JVM_11`) |
| **Android SDK** | Android build | Install Android Studio or cmdline-tools |
| **Xcode 15+** | iOS build | App Store or developer.apple.com |
| **XcodeGen** | generate the iOS project | `brew install xcodegen` |

## Setup

### 1) `local.properties`

Create it at the repo root (gitignored):

```properties
sdk.dir=/Users/<you>/Library/Android/sdk
BFF_BASE_URL=http://10.0.2.2:8080/
```

Set `BFF_BASE_URL` to match the **BFF you want to hit** — there is no mock interceptor:

| Target | URL |
|---|---|
| 직접 배포한 서버 | `https://bff.example.com/` |
| Local BFF · Android emulator | `http://10.0.2.2:8080/` |
| Local BFF · Android device | `http://192.168.x.x:8080/` (your Mac's LAN IP) |
| Local BFF · iOS simulator | `http://localhost:8080/` or the Mac's LAN IP |
| Local BFF · iOS device | the Mac's LAN IP |

### 광고 식별자 설정

광고를 사용하는 빌드는 플랫폼별 앱 ID와 보상형 광고 단위 ID를 각각 `ADMOB_APP_ID`, `ADMOB_REWARDED_UNIT_ID`에 지정합니다. Android는 `local.properties`, iOS는 해당 구성의 로컬 `.xcconfig`를 사용합니다. 기본 앱 ID는 공개 테스트용이며 보상형 단위 ID의 기본값은 비어 있습니다.

### 앱 식별자 설정

- Android는 `local.properties`의 `VIBI_APPLICATION_ID`로 설정합니다. Gradle 옵션 `-PVIBI_APPLICATION_ID=<식별자>`가 우선하며 기본값은 `com.vibi.app`입니다.
- iOS는 `iosApp/Configs/Auth.xcconfig`와 `Auth.release.xcconfig`에 `PRODUCT_BUNDLE_IDENTIFIER`를 설정합니다. 기본값은 `com.vibi.ios`입니다.

### 2) Generate the iOS project (once for iOS builds, and whenever `project.yml` changes)

```bash
cd iosApp
xcodegen generate
```

This produces `iosApp/iosApp.xcodeproj`. XcodeGen manages the `com.apple.developer.applesignin` entitlement (`iosApp.entitlements`) and the GoogleSignIn SPM dependency (`google/GoogleSignIn-iOS`, from 8.0.0) as the single source of truth.

## Build & run

### Android

```bash
./gradlew :shared:build :cmp:assembleDebug
# APK: cmp/build/outputs/apk/debug/cmp-debug.apk
```

`gradle.properties` enables the configuration cache, so normal builds work without any flag. Only add `--no-configuration-cache` for the specific tasks where the cache breaks (details in [`build.md`](./shared/.claude/skills/build.md)).

### iOS

```bash
# 1. Compile the KMP framework (Apple Silicon simulator)
./gradlew :shared:compileKotlinIosSimulatorArm64
# 2. Open in Xcode → run on a simulator
open iosApp/iosApp.xcodeproj
```

The `iosApp/` preBuildScripts call `:shared:embedAndSignAppleFrameworkForXcode` automatically, so no manual framework embedding is needed.

### Unit tests

```bash
./gradlew :shared:testDebugUnitTest
./gradlew :shared:allTests
```

---

## Backend (vibi-bff)

The app calls **vibi-bff** (Kotlin/Ktor) for audio separation, rendering, and social login (Google + Apple). Every external API (Perso · Google tokeninfo · Apple JWKS) is handled only on the BFF; the client uses `/api/v2` exclusively. The only thing the client obtains directly is the **ID Token from the Google/Apple native SDK**, which it then exchanges with the BFF.

앱은 직접 실행하거나 사용 권한이 있는 BFF에 연결합니다. Google·Apple 로그인 설정은 [직접 빌드하기](#직접-빌드하기)를 참고하세요.

### Feature ↔ BFF mapping

| Feature | Client | BFF endpoint |
|---|---|---|
| Social login (Google + Apple) | LoginScreen · AuthRepository · `GoogleSignInClient` / `AppleSignInClient` | `POST /api/v2/auth/google` · `POST /api/v2/auth/apple` · `DELETE /api/v2/auth/account` |
| Credits (free pre-launch) | UserMenuSheet · CreditPurchaseSheet · `UserMenuViewModel` · `IapBridge` / `PurchaseLauncher` | `GET /api/v2/credits` · `GET /api/v2/credits/cost` · `POST /api/v2/credits/purchase` · `POST /api/v2/intent/paid-credits` ("I want this" demand signal) |
| Video upload | InputScreen + MediaPicker (PickVisualMedia / PHPicker) · VideoThumbnailExtractor | (local segment) |
| Audio separation (video segment + BGM clip) | AudioSeparationSheet · `StartAudioSeparationUseCase` / `PollSeparationUseCase` · local StemMixer | `POST /api/v2/separate` → poll `GET /api/v2/separate/{jobId}` (download stem urls from the response → local mix preview) |
| Range selection | UnifiedTimelineBar (inline) | (local Room) |
| Audio insert (file + instant recording + BGM trim) | AudioInsertSheet · `AudioPicker` / `AudioRecorder` · BgmTrimSheet | (local BgmClip) |
| Export | TimelineScreen save · `HybridRenderExecutor` · `SaveExportUseCase` · `PrewarmAssetUploadUseCase` → ShareScreen | `POST /api/v2/assets/upload-url` → `PUT` (R2) → `POST /api/v2/render/v3` → poll `GET /api/v2/render/{jobId}/status` → `GET /api/v2/render/{jobId}/download` |

### External dependencies (via the BFF — never called directly by the client)

- **Perso AI** — audio separation
- **Google tokeninfo / Apple JWKS** — ID Token verification (the mobile app only obtains the ID Token via the native SDK and forwards it to the BFF)

All API keys are kept only in the BFF env.

---

## Code structure (maintainers)

```
vibi-mobile/
├── shared/   # :shared — KMP business logic: domain · data (Ktor + Room v14) · ui (ViewModel) · platform (expect) · di (Koin)
│             #   commonMain · androidMain · iosMain · commonTest
├── cmp/      # :cmp — Compose Multiplatform UI: Splash · Login · Input · Timeline · Share
│             #   commonMain · androidMain (Media3, etc.) · iosMain (AVPlayer · PHPicker · GoogleSignIn, etc.)
└── iosApp/   # XcodeGen project.yml + Swift entry + iosApp.entitlements
```

Screen flow: **Splash → (signedIn) Input ↔ Timeline / (signedOut) Login → Input**.
Range selection on the timeline is inline via `UnifiedTimelineBar`, not a separate sheet. The sheet family (AudioSeparation · AudioInsert · BgmTrim · UserMenu · CreditPurchase) and the timeline UI details are in `cmp/CLAUDE.md`.

Per-layer packages, domain/data conventions, Room migrations, Compose conventions, iOS K/N patterns, and the like are delegated to the module docs:

- [`shared/CLAUDE.md`](./shared/CLAUDE.md) — KMP constraints, domain/data layer conventions, Timeline stepper behavior, the Auth flow, known iOS bug patterns
- [`cmp/CLAUDE.md`](./cmp/CLAUDE.md) — Compose conventions (StateFlow, sealed UiState, lambda stability), screen structure
- [`shared/.claude/skills/build.md`](./shared/.claude/skills/build.md) — build commands + configuration-cache caveats
- [`shared/.claude/skills/ios-kn-patterns.md`](./shared/.claude/skills/ios-kn-patterns.md) — iOS K/N patterns

---

## Troubleshooting

- **`commonMain` compile errors: `java.io.File`, `java.util.UUID`, `System.currentTimeMillis`** —
  unavailable on iOS. Use multiplatform alternatives (`kotlinx.io`, `kotlin.uuid.Uuid`, `kotlinx.datetime.Clock`) or `expect/actual`.
- **iOS framework link failure** — run `:shared:linkDebugFrameworkIosSimulatorArm64` directly to see the error.
- **Video not visible in the iOS simulator / metadata unreadable** — an issue handling the absolute path PHPicker returns. See `shared/.claude/skills/ios-kn-patterns.md` for the pattern.
- **`ConnectException` after setting `BFF_BASE_URL` to localhost on Android** — on the Android emulator the host's localhost is `10.0.2.2`. A physical device needs the LAN IP.
- **iOS Google Sign In not working** — check that the GoogleSignIn SPM is added in `project.yml` and that `Info.plist`'s `CFBundleURLTypes` has the reversed-client-id URL scheme. Run `xcodegen generate` after SPM changes.
- **iOS Apple Sign In error 1000** — a Personal Team build cannot use the Sign In with Apple capability. A paid Apple Developer Program membership is required. Enable it under App ID Capabilities and verify `com.apple.developer.applesignin` in `iosApp.entitlements`.
- **`./gradlew` not executable** — `chmod +x ./gradlew`.
