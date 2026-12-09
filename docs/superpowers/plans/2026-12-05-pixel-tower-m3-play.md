# Pixel Tower M3 (플레이 최소 버전) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 메인 메뉴 "게임 하기"로 한 근무(480틱)를 플레이할 수 있게 한다. 일반 교통은 자동 관제(Baseline)가 처리하고, 연료 부족 긴급기는 긴급 보드 카드가 되어 플레이어가 활주로로 드래그해 착륙시킨다(접근 중 비행기는 복행). 카운트다운 0까지 미배정이면 사고 → 게임 오버.

**Architecture:** 모델(`pixeltower.model`)에는 게임용 훅 세 가지만 더한다(긴급 선언 임계값, 매 시간 핸들러 호출, 복행·이동 기록). 게임 규칙은 새 `pixeltower.game` 패키지(libGDX 비의존, JUnit 대상)에 두고, 화면(`PlayScreen`, `GameOverScreen`, `ShiftEndScreen`)은 `Shift` 객체를 매 틱 `step()`하고 그리기만 한다. 좌표 판정(`PlayLayout`)과 틱 타이머(`TickTimer`)는 순수 클래스로 분리해 테스트한다.

**Tech Stack:** M1–M2와 같음 (Java 17, libGDX 1.14.2, JUnit 5.11.4, Gradle 9.9.2).

**Spec:** `docs/superpowers/specs/2026-12-04-pixel-tower-design.md` §6(2), §7.1, §7.2, §7.3(연료 부족·복행·사고 ①), §7.11(게임 오버 화면), §8 플레이 화면, §10 M3. 기획 원본 `Claude outputs/PixelTower_game_spec.md` §3.1, §3.2, §3.6, §5.2. 이전 계획 `docs/superpowers/plans/2026-12-04-pixel-tower-m1-m2.md`.

**범위 밖 (뒤 마일스톤):** 콤보·퍼펙트·결산·SP·업그레이드·저장/이어하기(M4·M5), 다른 긴급 유형·활주로 폐쇄·이벤트·쌍안경·슬로모션·무전(M6), 사운드·설정(M7). "이어하기"와 "설정" 버튼은 계속 비활성.

## Global Constraints

- M1–M2 계획의 Global Constraints 전부 그대로 (320×180, Nearest, `model/policy/sim/game`은 `com.badlogic` import 금지, "알고리즘" 용어, libGDX 개념 주석, 커밋 꼬리말, 브랜치 `feature/lru-simulation`).
- 1틱 = 게임 내 1분, 1근무 = **480틱**, **1틱 = 0.75초** 실시간 (§7.1).
- 긴급 선언 임계값 **8틱**: 착륙 대기기의 남은 제한시간이 8 이하가 되면 큐에서 빠져 카드가 된다 (§7.3).
- 복행: 제한시간 **−2틱**, 큐 맨 뒤로 **새로 삽입**(재정렬 아님) (§7.3).
- 자동 관제 알고리즘 = Lv1 **Baseline** (§7.2). 활주로 구성 = `AirportConfig.assignment()` (R1·R2 이착륙, R3 이륙 전용 — 긴급 착륙 가능).
- 단위 시간당 긴급 처리 ≤ 활주로 수 → 한 활주로에는 한 틱에 카드 하나만 배정.
- 과제 시뮬레이션 동작·출력은 바뀌지 않는다: 기존 테스트 전부 계속 통과, `EmergencyHandler` 기본값은 과제 규칙(임계값 0, 긴급 없을 때 호출 안 함).
- 게임 랜덤은 모두 `Shift`에 주입된 시드의 `Random` 하나에서 (같은 시드 → 같은 근무).

## Review Focus

