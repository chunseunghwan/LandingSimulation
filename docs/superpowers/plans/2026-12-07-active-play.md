# Pixel Tower 직접 관제 개편 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 근무 내내 플레이어가 스트립을 클릭해 직접 관제하고(수당 ×2·콤보·PERFECT), 긴급 유형·사건·이벤트에 대응하며, 근무 사이 업그레이드·등급 승급으로 메가 허브까지 성장하는 게임.

**Architecture:** 모델(`pixeltower.model`)에는 직접 처리 훅(`EmergencyContext.clear`)과 복행 연료 인자만 더한다. 게임 규칙은 `pixeltower.game`(libGDX 없음, JUnit): `PlayerEmergencyHandler`가 긴급 카드 + 스트립 예약을 함께 맡고, `AutoController`가 알고리즘을 감싸 지연·폐쇄·정지를 걸며, `Shift`가 수당·콤보·사건·이벤트를 계산한다. 커리어(업그레이드·등급·저장)는 `Loadout`(한 근무의 수치 묶음)을 만들어 `Shift`에 넘긴다. 화면은 그리기와 입력만.

**Tech Stack:** Java 17, libGDX 1.14.2, JUnit 5.11.4, Gradle 9.9.2, Python 3 + Pillow + numpy (에셋·효과음 생성).

**Spec:** `docs/superpowers/specs/2026-12-07-active-play-design.md` (이하 "설계"), 기존 `docs/superpowers/specs/2026-12-04-pixel-tower-design.md`.

## Global Constraints

- `model/policy/sim/game` 패키지는 `com.badlogic` import 금지.
- 과제 동작 불변: 기존 테스트 전부 통과, `gradlew -q core:simulate --args="baseline 30"` 출력 형식 그대로. 새 정책 `FuelPriorityPolicy`는 과제 비교(Compare/LiveCompare)에 넣지 않는다.
- 1틱 = 게임 내 1분, 근무 480틱, 1틱 0.75초, 프레임당 최대 1틱 (슬로모션 중 틱 길이 ×3).
- 내부 해상도 320×180, Nearest, 한글 Galmuri. libGDX 개념은 짧은 주석으로.
- 게임 랜덤은 `Shift`에 주입한 시드 하나에서 (같은 시드 + 같은 입력 → 같은 근무).
- 잘못 배정은 거절(메시지)이지 사고가 아니다. 사고 = 긴급 카운트다운 0 (설계 §4.1).
- 커밋 꼬리말 `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`, 브랜치 `feature/lru-simulation`.
- 활주로 중심선 y (내부 좌표, 위→아래 = R1→Rn): 3개 `{122,105,85}`, 4개 `{124,112,98,83}`, 5개 `{125,115,105,93,81}`, 6개 `{126,118,109,100,90,80}`, 8개 `{127,121,115,108,101,94,86,79}`.

## Review Focus

1. **집은 사이 자동 관제가 그 비행기를 먼저 처리함:** 활주로를 클릭하는 순간 `NO_SUCH_PLANE`으로 조용히 거절·집기 해제, 다른 비행기가 배정되지 않음 → Task 3 `clearOfPlaneNoLongerHeadIsRejected`.
2. **예약했는데 다음 틱 전에 자동이 처리(같은 틱 serve 순서):** 예약된 활주로는 자동이 쓰지 않고, 예약 비행기는 그 활주로가 아닌 다른 활주로의 자동 처리로도 빠지지 않아야 한다 → Task 3 `reservedPlaneIsNotTakenByAuto`.
3. **화재 활주로에 이미 예약된 스트립이 있는 상태에서 화재 착륙:** 같은 틱 예약은 유지되고 다음 틱부터 폐쇄 → Task 6 `closureStartsAfterLanding`.
4. **집은 상태에서 창 밖·창틀·빈 칸 클릭:** 집기만 해제되고 배정 없음 → Task 5 `PlayLayoutTest.clickOutsideWindowIsNoRunway` 및 `stripAt` 빈 칸 null.
5. **저장 파일이 깨졌거나 옛 형식:** 이어하기 비활성 + 새 커리어로 시작, 예외로 죽지 않음 → Task 10 `corruptSaveLoadsAsNull`.

---

## File Structure

