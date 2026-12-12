# 코루틴 작동 및 취소 실험

## 환경과 판정

- API 37 Medium Phone 에뮬레이터, 2400×1080, Debug APK. 시작 시점 소스는 `8176bf8`과 기존 로컬 `ApprovedWorkshop.kt` 변경을 포함한다. 이번 커밋에는 사용자 로컬 UI 수정이 포함되지 않는다.
- 기존 미해결 항목은 재료 행의 터치 경계, 말풍선과 포션 이름의 접촉, 공방 시스템 바 노출이다. UI와 게임 밸런스는 이 실험에서 수정하지 않았다.
- `GameViewModel.kt:661`에 `Job.invokeOnCompletion` 진단을 추가했다. 기존 `STAGE_TIMER_CANCEL`은 취소 요청이고, `JOB_END`는 Job 종료 상태에 도달한 뒤 실행되는 콜백이다. 일시정지는 게임 시계와 상태를 보존하며 이전 Job을 취소한다. 재개 시 다른 Job ID로 같은 run/배치를 이어간다. `JOB_TRACKED`는 추적 등록이며 코루틴 본문 시작은 기존 start 로그로 확인했다.
- 로그는 기기 Logcat의 threadtime, 앱 PID와 태그 필터를 사용한 원본이다. `job` 값은 프로세스 범위이므로 PID, run, 솥 번호, 배치 ID와 함께 본다. UI는 시스템바를 포함하는 원본 PNG다.
- Debug 빌드 성공, JVM 테스트 16개 통과. 자동 실행 준비에서 PowerShell의 스크립트 파일 실행 제한으로 첫 설치 후 실행이 중단됐다. IDE 셸에서 동일한 입력을 스크립트 블록으로 실행했고 그 뒤 기록된 실제 실험을 아래에 정리했다.

## 결과

| 실험 | 실제 절차와 기대 | 실제 관찰 및 판정 | 관련 코드 |
|---|---|---|---|
| A · 일시정지와 재개 | 손님 1명 입장 후 솥 1에서 방어 포션을 시작하고 일시정지, 두 번 캡처한 뒤 계속하기. 정지 중 세 시간이 고정되고 재개 후 진행되어야 한다. | **통과.** 19:41:39.307 정지 시 스테이지 57,039ms, 19:41:46.504 재개 첫 틱 57,038ms. 제조는 양쪽 모두 5,598ms. 정지 중 첫 손님 게이지의 화면 영역 (560…758,498…525)은 5,572픽셀 중 변경 0개. 제조 Job `812063e`는 19:41:39.307 취소 종료, 재개 Job `8691932`는 19:41:52.104 정상 종료. 나머지 진행 Job 세 개도 정지 시 취소 종료했다. | GameViewModel.kt:275,354,479,675 |
| B · 두 솥 | 솥 1 방어, 솥 2 마나 제조 시작. 솥 1만 취소해도 솥 2는 끝까지 진행해야 한다. | **통과.** 솥 1 배치 1 `2d95b48`, 솥 2 배치 2 `1929284`. 19:42:01.295 솥 1만 `player request`로 취소 종료. 19:42:05.632 솥 2는 정상 종료하고 품질 Job이 시작됐다. | GameViewModel.kt:487–511,539 |
| C · 재시작 | 손님과 제조가 진행 중일 때 일시정지 → 게임 재시작 확인 → 스테이지 시작. 이전 상태를 비우고 새 run의 Job만 시작해야 한다. | **통과.** 19:42:16.966–.967에 기존 제조·타이머·등장·인내심 Job 취소 종료. 확인은 19:42:23.825, 새 run 2 시작은 19:42:26.236. 새 손님은 19:42:28.238 등장. 관찰 구간에서 이전 제조 완료나 새 run의 중복 시작은 없었다. Job 취소 사유는 재시작 확인 이전의 `pause button`이다. | GameViewModel.kt:233,255–268,308 |
| D · 타이틀 | 손님과 제조가 진행 중일 때 일시정지 → 타이틀 복귀 확인 → 약 10초 관찰. 타이틀에서 이전 손님·제조·품질 이벤트가 없어야 한다. | **통과.** 19:42:40.093–.094에 네 Job이 `pause button`으로 취소 종료됐다. 19:42:46.794 타이틀 전환 이후 관찰 중 이전 게임 이벤트가 없었다. | GameViewModel.kt:117,255–256,308 |
| E · 백그라운드 | 손님이 있는 상태에서 방어 포션 제조 → 홈 → 앱 복귀. 시간 동결과 같은 배치 재개를 기대했다. | **통과.** 19:43:08.321–.322, 사유 `screen stopped/background`로 네 Job 종료. 19:43:14.539에 타이머 55,893→55,892ms, 제조 4,326→4,326ms. 동일 배치가 19:43:18.866에 완료됐고 게임 시계 기준 제조 시간은 6,001ms였다. | GameViewModel.kt:354–390,479–511 |
| F · 게임 오버 | 골드를 획득하지 않고 마감 직전에 방어 포션 제조 시작. 마감에 진행 Job이 끝나고 결과 화면에 추가 게임 이벤트가 없어야 한다. | **통과.** 19:44:24.159 제조 시작, 19:44:28.670에 0G/목표 150G로 실패. 19:44:28.703–.704에 타이머·등장·인내심·제조가 `stage deadline`으로 실제 종료됐다. 제조 Job `eb4002f`는 완료 이벤트 없이 취소됐다. 19:44:35경 결과 캡처까지 후속 게임 이벤트가 없었다. | GameViewModel.kt:320–349,661 |