1. **프레임이 오래 멈춤(창 드래그, 디버거, 느린 PC로 delta 수 초):** 밀린 틱을 한 프레임에 몰아 돌리면 카드가 보이지도 않고 사고가 난다 → 프레임당 최대 1틱. Task 3 `TickTimerTest.longFrameRunsAtMostOneTick`.
2. **카드를 활주로가 아닌 곳(창틀, 콘솔, 창 밖)에 놓음:** 배정되지 않고 카드가 제자리로 돌아가야 함 → Task 3 `PlayLayoutTest.runwayAtRejectsFrameConsoleAndOutside`.
3. **같은 틱에 카드 두 장을 같은 활주로에 놓음 / 이미 배정된 카드를 다시 놓음:** 두 번째는 거절(`RUNWAY_RESERVED`, `ALREADY_ASSIGNED`), 첫 배정은 유지 → Task 2 `PlayerEmergencyHandlerTest`.
4. **도착하자마자 제한시간이 임계값 이하인 비행기, 카운트다운 1에 배정한 카드:** 앞은 즉시 카드(카운트다운 = 제한시간), 뒤는 사고 없이 착륙 → Task 1 `declaresFreshArrivalAtOrBelowThreshold`, Task 2 `cardAssignedAtCountdownOneLands`.
5. **근무 마지막 틱에 카드가 남아 있음:** 근무 종료가 우선, 사고로 처리하지 않음(남은 카드는 버림) → Task 2 `ShiftTest.shiftEndsWithPendingCardsWithoutAccident`.

---

## File Structure

```
core/src/main/java/pixeltower/model/
  EmergencyHandler.java     (수정: declareAt(), everyStep() 기본 메서드)
  EmergencyContext.java     (수정: goAround(Runway))
  AirPort.java              (수정: 임계값 선언, 매 시간 호출, 복행, movements())
  Movement.java             (신규: 이번 시간의 활주로 이동 기록)
core/src/main/java/pixeltower/game/
  GameRules.java            근무·교통·연료 수치 (data 주도 전 단계의 상수 묶음)
  GameArrivals.java         게임 도착 생성 (AirPort.Arrivals)
  PlaneType.java            소/중/대형: 스프라이트, 기본 수당
  Callsigns.java            id → "KE402" 같은 콜사인
  EmergencyCard.java        긴급 보드 카드 하나
  AssignResult.java         배정 결과 enum
  PlayerEmergencyHandler.java  카드 보드: 선언·배정·카운트다운·사고
  Accident.java             사고 경위
  Shift.java                한 근무: AirPort + 핸들러 + 시계 + 코인/처리 수
  TickTimer.java            실시간 → 틱 변환 (프레임당 최대 1틱)
core/src/main/java/pixeltower/render/
  PlayLayout.java           플레이 화면 좌표: 활주로 중심선, 카드 칸, 판정
  PlaneAnimator.java        Movement → 틱 사이 보간 위치
core/src/main/java/pixeltower/screen/
  PlayScreen.java, GameOverScreen.java, ShiftEndScreen.java
  MainMenuScreen.java       (수정: "게임 하기" 활성)
core/src/main/java/pixeltower/PixelTowerGame.java  (수정: --screen=play|play-drag|gameover|shift-end)
lwjgl3/.../Lwjgl3Launcher.java  (수정: 주석의 --screen 목록)
README.md                   (수정: 게임 하기 조작법)
core/src/test/java/pixeltower/model/AirPortGameHooksTest.java
core/src/test/java/pixeltower/game/{PlayerEmergencyHandlerTest, ShiftTest, ShiftBalanceTest, GameBitsTest, TickTimerTest}.java
core/src/test/java/pixeltower/render/PlayLayoutTest.java
```

---

### Task 1: 모델 훅 — 긴급 선언 임계값, 매 시간 핸들러, 복행, 이동 기록

**Files:**
- Modify: `model/EmergencyHandler.java`, `model/EmergencyContext.java`, `model/AirPort.java`, `test/.../model/EmergencyHandlerTest.java`(익명 `EmergencyContext`에 `goAround` 추가)
- Create: `model/Movement.java`, `test/.../model/AirPortGameHooksTest.java`

**Interfaces:**
- Produces:
  - `EmergencyHandler`: `default int declareAt() { return 0; }` — 착륙 대기기 `limitTime <= declareAt()`이면 큐에서 빼서 긴급으로 넘긴다. `default boolean everyStep() { return false; }` — true면 긴급이 없어도 매 시간 `handle`을 빈 목록으로 부른다.
  - `EmergencyContext`: `AirPlane goAround(Runway r)` — r의 "접근 중" 착륙기(= `r.urgentQueue()`, 없으면 번호 순 첫 비어 있지 않은 착륙 큐의 선두)를 빼서 `tick()` 2번(제한시간 −2) 후 `policy.chooseLandingQueue(전체 착륙 큐)`에 `offer`. 반환 = 복행한 비행기, 착륙 큐가 비었거나 없으면(R3) `null`. 로그 `"R1: 복행 #12"`.
  - `public record Movement(int runwayIndex, AirPlane plane, Kind kind)`, `enum Kind { LAND, TAKEOFF, EMERGENCY_LAND, GO_AROUND }` (`model` 패키지).
  - `AirPort.movements()`: 이번 `step()`의 이동 목록(읽기 전용, 매 step 시작 시 비움). 순서 = 일어난 순서(긴급 처리 → 일반 처리).
