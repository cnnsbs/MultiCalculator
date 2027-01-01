# Multi Calculator · 만능 계산기

**[English](#english) · [한국어](#한국어)**

An Android calculator app with eight tabs, built with Kotlin and Jetpack Compose. The interface is available in English and Korean.
Kotlin과 Jetpack Compose로 만든 8탭 안드로이드 계산기 앱입니다. 영어와 한국어를 지원합니다.

---

## English

### Features

| Tab | What it does |
|---|---|
| Basic | Arithmetic, %, ±, live result preview while typing |
| Units | Temperature, length, weight, area, volume, including traditional Korean units (pyeong, don, geun, ja, doe, mal) |
| Currency | 18 currencies including KRW and USD, rates downloaded automatically and cached for offline use |
| Scientific | sin/cos/tan and inverses (DEG/RAD), ln, log, √, ∛, xʸ, n!, π, e, parentheses |
| Date | D-day countdown, day count (start date = day 1), date of day N, 100-day milestones and anniversaries, days between two dates |
| Lunar | Solar ↔ Korean lunar date conversion (leap months included), zodiac year, a lunar date's solar dates for the next 10 years, this year's lunar holidays |
| Tip | 15%, 18%, 20%, 22%, split between people, round up the total |
| World clock | 18 cities including Seoul and Nashville, live or chosen time, daylight saving time handled automatically |

**Language:** tap **⚙** at the right of the tab bar to choose *System default*, *한국어* or *English*. The choice is saved and applies immediately.

### Install

1. Open the **[Releases](../../releases)** page of this repository.
2. Download the latest `MultiCalculator-vX.Y.Z.apk`.
3. Open it on your Android phone and allow installing apps from this source when asked.

Requires Android 8.0 (API 26) or later.

### Build from source

- **Android Studio:** *File → Open* this folder, wait for Gradle sync, then press ▶ Run.
- **Command line:** `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`

### Automatic releases

Every push to the `main` branch runs `.github/workflows/release.yml`, which builds a release APK and publishes it as a new GitHub Release (tag `v1.0.<run number>`). Changes that only touch `.md` files or `LICENSE` do not create a release.
To change the major/minor part of the version, edit `appVersion` in `gradle.properties` (for example `appVersion=1.1`).
Pull requests are checked by `.github/workflows/build.yml`.

#### Signing key (recommended)

Without a signing key the release APK is signed with a temporary debug key that changes each run, so people must uninstall the old version before installing a new one. To sign every release with the same key:

1. Create a keystore once (`keytool` comes with Android Studio and any JDK). **Keep this file and its passwords safe and never commit them.**
   ```bash
   keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias multicalc
   ```
2. Convert it to Base64:
   - macOS: `base64 -i release.jks | pbcopy`
   - Linux: `base64 -w0 release.jks`
   - Windows (PowerShell): `[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.jks")) | Set-Clipboard`
3. In the repository, go to **Settings → Secrets and variables → Actions → New repository secret** and add:

   | Secret | Value |
   |---|---|
   | `SIGNING_KEYSTORE_BASE64` | the Base64 text from step 2 |
   | `SIGNING_STORE_PASSWORD` | keystore password |
   | `SIGNING_KEY_ALIAS` | `multicalc` (or the alias you chose) |
   | `SIGNING_KEY_PASSWORD` | key password |

If a release fails with a permission error, open **Settings → Actions → General → Workflow permissions** and select *Read and write permissions*.

### Privacy

The app collects no personal data and has no analytics or ads. Its only network request downloads exchange rates from the public ExchangeRate-API endpoint; everything else runs on the device.

### Data sources

- Exchange rates: [Rates By Exchange Rate API](https://www.exchangerate-api.com) (free open-access endpoint, updated once a day, for reference only)
- Korean lunar calendar: based on data from the Korea Astronomy and Space Science Institute (KASI), covering 1901-02-19 to 2051-02-10

### License

[MIT](LICENSE)

---

## 한국어

### 기능

| 탭 | 기능 |
|---|---|
| 기본 | 사칙연산, %, ±, 입력 중 결과 미리보기 |
| 단위 | 온도·길이·무게·넓이·부피 (평, 돈, 근, 자, 되, 말 등 한국 단위 포함) |
| 환율 | 원(KRW)·달러(USD) 포함 18개 통화, 환율 자동 다운로드, 오프라인에서는 마지막 환율 사용 |
| 공학용 | 삼각·역삼각 함수(DEG/RAD), ln, log, √, ∛, xʸ, n!, π, e, 괄호 |
| 날짜 | D-day, 며칠째(시작일=1일째), N일째 되는 날, 100일·주년 기념일, 두 날짜 사이 간격 |
| 음력 | 양력↔음력 변환(윤달 포함), 간지·띠, 음력 생일의 앞으로 10년간 양력 날짜, 올해 음력 명절 |
| 팁 | 15%·18%·20%·22%, 인원별 나눠 내기, 합계 올림 |
| 세계시간 | 서울·내슈빌 포함 18개 도시, 현재 시각/지정 시각 변환, 서머타임 자동 반영 |

**언어 설정:** 탭 줄 오른쪽의 **⚙** 버튼을 누르고 *시스템 설정 따르기*, *한국어*, *English* 중에서 고르면 됩니다. 선택은 저장되고 바로 적용됩니다.

### 설치

1. 이 저장소의 **[Releases](../../releases)** 페이지로 갑니다.
2. 가장 최신 `MultiCalculator-vX.Y.Z.apk` 파일을 내려받습니다.
3. 휴대폰에서 파일을 열고, "출처를 알 수 없는 앱" 설치를 허용하면 설치됩니다.

Android 8.0(API 26) 이상에서 동작합니다.

### 직접 빌드하기

- **Android Studio:** *File → Open*으로 이 폴더를 열고, Gradle 동기화가 끝나면 ▶ Run을 누릅니다.
- **명령줄:** `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`

### 자동 릴리스

`main` 브랜치에 코드가 올라올 때마다 `.github/workflows/release.yml`이 릴리스용 APK를 빌드해서 새 GitHub Release(태그 `v1.0.<실행 번호>`)로 올립니다. `.md` 파일이나 `LICENSE`만 바뀐 경우에는 릴리스를 만들지 않습니다.
버전 앞자리를 바꾸려면 `gradle.properties`의 `appVersion` 값을 고치면 됩니다 (예: `appVersion=1.1`).
풀 리퀘스트는 `.github/workflows/build.yml`이 빌드되는지 확인합니다.

#### 서명 키 설정 (권장)

서명 키를 설정하지 않으면 빌드할 때마다 바뀌는 임시 디버그 키로 서명됩니다. 그러면 새 버전을 설치할 때마다 이전 버전을 먼저 지워야 합니다. 모든 릴리스를 같은 키로 서명하려면:

1. 키 파일을 한 번 만듭니다 (`keytool`은 Android Studio나 JDK에 들어 있습니다). **이 파일과 비밀번호는 안전하게 보관하고 절대 저장소에 올리지 마세요.**
   ```bash
   keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias multicalc
   ```
2. Base64 문자열로 바꿉니다:
   - macOS: `base64 -i release.jks | pbcopy`
   - Linux: `base64 -w0 release.jks`
   - Windows (PowerShell): `[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.jks")) | Set-Clipboard`
3. 저장소의 **Settings → Secrets and variables → Actions → New repository secret**에서 다음 값을 추가합니다:

   | Secret 이름 | 값 |
   |---|---|
   | `SIGNING_KEYSTORE_BASE64` | 2단계에서 만든 Base64 문자열 |
   | `SIGNING_STORE_PASSWORD` | 키 저장소 비밀번호 |
   | `SIGNING_KEY_ALIAS` | `multicalc` (직접 정한 별칭이 있으면 그 이름) |
   | `SIGNING_KEY_PASSWORD` | 키 비밀번호 |

릴리스가 권한 오류로 실패하면 **Settings → Actions → General → Workflow permissions**에서 *Read and write permissions*를 선택하세요.

### 개인정보

이 앱은 개인정보를 수집하지 않으며 분석 도구나 광고가 없습니다. 인터넷은 공개 ExchangeRate-API에서 환율을 받아올 때만 사용하고, 나머지 계산은 모두 휴대폰 안에서 이루어집니다.

### 데이터 출처

- 환율: [Rates By Exchange Rate API](https://www.exchangerate-api.com) (무료 공개 API, 하루 한 번 갱신, 참고용)
- 음력: 한국천문연구원(KASI) 데이터 기준, 양력 1901-02-19 ~ 2051-02-10 지원

### 라이선스

[MIT](LICENSE)
