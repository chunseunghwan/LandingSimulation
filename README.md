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

메인 메뉴 → **게임 하기**(새 커리어) 또는 **이어하기**(저장된 커리어). 저장 위치: `%USERPROFILE%/.pixeltower/save.properties`.

**흐름:** 브리핑(예보·교통량) → 근무(게임 내 08:00~14:00, 실시간 약 4분 30초) → 결산(SP·평가 도장) → 업그레이드 → 다음 근무.
사고가 나면 게임 오버 → **다시 하기**로 같은 근무를 처음부터(업그레이드 유지). 처리 대수와 SP를 모아 **공항 확장**을 사면
저급 → 일반 → 국내 → 국제 → 허브 → 메가 허브로 승급하며 활주로가 3개에서 8개까지 늘어납니다.

### 근무 중 조작 (클릭만)

| 조작 | 하는 일 |
|---|---|
| 콘솔의 **스트립** 클릭 → **활주로** 클릭 (또는 숫자키 1~8) | 그 비행기를 다음 틱에 직접 처리. 수당 ×2 + 콤보 |
| 하늘 줄의 **긴급 카드** 클릭 → 활주로 클릭 | 긴급 착륙 배정 (카운트다운 0이면 사고) |
| 같은 것 다시 클릭 / 빈 곳 클릭 / Esc | 집은 것 놓기 |
| 불난 활주로 클릭 | 소방차 출동 (폐쇄 14틱 → 3틱) |
| 활주로 위 잔해 클릭 | 잔해 치우기 (3개 모두 치우면 재개) |
| Shift 또는 모래시계 버튼 | 슬로모션 8초 (근무당 횟수 제한) |
| 오른쪽 버튼(또는 B)을 누르는 동안 | 쌍안경: 연기 나는 비행기를 클릭하면 조기 표시 (+3틱, 보너스) |
| Space / Esc | 일시정지 / (집은 것 없을 때) 메인 메뉴 |

- 손을 놓아도 **느린 자동 관제**가 몇 틱 뒤에 처리하지만, 직접 처리해야 수당 ×2와 **콤보**(최대 ×2.0)가 붙습니다.
  스트립 아래 막대가 **금색**일 때 처리하면 **PERFECT** 보너스.
- **긴급 유형:** 연료 부족, 엔진 화재(착륙한 활주로에 불), 응급 환자(빨리 내릴수록 보너스), 조류 충돌(잔해), 기체 결함(R1만), 하이재킹 경보(처리 전까지 일반 이착륙 정지). 등급이 오르면 하나씩 생깁니다.
- **이벤트:** 러시아워, 측풍(활주로 폐쇄), 안개(자동 관제 느려짐), VIP기(금색 스트립, 직접 처리하면 +100).
- **업그레이드 30종:** 교통·수익 / 인프라 / 안전 / 관제사 / 자동화 탭. 자동 관제 알고리즘을 Baseline → LRU → 연료 우선으로 바꿀 수 있습니다.
- 효과음은 `tools/gen_sounds.py`, 추가 그림은 `tools/gen_extra.py`로 다시 만들 수 있습니다.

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

모델·정책·과제 출력·내보내기·실시간 비교·화면 계산(뷰포트, 스크롤) 테스트가 JUnit 5로 실행됩니다.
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
  pixeltower/render   뷰포트, 폰트, 버튼, 텍스트 뷰, 공항 그림, 그래프 (libGDX)
  pixeltower/screen   메인 메뉴, 시뮬레이션 메뉴, 과제 출력, 실시간 비교 화면 (libGDX)
lwjgl3/    데스크톱 실행기와 패키징
assets/    이미지, 폰트 (320×180 픽셀 아트)
tools/     에셋 생성 스크립트 (gen.py)
docs/      설계 문서와 구현 계획
```

## 라이선스

- 한글 폰트 **Galmuri** (© Lee Minseo) — SIL Open Font License 1.1, `assets/fonts/LICENSE-Galmuri.txt`
- libGDX — Apache License 2.0