- 과제 경로는 그대로: 기본 핸들러에서 `limitTime <= 0` ≡ 기존 `== 0`, 긴급 없으면 `handle` 미호출.

- [ ] **Step 1: 실패하는 테스트 작성** — `AirPortGameHooksTest` (도착은 시간별 배열을 돌려주는 익명 `AirPort.Arrivals`, 정책 `BaselinePolicy`, `AirportConfig.assignment()`; 기록용 핸들러는 받은 목록·호출 수를 저장하고 필요하면 `ctx`로 착륙/복행):
  - `declaresAtThreshold`: 핸들러 `declareAt()=8`. t=1에 연료 20·12 도착 → step 1에서 handle 미호출 또는 빈 목록. 연료 12 비행기가 큐에 남아 있다가 제한시간 8이 되는 step에서 정확히 그 비행기 하나를 받는다(그 step 이후 `waitingLandings()`에서 빠짐). (일반 처리로 먼저 착륙하지 않게 R1·R2 착륙 큐에 앞선 비행기를 채우거나, 연료 12 비행기를 큐 뒤쪽에 둔다.)
  - `declaresFreshArrivalAtOrBelowThreshold`: `declareAt()=8`, t=1에 연료 5 도착 → step 1에서 그 비행기(`limitTime()==5`)를 받는다.
  - `everyStepHandlerCalledEvenWithoutEmergencies`: `everyStep()=true`, 도착 없음, 3 step → 호출 3번, 매번 빈 목록.
  - `goAroundMovesApproachingPlaneToBackMinusTwo`: R1 착륙 큐에 비행기 A(제한시간 30)·B가 있는 상태에서 핸들러가 `ctx.goAround(R1)` → 반환 A, A의 제한시간 28, A는 어떤 착륙 큐의 맨 뒤(`peekLast()==A`), `movements()`에 `GO_AROUND`(runwayIndex 0, A), 로그에 `"R1: 복행 #"+A.id()`.
  - `goAroundWithoutLandingQueueReturnsNull`: `ctx.goAround(R3)` → `null`, movements에 GO_AROUND 없음.
  - `movementsRecordedAndClearedEachStep`: 일반 착륙·이륙과 `ctx.land`(긴급) 후 kinds가 `LAND`/`TAKEOFF`/`EMERGENCY_LAND`, runwayIndex가 로그의 R번호−1과 일치. 다음 step(도착·처리 없음)에 `movements()` 비어 있음.
- [ ] **Step 2: 실행해서 실패 확인** — `./gradlew core:test --tests "*AirPortGameHooksTest"` → 컴파일 실패.
- [ ] **Step 3: 구현** — 위 Interfaces대로. 복행으로 제한시간이 임계값 이하가 된 비행기는 큐에 그대로 두고 다음 step의 선언 단계에서 잡힌다(같은 step에서 다시 넘기지 않음).
- [ ] **Step 4: 전체 테스트** — `./gradlew core:test` → 기존 전부 + 신규 PASS. `./gradlew -q core:simulate --args="baseline 30"` 출력이 변경 전과 같은 형식(사건 로그·주기 출력).
- [ ] **Step 5: 커밋** — `git commit -m "모델: 긴급 선언 임계값·매 시간 핸들러·복행·이동 기록 훅"`

---

### Task 2: 게임 규칙 — 도착, 기종, 콜사인, 긴급 보드, 근무

**Files:**
- Create: `game/GameRules.java`, `game/GameArrivals.java`, `game/PlaneType.java`, `game/Callsigns.java`, `game/EmergencyCard.java`, `game/AssignResult.java`, `game/PlayerEmergencyHandler.java`, `game/Accident.java`, `game/Shift.java`
- Test: `test/.../game/GameBitsTest.java`, `PlayerEmergencyHandlerTest.java`, `ShiftTest.java`, `ShiftBalanceTest.java`