D 추가 실행에서는 솥 2의 마나 포션 품질과 솥 1의 제조를 동시에 활성화했다. 19:44:48.339에 품질 Job `d5f0b8f`가 시작했고 19:44:49.004–.005에 `QUALITY_JOB_END`와 `JOB_END`가 모두 기록됐다. 19:44:55.715에 타이틀로 복귀했고 약 11초 관찰 중 이전 게임 이벤트는 없었다. [추가 원본 로그](logs/D-quality.log) · [실행 전](screenshots/D-quality-before.png) · [실행 후](screenshots/D-quality-after.png)

E 추가 실행에서는 최초 홈 캡처가 화면 전환보다 빨랐던 점을 보완했다. 백그라운드 취소 완료 로그를 기다린 뒤 홈 화면을 캡처했다. [추가 로그](logs/E-home-retest.log) · [전](screenshots/E-home-retest-before.png) · [홈](screenshots/E-home-retest-background.png) · [복귀](screenshots/E-home-retest-after.png)

## 원본 증거

| 실험 | 로그 | 실행 전후 |
|---|---|---|
| A | [A.log](logs/A.log) | [제조 중](screenshots/A-before.png) · [정지 직후](screenshots/A-paused-first.png) · [정지 후](screenshots/A-paused-last.png) · [재개](screenshots/A-resumed.png) |
| B | [B.log](logs/B.log) | [두 솥 제조 중](screenshots/B-before.png) · [취소와 완료 이후](screenshots/B-after.png) |
| C | [C.log](logs/C.log) | [이전 게임](screenshots/C-before.png) · [새 게임 안내](screenshots/C-ready.png) · [새 게임](screenshots/C-after.png) |
| D | [D.log](logs/D.log) | [공방](screenshots/D-before.png) · [타이틀](screenshots/D-after.png) |
| E | [E.log](logs/E.log) | [공방](screenshots/E-before.png) · [홈 입력 직후 전환 프레임](screenshots/E-home.png) · [복귀](screenshots/E-after.png) |
| F | [F.log](logs/F.log) | [마감 직전](screenshots/F-before.png) · [게임 오버](screenshots/F-after.png) |

취소 및 이벤트 부재는 각 로그의 관찰 구간을 기준으로 판정했다. 이번 F는 게임 오버 경로를 실행했다. 최종 클리어, 프로세스 강제 종료 시 콜백, Android 기기 전수 검사는 범위에 포함하지 않았다.
