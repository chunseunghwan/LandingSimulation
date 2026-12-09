# Pixel Tower M1–M2 (기반 + 시뮬레이션 모드) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 프로젝트를 libGDX Gradle 멀티모듈로 전환하고, 과제 시뮬레이션 모델을 게임용으로 일반화한 뒤, libGDX 메인 메뉴와 시뮬레이션 모드(과제 출력 · 2분할 실시간 비교 · 내보내기)를 만들어 exe로 실행되는 **과제 제출 가능 상태**에 도달한다.

**Architecture:** `core` 모듈 안에서 `pixeltower.model/policy/sim` 패키지는 libGDX를 import하지 않고(JUnit 대상), `pixeltower.screen/render`만 libGDX를 쓴다. `lwjgl3` 모듈은 데스크톱 런처와 패키징(jar, jpackage exe, 소스 zip)을 담당한다. 화면 검증은 런처의 `--screenshot` 옵션으로 프레임을 PNG로 저장해 확인한다.

**Tech Stack:** Java 17 툴체인, Gradle Wrapper 9.9.2, libGDX 1.14.2 (gdx, gdx-backend-lwjgl3, gdx-freetype), JUnit Jupiter 5.11.4, jpackage(JDK 17), Galmuri v2.40.4 폰트.

**Spec:** `docs/superpowers/specs/2026-12-04-pixel-tower-design.md` (§5, §5.1, §6, §8 시뮬레이션 모드, §10 M1·M2, §11). 기획 원본 `Claude outputs/PixelTower_game_spec.md` §5.3, §6, §7.

**범위 밖:** M3~M8(게임 플레이, 성장, 등급, 긴급 유형, 사운드, 밸런스)은 이 계획이 끝난 뒤 별도 계획으로 쓴다.

## Global Constraints

- libGDX `1.14.2`, Gradle Wrapper `9.9.2`, Java 툴체인 `17` (foojay 툴체인 리졸버로 다른 PC에서도 JDK 17 자동 확보).
- 내부 해상도 `320×180`, `TextureFilter.Nearest`, 정수 배율 확대, 레터박스.
- `pixeltower.model`, `pixeltower.policy`, `pixeltower.sim` 은 `com.badlogic` 를 import하지 않는다.
- 한글 폰트: UI는 `Galmuri11.ttf`, 시뮬레이션 출력은 `GalmuriMono11.ttf`. `assets/fonts/LICENSE-Galmuri.txt` 동봉.
- 화면·출력 문구에서 "정책"이 아니라 **"알고리즘"**. 시뮬레이션 모드 UI에 시드·출력 주기·시간당 도착 수를 노출하지 않는다(도착 0~3대 고정, 주기 출력 10단위 시간, 실행마다 랜덤 시드).
- 저장/내보내기 경로: `%USERPROFILE%/.pixeltower/` (exports는 `.pixeltower/exports/`).
- 기존 검사(PolicyTest 63개 + Main 시나리오 24개)는 **하나도 빠짐없이** JUnit으로 옮기고 계속 통과해야 한다.
- 코드에 libGDX 개념을 한두 줄 주석으로 설명한다(개발자가 libGDX 처음).
- 커밋 메시지 끝: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. 브랜치 `feature/lru-simulation`에서 작업.

## Review Focus

1. **실행 위치가 프로젝트가 아닐 때(jar/exe):** 에셋은 작업 디렉터리가 아니라 classpath(`Gdx.files.internal`)에서 읽혀야 한다 → Task 6에서 jar와 exe를 임시 폴더로 복사해 `--screenshot`으로 메뉴가 그려지는지 확인.
2. **드문 한글 음절이 폰트 아틀라스에 없음:** FreeType 생성 시 `incremental = true`로 필요할 때 글리프를 추가 → Task 3 스크린샷에 "똠양꿍 뷁 쒧" 같은 드문 음절 포함.
3. **창 크기가 320×180의 정수배가 아니거나 매우 작을 때:** 마우스 좌표가 내부 좌표로 정확히 변환되고 버튼 판정이 어긋나지 않아야 함 → Task 3 `PixelViewportTest`.
4. **긴 시뮬레이션 출력(5000단위 시간 ≈ 4만 줄):** 텍스트 뷰가 보이는 줄만 그려 프레임이 떨어지지 않아야 함 → Task 4 `TextScrollModelTest`(보이는 줄 범위 계산).
5. **내보내기 폴더가 없음:** `.pixeltower/exports/`가 없으면 만들고, 실패하면 화면에 오류 문구 → Task 4 `ExportTest`.