```
core/src/main/java/pixeltower/model/   AirPlane(initialLimit), EmergencyContext(clear, goAround(r,n)), AirPort(구현)
core/src/main/java/pixeltower/policy/  FuelPriorityPolicy (신규)
core/src/main/java/pixeltower/game/
  Loadout.java           한 근무의 수치 묶음 (업그레이드·등급이 채움)
  AutoController.java    알고리즘 래퍼: 지연·폐쇄·정지
  PlayerEmergencyHandler 긴급 카드 + 스트립 예약 (확장)
  Strip.java, StripBoard.java   보드 표시용 (정렬·표시 수)
  Scoring.java           수당·콤보·PERFECT
  ScoreEvent.java        이번 틱 연출용 기록
  EmergencyType.java     유형 6종 수치
  Incidents.java         활주로 폐쇄(화재·잔해·측풍)·소방차·잔해 클릭
  ShiftEvents.java       러시아워·측풍·안개·VIP 일정
  Upgrades.java, Upgrade.java   30종 표
  Tiers.java             등급 6단계: 활주로 구성, 배경, 조건, 해금
  Career.java            SP·등급·레벨·누적·최고 기록 + Loadout 생성
  Settlement.java        결산 항목·SP·도장
  SaveStore.java         Properties 저장/불러오기
core/src/main/java/pixeltower/render/  PlayLayout(활주로 표·스트립·하늘 카드), PlaneAnimator(활주로 수), Sfx
core/src/main/java/pixeltower/screen/  PlayScreen(개편), BriefingScreen, SettlementScreen, UpgradeScreen, TierUpScreen, EndingScreen, GameOverScreen(다시 하기), MainMenuScreen(이어하기)
tools/gen.py (에셋 추가), tools/gen_sounds.py (신규), assets/sounds/*.wav
```

---

## P1 — 직접 관제

### Task 1: 모델 훅 — 직접 처리, 복행 연료, 초기 제한 시간

**Files:** Modify `model/AirPlane.java`, `model/EmergencyContext.java`, `model/AirPort.java`; Test `test/.../model/AirPortGameHooksTest.java`

**Interfaces — Produces:**
- `AirPlane.initialLimit()`: 생성 시 limitTime.
- `EmergencyContext`: `default boolean clear(Runway r, ArrayDeque<AirPlane> q) { return false; }`; `default AirPlane goAround(Runway r, int fuelTicks) { return goAround(r); }`.
- `AirPort` 구현: `clear` = r 미사용·q 비어 있지 않음·(선두가 착륙기면 `r.canLand()`)일 때 선두 poll, `r.used = true`, `policy.onRunwayUsed(r)`, 통계(`recordLanding(p, now, false)` / `recordTakeoff`), `Movement` LAND/TAKEOFF, 로그 `"R1: 착륙 #12"`와 같은 형식 → true. 아니면 false(아무 변화 없음). `goAround(r, n)` = 기존 goAround에서 tick을 n번 (기존 `goAround(r)` = n 2).

- [ ] Step 1: 테스트 — `clearLandsHeadOnLandableRunway`(R1 큐 선두 착륙기를 R2에 clear → true, movements `LAND`(1), 통계 착륙 1, 같은 step R2 일반 처리 없음), `clearTakeoffOnTakeoffOnlyRunway`(이륙 큐 선두를 R3 → true, `TAKEOFF`(2)), `clearLandingOnTakeoffOnlyRunwayRefused`(→ false, 큐 그대로), `clearOnUsedRunwayRefused`, `goAroundWithZeroFuelLoss`(n=0 → 제한 시간 그대로), `initialLimitKept`(tick 후에도 초기값).
- [ ] Step 2: `./gradlew core:test --tests "*AirPortGameHooksTest"` → 컴파일 실패.
- [ ] Step 3: 구현.
- [ ] Step 4: `./gradlew core:test` 전부 PASS.
- [ ] Step 5: 커밋 `모델: 직접 처리 훅·복행 연료 인자·초기 제한 시간`.

### Task 2: 연료 우선 알고리즘

**Files:** Create `policy/FuelPriorityPolicy.java`; Test `test/.../policy/FuelPriorityPolicyTest.java`

**Produces:** `FuelPriorityPolicy extends BaselinePolicy`, `name()` = `"연료 우선"`. 배정: 새 착륙기는 **선두 제한 시간 합이 아니라** 가장 짧은 큐(Baseline과 같음), 처리: 착륙 가능 활주로는 자기 착륙 큐 선두 중 **제한 시간이 가장 짧은** 큐에서 착륙(이륙 큐가 착륙 합의 2배를 넘으면 이륙), 이륙 전용은 이륙.

