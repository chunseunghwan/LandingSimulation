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