---

## File Structure

```
settings.gradle, build.gradle, gradle.properties, gradlew, gradlew.bat, gradle/wrapper/*
core/build.gradle
core/src/main/java/pixeltower/model/   AirPlane, AirPort, Runway, Statistics, ArrivalPlan,
                                        AirportConfig, RunwaySpec, EmergencyHandler, AutoEmergencyHandler
core/src/main/java/pixeltower/policy/  SchedulingPolicy, BaselinePolicy, LruPolicy
core/src/main/java/pixeltower/sim/     SimulationReport, Simulate, Compare, Ablation, QueueHistory, Export
core/src/main/java/pixeltower/         PixelTowerGame
core/src/main/java/pixeltower/render/  PixelViewport, Fonts, Art, NineButton, TextScrollModel, TextScrollView
core/src/main/java/pixeltower/screen/  MainMenuScreen, SimulationMenuScreen, ReportScreen, LiveCompareScreen
core/src/test/java/pixeltower/...      JUnit 테스트 (패키지별)
lwjgl3/build.gradle
lwjgl3/src/main/java/pixeltower/lwjgl3/Lwjgl3Launcher.java
assets/                                 ← PixelTower_assets 이동, + fonts/
tools/gen.py                            ← PixelTower_assets/gen.py 이동, OUT 경로 수정
README.md
삭제: src/, LandingSimulation.iml (Task 6), out/ (gitignore 대상)
```

---

### Task 1: Gradle 멀티모듈 전환 + 기존 코드 이식 + JUnit 이식

**Files:**
- Create: `settings.gradle`, `build.gradle`, `gradle.properties`, `core/build.gradle`, `lwjgl3/build.gradle`(빈 application, Task 3에서 채움), wrapper 파일
- Move (git mv): `src/landing/*.java` → `core/src/main/java/pixeltower/model|policy|sim/`, `src/Simulate.java|Compare.java|Ablation.java` → `core/src/main/java/pixeltower/sim/`, `PixelTower_assets/` → `assets/` (gen.py, README.md 제외), `PixelTower_assets/gen.py` → `tools/gen.py`
- Create tests: `core/src/test/java/pixeltower/policy/PolicyTest.java`, `core/src/test/java/pixeltower/model/ScenarioTest.java`
- Delete: `src/landing/PolicyTest.java`, `src/Main.java` (JUnit으로 이식 후), `src/landing/AirPlaneStatus.java`(미사용)
- Modify: `.gitignore` (`build/`, `.gradle/`, `out/`, `*.iml` 은 유지 판단: 아래)

**Interfaces:**
- Produces: 패키지 `pixeltower.model` (AirPlane, AirPort, Runway, Statistics, ArrivalPlan), `pixeltower.policy` (SchedulingPolicy, BaselinePolicy, LruPolicy), `pixeltower.sim` (SimulationReport, Simulate, Compare, Ablation). 패키지가 갈라지므로 policy가 쓰는 멤버는 public 접근자로 연다:
  - `Runway`: `public boolean canLand()`, `public int number()`, `public List<ArrayDeque<AirPlane>> landingQueues()`, `public ArrayDeque<AirPlane> takeoffQueue()`, `public ArrayDeque<AirPlane> urgentQueue()`, `public int landingSize()`, 생성자 `public Runway(int number, boolean canLand)`
  - `AirPlane`: `public int id()`, `public int limitTime()`, `public int arrivalTime()`, `public boolean isLanding()` (id 짝수), 팩토리 `public static AirPlane landing(int now, int fuel, int burnRate)`, `public static AirPlane takeoff(int now)`
  - Gradle 작업: `core:simulate`, `core:compare`, `core:ablation` (JavaExec, `--args` 전달)

- [ ] **Step 1: wrapper 생성** — 캐시된 배포로 실행: `~/.gradle/wrapper/dists/gradle-9.9.2-bin/*/gradle-9.9.2/bin/gradle wrapper --gradle-version 9.9.2` (루트에서). 확인: `./gradlew --version` 이 `Gradle 9.9.2` 출력.