- [ ] Step 1: 테스트 `servesLowestFuelHead`(R1 큐1 선두 30, 큐2 선두 12 → 12가 착륙), `takeoffWhenTakeoffQueueMuchLonger`, `takeoffOnlyRunwayTakesOff`.
- [ ] Step 2–4: 실패 확인 → 구현 → `./gradlew core:test` PASS.
- [ ] Step 5: 커밋 `정책: 연료 우선 알고리즘 (게임 Lv3)`.

### Task 3: 게임 규칙 — 자동 관제 지연, 스트립 예약, 보드, 수당·콤보·PERFECT

**Files:** Create `game/Loadout.java`, `game/AutoController.java`, `game/Strip.java`, `game/StripBoard.java`, `game/Scoring.java`, `game/ScoreEvent.java`; Modify `game/PlayerEmergencyHandler.java`, `game/AssignResult.java`, `game/Shift.java`, `game/GameRules.java`; Test `test/.../game/AutoControllerTest.java`, `StripBoardTest.java`, `ScoringTest.java`, `ShiftTest.java`(추가)

**Interfaces — Produces:**
- `Loadout` (public 필드 + `static Loadout base()`): `tier=1, algorithm=1 (1 Baseline/2 LRU/3 연료 우선), autoDelay=4, payoutMul=1.0, takeoffPayoutMul=1.0, comboCap=2.0, comboWindow=6, rescueMul=1.0, stripsPerColumn=3, skyCards=3, goAroundFuel=2, warnRange=3`. 뒤 태스크가 필드를 더한다. `AirportConfig config()` = 등급 구성(Task 9 전까지 `AirportConfig.assignment()`).
- `AutoController(SchedulingPolicy inner, IntSupplier now, IntSupplier delay, Predicate<Runway> blocked, Predicate<AirPlane> reserved) implements SchedulingPolicy`: `serve(r)` = blocked면 null; r의 선두 중 (예약되지 않았고) `now − arrivalTime ≥ delay`인 것이 없으면 null; 있으면 `inner.serve(r)` — 단 inner가 예약 비행기를 꺼내려 하면 그 큐를 건너뛰도록 **serve 전에 r의 큐 선두 중 예약 비행기가 있으면** null을 돌려준다(그 활주로는 이번 틱 자동 처리 안 함). 나머지 메서드는 위임.
- `AssignResult`에 추가: `NO_SUCH_PLANE, CANNOT_LAND_HERE, RUNWAY_CLOSED, HALTED, WRONG_RUNWAY`.
- `PlayerEmergencyHandler`: `AssignResult reserveStrip(int planeId, int runwayIndex, List<Runway> runways, Predicate<Integer> closed)` — planeId가 어떤 큐의 선두가 아니면 `NO_SUCH_PLANE`, 착륙기 + 이륙 전용 → `CANNOT_LAND_HERE`, 폐쇄 → `RUNWAY_CLOSED`, 같은 틱 카드·스트립 예약 있음 → `RUNWAY_RESERVED`, 이미 예약 → `ALREADY_ASSIGNED`. `handle` 순서: ① 카드 착륙(복행 `goAround(r, goAroundFuel)`) ② 스트립 예약 처리(그 비행기가 아직 어떤 큐의 선두면 `ctx.clear(r, 그 큐)`, 아니면 취소) ③ 카운트다운 ④ 새 카드. `boolean isReserved(AirPlane p)`. `List<AirPlane> clearedLastStep()`(직접 처리된 비행기).
- `Strip(AirPlane plane, boolean landing, int waited, int reservedRunway, boolean warn)`. `StripBoard.of(AirPort a, PlayerEmergencyHandler h, int now, Loadout l)` → `List<Strip> landing()`(제한 시간 오름차순, id 오름차순 tie), `takeoff()`(기다린 시간 내림차순, id tie), 각 최대 `stripsPerColumn`, `int moreLanding()`, `int moreTakeoff()`. warn = 착륙기 limitTime ≤ declareAt + warnRange.
- `Scoring(Loadout l, int emergencyBonus)`: `int combo()`, `int bestCombo()`, `float comboTimer()`(0..1), `double multiplier()` = min(cap, 1+0.1·combo), `ScoreEvent auto(Movement m)`, `ScoreEvent manual(Movement m, int waited)`(combo+1 먼저, PERFECT = waited ≤ 2 → +10×배율), `ScoreEvent emergency(Movement m, int extra)`, `void tick()`(타이머 감소, 0이면 combo 0), `void breakCombo()`. 기본 수당 = `PlaneType.payout() × payoutMul`(이륙은 × takeoffPayoutMul), 직접 ×2×배율, 긴급 = (기본 + bonus×rescueMul + extra)×배율. 반올림 `Math.round`.
- `ScoreEvent(Movement movement, int coins, boolean manual, boolean perfect, int combo)`.
- `Shift(GameRules rules, Loadout loadout, long seed)` (기존 `Shift(rules, seed)` = `Loadout.base()`). 추가: `AssignResult clearStrip(int planeId, int runwayIndex)`, `StripBoard board()`, `List<ScoreEvent> scoreEvents()`(이번 step), `Scoring scoring()`, `int manualCount()`, `int perfectCount()`. 복행이 일어나면 `breakCombo`, 큐에 있던(도착 틱이 아닌) 비행기가 긴급 선언되면 `breakCombo`.
- `GameRules.base()`의 `minLimit`을 16으로 (자동 지연 4틱 동안 일반 착륙기가 긴급 임계값 8에 닿지 않도록).

