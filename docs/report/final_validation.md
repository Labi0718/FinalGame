# Phase 12 최종 검증

## 환경 및 수정 범위

- API 37 Medium Phone 에뮬레이터, 2400×1080 가로 화면. UI 구현은 `0f673de1da3a506095853d9715651e1829d4521c`를 사용했다.
- 기존 `ApprovedWorkshop.kt`의 솥 전체 선택, 선택 안내 제거, 재료 병·이름 배치, 주문 포션 아이콘 위치, 인내심 초와 상단 남은 시간 문구 제거를 유지했다.
- Debug APK SHA-256 `09B90903DA32557E31BDB8EEEAF2F09D5468C2DEAD1A92554F39B25030CDE354`.
- `assembleDebug`, `testDebugUnitTest`, `installDebug` 성공. JVM 테스트 16개, 실패 및 오류 0개. Gradle 원본 결과는 `evidence/TEST-*.xml`에 보존했다.

## UI와 코루틴 회귀

| 항목 | 관찰 및 판정 |
|---|---|
| 선반 입력 | 상단 병 하단 (396,835)은 붉은 약초, 아래 병 상부 (396,903)는 푸른 버섯으로 기록됐다. |
| 말풍선 | 하단 장식 위의 포션 이름이 제거됐다. 포션 아이콘과 Android UI 계층의 주문 접근성 설명을 확인했다. |
| 몰입 모드 | 공방과 일시정지 캡처에서 상태 표시줄과 탐색 막대가 보이지 않았다. |
| 일시정지·재개 | 타이머는 정지·재개 모두 54,317ms. 제조는 5,864ms를 이어받았다. 정지 때 제조 Job `d5f0b8f`와 타이머·등장·인내심 Job이 `JOB_END outcome=cancelled`로 종료됐다. 이후 같은 배치의 새 제조 Job `1aefe60`이 정상 종료했고 제조 시간은 게임 시계로 6,001ms였다. |

[수정 전 공방](evidence/before-workshop.png) · [수정 후 공방](evidence/after-workshop.png) · [수정 후 선반](evidence/after-shelf-boundary.png) · [일시정지](evidence/after-pause.png) · [원본 Logcat](evidence/ui-and-pause.log)

## 전체 캠페인

기본 시간과 목표를 유지하고, 에뮬레이터에서 실제 터치 이벤트로 재료 선택·제조·판매·스테이지 전환을 수행했다. 첫 시도는 1·2스테이지를 통과했으나 3스테이지에서 솥 전환 직후 첫 재료 입력이 누락되어 중단됐다. 원본에 정제수 1개와 초기화가 기록됐다. 재시도에서는 솥 선택 후 150ms, 재료 탭 사이 및 제조 버튼 전 120ms의 대기를 두었다. 게임 코드는 변경하지 않았다. [첫 시도 원본 로그](evidence/final-campaign.log)

재시도에서는 **1~5스테이지 모두 클리어**했다. 스테이지별 획득 골드는 160 / 210 / 320 / 360 / 490G, 최종 보유 골드는 1,540G였다. 최종 목표 달성 후 솥 1에서 회복 포션을 완성하고, 마감 직전 솥 2에서 방어 포션 제조를 시작해 두 종류의 작업이 마감 시점에 활성 상태가 되도록 했다.

| 종료 확인 | Job 식별값 | 결과 |
|---|---|---|
| 스테이지 타이머 | `e2a8299` | 20:16:55.156 취소 완료 |
| 손님 등장 | `73a695e` | 20:16:55.157 취소 완료 |
| 손님 인내심 | `cadb13f` | 20:16:55.157 취소 완료 |
| 솥 2 제조, 배치 43 | `2fb5875` | 20:16:55.157 취소 완료 |
| 솥 1 품질, 배치 42 | `683b448` | 20:16:55.157 `QUALITY_JOB_END` 및 `JOB_END` |

20:16:55.139의 `GAME_CLEAR` 후 위 다섯 Job은 `stage deadline` 사유로 종료됐다. 실제 종료는 `GameViewModel.kt:661`의 완료 콜백으로 확인했다. 결과 화면을 약 10초 더 둔 뒤 다시 캡처했다. 관찰 범위에서 후속 게임 진행 이벤트가 없었다.

[재시도 원본 Logcat](evidence/final-campaign-retest.log) · [마감 직전](evidence/final-before-deadline.png) · [클리어](evidence/final-clear.png) · [10초 후](evidence/final-clear-after-wait.png)

## 연결 테스트와 검증 범위

`:app:connectedDebugAndroidTest`에서 9개가 통과했다. 진행 관련 8개에는 시작 연타, 반복 제조 취소, 손님·스테이지 마감 경계 판매, 도감·백그라운드·재시작, 감정·퇴장 시계, 오디오 일회성 이벤트가 포함된다. [원본 테스트 XML](<evidence/TEST-Medium_Phone_API_37.0(AVD) - 17.xml>)

이번에 고친 세 문제는 2400×1080의 API 37 에뮬레이터에서 재현 절차를 확인했다. 실제 휴대폰, 다른 화면 비율, 접근성 서비스의 음성 안내는 이번 검증 범위에 포함하지 않았다. 이전 `docs/evidence/` 자료는 유지했다.
