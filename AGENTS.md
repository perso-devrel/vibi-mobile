# AGENTS.md — vibi-mobile

vibi는 Perso를 활용해 영상의 음원을 분리하고 편집하는 Android·iOS 앱입니다.
Compose Multiplatform 화면은 `cmp/`, 공통 로직은 `shared/`, iOS 앱과 XcodeGen 설정은 `iosApp/`에 있습니다.

## 작업 전 확인

- [README.md](README.md)에서 개발 환경과 앱·서버 연결을 확인합니다.
- [shared/CLAUDE.md](shared/CLAUDE.md)와 [cmp/CLAUDE.md](cmp/CLAUDE.md)에서 모듈별 규칙을 확인합니다.
- 공통 Kotlin 코드의 플랫폼 의존 기능은 모듈의 기존 플랫폼 인터페이스를 사용합니다.

## 빌드와 테스트

- Android 디버그 APK: `./gradlew :cmp:assembleDebug`
- 공통 로직 단위 테스트: `./gradlew :shared:testDebugUnitTest`
- iOS 시뮬레이터용 Kotlin 컴파일: `./gradlew :cmp:compileKotlinIosSimulatorArm64`
- `iosApp/project.yml`을 수정했다면 `iosApp/`에서 `xcodegen generate`를 실행합니다. iOS 앱 실행은 Xcode에서 iOS 시뮬레이터를 선택합니다.

## 변경 규칙

- 변경은 한 작업씩 진행하고 관련 파일만 커밋합니다.
- 검증에는 로컬 서버 또는 사용 권한이 있는 테스트 서버를 사용합니다.
- 서버 주소와 인증 설정은 로컬 설정에 둡니다. 서명·서버·Perso 키, 비밀번호, 토큰, 운영 광고 ID는 저장소에 추가하지 않습니다.
- XcodeGen 생성물은 해당 변경이 필요한 경우에만 커밋합니다.
- 빌드와 테스트 결과를 구분해 기록하고 실행하지 못한 검증은 미확인으로 표시합니다.
