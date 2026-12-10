# Phase 07 공방 아트 규격

320 × 180 px 좌표계를 기준으로 제작합니다. 파일 형식은 PNG(RGBA 8비트)이며 투명 영역은 알파 0입니다. Android에서는 `res/drawable-nodpi`에 넣고, 배경과 목재 배치를 제외한 스프라이트는 종횡비를 고정하고 최근접 보간으로 확대합니다.

| 파일명 | 픽셀 크기 | 배경 | 배치 |
|---|---:|---|---|
| workshop_room.png | 320 × 180 | 불투명 | 공간 전체 |
| workshop_customer_01.png, workshop_customer_02.png, workshop_customer_03.png | 각각 34 × 49 | 투명 | 손님 세 자리. 하단 15px는 카운터 뒤로 가려짐 |
| workshop_counter.png | 320 × 25 | 투명 | y=84, 가구 전면 |
| workshop_shelf_left.png, workshop_shelf_right.png | 각각 70 × 70 | 투명 | x=2·248, y=108 |
| workshop_cauldron.png | 52 × 42 | 투명 | 제조 솥 터치 영역 |
| workshop_herb.png, workshop_water.png, workshop_mushroom.png, workshop_crystal.png, workshop_ore.png | 각각 16 × 16 | 투명 | 재료 선반의 터치 영역 |
| workshop_potion_heal.png, workshop_potion_mana.png, workshop_potion_defense.png | 각각 16 × 16 | 투명 | 주문 말풍선과 제조 완료 솥 |
| workshop_recipe_book.png | 38 × 22 | 투명 | 카운터 오른쪽의 도감 터치 영역 |
| workshop_order_bubble.9.png | 20 × 16 (1px 가이드 포함) | 투명 | 주문 내용 뒤에서 텍스트 크기에 맞춰 확장 |
| workshop_hud_strip.9.png | 20 × 12 (1px 가이드 포함) | 투명 | HUD 텍스트 및 타이머 뒤 |

프레임과 터치 영역은 Compose에서 배치합니다. 말풍선, HUD 숫자, 품질과 인내심 게이지는 데이터와 연동된 Compose 요소입니다. 길이가 달라지는 텍스트는 이미지에 그리지 않습니다.

## 개발 중 발생한 문제

- Android Studio 파일 편집 요청과 터미널 호출에서 300초 시간 초과가 발생했습니다. 파일 전체를 PowerShell 인수로 넘겼을 때는 Windows 프로세스 길이 제한으로 CreateProcess 206이 반환됐습니다. 짧은 구간 교체 명령으로 분리해 저장하고 Git 상태에서 변경 파일을 확인했습니다.


### 에뮬레이터 시각 검증

- 첫 실기기 화면에서 큰 주문 카드가 손님 머리를 가리고 솥 패널이 카운터와 분리되어 보였습니다. 주문 정보를 포션 그림·이름·남은 시간과 매칭 판매가로 압축하고 솥의 배경 패널을 없앴습니다. 변경 전 화면은 .gradle/Phase07-Workshop.png에 보존했습니다.
- 재료 5종과 포션 3종에 구분되는 임시 도형을 적용했습니다. API 37 에뮬레이터에서 방어 포션을 제조해 해당 손님에게 판매했고 품질 80% 기준 40골드가 지급됐습니다. 책을 직접 터치할 때 타이머가 정지하고 닫을 때 재개됐습니다.
- 검증 자료는 .gradle/Phase07-Final-AlchemistGame.log와 .gradle/Phase07-Workshop-Final.png에 로컬 보존합니다.

- 제조 완료 상태에서 폐기 버튼이 품질 정보 아래에 놓여 에뮬레이터의 안전 영역 밖으로 내려갔습니다. 품질 정보 옆으로 이동한 뒤 최종 캡처에서 버튼이 보이는 것을 확인했습니다. 폐기 버튼 직접 터치는 이번 수동 시나리오에서 실행하지 않았습니다.
- 최종 빌드, JVM 단위 테스트 14개, API 37 Android 테스트 6개가 통과했습니다. 회복 포션의 품질 70%에서 21골드 판매와 도감 닫기 후 타이머 재개를 확인했습니다. 최종 자료는 .gradle/Phase07-Verified-Workshop-Final.png, .gradle/Phase07-Verified-Recipes-Final.png, .gradle/Phase07-Verified-Final-AlchemistGame.log입니다.


## 손님 감정 에셋과 검증

### 교체용 PNG

손님 01~03 각각에 아래 네 파일을 준비합니다. 예를 들어 01번의 기본 파일은 `workshop_customer_01_normal.png`입니다. 기존 손님 배치 기준인 34 × 49px, RGBA 8비트 투명 PNG를 유지하고 눈과 발 기준선을 네 표정에서 같은 위치에 둡니다. 퇴장 시에는 화난 표정과 웃는 표정을 재사용합니다.

| 파일명 패턴 | 크기 | 표시 조건 |
|---|---:|---|
| `workshop_customer_{01,02,03}_normal.png` | 34 × 49px | 정상 대기 |
| `workshop_customer_{01,02,03}_impatient.png` | 34 × 49px | 초조함 |
| `workshop_customer_{01,02,03}_angry.png` | 34 × 49px | 분노, 인내심 소진 퇴장 |
| `workshop_customer_{01,02,03}_happy.png` | 34 × 49px | 판매 성공 퇴장 |
| `workshop_reaction_anger.png` | 8 × 8px | 분노한 손님의 머리 위 |
| `workshop_reaction_heart.png` | 8 × 8px | 판매 성공 손님의 머리 위 |
| `workshop_reaction_sparkle.png` | 6 × 6px | 판매 성공 손님의 반대쪽 머리 위 |

### 처리와 문제 해결

- 기존 `GameScreen.kt`의 `forEachIndexed`는 손님이 제거되면 뒤 손님을 앞으로 당깁니다. 이 방식에 퇴장 그림을 추가하면 원래 자리에서 나가는 손님과 뒤 손님이 같은 위치를 차지할 수 있어, 입장 시 빈 자리 번호를 배정하고 남아 있는 손님의 좌표를 유지했습니다. API 37에서 첫 주문 판매 직후 2·3번 손님이 원래 자리를 유지하는 것을 확인했습니다.
- `GameViewModel.refreshPatience`와 판매 확정 직후에만 감정 전환을 기록하고 대사를 한 번 선택합니다. 퇴장 표시는 주문 목록에 들어가지 않으며 기존 100ms 갱신에서 경과 게임 시간을 공유합니다. 일시정지·백그라운드에선 시간이 고정되며 스테이지 종료·재시작에서는 상태가 정리됩니다. 분노 흔들림은 Compose에서 한 번만 재생합니다.
- 빌드 성공. JVM 테스트 15개, 연결된 API 37 테스트 8개 통과. 경계값, 대사 유지, 일시정지·백그라운드, 만료 직전/직후 판매, 퇴장 중 중복 판매와 재시작을 검증했습니다.
- 에뮬레이터 플레이에서 방어 포션 판매(품질 80%, 40골드)와 구매·초조·분노·만료 이탈 로그를 확인했습니다. 정적 캡처와 원본 로그는 `.gradle/Phase07-Reaction-*.png`, `.gradle/Phase07-Reaction-AlchemistGame.log`에 보존했습니다. 흔들림 진폭·프레임 시간 및 추가 화면 크기는 별도 측정하지 않았습니다.