**Interfaces:**
- Consumes: Task 1의 `EmergencyHandler.declareAt/everyStep`, `EmergencyContext.goAround`, `Movement`, `AirPort.movements()`.
- Produces:
  - `public record GameRules(int shiftTicks, float tickSeconds, int declareAt, double landingRate, double takeoffRate, int minLimit, int maxLimit, double lowFuelChance, int lowFuelMin, int lowFuelMax, int emergencyBonus, int startHour)`; `static GameRules base()` = `(480, 0.75f, 8, 0.9, 0.9, 12, 48, 0.02, 9, 12, 20, 8)`. landingRate·takeoffRate·제한시간 범위·lowFuel 값은 `ShiftBalanceTest`를 통과하도록 조정 가능(§12 위임) — 기본 부하는 낮게(§7.10 "약 60%") 유지.
  - `GameArrivals implements AirPort.Arrivals` — `GameArrivals(GameRules rules, Random rand)`. 착륙기 수·이륙기 수 = 평균 `landingRate`/`takeoffRate`인 포아송(Knuth). 착륙기 연료(소모량 1) = 확률 `lowFuelChance`로 `[lowFuelMin, lowFuelMax]`, 아니면 `[minLimit, maxLimit]` 균등. `t > shiftTicks`면 도착 없음.
  - `enum PlaneType { SMALL(10, "planes/plane_small"), MEDIUM(15, "planes/plane_medium"), LARGE(25, "planes/plane_large") }` — `int payout()`, `String sprite()`(`+".png"`), `String emergencySprite()`(`+"_emergency.png"`), `static PlaneType of(int planeId)`: id 해시로 결정적, 비율 약 50/35/15.
  - `final class Callsigns` — `static String of(int planeId)`: 결정적, 형식 `[A-Z0-9]{2}\d{3}`(항공사 접두 8개 예: KE, OZ, LJ, TW, 7C, ZE, BX, RS).
  - `enum AssignResult { OK, NO_SUCH_CARD, ALREADY_ASSIGNED, NO_SUCH_RUNWAY, RUNWAY_RESERVED }`
  - `final class EmergencyCard` — `AirPlane plane()`, `int countdown()`(= `plane.limitTime()`), `int reservedRunway()`(미배정 −1), `String reason()`(M3는 항상 `"연료 부족"`).
  - `final class PlayerEmergencyHandler implements EmergencyHandler` — `PlayerEmergencyHandler(int declareAt)`; `declareAt()`=인자, `everyStep()`=true; `List<EmergencyCard> cards()`(선언 순, 읽기 전용); `AssignResult assign(int planeId, int runwayIndex, int runwayCount)`; `List<AirPlane> crashedLastStep()`.
    `handle` 순서: ① 배정된 카드마다 `ctx.goAround(r)` 후 `ctx.land(p, r)`, 카드 제거 ② 남은 (이전 step부터 있던) 카드는 `plane.tick()`, 제한시간 0이면 `ctx.crash(p)`·카드 제거·`crashedLastStep`에 추가 ③ 이번에 넘어온 긴급기를 새 카드로 추가(이번 step에는 tick하지 않음 — `updateLimitTime`에서 이미 줄었다).
  - `public record Accident(int tick, String clock, int planeId, String callsign, String reason)` — `String text()` = `clock + " " + callsign + " " + reason + ", 미배정"` (예: `"10:32 KE402 연료 부족, 미배정"`).
  - `final class Shift` — `Shift(GameRules rules, long seed)`; `void step()`(끝났으면 아무것도 안 함); `int tick()`; `boolean gameOver()`; `boolean finished()`(480번째 step 후 사고가 없으면 true); `boolean over()`; `AirPort airport()`; `List<EmergencyCard> cards()`; `AssignResult assign(int planeId, int runwayIndex)`; `List<Movement> movements()`(이번 step); `int payout(Movement m)` = LAND/TAKEOFF → `PlaneType.of(id).payout()`, EMERGENCY_LAND → 그것 + `emergencyBonus`, GO_AROUND → 0; `int coins()`, `int landed()`(일반+긴급), `int tookOff()`, `int emergenciesHandled()`, `int goArounds()`; `Optional<Accident> accident()`; `String clock()` = `clock(tick())`; `static String clock(GameRules r, int tick)` → `"HH:MM"`(startHour 기준). AirPort = `new AirPort(new GameArrivals(rules, rand), new BaselinePolicy(), AirportConfig.assignment(), handler)`.