- [ ] **Step 2: 빌드 스크립트 작성**
  - `settings.gradle`: `plugins { id 'org.gradle.toolchains.foojay-resolver-convention' version '1.0.0' }`, `rootProject.name = 'PixelTower'`, `include 'core', 'lwjgl3'`.
  - `gradle.properties`: `gdxVersion=1.14.2`, `org.gradle.jvmargs=-Xmx2g`, `org.gradle.caching=true`, `file.encoding` 관련: 컴파일 인코딩은 build.gradle에서 UTF-8.
  - 루트 `build.gradle`: `subprojects { apply plugin: 'java'; java { toolchain { languageVersion = JavaLanguageVersion.of(17) } }; repositories { mavenCentral() }; tasks.withType(JavaCompile) { options.encoding = 'UTF-8' } }`.
  - `core/build.gradle`: `api "com.badlogicgames.gdx:gdx:$gdxVersion"`, `api "com.badlogicgames.gdx:gdx-freetype:$gdxVersion"`, `testImplementation platform('org.junit:junit-bom:5.11.4')`, `testImplementation 'org.junit.jupiter:junit-jupiter'`, `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'`, `test { useJUnitPlatform(); testLogging { events 'failed'; exceptionFormat 'full' } }`. JavaExec 작업 `simulate`/`compare`/`ablation`(mainClass `pixeltower.sim.Simulate|Compare|Ablation`, `classpath = sourceSets.main.runtimeClasspath`, `standardOutput` 기본, `jvmArgs '-Dstdout.encoding=UTF-8'`).

- [ ] **Step 3: 코드 이동과 패키지 변경** — `git mv`로 위치 이동, `package` 선언과 import 수정, 위 접근자 추가. `Compare`/`Ablation`/`Simulate`의 `main` 동작과 출력은 바꾸지 않는다.

- [ ] **Step 4: JUnit 이식 테스트 작성** — `PolicyTest`의 각 `check(...)`를 같은 이름의 `@Test`(또는 `@ParameterizedTest`로 N=10/100/1000, 부하 2/3) assert로 옮긴다. `Main`의 하드코딩 시나리오는 `ScenarioTest`로: 시간별 `EXPECTED_LOG` 포함 검사 16개 + 최종 검증 8개(도착 8, 착륙 7, 이륙 6, 긴급 3·37.5%, 사고 1·12.5%, 보존식, 평균 착륙 대기 5/7, 평균 이륙 대기 8/6, 잔여시간 117/7, 큐 비움). 검사 이름은 `@DisplayName`으로 기존 한국어 문구 유지.

- [ ] **Step 5: 실행해서 실패/성공 확인** — 이식 직후 `./gradlew core:test` → 컴파일 오류가 있으면 접근자 누락이므로 보완. 기대: `BUILD SUCCESSFUL`, 실패 0. 개수 확인: `build/test-results/test/*.xml`의 `tests=` 합이 87 이상(63+24).

- [ ] **Step 6: 콘솔 실행기 확인** — `./gradlew -q core:simulate --args="baseline 30"` 출력에 `---------- t=30 ----------`, `[t=30 주기 출력]`, `(b) 사고 비행기` 포함. `./gradlew -q core:compare --args="5"` 가 비교표 출력.

- [ ] **Step 7: tools/gen.py 경로 수정** — `OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets")`. 확인: `python -I tools/gen.py` 실행 후 `git status`에 변경된 png가 없거나(같은 결과) 바이트만 다름 — 결과물을 커밋하지 말고 `git checkout -- assets`로 되돌린다(재현 가능성만 확인).

- [ ] **Step 8: 커밋** — `git add -A settings.gradle build.gradle gradle.properties gradlew gradlew.bat gradle core lwjgl3 assets tools .gitignore src` → `git commit -m "Gradle 멀티모듈 전환, 모델·테스트 이식"`

---

### Task 2: 모델 일반화 — 활주로 설정화 + 긴급 처리 분리

**Files:**
- Create: `core/src/main/java/pixeltower/model/AirportConfig.java`, `RunwaySpec.java`, `EmergencyHandler.java`, `AutoEmergencyHandler.java`
- Modify: `AirPort.java` (생성자·step), `BaselinePolicy.java`, `LruPolicy.java` (R3 하드코딩 제거)
- Test: `core/src/test/java/pixeltower/model/AirportConfigTest.java`, `EmergencyHandlerTest.java`

