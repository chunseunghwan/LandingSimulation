# Pixel Tower 에셋 (플레이스홀더 v1)

- 내부 해상도 **320×180** 기준. libGDX에서 `TextureFilter.Nearest`로 정수 배율 확대
- 화면 배치: 유리창 뷰 `(0,0)~(320,108)` = 배경 + `ui/window_frame.png`, 콘솔 `(0,108)~(320,180)` = `ui/console_panel.png`
  - libGDX는 좌하단이 원점이므로 y를 뒤집어서 배치할 것
- 경광등: `ui/beacon_*.png`을 유리창 상단 중앙 `(153,2)`에 off → on1 → on2 순서로 깜빡이게 표시
- 비행기는 오른쪽을 보는 그림. 왼쪽으로 갈 때는 `flip(true,false)`로 뒤집어서 사용. 원근감은 활주로 깊이에 따라 0.6~1.0배로 축소
- 활주로 번호, 비행기 ID, 숫자 같은 글자는 이미지에 넣지 않았음 → 게임에서 비트맵 폰트로 그릴 것 (한글은 OFL 라이선스 픽셀 폰트 **Galmuri** 권장)
- 애니메이션 프레임: `coin_0~3`, `explosion_0~3`, `smoke_0~2`, `beacon_off/on1/on2`
- 빌드할 때 TexturePacker로 `ui/ icons/ planes/ effects/`를 하나의 atlas로 묶는 것을 권장 (배경은 개별 텍스처)
- `gen.py`가 이 에셋들을 생성한 스크립트. 색상이나 크기를 고친 뒤 다시 실행하면 재생성됨

| 파일 | 크기(px) |
|---|---|
| `backgrounds/main_menu_bg.png` | 320×180 |
| `backgrounds/tier1_low_day.png` | 320×108 |
| `backgrounds/tier1_low_night.png` | 320×108 |
| `backgrounds/tier2_general_day.png` | 320×108 |
| `backgrounds/tier2_general_night.png` | 320×108 |
| `backgrounds/tier3_domestic_day.png` | 320×108 |
| `backgrounds/tier3_domestic_night.png` | 320×108 |
| `backgrounds/tier4_intl_day.png` | 320×108 |
| `backgrounds/tier4_intl_night.png` | 320×108 |
| `backgrounds/tier5_hub_day.png` | 320×108 |
| `backgrounds/tier5_hub_night.png` | 320×108 |
| `backgrounds/tier6_megahub_day.png` | 320×108 |
| `backgrounds/tier6_megahub_night.png` | 320×108 |
| `effects/coin_0.png` | 8×8 |
| `effects/coin_1.png` | 8×8 |
| `effects/coin_2.png` | 8×8 |
| `effects/coin_3.png` | 8×8 |
| `effects/explosion_0.png` | 24×24 |
| `effects/explosion_1.png` | 24×24 |
| `effects/explosion_2.png` | 24×24 |
| `effects/explosion_3.png` | 24×24 |
| `effects/smoke_0.png` | 8×8 |
| `effects/smoke_1.png` | 8×8 |
| `effects/smoke_2.png` | 8×8 |
| `icons/cmd_binocular.png` | 12×12 |
| `icons/cmd_goaround.png` | 12×12 |
| `icons/cmd_hold.png` | 12×12 |
| `icons/cmd_land.png` | 12×12 |
| `icons/cmd_takeoff.png` | 12×12 |
| `icons/tier_1_low.png` | 24×24 |
| `icons/tier_2_general.png` | 24×24 |
| `icons/tier_3_domestic.png` | 24×24 |
| `icons/tier_4_intl.png` | 24×24 |
| `icons/tier_5_hub.png` | 24×24 |
| `icons/tier_6_megahub.png` | 24×24 |
| `icons/upgrade_assistant.png` | 16×16 |
| `icons/upgrade_fuel.png` | 16×16 |
| `icons/upgrade_pay.png` | 16×16 |
| `icons/upgrade_queue.png` | 16×16 |
| `icons/upgrade_radar.png` | 16×16 |
| `icons/upgrade_runway.png` | 16×16 |
| `icons/upgrade_slowmo.png` | 16×16 |
| `icons/upgrade_traffic.png` | 16×16 |
| `overlays/binocular_mask.png` | 320×180 |
| `overlays/emergency_vignette.png` | 320×180 |
| `overlays/fog.png` | 320×108 |
| `overlays/night_tint.png` | 320×180 |
| `planes/plane_large.png` | 32×13 |
| `planes/plane_large_emergency.png` | 32×13 |
| `planes/plane_medium.png` | 24×11 |
| `planes/plane_medium_emergency.png` | 24×11 |
| `planes/plane_small.png` | 16×9 |
| `planes/plane_small_emergency.png` | 16×9 |
| `ui/beacon_off.png` | 14×12 |
| `ui/beacon_on1.png` | 14×12 |
| `ui/beacon_on2.png` | 14×12 |
| `ui/button_blue.png` | 44×14 |
| `ui/button_blue_pressed.png` | 44×14 |
| `ui/button_gray.png` | 44×14 |
| `ui/button_gray_pressed.png` | 44×14 |
| `ui/button_green.png` | 44×14 |
| `ui/button_green_pressed.png` | 44×14 |
| `ui/button_red.png` | 44×14 |
| `ui/button_red_pressed.png` | 44×14 |
| `ui/console_panel.png` | 320×72 |
| `ui/grade_A.png` | 44×44 |
| `ui/grade_B.png` | 44×44 |
| `ui/grade_C.png` | 44×44 |
| `ui/grade_D.png` | 44×44 |
| `ui/grade_S.png` | 44×44 |
| `ui/logo.png` | 147×54 |
| `ui/strip_emergency.png` | 56×14 |
| `ui/strip_emergency_selected.png` | 56×14 |
| `ui/strip_landing.png` | 56×14 |
| `ui/strip_landing_selected.png` | 56×14 |
| `ui/strip_takeoff.png` | 56×14 |
| `ui/strip_takeoff_selected.png` | 56×14 |
| `ui/text_combo.png` | 62×18 |
| `ui/text_gameover.png` | 164×26 |
| `ui/text_perfect.png` | 98×18 |
| `ui/text_tierup.png` | 146×26 |
| `ui/window_frame.png` | 320×108 |
| `ui/cluae main `|320x108|
