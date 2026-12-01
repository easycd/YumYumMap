# 냠냠지도

다녀온 맛집을 지역별로 저장하고, 지도로 보고, 카카오톡으로 공유하는 Android 앱.

- 플랫폼: Android (Kotlin, Jetpack Compose)
- 버전: 1.0.0.0
- 패키지: `com.easycd.nyamnyam`

## 구조

화면 → 도메인 → 데이터 3계층이고, 계층과 기능을 Gradle 모듈로 나눈다. 자세한 내용은 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

| 모듈 | 내용 | 상태 |
|---|---|---|
| `core:domain` | 모델, 유스케이스, 인터페이스. 순수 Kotlin | 완료 |
| `core:data` | Room, 사진 파일, 위치, 주소 변환, 공유, 백업 | 예정 |
| `core:ui` | 디자인 시스템(유리 판, 버튼, 핀, 안내 창) | 예정 |
| `feature:*` | 화면(목록, 추가, 상세, 지도, 보내기, 설정, 찾기, 시작, 위젯) | 예정 |
| `app` | 조립(의존성 연결, 화면 이동, 테마) | 예정 |

## 빌드와 검사

```
./gradlew ktlintCheck test
```
