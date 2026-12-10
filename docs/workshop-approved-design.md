# 확정 시안 기반 공방 에셋 규격

작업 기준은 가로 320 × 180px입니다. 좌표 원점은 왼쪽 위입니다. 실제 화면에서는 시스템 안전 영역 안에 전체 공방을 같은 배율로 맞추고, 남는 공간은 공방 벽 무늬로 채웁니다. 개별 오브젝트의 크기와 좌표는 ApprovedWorkshop.kt에서 관리합니다.

## 위치와 에셋

최종 PNG는 `app/src/main/res/drawable-nodpi/`에 둡니다. 아래 크기는 디자인 원본의 권장 크기이며 동일한 정수 배율로 제작할 수 있습니다. 투명 에셋은 RGBA, 가장자리 또는 애니메이션 이동 공간을 포함하여 고정 캔버스로 저장합니다. 배경, 각 소품 및 UI 요소를 분리하며 포션명·골드·시간·대사는 Compose에서 그립니다.

| 에셋 파일명 | 권장 크기와 비율 | 위치 (x, y) | 투명 배경 |
|---|---|---|---|
| `workshop_room.png` | 320 × 180, 16:9 | (0, 0) | 아니요 |
| `workshop_wall_tile.png` | 32 × 32, 1:1 | 남는 화면의 반복 벽 무늬 | 아니요 |
| `workshop_customer_{01,02,03}_{normal,impatient,angry,happy}.png` | 각 54 × 54, 1:1 | (33, 34), (121, 34), (209, 34) | 예 |
| `workshop_counter.png` | 320 × 23, 320:23 | (0, 81), 화면 높이 45~58% | 예 |
| `workshop_shelf_left.png`, `workshop_shelf_right.png` | 각 85 × 73, 85:73 | (0, 103), (235, 103) | 예 |
| `workshop_cauldron_left.png`, `workshop_cauldron_right.png` | 각 64 × 58, 32:29 | (96, 118), (160, 118) | 예 |
| `workshop_cauldron_outline_left.png`, `workshop_cauldron_outline_right.png` | 각 64 × 58, 32:29 | 해당 솥과 같은 좌표 | 예 |
| `workshop_jar_glass.png`, `workshop_jar_empty.png` | 각 20 × 23, 20:23 | 내부 열 x=16, 49, 251, 284 / 행 y=106, 139 | 예 |
| `workshop_herb.png`, `workshop_water.png`, `workshop_mushroom.png`, `workshop_crystal.png`, `workshop_ore.png` | 각 12 × 12, 1:1 | 왼쪽 3칸과 오른쪽 상단 2칸, 병 중앙 | 예 |
| `workshop_potion_heal.png`, `workshop_potion_mana.png`, `workshop_potion_defense.png` | 각 16 × 16, 1:1 | 말풍선 및 솥 입구 | 예 |
| `workshop_recipe_book.png` | 45 × 25, 9:5 | 테이블 우측 약 (263, 71) | 예 |
| `workshop_order_bubble.png`, `workshop_order_tail.png` | 26 × 26, 1:1 및 8 × 7, 8:7 | 말풍선 x=65, 153, 241 / y=28 | 예 |
| `workshop_patience_frame.png` | 44 × 9, 44:9 | x=38, 126, 214 / y=78 | 예 |
| `workshop_reaction_anger.png`, `workshop_reaction_heart.png`, `workshop_reaction_sparkle.png` | 8 × 8, 8 × 8, 6 × 6, 모두 1:1 | 캐릭터 머리 위 전경 | 예 |
| `workshop_brew_bubbles_left.png`, `workshop_brew_bubbles_right.png` | 각 64 × 12, 16:3 | x=96, 160 / y=114 | 예 |
| `workshop_hud_coin.png` | 13 × 13, 1:1 | 골드 영역 (5, 3), 전체 52 × 16 | 예 |
| `workshop_hud_timer.png` | 170 × 7, 170:7 | (75, 13), STAGE 아래 | 예 |
| `workshop_hud_pause.png` | 17 × 17, 1:1 | 우상단, 28 × 28 터치 영역 내부 | 예 |

손님의 표정별 눈과 발 위치를 같은 캔버스에 맞춥니다. 카운터가 캐릭터 하단 약 7px를 가립니다. 각 선반의 병 그림과 재료 터치 범위는 각각 20 × 23, 32 × 31 디자인 단위이며, 빈 병에는 조작을 연결하지 않습니다. 책은 표시 45 × 25와 터치 51 × 32를 분리합니다.

## 변경 기록과 검증