- [ ] **Step 1: 실패하는 테스트 작성**
  - `GameBitsTest`: `clock(base, 0)=="08:00"`, `clock(base, 150)=="10:30"`, `clock(base, 480)=="16:00"`; `Callsigns.of(42)`가 두 번 같고 정규식 `[A-Z0-9]{2}\d{3}` 일치, 짝수 id 2..200에서 서로 다른 값 ≥ 20개; `PlaneType.of` id 1..3000 비율 SMALL 40–60%, MEDIUM 25–45%, LARGE 8–22%; `GameArrivals` 같은 시드 두 개가 t=1..100에서 같은 결과, 10000틱 평균 착륙기 수가 `landingRate ± 0.05`, 모든 연료가 `[lowFuelMin, maxLimit]` 안, t=481 도착 0.
  - `PlayerEmergencyHandlerTest` (Task 1처럼 스크립트 도착 + `AirPort(..., new PlayerEmergencyHandler(8))`):
    - `fuelBelowThresholdBecomesCard`: 연료 8 도착 → step 1 후 카드 1장, `countdown()==8`, `reservedRunway()==-1`, `waitingLandings()==0`.
    - `countdownDecreasesAndCrashesAtZero`: 위 카드를 배정하지 않으면 step마다 countdown 7,6,…; countdown이 0이 되는 step에 `getStats().getCrashes()==1`, `crashedLastStep()`에 그 비행기, `cards()` 비어 있음.
    - `assignedCardLandsNextStepAndBlocksRunway`: 카드를 R3(index 2)에 `assign` → OK, `reservedRunway()==2`; 다음 step `movements()`에 `EMERGENCY_LAND`(2), 같은 step R3 이륙 없음, 카드 제거, 사고 0.
    - `cardAssignedAtCountdownOneLands`: countdown 1일 때 배정 → 다음 step 착륙, 사고 0.
    - `assignToRunwayWithApproachingPlaneCausesGoAround`: R1 착륙 큐에 비행기가 있을 때 카드를 R1(index 0)에 → 다음 step movements에 `GO_AROUND`(0) 다음 `EMERGENCY_LAND`(0).
    - `secondCardSameRunwaySameTickRejected`: 카드 2장, 둘째를 같은 활주로에 → `RUNWAY_RESERVED`, 첫 배정 유지. 첫 카드 재배정 → `ALREADY_ASSIGNED`. 없는 id → `NO_SUCH_CARD`. runwayIndex 3 → `NO_SUCH_RUNWAY`.
  - `ShiftTest`:
    - `sameSeedSameShift`: 시드 7 두 근무를 480 step → `coins/landed/tookOff`와 매 step 카드 수가 같음(카드는 무시하는 근무라면 사고 시점도 같음).
    - `accidentEndsShiftWithText`: 카드를 무시하는 근무를 사고까지 진행 → `gameOver()`, `over()`, `accident().get().text()`가 `"\\d\\d:\\d\\d [A-Z0-9]{2}\\d{3} 연료 부족, 미배정"` 일치, 이후 `step()`해도 `tick()` 그대로.
    - `shiftEndsWithPendingCardsWithoutAccident`: `shiftTicks=3`, `lowFuelChance=1.0`, lowFuel 9..9(3틱 안에 사고 안 남) → 3 step 후 `finished()`, `!gameOver()`, `accident()` 비어 있음.
    - `coinsFollowPayout`: 근무 진행 중 매 step `coins` 증가분 == `movements()`의 `payout` 합.
  - `ShiftBalanceTest` (§7.10의 M3 최소판, 시드 1..20, `GameRules.base()`):
    - `instantBotSurvivesBaseShift`: 매 step 전에 미배정 카드마다 이륙 전용 활주로 먼저, 다음 번호 순으로 비어 있는 활주로에 `assign`하는 봇 → 20근무 모두 `finished()`, 사고 0.
    - `emergenciesHappenButNotFlood`: 위 봇의 근무당 평균 `emergenciesHandled()`가 2 이상 12 이하.
    - `idleBotCrashes`: 배정하지 않는 봇 → 20근무 중 18 이상이 `gameOver()`.
