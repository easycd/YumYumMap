# 아키텍처

## 규칙

1. 계층은 셋, 의존은 한 방향: 화면(feature) → 도메인(core:domain) ← 데이터(core:data).
   도메인은 Android, DB, 지도 SDK를 모른다.
2. 클래스 하나는 일 하나. 유스케이스는 공개 함수가 `invoke` 하나다.
3. 바깥 서비스(지도, 주소 변환, 카카오톡, 파일)는 도메인의 `port` 인터페이스로만 쓴다.
4. 화면마다 ViewModel 하나가 `UiState` 하나를 내보내고, 사용자의 동작은 `Event`로 올린다.
5. 기능은 모듈 단위로 떼어 놓는다. feature끼리는 서로 모른다.
6. 늘어날 것(음식 종류, 공유 채널, 보내는 모양, 정렬 기준)은 구현을 추가해 등록한다.

규칙 1~3은 `core/domain/src/test/.../ArchitectureTest.kt`가 검사한다. 어기면 빌드가 실패한다.

## 모듈 의존

| 모듈 | 의존해도 되는 것 |
|---|---|
| core:domain | 없음(Kotlin 표준 라이브러리, 코루틴, javax.inject) |
| core:data | core:domain |
| core:ui | core:domain의 모델 |
| feature:* | core:domain, core:ui |
| app | 전부 |

## 도메인 패키지

| 패키지 | 내용 |
|---|---|
| `model` | Place, Region, Category, Rating, PlaceFilter, MapPin 등 값 객체 |
| `common` | Outcome(결과), AppError(오류 종류) |
| `port` | 바깥에 요구하는 인터페이스 |
| `state` | 화면들이 함께 쓰는 상태(PlaceFilterHolder) |
| `usecase` | 동작 하나를 맡는 클래스 |

## 기능을 추가할 때

1. 도메인에 모델과 유스케이스를 만들고 단위 테스트를 쓴다.
2. 바깥 서비스가 필요하면 인터페이스를 `port`에, 구현을 `core:data`에 둔다.
3. feature 모듈에 화면 틀(Screen, ViewModel, UiState, Event)을 만든다.
4. app의 내비게이션에 경로를 잇는다.
