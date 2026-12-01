# 냠냠지도

다녀온 맛집을 지역별로 저장하고, 지도로 보고, 카카오톡으로 공유하는 Android 앱.

- 플랫폼: Android (Kotlin, Jetpack Compose)
- 버전: 1.0.0.0
- 패키지: `com.easycd.nyamnyam`

## 구조

화면 → 도메인 → 데이터 3계층이고, 계층과 기능을 Gradle 모듈로 나눈다. 자세한 내용은 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

| 모듈 | 내용 | 상태 |
|---|---|---|
| `build-logic` | 모듈마다 반복되는 Gradle 설정(컨벤션 플러그인) | 완료 |
| `core:domain` | 모델, 유스케이스, 인터페이스. 순수 Kotlin | 완료 |
| `core:data` | Room, 사진 파일, 위치, 주소 변환, 설정, 공유, 백업 | 진행 중 |
| `core:ui` | 디자인 시스템(유리 판, 버튼, 칩, 별점, 핀, 안내 창, 색·글자·움직임) | 진행 중 |
| `core:testing` | 가짜 구현(Fake)과 예시 데이터 | 완료 |
| `feature:*` | 화면(목록, 추가, 상세, 지도, 보내기, 설정, 찾기, 시작, 위젯) | 진행 중 |
| `app` | 조립(의존성 연결, 화면 이동, 테마) | 진행 중 |

## 빌드와 검사

```
./gradlew ktlintCheck test assembleDebug
```

- JDK 17 이상(Android Studio에 들어 있는 JDK를 써도 된다), Android SDK Platform 37.2.
- 네이버 지도 클라이언트 ID는 저장소에 올리지 않는다. `local.properties`에 `NAVER_MAP_CLIENT_ID=발급받은값`을 적는다. 없어도 빌드는 된다.
- 구조 규칙(계층 방향, feature 경계, 화면 코드의 한글 문장과 색 값, 클래스·함수 길이)은 `app`의 `ProjectArchitectureTest`와 `core:domain`의 `ArchitectureTest`가 검사한다.
