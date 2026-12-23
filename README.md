# Local Video Player (로컬 비디오 플레이어)

Kotlin, Jetpack Compose, AndroidX Media3(ExoPlayer), Room, DataStore 기반의 완전 오프라인 로컬 동영상 재생 안드로이드 앱 프로젝트입니다. (`INTERNET` 권한 제거됨)

## 요구 환경
- Android Studio Ladybug (2024.2+) 이상 권장
- JDK 17
- Android SDK 35 (compileSdk = 35, targetSdk = 35, minSdk = 26)
- Gradle 8.10.2 / AGP 8.7.3 / Kotlin 2.0.21

## 빌드 및 설치 방법
1. 이 ZIP 압축을 풀고 Android Studio에서 `LocalVideoPlayer` 폴더를 엽니다.
2. Gradle Sync가 완료되면 상단 메뉴 `Build > Build Bundle(s) / APK(s) > Build APK(s)` 또는 터미널에서 아래 명령으로 debug APK를 생성합니다.
   ```bash
   ./gradlew assembleDebug
   ```
   (Gradle Wrapper JAR가 없는 경우 Android Studio가 프로젝트 열기 시 자동 생성하거나, 로컬에 설치된 `gradle assembleDebug`로 빌드할 수 있습니다.)
3. 생성된 APK 경로:
   `app/build/outputs/apk/debug/app-debug.apk`
4. 기기 설치:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

## 주요 구현 기능 (1~12)
1. **로컬 폴더/영상 자동 로드**: MediaStore 기반(`READ_MEDIA_VIDEO` / `READ_EXTERNAL_STORAGE`), 썸네일/파일명/재생시간/이어보기 진행률/시청 완료 배지 표시. `INTERNET` 권한 `tools:node="remove"` 처리.
2. **수동 화면 회전 전용**: `MainActivity`에 `screenOrientation="portrait"` + `configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"` 적용. 조작부의 회전 버튼으로만 세로/가로 전환.
3. **1x ↔ 2x 배속 전환**: 단일 탭으로 1.0배속과 2.0배속 즉시 토글.
4. **0.3초 꾹 누른 뒤 좌우 드래그 탐색**: 진입 시 햅틱 피드백 + 중앙 시간/증감 오버레이(`04:12 (+00:18)`), 손을 떼면 seek 후 재생 유지. 설정에서 감도(`0.25x ~ 3.0x`) 조절 및 DataStore 저장.
5. **시크바 미세 이동(Fine Scrubbing)**: 드래그 중 손가락을 위로 올리는 거리에 따라 `일반 1.0x → 반속 0.5x → 정밀 0.2x` 자동 전환 + 배율 변경 시 햅틱 및 상단 배지 표시.
6. **화면 잠금(오터치 방지)**: 모든 버튼/제스처 차단. 화면 탭 시 2.5초간 반투명 잠금 해제 버튼만 표시. **0.8초 길게 누르기(원형 게이지)** 또는 **더블 탭**으로 해제.
7. **기본 제어 및 단일 반복 재생**: 재생/일시정지, 이전/다음, `REPEAT_MODE_ONE` 토글.
8. **마지막 재생 시간 저장 & 이어보기**: Room DB에 주기적(3초)/정지/화면 이탈 시 저장, 완료(종료 3초 이내) 시 0으로 초기화.
9. **폴더 내 일순(비중복) 랜덤 재생 + 초기화**: 미시청 영상 우선 무작위 선택, 시청 완료 목록 Room DB 영구 유지, 진행률(`4/15`) 표시 및 `재생 기록 초기화`.
10. **영상 빠른 삭제**: Android 11+ `MediaStore.createDeleteRequest()` (Android 10 `RecoverableSecurityException` 대응), 삭제 완료 즉시 다음 영상(랜덤 시 다음 미시청 영상)으로 이동.
11. **한손 조작 최적화 & 조작부 위치 이동**: 프리셋(좌측/중앙/우측 하단), X/Y 미세 슬라이더, 미니 미리보기 직접 드래그, 크기(작게/보통/크게). **세로 모드 / 가로 모드 위치 별도 저장**.
12. **세로 모드 목록 숨김 & 오버레이 숨김/자동 숨김**: 세로 모드 기본 숨김(설정 가능), 목록 버튼/하단 스와이프 업으로 시트 열기, 빈 곳 짧은 탭 페이드 토글, 접기 버튼, 자동 숨김 타이머(2초/3초/5초/끄기).
