# 문제 해결 기록

세 항목의 구현 커밋은 [0f673de](https://github.com/Labi0718/FinalGame/commit/0f673de1da3a506095853d9715651e1829d4521c)이다. 수정 전 공방 자료는 이전 최종 점검에서 API 37 에뮬레이터로 캡처한 화면과 원본 로그다. 해당 실행에도 사용자 로컬 UI 조정이 포함됐다.

## 1. 선반 위쪽 병 하단에서 아래 재료가 추가됨

- **발생 상황과 증상** · 기본 에뮬레이터에서 왼쪽 두 행 경계의 (490, 807)을 탭했다. 이전 로그에는 `BLUE_MUSHROOM`이 기록됐다. [수정 전 캡처](evidence/before-shelf-boundary.png) · [원본 로그](evidence/before-play.log)
- **조사 과정과 원인** · 병의 그림 범위와 행의 클릭 영역을 320×180 좌표로 비교했다. 위쪽 병은 y=120부터 높이 23이어서 y=143까지 그려지고, 해당 클릭 영역은 y=106부터 높이 33이어서 y=139에서 끝났다. y=139부터는 아래 행 클릭 영역이었다.
- **해결** · 실제 이미지와 `clickable`을 같은 20×23 상자에 둔다. 하단 병은 y=147에서 시작한다. 이름의 화면 위치를 유지하고 액션 설명을 병에 연결했다. [ApprovedWorkshop.kt:126–145](../../app/src/main/java/com/example/finalgame/ApprovedWorkshop.kt#L126)

```kotlin
// 수정 전
Box(area(x, y, 32, hitHeight).clickable(canAdd, role = Role.Button) {
    onAction(BrewingAction.Add(ingredient))
}) { /* y + jarOffset부터 병 표시 */ }

// 수정 후
area(x + 6, y + jarOffset, 20, 23)
    .clickable(canAdd, role = Role.Button) { onAction(BrewingAction.Add(ingredient)) }
    .semantics { contentDescription = name }
```

- **검증** · 몰입 모드 적용 후 화면에서 위쪽 병 하단 (396, 835)은 `RED_HERB`, 아래쪽 병 상부 (396, 903)는 `BLUE_MUSHROOM`으로 기록됐다. [수정 후 캡처](evidence/after-shelf-boundary.png) · [원본 로그](evidence/ui-and-pause.log)

## 2. 주문 말풍선의 포션 이름이 하단 장식과 겹침

- **발생 상황과 증상** · 첫 손님이 나타나면 포션 이름이 말풍선 하단 장식에 닿았다. [수정 전 캡처](evidence/before-workshop.png)
- **조사 과정과 원인** · 스크린샷을 고정 26×26 말풍선의 내부 좌표와 비교했다. 포션 이름을 y=15부터 표시해 하단 장식과 같은 위치를 사용했다.
- **해결** · 눈에 보이는 이름만 삭제했다. 주문 아이콘과 접근성 설명, 판매 가능 테두리를 유지했다. [ApprovedWorkshop.kt:163–175](../../app/src/main/java/com/example/finalgame/ApprovedWorkshop.kt#L163)

```kotlin
// 수정 전
SceneText(potion, 3.6f, WoodDark,
    Modifier.align(Alignment.TopCenter).offset(y = unit * 15))

// 수정 후 · 기존 말풍선 상자의 접근성 설명
.semantics { contentDescription = potion }
```

- **검증** · 말풍선에 포션 아이콘이 표시되고 하단의 글자 겹침이 사라진 것을 확인했다. Android UI 계층에 주문 포션의 `content-desc`가 남았다. [수정 후 캡처](evidence/after-workshop.png)

## 3. 공방 진입 시 시스템 바 노출

- **발생 상황과 증상** · 타이틀에서 처음 게임을 시작하면 공방에 상단 상태 표시줄과 하단 시스템 탐색 막대가 상시 나타났다. [수정 전 캡처](evidence/before-workshop.png)
- **조사 과정과 원인** · Activity의 시스템 인셋 처리와 공방의 [safeDrawingPadding](../../app/src/main/java/com/example/finalgame/GameScreen.kt#L129)을 확인했다. `updateSystemBars()`가 공방 표시 여부에 따라 `controller.show(bars)`를 호출했다.
- **해결** · 기존 타이틀과 같은 몰입 정책을 공방에도 적용했다. 시스템 가장자리에서 스와이프할 때 일시적으로 시스템 바를 표시하는 플랫폼 동작을 유지한다. [MainActivity.kt:71–83](../../app/src/main/java/com/example/finalgame/MainActivity.kt#L71)

```kotlin
// 수정 전
if (showWorkshop) controller.show(bars) else controller.hide(bars)

// 수정 후
controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
controller.hide(WindowInsetsCompat.Type.systemBars())
```

- **검증** · 기본 20:9 에뮬레이터 캡처에서 공방과 일시정지 화면의 상·하단 시스템 바가 숨겨졌다. 공방의 장면 비율과 기존 좌우 배경 확장은 유지했다. [공방](evidence/after-workshop.png) · [일시정지](evidence/after-pause.png)