- [ ] Step 1: 테스트
  - `AutoControllerTest`: `waitsDelayTicks`(도착 틱 1, delay 4 → t=4까지 serve null, t=5 처리), `blockedRunwayNeverServes`, `reservedHeadBlocksAutoOnThatRunway`.
  - `StripBoardTest`: `landingSortedByFuel`, `takeoffSortedByWait`, `limitedPerColumnWithMore`(5대·열당 3 → 3장, more 2), `warnFlag`.
  - `ScoringTest`: `manualDoublesAndCombos`(소형 10 → 직접 20, 둘째 직접 ×1.1=22·… ), `comboCapped`, `comboExpiresAfterWindow`, `perfectWhenWaitedTwoOrLess`, `autoPaysBaseNoCombo`.
  - `ShiftTest` 추가: `manualClearLandsNextStepAndPaysDouble`, `clearOfPlaneNoLongerHeadIsRejected`, `reservedPlaneIsNotTakenByAuto`, `stripToTakeoffOnlyRunwayRejected`, `goAroundBreaksCombo`, `sameSeedSameInputsSameShift`.
- [ ] Step 2: 실패 확인 `./gradlew core:test --tests "pixeltower.game.*"`.
- [ ] Step 3: 구현.
- [ ] Step 4: `./gradlew core:test` 전부 PASS (기존 ShiftTest·PlayerEmergencyHandlerTest 포함).
- [ ] Step 5: 커밋 `게임 규칙: 직접 관제 스트립·느린 자동 관제·콤보·PERFECT`.

### Task 4: 밸런스 테스트 갱신

**Files:** Modify `test/.../game/ShiftBalanceTest.java`, `screen/DemoBot.java`

- 봇 3종 (시드 1..20, 기본 근무): `emergencyOnlyBot`(긴급만 즉시 배정) → 20근무 모두 무사고. `activeBot`(긴급 + 틱마다 보드의 스트립 최대 2장을 비어 있는 활주로에 clear) → 평균 코인이 emergencyOnly의 **1.6배 이상**, 무사고. `idleBot` → 18근무 이상 사고. 근무당 평균 긴급 2~12.
- [ ] Step 1: 테스트 작성 → Step 2: 실행 → Step 3: 필요하면 `GameRules.base()`·`Loadout.base()` 수치만 조정(이유 주석) → Step 4: PASS → Step 5: 커밋 `밸런스: 직접 관제 봇 검사`.

### Task 5: 플레이 화면 — 스트립 보드, 하늘 줄 긴급 카드, 콤보 게이지, 연출

**Files:** Modify `render/PlayLayout.java`, `render/PlaneAnimator.java`, `screen/PlayScreen.java`; Test `test/.../render/PlayLayoutTest.java`

