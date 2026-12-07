# Pixel Tower — 공항 이착륙 시뮬레이션

소프트웨어프로젝트 과제 1번(공항 이착륙 시뮬레이션)을 구현하고, 같은 시뮬레이션 엔진 위에 libGDX 게임 화면을 올린 프로젝트입니다.
과제 출력(매 단위 시간 사건, 주기 출력 (a)~(d), 완료 후 긴급 착륙·사고 수와 비율)은 **콘솔**과 **게임의 시뮬레이션 모드** 양쪽에서 볼 수 있습니다.

## 실행

| 방법 | 명령 | 필요한 것 |
|---|---|---|
| exe (권장) | `PixelTower-windows.zip`을 풀고 `PixelTower/PixelTower.exe` 실행 | 없음 (Java 런타임 포함) |
| jar | `java -jar PixelTower.jar` | Java 17 이상 |
| 소스에서 | `gradlew lwjgl3:run` (Windows: `gradlew.bat lwjgl3:run`) | 인터넷 (첫 빌드 때 Gradle·라이브러리·JDK 17 자동 다운로드) |

IntelliJ에서는 폴더를 **Gradle 프로젝트로 열고** `lwjgl3/src/main/java/pixeltower/lwjgl3/Lwjgl3Launcher.java`를 실행합니다.

## 게임 하기

메인 메뉴 → **게임 하기**(새 공항) 또는 **이어하기**(마지막 저장). 저장 위치: `%USERPROFILE%/.pixeltower/save.properties`.
요구사항은 `PixelTower_changes_v2.md`(수정 요청서 v2), 설계는 `docs/superpowers/specs/2026-12-07-day-stages-design.md`.

**흐름:** 날짜(Day) 단위로 진행합니다. 그날 **목표 처리 대수**(15대, 하루마다 +5)를 채우면 **다음 날로 →** 버튼이 켜지고,
원할 때 눌러 넘어갑니다(SP 지급, Day 완료 연출). 누르지 않으면 같은 날에 머물며 골드와 평판을 더 법니다.
게임 오버는 없습니다. 실수하면 **평판**이 깎이고, 평판이 0이 되면 공항 등급이 한 단계 **강등**됩니다.
평판과 골드를 모아 일반 → 국내 → 국제 → 주요 거점 → 메가 허브로 **승급**하면 활주로 상한이 3개에서 12개까지 늘어납니다.

### 조작 (클릭)

| 조작 | 하는 일 |
|---|---|
| **비행기** 클릭 | 비어 있는 알맞은 활주로로 바로 보낸다 (마우스를 올리면 갈 활주로가 초록으로 미리 보임) |
| 빈 곳 드래그, 방향키·WASD, 휠 | 화면 이동 (공항이 커지면 필요) |
| 불난 활주로 클릭 / 잔해 클릭 | 소방차 출동 / 잔해 치우기 |
| **상점**(Q) · **능력치**(E) | 업그레이드 창 (열면 일시정지) |
| **일괄 관제**(Space, 오른쪽 아래) | 능력치 #11: 대기 중인 모든 비행기를 한 번에 처리 |
| Enter | 다음 날로 (목표 달성 후) |

- 착륙 대기기는 하늘에서 선회하고, 이륙 대기기는 게이트에 서 있습니다. 비행기 옆 막대 = 남은 연료(착륙) 또는 남은 대기 시간(이륙).
  마우스를 올리면 편명과 남은 시간. 연료 15초 이하면 붉게 깜빡이는 **긴급기**: 이륙 전용 활주로에도 내릴 수 있습니다.
- 실패: 연료 소진 → 회항(평판 −10), 이륙 대기 60초 초과 → 결항(−3), 사용 중인 활주로에 배정 → 조작 실수(−15, 복행).
  성공: 일반 +1, 긴급 구조 +5. 평판 증감에는 등급 배율(×1/×3/×10/×30/×100)이 곱해집니다.
- **직원을 고용하기 전에는 아무것도 자동으로 처리되지 않습니다.** 직원 1명이 활주로 1개를 맡고,
  능력치 #28로 처리 순서를 Baseline(FIFO) → LRU → 실패 임박 순으로 바꿀 수 있습니다.