**Interfaces:**
- Consumes: Task 1의 `Runway`/`AirPlane` 접근자.
- Produces:
  - `public record RunwaySpec(boolean canLand, int landingQueues, boolean hasTakeoffQueue)`
  - `public record AirportConfig(List<RunwaySpec> runways)` + `public static AirportConfig assignment()` (R1·R2 = `(true,2,true)`, R3 = `(false,0,true)`)
  - `public interface EmergencyHandler { void handle(List<AirPlane> emergencies, List<Runway> runways, SchedulingPolicy policy, EmergencyContext ctx); }` — `EmergencyContext`는 AirPort가 넘기는 콜백 묶음: `land(AirPlane, Runway)`, `crash(AirPlane)`.
  - `public final class AutoEmergencyHandler implements EmergencyHandler` — 과제 규칙: 정책의 `emergencyOrder`대로 활주로 배정, 시간당 활주로 수까지, 남으면 사고.
  - `AirPort(Arrivals, SchedulingPolicy, AirportConfig, EmergencyHandler)`; 기존 3개 생성자는 `assignment()` + `AutoEmergencyHandler`로 위임(기존 호출부 변경 없음).
  - `AirPort.runways(): List<Runway>` (읽기 전용 뷰) — 렌더러가 사용.
  - `SchedulingPolicy.emergencyOrder(List<Runway> runways, int count): int[]` — 배열 대신 리스트로 시그니처 변경. 규칙: **이륙 전용 활주로(canLand=false)를 번호 순으로 먼저**, 그다음 착륙 가능 활주로(Baseline: 번호 순 / LRU: 가장 오래 안 쓴 순). 길이 `min(count, runways.size())`.

- [ ] **Step 1: 실패하는 테스트 작성**
  - `assignmentConfigMatchesOldLayout`: `AirportConfig.assignment()` → 활주로 3개, 착륙 큐 합 4, 이륙 큐 3.
  - `defaultEmergencyOrderUnchanged`: 과제 구성에서 Baseline `emergencyOrder(rw,1)=={2}`, `(rw,5)=={2,0,1}`; LRU 1대 `{2}`.
  - `takeoffOnlyRunwaysFirst`: 구성 `[(true,2,true),(false,0,true),(true,2,true),(false,0,true)]` → Baseline `emergencyOrder(rw,4)=={1,3,0,2}`.
  - `fourRunwayAirportConservesPlanes`: 위 4활주로 구성 + `ArrivalPlan(7,1000,3)` + 두 알고리즘 → 착륙+사고 = 착륙기 도착, 이륙 = 이륙기 도착, 큐 비움.
  - `autoHandlerCapsAtRunwayCount`: 연료 0 착륙기 4대 → 긴급 3, 사고 1 (기존 시나리오와 같은 결과를 핸들러 단위로).
- [ ] **Step 2: `./gradlew core:test --tests "*AirportConfigTest" --tests "*EmergencyHandlerTest"`** → 컴파일 실패(FAIL) 확인.
- [ ] **Step 3: 구현** — `AirPort.handleEmergency`의 수집 로직은 AirPort에 남기고(큐에서 limit 0 제거), 배정/사고 결정은 핸들러로. `LruPolicy.R3` 상수 삭제. 시그니처가 `Runway[]` → `List<Runway>`로 바뀌므로 Task 1에서 이식한 `PolicyTest`의 긴급 순서 검사(`emergencyOrder(rw, …)` 호출부)도 `List.of(...)`로 바꾼다 — 기대값은 그대로.
- [ ] **Step 4: 전체 테스트** `./gradlew core:test` → 기존 87개 + 신규 전부 PASS.
- [ ] **Step 5: 커밋** `git commit -m "모델: 활주로 구성 설정화, 긴급 처리 핸들러 분리"`

---

### Task 3: libGDX 앱 골격 — 런처, 뷰포트, 폰트, 메인 메뉴, 스크린샷 모드

**Files:**
- Create: `lwjgl3/build.gradle`(채움), `lwjgl3/src/main/java/pixeltower/lwjgl3/Lwjgl3Launcher.java`, `core/src/main/java/pixeltower/PixelTowerGame.java`, `render/PixelViewport.java`, `render/Fonts.java`, `render/Art.java`, `render/NineButton.java`, `screen/MainMenuScreen.java`
- Add: `assets/fonts/Galmuri11.ttf`, `assets/fonts/GalmuriMono11.ttf`, `assets/fonts/LICENSE-Galmuri.txt` (릴리스 v2.40.4 zip에서 추출)
- Test: `core/src/test/java/pixeltower/render/PixelViewportTest.java`