**Produces:**
- `PlayLayout`: `static float[] runwayYs(int count)`(Global Constraints 표), `runwayAt(x, y, count)` = 유리창 안에서 가장 가까운 중심선, 거리 ≤ max(4, 반간격) (창 밖·창틀 위·콘솔 → −1). 스트립 칸: 왼쪽 열 x 6, 오른쪽 열 x 102, 폭 92, 높이 14, 행 y {52, 37, 22, 7}; `stripRect(col, row)`, `stripAt(x, y)` → `{col,row}` 또는 null. 하늘 카드: y 150, x = 8 + i·102, 최대 `skyCards`; `skyCardRect(i)`, `skyCardAt(x, y, n)`.
- `PlaneAnimator.position(kind, runwayY, t)` (인덱스 대신 y).
- PlayScreen: 클릭만 (드래그 없음). 스트립/카드 클릭 = 집기(다른 것 클릭 = 바꿔 집기, 같은 것 = 해제), 집은 상태에서 활주로 클릭 또는 숫자키 1~8 = 배정, 빈 곳 클릭·Esc = 해제. 집은 동안 활주로마다 가능(초록)/불가(빨강) 띠, 마우스 아래 활주로 강조. 스트립 색: 착륙 파랑(`strip_landing`), 이륙 초록(`strip_takeoff`), 경고 노랑 틴트, 예약됨 "→R2". 콤보 게이지(콘솔 오른쪽, `text_combo` + 숫자, 배율, 타이머 막대; 증가 시 흔들림). 직접 처리 팝업 "+44" 크게, PERFECT는 `text_perfect` 0.8초. 거절 메시지(`AssignResult` 한국어). HUD: 시계, 코인, 직접/전체 처리 수, 알고리즘 이름.
- [ ] Step 1: `PlayLayoutTest` — `runwayYsForEachCount`(3·8개 값), `nearestRunwayWins`, `clickOutsideWindowIsNoRunway`, `stripAtGridAndGaps`, `skyCardAt`.
- [ ] Step 2–4: 실패 → 구현 → PASS.
- [ ] Step 5: 스크린샷 `gradlew lwjgl3:run --args="--screenshot=<scratch>/p1.png --screen=play"`로 보드·카드·게이지 확인, `play-select`(첫 카드를 집은 상태)도.
- [ ] Step 6: 커밋 `플레이 화면: 스트립 보드·하늘 긴급 카드·콤보 게이지`.

## P2 — 긴급 유형 · 사건 · 이벤트

### Task 6: 긴급 유형 6종과 활주로 사건

**Files:** Create `game/EmergencyType.java`, `game/Incidents.java`; Modify `game/EmergencyCard.java`, `game/PlayerEmergencyHandler.java`, `game/Shift.java`, `game/Loadout.java`, `game/Accident.java`; Test `test/.../game/IncidentsTest.java`, `EmergencyTypeTest.java`

**Produces:**
- `enum EmergencyType { FUEL("연료 부족","Mayday, low fuel!",0,1), ENGINE_FIRE("엔진 화재","Mayday, engine fire!",5,1), MEDICAL("응급 환자","Pan-pan, medical emergency!",10,2), BIRD_STRIKE("조류 충돌","Mayday, bird strike!",6,3), MECHANICAL("기체 결함","Mayday, hydraulic failure!",12,4), HIJACK("하이재킹 경보","Squawk 7500!",6,5) }` — `nameKo()`, `radio()`, `countdown()`(FUEL은 0 = 제한 시간), `unlockTier()`.
- `EmergencyCard`: `type()`, `countdown()` = 자체 카운트다운(FUEL = plane.limitTime), `tagged()`(쌍안경 표시).
- Loadout 추가: `typeChance`(틱당 비연료 긴급 확률, 기본 0.012 × 등급 보정), `fireClose=14, truckTicks=3, debrisAutoClear=20, birdMul=1, mechMul=1, grace=0`.
- `Incidents`: `boolean closed(int runway)`, `ClosureKind kind(int runway)`(`FIRE, DEBRIS, CROSSWIND, NONE`), `int remaining(int runway)`, `void fire(int r)`, `void debris(int r, Random rand)`(잔해 x 3개 ∈ [30, 290]), `void crosswind(int r, int ticks)`, `boolean dispatchTruck(int r)`(화재일 때만, 남은 시간 = min(남은, truckTicks)), `boolean clickDebris(int r, int index)`, `List<Float> debrisX(int r)`, `void tick()`. 폐쇄는 사건이 일어난 **다음 틱부터** 적용.
- Shift: 매 step 등급에 해금된 유형 중 가중 랜덤으로 대기 착륙기 하나를 카드로 (큐에서 제거). MECHANICAL 카드는 R1(index 0)만 → 아니면 `WRONG_RUNWAY`. HIJACK 카드가 있는 동안 `AutoController` blocked + `clearStrip` → `HALTED`. 착륙 후 FIRE → `incidents.fire(r)`, BIRD_STRIKE → `debris`. MEDICAL 착륙 extra = 남은 카운트다운 × 5. `dispatchTruck(r)`, `clickDebris(r, i)`(+2코인) 노출. Accident 사유 = 유형 이름.
- [ ] Step 1: 테스트 — `fireClosesRunwayAfterLandingAndTruckShortens`, `closureStartsAfterLanding`, `debrisClosesUntilAllClicked`, `debrisAutoClears`, `mechanicalOnlyR1`, `hijackHaltsNormalTraffic`, `typedCountdownCrashes`(화재 카드 5틱 미배정 → 사고, 사유 "엔진 화재"), `medicalBonusScalesWithCountdown`, `lockedTypesNeverAppearAtTier1`(1000틱 동안 BIRD/MECH/HIJACK 없음).
- [ ] Step 2–4 → Step 5: 커밋 `게임 규칙: 긴급 유형 6종·화재·잔해·결함·하이재킹`.