- [ ] **Step 2: 실행해서 실패 확인** — `./gradlew core:test --tests "pixeltower.game.*"` → 컴파일 실패.
- [ ] **Step 3: 구현** — 위 Interfaces대로. 수치 조정이 필요하면 `GameRules.base()`만 바꾸고 바꾼 이유를 한 줄 주석으로.
- [ ] **Step 4: 전체 테스트** — `./gradlew core:test` → 전부 PASS.
- [ ] **Step 5: 커밋** — `git commit -m "게임 규칙: 근무·도착·긴급 보드·복행·사고 판정"`

---

### Task 3: 플레이 화면 — 유리창·콘솔·카드 드래그·HUD

**Files:**
- Create: `game/TickTimer.java`, `render/PlayLayout.java`, `render/PlaneAnimator.java`, `screen/PlayScreen.java`
- Modify: `PixelTowerGame.java` (`screenFor`: `play`, `play-drag`)
- Test: `test/.../game/TickTimerTest.java`, `test/.../render/PlayLayoutTest.java`

**Interfaces:**
- Consumes: Task 2의 `Shift`, `EmergencyCard`, `AssignResult`, `PlaneType`, `Callsigns`, `Movement`; M1–M2의 `BaseScreen`, `Art`, `Fonts`, `NineButton`, `Pointer`.
- Produces:
  - `final class TickTimer` (`game`) — `TickTimer(float tickSeconds)`; `int advance(float delta)`: delta를 `MAX_FRAME = 0.25f`로 자른 뒤 누적, 반환 0 또는 1(프레임당 최대 1틱); `float alpha()` = 누적/틱 길이(0..1, 보간용); `void setPaused(boolean)`(멈춤 중 advance는 0, 누적 유지).
  - `final class PlayLayout` (`render`, libGDX 비의존 상수·함수만):
    - 유리창 영역 `WINDOW_Y = 72`, 높이 108 (배경 `backgrounds/tier1_low_day.png` 320×108을 y=72에, 그 위에 `ui/window_frame.png`). 콘솔 `ui/console_panel.png` 320×72를 y=0에.
    - `float[] RUNWAY_Y`: 활주로 3개 중심선의 내부 y — **`tier1_low_day.png`에서 점선 중심선 행을 직접 재서** 상수로(미리보기 기준 대략 R1≈113, R2≈99, R3≈84). 창틀 세로 기둥·좌우 테두리 x 범위도 `window_frame.png`에서 재서 `FRAME_X`(배제 구간)로.
    - `int runwayAt(float x, float y)`: y가 어떤 `RUNWAY_Y ± 6` 안이고 x가 유리창 안쪽(좌우 테두리 제외, 기둥 위는 허용 — 활주로는 기둥 뒤로 이어진다)이면 그 인덱스, 아니면 −1.
    - 카드: 크기 `CARD_W = 92`, `CARD_H = 16`, 콘솔 왼쪽 보드에 2열×3행(6칸). `float[] cardRect(int slot)` → `{x, y, w, h}`; `int cardAt(float x, float y, int cardCount)` → 칸 번호 또는 −1. 7장 이상이면 6칸만 그리고 "+n".
  - `PlaneAnimator` (`render`) — `float[] position(Movement.Kind kind, int runwayIndex, float alpha)` → `{x, y}` 내부 좌표: 착륙 = 왼쪽 위에서 내려와 접지 후 감속, 이륙 = 가운데서 가속해 오른쪽 위로, 긴급 착륙 = 착륙과 같은 경로, 복행 = 내려오다 다시 상승. 곡선·타이밍은 빌더 재량(§12).
  - `PlayScreen(PixelTowerGame game, long seed)` 동작:
    - 매 프레임 `timer.advance(delta)`만큼 `shift.step()`. step마다 movements를 애니메이션 목록에 넣고, payout > 0이면 그 위치에 `effects/coin_0..3` 팝업 + "+n".
    - 그리기: 유리창(배경 → 대기 중 비행기 몇 대가 하늘에서 선회 → 이번 틱 이동 애니메이션 `PlaneType.sprite()`/긴급은 `emergencySprite()` → 창틀), 콘솔(카드, 오른쪽 패널에 시계 `shift.clock()`, 코인, 처리 대수 `landed+tookOff`, "알고리즘: Baseline", 활주로별 대기 수 `R1 착3 이1`).
    - 카드 = `ui/strip_emergency.png`를 `NineButton`처럼 3분할로 늘려 그림(드래그 중 `strip_emergency_selected.png`). 글자(작은 글꼴): 콜사인, `reason()`, 카운트다운 숫자(3 이하면 깜빡임). 배정된 카드는 "R2 배정" 표시하고 드래그 불가.
    - 드래그: 카드 위에서 누르면 집기 → 포인터를 따라감, 그 아래 `runwayAt` 활주로를 밝은 띠로 강조 → 떼면 `shift.assign`. OK가 아니면 카드가 제자리로, 1.5초 안내 문구(`RUNWAY_RESERVED` → "R2는 이번 틱에 이미 배정됨").
    - 카드가 1장 이상이면 `ui/beacon_on1/2.png` 번갈아(0.3초) + `overlays/emergency_vignette.png` 알파 맥동, 없으면 `beacon_off`.
    - Space = 일시정지 토글("일시정지" 표시), Esc = 메인 메뉴.
    - `shift.gameOver()` → 업데이트 멈추고 마지막 위치에 `effects/explosion_0..3` 1.5초 후 `game.go(new GameOverScreen(game, shift))`(Task 4). `shift.finished()` → `game.go(new ShiftEndScreen(game, shift))`(Task 4). Task 4 전에는 이 두 전환을 메인 메뉴로 임시 연결.
  - 스크린샷: `--screen=play` → 시드 1로 60틱을 즉시 진행한 상태. `--screen=play-drag` → 카드가 생길 때까지 진행(봇 없이), 첫 카드를 R3 위로 끌고 있는 상태(강조 띠 포함). `readyForScreenshot()`은 그 상태가 준비된 뒤 true.