**Interfaces:**
- Produces:
  - `PixelViewport` (libGDX 비의존 순수 계산 클래스 + libGDX `Viewport` 래퍼 분리): `static int scaleFor(int screenW, int screenH)` = `max(1, min(w/320, h/180))`; `int[] toInternal(int screenX, int screenY, int screenW, int screenH)` (화면 y는 위→아래, 내부 y는 libGDX 관례대로 아래→위) ; 레터박스 오프셋 `(w - 320*s)/2`, `(h - 180*s)/2`.
  - `Fonts`: `BitmapFont ui()` (Galmuri11 11px), `BitmapFont mono()` (GalmuriMono11 11px), FreeType `incremental = true`, `Texture.TextureFilter.Nearest`.
  - `Art`: `Texture tex(String path)` 캐시(`Gdx.files.internal`), `dispose()`.
  - `NineButton`: 44×14 버튼 이미지를 좌우 4px 고정 3분할로 늘려 그림, `boolean contains(float ix, float iy)`, 상태 normal/hover/pressed/disabled.
  - `PixelTowerGame extends Game`: 공용 `SpriteBatch`, `Fonts`, `Art`, `PixelViewport`; `void go(Screen)`; 스크린샷 모드 플래그.
  - `MainMenuScreen`: 배경 `backgrounds/main_menu_bg.png`, 로고 `ui/logo.png`(y=10), 버튼 5개(내부 좌표 폭 108·높이 16·x=106·첫 y는 위에서 70, 간격 18): **게임 하기**(M3 전까지 비활성, "준비 중" 표기), **이어하기**(비활성), **시뮬레이션**(green → SimulationMenuScreen, Task 4), **설정**(비활성), **종료**(red). 하단 문구 "공항 이착륙 시뮬레이션 · Baseline vs LRU".
  - `Lwjgl3Launcher`: 창 1280×720, 제목 "Pixel Tower", vsync, 60fps. 인자 `--screenshot=<png경로> [--screen=menu|sim|report|live] [--frames=N]`: N프레임(기본 30) 렌더 후 `ScreenUtils.getFrameBufferPixmap`→`PixmapIO.writePNG` 저장하고 종료.
  - `lwjgl3/build.gradle`: `application { mainClass = 'pixeltower.lwjgl3.Lwjgl3Launcher' }`, 의존성 `project(':core')`, `gdx-backend-lwjgl3`, `gdx-platform:natives-desktop`, `gdx-freetype-platform:natives-desktop`; `sourceSets.main.resources.srcDirs += rootProject.file('assets')` (에셋을 classpath에 → jar/exe에서도 `internal`로 읽힘); `run { workingDir = rootProject.file('assets') }`.

- [ ] **Step 1: 실패하는 테스트 작성** (`PixelViewportTest`)
  - `scaleAt1280x720is4`, `scaleAt1366x768is4`, `scaleAt300x200is1`(최소 1)
  - `toInternalCenter`: 1280×720에서 화면 (640,360) → 내부 (160,90)
  - `toInternalWithLetterbox`: 1400×720(s=4, offX=60)에서 화면 (60,719) → 내부 (0,0), 화면 (59,0) → 내부 x<0
  - `buttonHitAtOddWindow`: 1000×600(s=3, offX=20, offY=30)에서 버튼 박스(내부 x106..214, y 위에서 70..86 → 내부 y 94..110)의 중앙을 화면 좌표로 변환 후 다시 `toInternal` → 박스 안.
- [ ] **Step 2: `./gradlew core:test --tests "*PixelViewportTest"`** → FAIL 확인.
- [ ] **Step 3: 구현** — 위 Interfaces대로. 폰트 파일은 scratchpad의 Galmuri zip에서 `Galmuri11.ttf`, `GalmuriMono11.ttf`, `LICENSE.txt`만 꺼내 `assets/fonts/`에.
- [ ] **Step 4: 테스트 PASS 확인** `./gradlew core:test`.
- [ ] **Step 5: 스크린샷 확인** — `./gradlew lwjgl3:run --args="--screenshot=<scratchpad>/m_menu.png --screen=menu"` 후 PNG를 열어: 배경·로고 선명(뭉개짐 없음), 버튼 5개와 한글 라벨, 하단 문구. 검증용으로 메뉴 하단에 임시로 "똠양꿍 뷁 쒧"을 그려 깨짐 없는지 확인한 뒤 그 문자열은 제거.
- [ ] **Step 6: 커밋** `git commit -m "libGDX 런처·뷰포트·폰트·메인 메뉴, 스크린샷 모드"`