- 이전에는 가로·세로가 별도로 확대되는 좌표와 솥 상태 패널이 혼재했습니다. 공방 전체를 단일 배율로 맞추고, 상태와 조작을 솥 전면으로 옮겼습니다. 2400 × 1080 및 1920 × 1080의 에뮬레이터 캡처에서 주요 오브젝트의 잘림과 비율을 확인했습니다.
- 첫 캡처에서 완성 포션 아이콘이 포션 이름과 겹쳤습니다. 아이콘의 시각적 위치를 5px 위로 옮겼으며, 터치 범위는 유지했습니다. 주문 말풍선에는 포션명도 표시해 색만으로 주문을 구별해야 하는 부담을 줄였습니다.
- 디버그 빌드 성공. JVM 테스트 15개와 API 37 에뮬레이터 테스트 8개 통과. 새 배치에서 방어 포션 제조 및 판매(품질 80%, 40골드), 도감 터치와 타이머 재개, 일시정지 메뉴에서 게임 방법을 여는 동작을 직접 검증했습니다. 추가 실제 기기 및 접근성 글자 크기 조합은 별도 검증하지 않았습니다.
- 로컬 기록은 `.gradle/ApprovedDesign-Before.png`(변경 전), `.gradle/ApprovedDesign-Workshop-Final.png`(겹침 수정 전), `.gradle/ApprovedVerified-Workshop-Final.png`(최종), `.gradle/ApprovedVerified-16x9.png`(16:9 기기 해상도), `.gradle/ApprovedVerified-Guide.png`, `.gradle/ApprovedVerified-Final-AlchemistGame.log`입니다. 기존 Phase 06~07 기록은 보존합니다.


## 사용자 제작 PNG 1차 적용

- 21개 파일의 이름과 해상도가 위 명세와 일치합니다. `workshop_room.png`는 320 × 180의 불투명 RGB이고 나머지는 RGBA입니다. 카운터·선반 2종, 솥·외곽선·제조 거품 각 2종, 병 2종, 재료 5종, 포션 3종, 레시피 책을 모두 적용했습니다.
- 각 이미지의 원본 종횡비를 기준으로 렌더링 영역에 맞추고 `FilterQuality.None`으로 표시합니다. 병 위 재료는 병 중심보다 아래로 2 디자인 단위 내려 내용물이 들어 있는 위치에 맞췄습니다. 거품은 64 × 12 원본에 맞춰 솥 입구 위 y=111에서 제조 중에만 표시합니다.
- 정제수 PNG는 12 × 12 규격이지만 완전 투명 픽셀이 0개이고 왼쪽 위 모서리의 알파가 253/255입니다. 병에 합성하면 주변 사각 영역이 보입니다. 파일을 수정하지 않고 적용했으며, 다음 원본 버전에서 물방울 바깥을 투명하게 내보내면 해소됩니다.
- 최초 연결 테스트는 에뮬레이터가 꺼져 있어 실행되지 않았습니다. 기존 API 37 AVD를 시작한 뒤 디버그 빌드와 연결 테스트를 완료했습니다. JVM 테스트 15개와 연결 테스트 8개가 통과했습니다.
- 2400 × 1080 에뮬레이터 캡처에서 투명 외곽과 배치, 양쪽 솥의 독립 선택과 거품, 제조 시작·취소, 완성품·품질 표시를 확인했습니다. 왼쪽 방어 포션은 품질 85%로 43G, 오른쪽 회복 포션은 품질 100%로 30G에 판매됐습니다. 책 열기·닫기와 일시정지·계속하기도 확인했습니다.
- 증빙은 `.gradle/PixelArt-Workshop.png`, `.gradle/PixelArt-Brewing.png`, `.gradle/PixelArt-Right-Brewing.png`, `.gradle/PixelArt-Right-Finished.png`, `.gradle/PixelArt-Recipes.png`, `.gradle/PixelArt-AlchemistGame.log`, `.gradle/PixelArt-Right-AlchemistGame.log`입니다.


## 사용자 제작 손님 스프라이트 적용