- [ ] **Step 1: 실패하는 테스트 작성**
  - `TickTimerTest`: `normalFramesAccumulate` — 0.75초 틱에 delta 0.25 세 번 → 반환 합 1, `alpha()`가 매번 증가. `longFrameRunsAtMostOneTick` — delta 3.0 → 1, 다음 delta 0 → 0. `pausedRunsNothing` — 멈춤 중 delta 1.0 → 0, 풀고 delta 0.25 → 누적이 유지된 결과.
  - `PlayLayoutTest`: `runwayAtHitsEachCenterline` — 각 `RUNWAY_Y[i]`, x=160 → i. `runwayAtRejectsFrameConsoleAndOutside` — y=40(콘솔) → −1, y=179(창틀 위) → −1, x=1(왼쪽 테두리) → −1, x=−5·400 → −1, 활주로 사이 중간 y가 ±6 밖이면 −1. `cardSlotsDoNotOverlapAndStayInBoard` — 6칸이 서로 겹치지 않고 모두 y+h ≤ 72·x ≥ 0. `cardAtRoundTrips` — 각 칸 중심 → 그 칸, `cardCount`보다 큰 칸 → −1.
- [ ] **Step 2: 실행해서 실패 확인** — `./gradlew core:test --tests "*TickTimerTest" --tests "*PlayLayoutTest"` → 컴파일 실패.
- [ ] **Step 3: 구현** — `TickTimer`, `PlayLayout`(배경 PNG를 열어 좌표를 재서 상수로) → `PlaneAnimator` → `PlayScreen`.
- [ ] **Step 4: 전체 테스트** — `./gradlew core:test` → PASS.
- [ ] **Step 5: 스크린샷 확인** — `./gradlew lwjgl3:run --args="--screenshot=<scratchpad>/m3_play.png --screen=play"` 와 `--screen=play-drag`. PNG를 열어 확인: 배경·창틀·콘솔이 겹침 없이 맞물림, 비행기 스프라이트가 활주로 중심선 위에, 시계 "09:00", 한글 HUD 정렬. play-drag: 카드(콜사인·연료 부족·숫자)가 R3 위에 있고 R3 띠 강조, 경광등 켜짐, 붉은 가장자리.
- [ ] **Step 6: 직접 플레이 한 번** — `./gradlew lwjgl3:run`은 메인 메뉴가 아직 연결 전이므로 `--screen=play`(스크린샷 없이)로 실행해 1~2분 플레이: 카드 드래그 → 착륙 애니메이션, 접근 중인 활주로에 놓으면 복행 애니메이션, 무시하면 폭발 후 메뉴. 이상한 점은 고치고 기록.
- [ ] **Step 7: 커밋** — `git commit -m "플레이 화면: 유리창·콘솔·긴급 카드 드래그·HUD"`