---

### Task 4: 시뮬레이션 모드 ① — 과제 출력 화면 + 비교표 + 내보내기

**Files:**
- Create: `screen/SimulationMenuScreen.java`, `screen/ReportScreen.java`, `render/TextScrollModel.java`, `render/TextScrollView.java`, `sim/Export.java`
- Modify: `sim/SimulationReport.java` (`compareStats(Options)` 분리 — 화면·CSV가 재사용)
- Test: `core/src/test/java/pixeltower/render/TextScrollModelTest.java`, `core/src/test/java/pixeltower/sim/ExportTest.java`

**Interfaces:**
- Consumes: `SimulationReport.run(Options, SchedulingPolicy, PrintStream)`, `SimulationReport.compare(Options, PrintStream)` (Task 1에서 이식된 그대로).
- Produces:
  - `SimulationReport.compareStats(Options o): Map<String, Statistics>` (키 "Baseline", "LRU", 삽입 순서 유지). `compare(...)`는 이것을 써서 출력.
  - `Export`: `static Path exportsDir()` = `~/.pixeltower/exports`; `static Path writeText(Path dir, String baseName, String text)` (디렉터리 없으면 생성, 파일명 `baseName_yyyyMMdd_HHmmss.txt`, UTF-8); `static String toCsv(Map<String, Statistics>)` (헤더 `지표,Baseline,LRU`, 행은 비교표 9개 지표, 소수 2자리); `static Path writeCsv(Path dir, String baseName, Map<String, Statistics>)`.
  - `TextScrollModel` (libGDX 비의존): `TextScrollModel(List<String> lines, int visibleLines)`, `void scrollBy(int delta)`, `void page(int dir)`, `void toTop()/toBottom()`, `int first()`, `int lastExclusive()` — 범위는 [0, max(0, n−visible)]로 고정.
  - `TextScrollView`: `TextScrollModel`의 보이는 줄만 `Fonts.mono()`로 그림. 마우스 휠, PgUp/PgDn, Home/End, 오른쪽 스크롤바 드래그.
  - `SimulationMenuScreen`: 버튼 "과제 출력 보기"(→ReportScreen), "실시간 비교"(→LiveCompareScreen, Task 5), "메인으로".
  - `ReportScreen`: 상단 바 — 시뮬레이션 시간 `[-] 100 [+]`(10 단위, 1~5000; Shift는 100 단위), 알고리즘 토글 `Baseline/LRU`, 버튼 "실행", "비교", "TXT 저장", "CSV 저장"(비교 실행 후에만 활성), "뒤로". 본문 TextScrollView. 하단 상태줄(완료 줄 수, 저장 경로 또는 오류 문구). 실행은 별도 스레드에서 문자열 생성 → 완료 시 `Gdx.app.postRunnable`로 화면 갱신(libGDX는 렌더 스레드에서만 GL 호출 가능하다는 주석).
  - 옵션: `new Options(new Random().nextLong(), steps, 10, 3)` — Global Constraints대로.

- [ ] **Step 1: 실패하는 테스트 작성**
  - `TextScrollModelTest`: 40,000줄·보이는 20줄 → `toBottom()` 후 `first()==39980`, `lastExclusive()==40000`; `scrollBy(-1_000_000)` 후 `first()==0`; 10줄·보이는 20줄 → `toBottom()` 후 `first()==0`, `lastExclusive()==10`.
  - `ExportTest` (`@TempDir`): 존재하지 않는 `tmp/a/b`에 `writeText` → 파일 생성, 내용 일치, 이름이 `report_` 로 시작하고 `.txt`로 끝남; `toCsv(compareStats(new Options(3,100,10,3)))` 첫 줄 `지표,Baseline,LRU`, 총 10줄, 각 행 쉼표 2개; `writeCsv` 결과를 UTF-8로 다시 읽어 "평균 이륙 대기 시간" 포함.