### Task 7: 근무 이벤트

**Files:** Create `game/ShiftEvents.java`; Modify `game/GameArrivals.java`(도착 배율), `game/Shift.java`, `game/Loadout.java`; Test `test/.../game/ShiftEventsTest.java`

**Produces:** `enum Kind { RUSH, CROSSWIND, FOG, VIP }`; `ShiftEvents.plan(Loadout l, Random rand, int shiftTicks)` → 시작 틱 오름차순 `List<Event(Kind kind, int start, int length, int runway)>`, 개수 = 등급 1–2: 1–2, 3–4: 2–3, 5–6: 3–4, 해금(RUSH 1, CROSSWIND·FOG 3, VIP 4), 시작 틱 ∈ [30, shiftTicks−60]. Shift: RUSH 동안 도착률 ×1.6, CROSSWIND 시작 때 `incidents.crosswind(r, 20)`(확률 × `windMul`), FOG 동안 autoDelay + `fogDelay`(기본 2, ILS로 감소), VIP = 시작 틱 이후 첫 도착 착륙기를 VIP로 (`isVip(id)`): 직접 처리 +`vipBonus`(100), 기다림 > 10틱이면 한 번 −50. `List<Event> activeEvents()`, `List<Event> startedThisStep()`, `List<ShiftEvents.Event> forecast()`(브리핑용).
- [ ] Step 1: 테스트 — `eventsRespectUnlocks`, `rushRaisesArrivals`(같은 시드에서 RUSH 구간 도착 합 > 없는 구간 × 1.3), `fogSlowsAuto`, `vipManualBonusAndLatePenalty`, `planDeterministicForSeed`.
- [ ] Step 2–4 → Step 5: 커밋 `게임 규칙: 러시아워·측풍·안개·VIP 이벤트`.

### Task 8: 사건 화면 — 불·소방차·잔해, 무전, 흔들림, 배너, 슬로모션, 쌍안경

**Files:** Modify `tools/gen.py`(소방차 24×10, 불꽃 3프레임 12×12, 잔해 5×4 2종, 금색 스트립 `strip_vip`, 화물기, 말풍선 9분할 틀, 슬로모션·쌍안경 아이콘, 경고 스트립), `game/TickTimer.java`(`setScale(float)`), `screen/PlayScreen.java`, `game/Shift.java`(`markEarly(planeId)` — 곧 긴급 선언할 비행기 목록 `pendingTyped()` 노출); Test `test/.../game/TickTimerTest.java`(scale)

- 불난 활주로: 불꽃 애니메이션 + "클릭: 소방차" 툴팁, 클릭 → 소방차가 왼쪽에서 달려옴. 잔해: 클릭 시 사라짐 + "+2". 측풍: 활주로 위 빨간 X 띠 + 바람자루. 하이재킹: 화면 위 붉은 배너 "모든 이착륙 정지". 안개: `overlays/fog.png` 페이드.
- 무전 말풍선(왼쪽 위, 2.5초, 콜사인 + 영문 + 한글 유형). 긴급 선언 0.25초 흔들림(±2px), 사고 1초 흔들림.
- 슬로모션: 콘솔 버튼 + Shift 키, `TickTimer.setScale(3)` 8초, 남은 횟수 표시, 화면 푸른 틴트.
- 쌍안경: 오른쪽 버튼 누르는 동안 하늘(창 위쪽) 2배 확대 + `binocular_mask`; 하늘 선회 비행기 = 대기 착륙기 앞 6대, `pendingTyped()`에 든 비행기는 연기(`smoke_*`), 클릭 → `markEarly` (선언 때 카운트다운 +3, 보너스 30).
- [ ] Step 1: `TickTimerTest.scaleSlowsTicks` → Step 2–4 → Step 5: 스크린샷(화재·잔해·말풍선 데모 상태 `--screen=play-incident`) → Step 6: 커밋 `플레이 화면: 화재·잔해·무전·흔들림·슬로모션·쌍안경`.

