# 게임 오디오 구현 및 검증

## 구현

- `res/raw`의 Ogg 3종과 WAV 14종을 `R.raw`로 연결했습니다. Activity당 MediaPlayer는 최대 하나, SoundPool은 하나입니다. SoundPool 로딩 성공이 확인된 효과음만 사용합니다.
- Activity와 기존 설정 저장소를 연결합니다. 타이틀·공방·상점 상태로 트랙을 정하고, 종료 또는 트랙 교체 시 MediaPlayer를 해제합니다. SoundPool과 오디오 포커스는 앱 종료 시 해제합니다.
- ViewModel에서 주문 추가, 재료 등록, 제조 배치 전환, 판매, 폐기, 구매와 결과 확정 시 일회성 이벤트를 전달합니다. 재구성에서는 BGM 상태만 동기화합니다. 앱이 백그라운드에 있거나 효과음이 꺼져 있을 때의 이벤트는 보관하지 않습니다.
- 각 솥의 효과음에 솥 ID와 배치 ID가 포함됩니다. 제조 시작은 새 배치에만 발생합니다. 제조 취소는 해당 솥의 시작음 스트림만 정리합니다.
- 새 오디오 코루틴은 없습니다. 중간 스테이지 클리어 효과음이 재생됐을 때만, 파일의 실제 지속 시간만큼 메인 Handler 작업을 예약합니다. 재시작, 단계 전환, 타이틀 복귀, 백그라운드, 초점 손실, 효과음 끄기, 종료 시 예약을 취소합니다. 효과음을 재생하지 않았으면 상점 BGM을 바로 요청합니다.

## 검증

- 첫 연결 테스트는 에뮬레이터가 꺼져 있어 실행할 기기가 없었습니다. 기존 API 37 AVD를 시작한 뒤 디버그 빌드와 단위 테스트 16개, 연결 테스트 9개를 통과했습니다. 추가 테스트는 두 솥의 배치 ID와 재개 시 시작음이 중복되지 않는지 확인합니다.
- Android의 첫 전체 화면 안내가 자동 입력을 가로챘습니다. 안내를 닫은 뒤 다시 실행했고, 테스트 초기에는 설정 파일이 없어 기본값에서 시작했습니다.
- 타이틀 BGM과 공방 BGM, 음량 39%·66% 변경과 ON/OFF, 14개 샘플 로딩 완료, 재실행, 두 솥의 동시 제조, 일시정지·재개, 판매·폐기, 도감·백그라운드, 분노·퇴장, 게임 오버, 타이틀 복귀 및 Activity 종료 시 해제를 에뮬레이터에서 확인했습니다.
- 재개 시 시작음 중복을 검사했습니다. 제조 시작음은 솥 1/배치 1과 솥 2/배치 2에서 각 1회이고, 두 완성음의 스트림 ID는 14와 15였습니다. 공방 BGM은 0ms 대신 기존 재생 지점에서 이어졌습니다.

### 원본 Logcat 일부

```text
12-11 09:12:12.049  7783  7783 D AlchemistAudio: SFX_PLAY cue=BREW_FINISH stream=14 pot=1 batch=1
12-11 09:12:12.256  7783  7783 D AlchemistAudio: SFX_PLAY cue=BREW_FINISH stream=15 pot=2 batch=2
12-11 09:13:15.857  7783  7783 D AlchemistAudio: AUDIO_RELEASE
12-11 09:17:44.831  9261  9261 D AlchemistAudio: SFX_PLAY cue=STAGE_CLEAR stream=35 pot=null batch=null
12-11 09:17:46.050  9261  9261 D AlchemistAudio: BGM_START track=SHOP positionMs=0
```

원본 로그는 `.gradle/GameAudio-Title-AlchemistAudio.log`, `.gradle/GameAudio-Verified-AlchemistAudio.log`에 보존합니다.

- 캠페인을 실제 입력으로 5단계까지 완료해 클리어·상점 BGM·구매·최종 클리어·재시작을 확인했습니다. 스테이지별 골드는 160/230/320/370/480G였습니다. 스테이지 1에서 제조 솥 강화 100G를 구매했습니다. 두 실행의 SFX_PLAY 로그에서 효과음 14종을 모두 확인했습니다.
- 별도 실행에서 효과음을 끄고 게임 방법을 열고 닫는 동안 타이틀 BGM을 유지했습니다. 스테이지 1을 150G로 클리어한 뒤 클리어 효과음 없이 상점 BGM이 시작됐고, 다음 스테이지에서 정지했습니다. 타이틀로 돌아가 효과음을 다시 켰습니다.
- 캠페인 로그는 .gradle/GameAudio-Campaign-AlchemistAudio.log, 효과음 비활성화 로그는 .gradle/GameAudio-MutedShop-AlchemistAudio.log입니다. 실물 기기 청감과 다른 앱이 오디오 포커스를 빼앗는 시나리오는 별도 확인하지 않았습니다.