- [ ] **Step 2: `./gradlew core:test --tests "*TextScrollModelTest" --tests "*ExportTest"`** → FAIL.
- [ ] **Step 3: 구현** (모델·Export → 화면 순).
- [ ] **Step 4: `./gradlew core:test`** → 전부 PASS.
- [ ] **Step 5: 스크린샷 확인** — `--screen=report` 시 런처가 ReportScreen을 열고 Baseline 100단위 실행을 자동 수행한 상태를 저장하도록 스크린샷 모드에서 처리. 확인: 머리말 "알고리즘: Baseline | 시뮬레이션 시간: 1~100", 과제 조건 2줄, t=1 로그가 고정폭으로 정렬. 비교 실행 상태(`--screen=report-compare`)에서 비교표 열 정렬 확인.
- [ ] **Step 6: 커밋** `git commit -m "시뮬레이션 모드: 과제 출력 화면, 비교표, TXT/CSV 내보내기"`

---

### Task 5: 시뮬레이션 모드 ② — 2분할 실시간 비교 + 큐 길이 그래프

**Files:**
- Create: `sim/QueueHistory.java`, `sim/LiveCompare.java`, `render/AirportView.java`, `render/LineGraph.java`, `screen/LiveCompareScreen.java`
- Test: `core/src/test/java/pixeltower/sim/LiveCompareTest.java`, `QueueHistoryTest.java`

**Interfaces:**
- Consumes: `AirPort(Arrivals, SchedulingPolicy)`, `AirPort.runways()`, `AirPort.getLog()`, `AirPort.isIdle()`, `ArrivalPlan.forSteps(seed, steps, 3)`.
- Produces:
  - `QueueHistory`: `void record(int t, int waitingLandings, int waitingTakeoffs)`, `int size()`, `int landingAt(int i)`, `int takeoffAt(int i)`, `int max()`.
  - `LiveCompare` (libGDX 비의존): `LiveCompare(long seed, int steps)` — 같은 `ArrivalPlan`으로 `AirPort` 두 개(Baseline, LRU) 생성; `void step()` 두 공항을 한 단위 시간씩(도착 종료 후엔 남은 비행기 처리, 둘 다 끝나면 아무것도 안 함); `boolean finished()`; `int now()`; `AirPort left()`, `AirPort right()`; `QueueHistory leftHistory()`, `rightHistory()`; `Map<String, Statistics> results()` (끝났을 때).
  - `AirportView`: 한 공항을 160×120 영역에 그림 — 활주로 3줄(가로 회색 띠, `R1..R3` 라벨), 각 활주로 왼쪽에 착륙 큐(작은 비행기 아이콘, 최대 8개 + "+n"), 오른쪽에 이륙 큐, 이번 시간 처리된 비행기는 활주로 위를 0.4초 동안 이동하는 애니메이션(`planes/plane_small.png`, 긴급착륙은 `_emergency`), 사고는 `effects/explosion_0..3` 4프레임.
  - `LineGraph`: 두 `QueueHistory`의 (착륙+이륙 대기 합) 선 그래프, Baseline 파랑·LRU 초록, 축 최대값 자동.
  - `LiveCompareScreen`: 좌 Baseline / 우 LRU AirportView, 아래 LineGraph(320×50 영역), 컨트롤: 시뮬레이션 시간 `[-] 200 [+]`, "시작/일시정지", 속도 `1×/4×/16×/즉시`(1× = 단위 시간당 0.5초), "다시"(새 시드), "뒤로". 끝나면 비교표 오버레이(지표 9개, `compareStats`와 같은 형식) + "CSV 저장".

- [ ] **Step 1: 실패하는 테스트 작성**
  - `LiveCompareTest`: `new LiveCompare(5, 50)`을 `finished()`까지 `step()` → 두 공항 모두 `isIdle()`, `now() >= 50`; `results()`의 Baseline/LRU 통계가 같은 seed의 `SimulationReport.compareStats(new Options(5,50,10,3))`와 같은 값(평균 대기·긴급·사고); 두 공항의 첫 시간 도착 로그(id 포함)가 동일; `finished()` 이후 `step()` 호출해도 `now()` 불변.
  - `QueueHistoryTest`: record 3회 후 `size()==3`, `max()`가 최대 합(착륙+이륙).