## P3 — 커리어

### Task 9: 업그레이드 30종과 등급

**Files:** Create `game/Upgrade.java`, `game/Upgrades.java`, `game/Tiers.java`; Modify `game/Loadout.java`; Test `test/.../game/UpgradesTest.java`, `TiersTest.java`

**Produces:**
- `record Upgrade(int id, Category category, String nameKo, String descKo, String effectKey, double perLevel, int baseCost, int maxLevel, int unlockTier, String icon)`, `enum Category { TRAFFIC("교통·수익"), INFRA("인프라"), SAFETY("안전"), CONTROLLER("관제사"), AUTOMATION("자동화") }`, `int cost(int level)` = round(baseCost × 1.5^level).
- `Upgrades.ALL` = 설계 §5.3 표 30행 (id 1..30 그대로). `static Loadout apply(int tier, Map<Integer,Integer> levels)` — effectKey마다 Loadout 필드 변경 (#11은 Loadout에 영향 없음, 등급은 tier 인자).
- `Tiers`: `int runways(int tier)` = {3,3,4,5,6,8}, `String nameKo(int tier)` = 저급/일반/국내/국제/허브/메가 허브, `String background(int tier, boolean night)`, `AirportConfig config(int tier)`(설계 §5.4), `int sortiesFor(int tier)`(다음 등급 승급 조건: 2→800, 3→2500, 4→6000, 5→12000, 6→22000), `double trafficBase(int tier)`(등급 기본 도착률 보정), `List<String> unlocks(int tier)`.
- Loadout 추가 필드: `landingRateAdd, takeoffRateAdd, largeShare, cargoShare, vipChanceMul, vipBonus, nightMul, spMul, windMul, fogDelay, lowFuelMul, fuelAdd, assistantCooldown(0=없음), slowmoUses=1, slowmoSeconds=8`.
- [ ] Step 1: 테스트 — `thirtyUpgradesWithUniqueIds`, `costCurve`(base 100: lv0 100, lv1 150, lv2 225), `effectsApply`(#1 lv3 → landingRateAdd 0.36, #28 lv2 → algorithm 3, #30 lv2 → goAroundFuel 0, #27 lv1 → stripsPerColumn 4), `tierRunwayCounts`, `tierConfigLastRunwayTakeoffOnly`, `tier1And2AreAssignmentConfig`.
- [ ] Step 2–4 → Step 5: 커밋 `게임 규칙: 업그레이드 30종·공항 등급 6단계`.

### Task 10: 커리어 · 결산 · 저장

**Files:** Create `game/Career.java`, `game/Settlement.java`, `game/SaveStore.java`; Test `test/.../game/CareerTest.java`, `SettlementTest.java`, `SaveStoreTest.java`

**Produces:**
- `Career`: 필드 `tier, shiftNo, sp, totalSorties, levels(Map), bestTier, longestStreak, streak`. `Loadout loadout()`, `boolean night()`(등급 ≥5이고 shiftNo 짝수), `boolean canBuy(Upgrade u)`(해금 등급, 최대 레벨, SP, #11은 `totalSorties ≥ Tiers.sortiesFor(tier+1)` + tier < 6), `boolean buy(Upgrade u)`(#11 구매 시 tier+1), `void finishShift(Settlement s)`(sp += s.sp(), totalSorties += 처리 수, shiftNo++, streak++), `void failShift()`(streak 0), `long seedForShift()`(shiftNo 기반 결정적).
- `Settlement.of(Shift s, Career c)`: `List<Line(String label, int value)>` = 설계 §5.2 항목 순서, `int total()`, `int sp()` = round(total × spMul), `char grade()` (설계 기준).
- `SaveStore(Path file)`: `void save(Career c)`, `Career load()`(없거나 깨지면 null), `boolean exists()`. 기본 경로 `%USERPROFILE%/.pixeltower/save.properties`.
- [ ] Step 1: 테스트 — `buyDeductsAndLevels`, `expansionNeedsSorties`, `expansionRaisesTier`, `settlementLinesAndGrade`, `saveRoundTrip`(임시 폴더), `corruptSaveLoadsAsNull`, `missingSaveLoadsAsNull`.
- [ ] Step 2–4 → Step 5: 커밋 `게임 규칙: 커리어·결산·저장`.

### Task 11: 커리어 화면

**Files:** Create `screen/BriefingScreen.java`, `screen/SettlementScreen.java`, `screen/UpgradeScreen.java`, `screen/TierUpScreen.java`, `screen/EndingScreen.java`; Modify `screen/PlayScreen.java`(Career/Loadout 받기, 등급 배경·밤, 활주로 수), `screen/GameOverScreen.java`(다시 하기·메뉴), `screen/ShiftEndScreen.java`(삭제 → SettlementScreen), `screen/MainMenuScreen.java`(게임 하기 = 새 커리어, 저장 있으면 덮어쓰기 확인; 이어하기 활성), `PixelTowerGame.java`(`--screen=briefing|settlement|upgrade|tierup|ending`), README.

- 브리핑: 등급 배지, "근무 N · 등급", 예보(이벤트 목록), 예상 교통량, 시작 버튼. 시작 때 저장.
- 결산: 항목이 0.4초 간격으로 슬롯머신처럼 올라감(클릭 = 건너뛰기), 합계, SP, 도장 "쾅"(`grade_X.png` 확대→원래 크기 + 흔들림), 다음 버튼 → 업그레이드.
- 업그레이드: 탭 5개, 항목 2열 카드(아이콘, 이름, Lv, 비용, 설명 1줄), 구매 가능 = 초록, 반짝임. 위: SP, "다음 등급까지 처리 N대". 알고리즘 카드는 시뮬레이션 비교 수치 한 줄(`Compare` 결과를 시드 3개로 미리 계산). 근무 시작 버튼 → 브리핑. #11 구매 → TierUpScreen.
- 승급 컷신: 옛 배경 → 새 배경 세로 와이프 2초, `text_tierup` 튕김, 해금 목록, 메가 허브면 EndingScreen.
- [ ] Step 1: 화면별 스크린샷 확인 (각 `--screen` 데모 상태).
- [ ] Step 2: 메뉴 → 게임 하기 → 브리핑 → 플레이 → (데모 봇으로) 결산 → 업그레이드 → 브리핑 흐름을 수동 실행으로 확인.
- [ ] Step 3: 커밋 `커리어 화면: 브리핑·결산·업그레이드·승급·엔딩·이어하기`.

## P4 — 사운드 · 밸런스 · 마무리

### Task 12: 효과음

**Files:** Create `tools/gen_sounds.py`, `assets/sounds/*.wav`, `render/Sfx.java`; Modify 화면들

- 소리: `siren, radio, land, takeoff, coin, perfect, combo_break, buzz, explosion, fanfare, stamp, click, buy, truck, sweep`. `Sfx.play(String name)`, `Sfx.play(name, pitch)`(코인 음 높이 = 1 + 0.03·min(combo, 20)), 사이렌은 긴급 카드가 있는 동안 반복(`loop`/`stop`). 오디오 장치가 없으면(헤드리스·스크린샷) 조용히 무시.
- [ ] Step 1: 생성 스크립트 실행, 파일 확인 → Step 2: 연결, 실행 확인 → Step 3: 커밋 `효과음`.

### Task 13: 진행 곡선 봇과 마무리

**Files:** Create `test/.../game/ProgressionTest.java`; Modify 수치(`Upgrades`, `Tiers`), README, 설계 문서 §11 결과 메모

- 봇: activeBot 수준 근무(Task 4) + 구매 규칙(확장 가능하면 확장, 아니면 처리 능력·유입을 번갈아 가장 싼 것). `reasonableBotReachesMegaHubIn18to26Shifts`(시드 3개 평균), `noUpgradeBotNeverExpands`(200근무에도 등급 1).
- [ ] Step 1: 테스트 → Step 2: 수치 조정 → Step 3: `./gradlew core:test` PASS, `gradlew lwjgl3:dist` 성공, jar 실행 확인 → Step 4: README(조작법·흐름) → Step 5: 커밋 `밸런스: 진행 곡선 검사·README`.
