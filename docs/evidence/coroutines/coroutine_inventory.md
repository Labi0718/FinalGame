# 실제 코루틴 목록


| 이름 | 역할 / 선언 | Scope | 시작·반복·대기 | 일시정지와 재개 | 취소 또는 종료 | 로그 / 중복 방지 |
|---|---|---|---|---|---|---|
| 스테이지 타이머 | 남은 시간 및 마감 판정 · GameViewModel.kt:275–290 | viewModelScope | 활성 스테이지, 최대 100ms 간격 | 수동 일시정지·도감·게임 방법·백그라운드에서 게임 시계 정지. 남은 시간 기준 새 Job | 마감·재시작·스테이지 전환·타이틀 복귀·ViewModel 해제 | AlchemistGame / active Job 검사 및 run ID |
| 손님 등장 | 주문 생성 · GameViewModel.kt:605–633 | viewModelScope / launchLogged | 활성 스테이지, nextSpawnAtMs까지 대기. 첫 2초 뒤 스테이지 간격으로 반복 | 공통 일시정지에서 취소. 기존 등장 예정 시각부터 재개 | 일시정지·마감·전환·재시작·종료 | AlchemistGame / spawnJob.isActive 및 run ID |
| 손님 인내심 | 인내심·감정·퇴장 갱신 · GameViewModel.kt:635–642 | viewModelScope / launchLogged | 활성 스테이지, 100ms마다 계산 | 공통 조건에서 취소. 기존 활성 게임 시간으로 재개 | 일시정지·마감·전환·재시작·종료 | AlchemistGame / patienceJob.isActive 및 run ID |
| 솥 1 제조 | 솥별 진행·완성 · GameViewModel.kt:457,487–507 | viewModelScope, 솥별 Job | 유효한 배치 시작 또는 재개. 최대 100ms 간격으로 갱신 | 일시정지 직전 남은 시간 확정 후 취소. 같은 배치로 재개 | 완료·취소 버튼·마감·스테이지 교체·재시작·타이틀 복귀·종료 | AlchemistGame / 솥별 Job, run ID·batch ID 검사 |
| 솥 2 제조 | 솥별 진행·완성 · GameViewModel.kt:457,487–507 | viewModelScope, 솥별 Job | 유효한 배치 시작 또는 재개. 최대 100ms 간격으로 갱신 | 일시정지 직전 남은 시간 확정 후 취소. 같은 배치로 재개 | 완료·취소 버튼·마감·스테이지 교체·재시작·타이틀 복귀·종료 | AlchemistGame / 솥별 Job, run ID·batch ID 검사 |
| 품질 감소 | 솥별 완성품 품질 · GameViewModel.kt:539–574 | viewModelScope, 솥별 Job | 완성품 생성 또는 재개. 다음 품질 경계까지 대기 | 저장한 완료 시각과 동결된 게임 시간으로 재개 | 30%·판매·폐기·일시정지·스테이지 교체·종료 | AlchemistGame / 솥별 Job, run ID·batch ID 검사 |
| 종료 대기 보조 | 반복 작업의 시간 제한 대기 · GameViewModel.kt:645–647 | 호출 코루틴 | withTimeoutOrNull 구간에서 gameEnded.await | 호출 Job 취소에 따름 | 제한 시간·게임 종료·부모 취소 | 별도 태그 없음 / 독립 반복 Job 아님 |
| UI 상태 수집 | StateFlow를 화면에 전달 · GameScreen.kt:61 | Compose 생명주기 | GameRoute가 구성되고 생명주기 STARTED 이상에서 수집, 이벤트 기반 | STOPPED에서 중단, STARTED에서 최신 상태 수집 | 구성 이탈·생명주기 종료 | 별도 태그 없음 / 동일 구성의 구독 하나 |
| 분노 흔들림 | 캐릭터 이동 · CustomerActors.kt:25 | LaunchedEffect | 캐릭터가 분노하고 실행 중일 때, 340ms 키프레임 1회 | running 변경 시 효과 교체, shook 플래그로 재생 방지 | 키 변경 및 구성 이탈 | 별도 태그 없음 / 캐릭터 key·mood·running |
| 손님 퇴장 보간 | 퇴장 이동과 페이드 · CustomerActors.kt:51 | Compose 애니메이션 내부 | 퇴장 상태에서 100ms tween으로 진행률 보간 | 정지 중 snap, 활성 게임 시간 진행 시 재개 | 퇴장 상태 제거·구성 이탈 | 별도 태그 없음 / 퇴장 대상 key |
| 타이틀 누름 보간 | 버튼 크기 전환 · TitleScreen.kt:65 | Compose 애니메이션 내부 | pressed 값이 바뀔 때 목표 크기로 보간 | 게임 정지 상태와 독립 | 타이틀 구성 이탈 | 별도 태그 없음 / 버튼별 최신 목표값 |



손님 감정 계산과 퇴장 진행 상태 갱신은 인내심 Job에서 실행한다. Compose의 퇴장 보간과 좌우 흔들림은 화면의 상태를 표시한다. AudioController의 상점 BGM 지연은 Handler 예약 작업이다.