- [ ] **Step 2: 테스트 FAIL 확인.**
- [ ] **Step 3: 구현.**
- [ ] **Step 4: `./gradlew core:test`** → 전부 PASS.
- [ ] **Step 5: 스크린샷 확인** — `--screen=live` 시 시뮬레이션 시간 200을 16×로 절반 진행한 상태 저장: 좌우 공항에 큐 아이콘과 활주로, 아래 그래프 두 선. `--screen=live-done`: 비교표 오버레이.
- [ ] **Step 6: 커밋** `git commit -m "시뮬레이션 모드: 2분할 실시간 비교와 큐 길이 그래프"`

---

### Task 6: 정리 + 패키징 + 제출 형태 첫 검증

**Files:**
- Delete: `src/` 남은 파일(Swing `ui/*`), `LandingSimulation.iml`
- Modify: `lwjgl3/build.gradle` (dist, packageWindows), 루트 `build.gradle` (sourceZip), `.gitignore`
- Create: `README.md`

**Interfaces:**
- Produces Gradle 작업:
  - `lwjgl3:dist` → `lwjgl3/build/libs/PixelTower.jar` (런타임 classpath 전부 + assets 포함 fat jar, `Main-Class: pixeltower.lwjgl3.Lwjgl3Launcher`, 중복 항목 `DuplicatesStrategy.EXCLUDE`).
  - `lwjgl3:packageWindows` → 툴체인 JDK 17의 `jpackage --type app-image --name PixelTower --input <dist 폴더> --main-jar PixelTower.jar --dest lwjgl3/build/jpackage`, 이어서 `PixelTower-windows.zip`으로 압축(`lwjgl3/build/distributions/`).
  - `sourceZip` (루트) → `build/distributions/PixelTower-source.zip`: 추적 중인 파일 기준(`git ls-files`와 같은 범위)으로 `build/`, `.gradle/`, `out/`, `.idea/workspace.xml`, `Claude outputs/` 제외.
- README: 실행(exe / `java -jar` / `gradlew lwjgl3:run`), 과제 출력(`gradlew core:simulate --args="baseline 100"`, 메뉴 → 시뮬레이션 → 과제 출력 보기), 테스트(`gradlew core:test`), 폴더 구조, 폰트 라이선스(Galmuri, OFL).

- [ ] **Step 1: Swing UI와 .iml 삭제** 후 `./gradlew build` → `BUILD SUCCESSFUL` (core 테스트 포함).
- [ ] **Step 2: 패키징 작업 작성 후 실행** `./gradlew lwjgl3:dist lwjgl3:packageWindows sourceZip` → 세 파일 생성 확인(`ls -la`로 크기 출력).
- [ ] **Step 3: 프로젝트 밖에서 jar 실행 검증** — jar를 scratchpad의 새 빈 폴더로 복사, 그 폴더에서 `java -jar PixelTower.jar --screenshot=shot_jar.png --screen=menu` → PNG에 메뉴가 정상(에셋·한글).
- [ ] **Step 4: 프로젝트 밖에서 exe 실행 검증** — zip을 scratchpad의 다른 빈 폴더에 풀고 `PixelTower/PixelTower.exe --screenshot=shot_exe.png --screen=report` → PNG에 과제 출력 화면. (PATH의 java를 쓰지 않고 동봉 런타임으로 실행되는지 확인: 실행 전 `PATH`에서 java 경로를 뺀 셸에서 실행.)
- [ ] **Step 5: 소스 zip 검증** — 빈 폴더에 풀고 `./gradlew core:test` → PASS (다른 위치에서도 빌드됨).
- [ ] **Step 6: 커밋** `git commit -m "Swing UI 제거, 패키징(jar/exe/소스 zip), README"` — 생성된 jar/zip은 커밋하지 않는다(gitignore).

---

## 다음 계획 (이 계획 완료 후 작성)

M3 플레이 최소 버전 → M4 결산·SP·업그레이드·저장 → M5 등급·연출 → M6 긴급 유형·이벤트·쌍안경·슬로모션 → M7 사운드·설정·밸런스(자동 플레이어 검증) → M8 최종 패키징. 각 계획은 이 계획이 만든 `AirPort(…, AirportConfig, EmergencyHandler)`, `PixelTowerGame`, `Fonts/Art/NineButton/PixelViewport`, 스크린샷 모드를 기반으로 한다.