---

### Task 4: 게임 오버·근무 종료 화면, 메뉴 연결, 제출 형태 재검증

**Files:**
- Create: `screen/GameOverScreen.java`, `screen/ShiftEndScreen.java`
- Modify: `screen/MainMenuScreen.java`("게임 하기" 활성, "준비 중" 표시는 이어하기 옆으로), `screen/PlayScreen.java`(Task 3의 임시 전환 교체), `PixelTowerGame.java`(`gameover`, `shift-end`), `lwjgl3/.../Lwjgl3Launcher.java`(주석의 화면 목록), `README.md`

**Interfaces:**
- Consumes: Task 2 `Shift`(`accident()`, `coins()`, `landed()`, `tookOff()`, `emergenciesHandled()`, `goArounds()`, `clock()`), Task 3 `PlayScreen(game, seed)`.
- Produces:
  - `GameOverScreen(PixelTowerGame game, Shift shift)`: 어두운 유리창 배경 + `ui/text_gameover.png` 가운데, 그 아래 사고 경위 `accident().text()`(예: "10:32 KE402 연료 부족, 미배정"), 이번 근무 기록(처리 대수, 코인, 긴급 처리, 복행), 버튼 "다시 하기"(새 시드로 `PlayScreen`) / "메인 메뉴".
  - `ShiftEndScreen(PixelTowerGame game, Shift shift)`: "근무 종료" 제목, 같은 기록 항목, 버튼 "다음 근무"(새 시드 `PlayScreen`) / "메인 메뉴". (M4에서 결산 화면으로 대체된다는 주석 한 줄.)
  - 메인 메뉴 "게임 하기" → `new PlayScreen(game, System.nanoTime())`.
  - 스크린샷: `--screen=gameover` → 시드 1 근무를 카드 무시로 사고까지 즉시 진행한 `GameOverScreen`. `--screen=shift-end` → Task 2 `instantBotSurvivesBaseShift`와 같은 봇으로 시드 1 근무를 끝까지 진행한 `ShiftEndScreen`. (봇 배정 함수는 `Shift`에 두지 말고 스크린샷용 헬퍼 한 곳에, 테스트와 같은 규칙으로.)
  - README "게임 하기" 절: 목표(한 근무 무사고), 조작(긴급 카드를 유리창의 활주로로 드래그, 접근 중인 활주로면 복행, Space 일시정지, Esc 메뉴), 사고 조건.

- [ ] **Step 1: 구현** — 두 화면, 메뉴 연결, 스크린샷 화면.
- [ ] **Step 2: 전체 빌드** — `./gradlew build` → `BUILD SUCCESSFUL`.
- [ ] **Step 3: 스크린샷 확인** — `--screen=menu`(게임 하기 활성), `--screen=gameover`(GAME OVER 이미지·경위 문장·기록, 한글 깨짐 없음), `--screen=shift-end`.
- [ ] **Step 4: 프로젝트 밖에서 exe 재검증** (§11) — `./gradlew lwjgl3:packageWindows` 후 zip을 scratchpad의 새 빈 폴더에 풀고, PATH에서 java를 뺀 셸에서 `PixelTower/PixelTower.exe --screenshot=<그 폴더>/shot_play.png --screen=play` → PNG에 플레이 화면.
- [ ] **Step 5: 커밋** — `git commit -m "게임 오버·근무 종료 화면, 메뉴에서 게임 하기"` (생성된 jar/zip은 커밋하지 않는다).

---

## 다음 계획

M4 근무 결산·SP·업그레이드(data/upgrades.json 30종)·저장/이어하기 — 이 계획의 `Shift`(코인·처리 수·사고), `GameRules`(업그레이드 효과가 바꿀 수치), `ShiftEndScreen`(결산 화면으로 교체), `ShiftBalanceTest`(자동 플레이어 확장 기반)를 이어받는다.