- `workshop_customer_{01,02,03}_{normal,impatient,angry,happy}.png` 12개를 적용했습니다. 01은 갈색 머리 모험가, 02는 금발 마법사, 03은 은색 갑옷 기사입니다. 12장 모두 54 × 54px이며 알파 0 픽셀이 1,321~1,495개 있습니다. 표정별 실제 윤곽은 조금씩 달라도 캔버스와 하단 기준은 공유합니다. 수정이 필요한 손님 원본은 발견되지 않았습니다.
- 손님 등장 시 외형을 무작위로 한 번 고릅니다. 감정이 바뀌거나 퇴장할 때도 동일한 외형과 54 × 54 배치 영역을 사용합니다. 인내심이 소진되면 angry, 구매하면 happy로 각각 전환하며 기존 분노 흔들림과 퇴장 이동을 유지합니다. PNG에 들어 있는 출현 효과를 사용하기 위해 임시 분노·구매 성공 아이콘은 제거했습니다.
- 첫 실제 캡처에서 말풍선 꼬리가 마법사의 분노 효과 일부를 덮었고, 판매 가능 가격이 얼굴 위에 놓였습니다. 말풍선을 캐릭터 중심 x+24, y=27로 옮기고 가격을 말풍선 안에 넣었습니다. 캐릭터 y=31, 인내심 게이지 y=80으로 배치하여 상반신이 더 보이도록 조정했습니다. 겹침 수정 전 `.gradle/CustomerSprites-Angry.png`, `.gradle/CustomerSprites-Three.png`와 최종 `.gradle/CustomerSprites-Final-*.png`를 보존했습니다.
- 디버그 빌드 성공, JVM 테스트 15개와 API 37 연결 테스트 8개 통과. 인내심 경계·일시정지·재개·만료 직전 및 직후 판매, 퇴장 중 중복 판매 방지, 상태 전환 전후 외형·슬롯 유지가 자동 테스트를 통과했습니다.
- API 37 에뮬레이터에서 캐릭터 3종 등장, 손님 3명 동시 등장, 기본·초조·분노·기쁨, 회복 포션 판매(품질 70%, 21G), 구매 및 인내심 소진 퇴장, 일시정지·재개를 확인했습니다. 캐릭터 3종 각각의 4개 표정 조합을 모두 따로 플레이하거나 애니메이션 프레임 시간과 추가 화면 크기를 측정하지는 않았습니다. 원본 로그는 `.gradle/CustomerSprites-Final-AlchemistGame.log` 및 `.gradle/CustomerSprites-AlchemistGame.log`입니다.


## HUD V2 적용 및 검증

- PNG 9개의 크기는 명세와 일치합니다. `workshop_order_bubble.png`(26×26), `workshop_patience_frame.png`(44×9), `workshop_patience_fill.png`(36×5), `workshop_reaction_heart.png`(8×8), `workshop_reaction_sparkle.png`(6×6), `workshop_hud_coin.png`(13×13), `workshop_hud_timer.png`(170×26), `workshop_hud_timer_fill.png`(142×6), `workshop_hud_pause.png`(17×17)입니다. 두 채움 이미지는 완전 불투명하며, 나머지 이미지에는 완전 투명 픽셀이 있습니다.
- 제한 시간 프레임의 채움 영역은 프레임 내부 (14, 13), 142×6입니다. 인내심 프레임은 (4, 2), 36×5입니다. 채움 이미지를 원래 폭으로 렌더링한 뒤 왼쪽 기준으로 클리핑하므로 가로로 찌그러지지 않습니다. 단계 제목은 프레임 위에 두고, 목표 골드 및 남은 시간은 좌우 여백을 사용합니다.
- 첫 캡처에서 판매 가격이 새 말풍선 아래의 금색 테두리 및 꼬리와 맞닿았습니다. 판매 가격을 바로 아래 별도 라벨로 옮기고 남은 시간 글자에 그림자를 추가했습니다. 원본 에셋은 수정하지 않았습니다.
- JVM 테스트 16개와 API 37 에뮬레이터 테스트 8개 통과. 클리핑 너비 0%, 50%, 100%를 단위 테스트로 확인했습니다. 실제 0%에서 기존 로직은 바로 결과 화면으로 전환합니다.
- API 37 에뮬레이터에서 회복·마나·방어 주문 아이콘, 인내심 감소 및 녹색·노란색·붉은색 표시, 분노 아이콘 단일 표시, 구매 시 하트·반짝이, 마나 포션 판매 후 28G 표시를 확인했습니다. 일시정지 및 재개 로그의 남은 시간은 모두 28,323ms였으며, 재개 후 스테이지 만료 로그와 결과 화면을 확인했습니다.
- 초기 실행 증빙은 `.gradle/HudV2-Workshop.png`, `.gradle/HudV2-Half-Angry.png`, `.gradle/HudV2-Sale.png`, `.gradle/HudV2-Expired.png`, `.gradle/HudV2-AlchemistGame.log`입니다. 이번 커밋에는 이전에 작업 트리에 남아 있던 카운터 나무판 PNG와 높이 제한도 포함합니다.


## 픽셀 아트 타이틀 및 오디오 설정

