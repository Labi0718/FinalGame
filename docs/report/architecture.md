# 2장 · 화면과 상태 구조

## 화면 전환

```mermaid
flowchart LR
  Title[타이틀] --> Ready[스테이지 안내]
  Title --> Guide[게임 방법]
  Title --> Settings[음량 설정]
  Title --> Quit[종료 확인]
  Ready --> Play[공방 / RUNNING]
  Play --> Pause[일시정지 / PAUSED]
  Play --> Book[제작 레시피 / PAUSED]
  Pause --> Book
  Pause --> Guide
  Pause --> Play
  Pause --> Confirm[재시작 또는 타이틀 확인]
  Confirm --> Ready
  Confirm --> Title
  Play -- 중간 스테이지 성공 --> Shop[스테이지 결과 및 상점]
  Shop -- 다음 스테이지 --> Ready
  Play -- 마지막 스테이지 성공 --> Win[게임 클리어]
  Play -- 목표 미달 --> Lose[게임 오버]
  Win --> Confirm
  Lose --> Confirm
```

도감과 게임 방법을 닫으면 이전 수동 일시정지 상태를 유지하거나 조건이 맞을 때 재개한다. 스테이지 안내·상점·결과 화면에서 게임 진행 Job은 실행하지 않는다.

## Composable 계층

```text
MainActivity.setContent
└─ CompositionLocalProvider → FinalGameTheme
   ├─ TitleScreen → TitleImageButton / 설정 및 종료 확인
   ├─ GameRoute
   │  ├─ GameScreen
   │  │  ├─ StageBriefing
   │  │  ├─ ApprovedWorkshop → WorkshopScene
   │  │  │  ├─ CustomerActor / DepartingActor
   │  │  │  └─ VesselReadout → VesselAction, WorkshopHud
   │  │  ├─ RecipeBook
   │  │  ├─ UpgradeShop → UpgradeCard
   │  │  └─ FinalResultScreen
   │  └─ PauseMenu 또는 ConfirmRunAction
   └─ GuideDialog (게임 방법)
```

| 파일과 선언 위치 | 담당 |
|---|---|
| [MainActivity.kt](../../app/src/main/java/com/example/finalgame/MainActivity.kt#L31) 31–69, 139–165 | 타이틀/게임과 안내 전환, 오디오 연결, Activity 생명주기 전달 |
| [TitleScreen.kt](../../app/src/main/java/com/example/finalgame/TitleScreen.kt#L25) 25–60 | 타이틀과 메뉴 진입 |
| [GameScreen.kt](../../app/src/main/java/com/example/finalgame/GameScreen.kt#L53) 53–147, 158–230 | StateFlow 구독, 입력 콜백 연결, 게임 단계에 따른 분기 |
| [ApprovedWorkshop.kt](../../app/src/main/java/com/example/finalgame/ApprovedWorkshop.kt#L40) 40–57, 58–247, 248–277, 303–369 | 320×180 좌표계, 장면과 입력 영역, HUD 및 솥 조작 |
| [GameFlowScreens.kt](../../app/src/main/java/com/example/finalgame/GameFlowScreens.kt#L25) 25–127 | 안내, 일시정지, 확인, 최종 결과 |
| [WorkshopGuide.kt](../../app/src/main/java/com/example/finalgame/WorkshopGuide.kt#L21) 21–53 및 54 이후 | 게임 방법과 레시피 도감 |

## GameViewModel의 역할과 GameUiState

[GameViewModel.kt](../../app/src/main/java/com/example/finalgame/GameViewModel.kt#L47)의 `GameUiState`는 UI에 전달하는 스냅샷이다.

| 필드 | 내용 |
|---|---|
| `stage`, `phase`, `pausedByPlayer` | 스테이지 규칙과 진행, 남은 시간, 게임 화면 분기와 사용자 정지 상태 |
| `customers`, `departures` | 활성 주문·감정·인내심과 퇴장 표현에 필요한 손님 상태 |
| `gold`, `statistics`, `saleNotice`, `saleRejection` | 보유 금액, 누적 통계, 판매 피드백 |
| `selectedCauldron`, `cauldrons` | 선택된 솥과 솥별 대기·준비·제조·완료 데이터 |
| `workshopUpgrades`, `activeUpgrades` | 구매 상태 및 현재 스테이지에 적용된 효과 |

ViewModel은 단조 시계로 스테이지 마감과 제조 시간을 평가하고 `viewModelScope`의 Job을 관리한다. 장면은 전달된 스냅샷을 읽어 표시한다. 타이틀·게임 방법의 표시 여부, 확인창 대기 상태는 각각 Activity와 Compose에서 관리한다. 제조와 품질 Job은 솥 ID로 분리하며 run ID와 제조 배치 ID를 확인한다. [코루틴 전체 목록](../evidence/coroutines/coroutine_inventory.md)

## 사용자 입력과 StateFlow

1. 재료병 탭은 `BrewingAction.Add(ingredient)`를 전달한다. [ApprovedWorkshop.kt](../../app/src/main/java/com/example/finalgame/ApprovedWorkshop.kt#L134)
2. `GameRoute`가 콜백을 `viewModel::onBrewingAction`에 연결한다. [GameScreen.kt](../../app/src/main/java/com/example/finalgame/GameScreen.kt#L75)
3. ViewModel은 실행 상태, 스테이지 마감, 솥 상태와 최대 재료 수를 확인한다. 재료를 추가하고 `setCauldron`을 호출하여 새 스냅샷을 발행한다. [GameViewModel.kt](../../app/src/main/java/com/example/finalgame/GameViewModel.kt#L394)
4. `collectAsStateWithLifecycle()`이 활성 생명주기에서 최신 스냅샷을 수집한다. Compose는 그 값을 읽는 공방과 솥 표시를 갱신한다. [GameScreen.kt](../../app/src/main/java/com/example/finalgame/GameScreen.kt#L61)

[GameViewModel.kt:75–76](../../app/src/main/java/com/example/finalgame/GameViewModel.kt#L75)

```kotlin
private val mutableState = MutableStateFlow(GameUiState())
val state = mutableState.asStateFlow()
```

[GameViewModel.kt:600–603](../../app/src/main/java/com/example/finalgame/GameViewModel.kt#L600)

```kotlin
private fun setCauldron(id: CauldronId, contents: CauldronContents) {
    val current = mutableState.value
    mutableState.value = current.copy(cauldrons = current.cauldrons + (id to contents))
}
```

[GameScreen.kt:61](../../app/src/main/java/com/example/finalgame/GameScreen.kt#L61)

```kotlin
val state by viewModel.state.collectAsStateWithLifecycle()
```