- 자동 배정 순서: 이륙기는 이륙 전용 활주로 먼저(겸용은 착륙기 몫), 같으면 직원 없는 활주로, 그다음 오래 쉰 활주로. 빈 활주로가 없으면 벌점 없이 거절.
- **업그레이드 비용은 구간별 계단식:** 처음 4레벨은 ×1.2씩(싸게), 그 뒤로는 ×1.6씩(벽). 가격은 등급과 무관해서 승급 직후 수입이 뛰면 한꺼번에 여러 개를 산다.
- **상점(골드):** 겸용/이륙 전용 활주로, 공항 시설 확대(골드·평판 증가, 터미널이 커짐), 면세점(평판 증가), 직원, 소티량(도착 빈도), 승급.
- **능력치(SP) 30종:** 교통·수익 / 인프라 / 안전 / 관제사 / 자동화. 슬로모션은 없고 일괄 관제가 있습니다.
- **긴급 유형·이벤트**(국내 공항부터): 엔진 화재, 응급 환자, 조류 충돌, 기체 결함, 러시아워, 안개, 측풍, VIP기. 4등급부터 짝수 날은 야간.
- 모든 수치는 `assets/data/balance.json`에서 바꿀 수 있습니다. 위에서 본 그림은 `tools/gen_top.py`, 효과음은 `tools/gen_sounds.py`로 다시 만듭니다.

## 과제 출력 보기

- **게임에서:** 메인 메뉴 → 시뮬레이션 → **과제 출력 보기** → 시뮬레이션 시간과 알고리즘(Baseline/LRU)을 고르고 **실행**.
  **비교**는 같은 도착 비행기로 두 알고리즘을 실행한 비교표를 보여 줍니다. 결과는 TXT/CSV로 저장(`%USERPROFILE%\.pixeltower\exports\`).
- **실시간 비교:** 시뮬레이션 → **실시간 비교** — Baseline 공항과 LRU 공항이 나란히 진행되고, 아래에 대기 비행기 수 그래프, 끝나면 비교표.
- **콘솔에서:**
  ```
  gradlew -q core:simulate --args="baseline 100"    # 알고리즘: baseline | lru | compare, 시뮬레이션 시간
  gradlew -q core:simulate --args="lru 200" > result.txt
  gradlew -q core:compare --args="5"                # 시드 5개 평균 비교 실험
  gradlew -q core:ablation                          # LRU 규칙별 분리 실험
  ```

과제 조건: 활주로 3개(R1·R2 이착륙, R3 이륙 전용·긴급 착륙 가능), 착륙 큐 4개, 이륙 큐 3개,
매 단위 시간 착륙기·이륙기 각 0~3대 도착, 제한 시간 0 → 긴급 착륙(단위 시간당 최대 활주로 수), 넘치면 사고.
도착은 실행마다 랜덤이고 10단위 시간마다 주기 출력합니다.

## 테스트

```
gradlew core:test
```

모델·정책·과제 출력·내보내기·실시간 비교·화면 계산(뷰포트, 스크롤, 공항 배치)·게임 엔진(날짜·평판·상점·직원·능력치·사고·진행 곡선) 테스트가 JUnit 5로 실행됩니다.
손으로 계산한 시나리오(`ScenarioTest`)와 기존 정책 검사(`PolicyTest`)를 포함합니다.

## 패키징 (제출물 만들기)

```
gradlew lwjgl3:dist            # lwjgl3/build/libs/PixelTower.jar
gradlew lwjgl3:packageWindows  # lwjgl3/build/distributions/PixelTower-windows.zip (exe + 런타임)
gradlew sourceZip              # build/distributions/PixelTower-source.zip
```

## 폴더 구조

```
core/      게임·시뮬레이션 코드
  pixeltower/model    공항, 활주로, 비행기, 도착 계획, 통계, 긴급 처리 (libGDX 없음)
  pixeltower/policy   스케줄링 알고리즘: Baseline, LRU (libGDX 없음)
  pixeltower/sim      과제 출력, 비교 실험, 실시간 비교, 내보내기 (libGDX 없음)
  pixeltower/tower    게임 모드 엔진: 비행기·활주로·평판·날짜·상점·능력치·사고·저장 (libGDX 없음)
  pixeltower/render   뷰포트, 폰트, 버튼, 텍스트 뷰, 공항 그림, 그래프 (libGDX)
  pixeltower/screen   메인 메뉴, 게임 화면(TowerScreen + 오버레이), 시뮬레이션 메뉴, 과제 출력, 실시간 비교 (libGDX)
lwjgl3/    데스크톱 실행기와 패키징
assets/    이미지, 폰트, 효과음, data/balance.json (320×180 픽셀 아트)
tools/     에셋 생성 스크립트 (gen.py, gen_top.py, gen_sounds.py)
docs/      설계 문서와 구현 계획
```

## 라이선스

- 한글 폰트 **Galmuri** (© Lee Minseo) — SIL Open Font License 1.1, `assets/fonts/LICENSE-Galmuri.txt`
- libGDX — Apache License 2.0