- `workshop_title.png` 1672×941 RGB 불투명. `workshop_title_button_start.png` 1037×212, `workshop_title_button_help.png` 970×194, `workshop_title_button_settings.png` 921×193, `workshop_title_button_exit.png` 970×193이며 네 버튼은 투명 모서리를 가진 RGBA입니다.
- 타이틀의 시스템 바를 숨기고 320×180 기준으로 배치합니다. 2400×1080과 1920×1080 에뮬레이터에서 그림·버튼 잘림 여부를 확인했습니다. 타이틀 버튼에는 접근성 설명과 누름 축소를 추가했습니다.
- 최초 에뮬레이터에서는 Android의 전체 화면 사용법 안내가 테스트 입력을 가로챘습니다. 안내를 한 번 닫은 뒤 재검증했습니다. 초기 설정 화면의 세로 배열에서 효과음 슬라이더가 하단에 잘려 두 채널을 가로로 나란히 배열했습니다.
- 디버그 빌드 성공, JVM 16개 및 API 37 연결 테스트 8개 통과. 최종 실행에서 게임 방법 열기·닫기, 배경음악 38%·효과음 63% 및 두 스위치 끄기 재실행 후 복원, 스테이지 진입과 타이틀 복귀, 종료 취소 및 확정을 확인했습니다. 타이틀 및 스테이지 준비 화면의 게임 타이머 및 등장 코루틴 시작 로그가 없음을 확인했습니다.
- 오디오 소스가 없어 저장만 구현했습니다. 실물 기기와 오디오 재생은 확인하지 않았습니다. 증빙은 `.gradle/CustomTitle-Verified-Final.png`, `.gradle/CustomTitle-Verified-Settings-Relaunch.png`, `.gradle/CustomTitle-16x9.png`, `.gradle/CustomTitle-Pressed.png`, `.gradle/CustomTitle-Released.png`, `.gradle/CustomTitle-Verified-AlchemistGame.log`입니다.


## 공통 판타지 메뉴와 완성형 도감

- 신규 PNG 11종을 원본 그대로 적용했습니다. 프레임 96×64, 일반·강조·경고 버튼 각 56×20, 닫기 16×16, 슬라이더 프레임 100×12·채움 88×4·손잡이 8×12, ON/OFF 각 28×14, 펼친 도감 1671×941입니다. 도감과 채움 바는 불투명 RGB이며 나머지는 바깥쪽에 투명 또는 반투명 영역이 있는 RGBA입니다.
- 공통 패널에서 모서리와 상단 중앙의 초승달을 고정하고 사이 영역을 확장합니다. 버튼은 양쪽 끝을 고정하고 가로 가운데를 확장합니다. 이미지 샘플링은 FilterQuality.None이고 모든 제목·메뉴 라벨은 Compose 텍스트로 표시합니다.
- 도감의 회복 포션(붉은 약초+정제수, 4초, 30G), 마나 포션(푸른 버섯+마력 결정, 5초, 40G), 방어 포션(철광석+정제수, 6초, 50G)이 PotionRecipe 및 PotionType 기본값과 일치합니다. 업그레이드는 실제 제조 및 판매에 반영됩니다.
- 첫 게임 오버 화면에서 프레임 자체가 스크롤되어 아래 테두리가 잘렸습니다. 결과 통계를 가로 화면에서 두 열로 정리하고 프레임 내부만 스크롤하도록 수정했습니다.
- 디버그 빌드 성공. 단위 테스트 16개, API 37 연결 테스트 8개 통과. 에뮬레이터에서 설정 변경 및 재실행 시 배경음악 41%·효과음 67%·두 토글 꺼짐 유지, 게임 방법, 종료·재시작·타이틀 복귀 확인창, 스테이지 시작, 도감, 일시정지와 재개, 시간 만료 게임 오버를 확인했습니다. 도감 열기 및 닫기, 일시정지 및 계속하기는 기존 타이머 취소·재개 로그로 확인했습니다.
- 실행 자료는 `.gradle/FantasyMenu-{Settings,Guide,Quit,Stage,Recipe,Pause,Restart,Return,GameOver}.png`와 `.gradle/FantasyMenu-AlchemistGame.log`에 보관합니다.

- 최종 빌드에서 스테이지 1~5를 실제 플레이로 클리어했습니다. 스테이지별 획득 골드는 150/220/310/360/470G이고, 스테이지 3 상점에서 제조 솥 강화 레벨 1을 100G에 구매했습니다. 최종 결과 화면의 판매 39회와 전체 획득 1510G를 확인했습니다.
- 클리어 화면에서 재시작 및 확인, 도감·설정의 닫기 버튼, 타이틀 복귀 및 확인을 눌러 검증했습니다. 별도 0골드 플레이로 게임 오버를 재현해 수정한 프레임 아래 테두리가 보이는 것을 확인했습니다.
- 최종 화면은 `.gradle/FantasyMenu-UpgradeShop.png`, `.gradle/FantasyMenu-GameClear.png`, `.gradle/FantasyMenu-GameOver-Final.png`이며 원본 로그는 `.gradle/FantasyMenu-Campaign-Retest-AlchemistGame.log`, `.gradle/FantasyMenu-FinalFlow-AlchemistGame.log`입니다. 실물 기기 및 확대 글꼴 조합은 별도로 확인하지 않았습니다.
