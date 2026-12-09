"""Pixel Tower 추가 에셋 (직접 관제 개편): gen.py의 팔레트·도구를 재사용한다.
gen.py 전체를 다시 돌리지 않고 이 파일만 실행: python tools/gen_extra.py
"""
import math, random
from PIL import Image, ImageDraw
from gen import new, R, P, save, plane, strip, upgrade_icon, coin, smoke, \
    WHITE, RED, RED2, ORANGE, YEL, GOLD, GOLD2, GOLD3, INK, BLUE, BLUE2, GREEN, GREEN2, BLD, BLD2, BLD3, \
    ASP, CON2, CON3, CONH, GLASS

def fire(frame):
    img = new(12, 14); d = ImageDraw.Draw(img)
    rnd = random.Random(100 + frame)
    for layer, col in ((0, (200, 50, 30)), (1, ORANGE), (2, (255, 220, 90))):
        for _ in range(6 - layer * 2):
            w = 6 - layer * 2 + rnd.randrange(0, 2); h = 10 - layer * 3 + rnd.randrange(-1, 2)
            x = 6 - w // 2 + rnd.randrange(-1, 2); y = 13 - h
            d.ellipse([x, y, x + w, 13], fill=col)
    for _ in range(2):
        P(d, rnd.randrange(2, 10), rnd.randrange(0, 4), (255, 200, 80))
    return img

def firetruck(frame):
    img = new(26, 11); d = ImageDraw.Draw(img)
    R(d, 1, 3, 22, 5, RED); R(d, 17, 1, 6, 4, RED)          # 차체·운전석
    R(d, 18, 2, 4, 2, GLASS)                                  # 창
    R(d, 2, 2, 13, 1, BLD2)                                   # 사다리
    for x in range(3, 15, 3): P(d, x, 1, BLD2)
    R(d, 1, 6, 22, 1, RED2)
    R(d, 4, 8, 4, 3, INK); R(d, 16, 8, 4, 3, INK)            # 바퀴
    P(d, 5, 9, BLD2); P(d, 17, 9, BLD2)
    light = (80, 160, 255) if frame == 0 else (255, 80, 80)
    R(d, 20, 0, 2, 1, light)
    return img

def debris(kind):
    img = new(6, 5); d = ImageDraw.Draw(img)
    if kind == 0:
        R(d, 1, 1, 4, 3, (150, 150, 160)); P(d, 0, 2, (110, 110, 120)); P(d, 5, 3, (110, 110, 120)); P(d, 2, 1, WHITE)
    else:
        R(d, 0, 2, 5, 2, (120, 90, 70)); R(d, 2, 0, 2, 3, (160, 130, 110)); P(d, 4, 1, WHITE)
    return img

def vip_strip(selected):
    img = strip("landing", selected)
    d = ImageDraw.Draw(img)
    W, H = img.size
    R(d, 1, 1, W - 2, H - 2, (255, 240, 190))
    R(d, 1, 1, 5, H - 2, GOLD2)
    R(d, 9, H - 4, 30, 2, (210, 190, 140))
    for k, (x, y) in enumerate(((W - 10, 4), (W - 7, 7), (W - 12, 8))):
        P(d, x, y, GOLD2); P(d, x - 1, y, GOLD); P(d, x + 1, y, GOLD); P(d, x, y - 1, GOLD); P(d, x, y + 1, GOLD)
    if selected:
        d.rectangle([0, 0, W - 1, H - 1], outline=(255, 120, 40))
    else:
        d.rectangle([0, 0, W - 1, H - 1], outline=(120, 90, 30))
    return img

def icon(kind):
    img = new(12, 12); d = ImageDraw.Draw(img)
    if kind == "slowmo":                                     # 모래시계
        R(d, 2, 0, 8, 1, WHITE); R(d, 2, 11, 8, 1, WHITE)
        for k in range(5):
            R(d, 3 + k // 2 + (1 if k > 2 else 0), 1 + k, 6 - k, 1, (200, 220, 255))
            R(d, 3 + k // 2 + (1 if k > 2 else 0), 10 - k, 6 - k, 1, (200, 220, 255))
        R(d, 5, 8, 2, 2, GOLD)
    elif kind == "truck":
        img.alpha_composite(firetruck(0).resize((12, 6), Image.NEAREST), (0, 3))
    return img

def cargo_planes():
    body, stripe = (214, 170, 110), (120, 80, 40)
    save(plane(28, 12, body, stripe, "large"), "planes/plane_cargo.png")
    save(plane(28, 12, (250, 210, 205), RED, "large"), "planes/plane_cargo_emergency.png")

def extra_upgrade_icons():
    def base():
        img = new(16, 16); d = ImageDraw.Draw(img)
        R(d, 0, 0, 16, 16, (34, 38, 50)); d.rectangle([0, 0, 15, 15], outline=CONH)
        return img, d
    out = {}
    img, d = base()                                          # 소방
    img.alpha_composite(fire(1), (2, 1)); out["fire"] = img
    img, d = base()                                          # 새
    for x, y in ((3, 6), (9, 4)):
        R(d, x, y + 1, 2, 1, WHITE); R(d, x + 2, y, 1, 1, WHITE); R(d, x + 3, y + 1, 2, 1, WHITE)
    R(d, 2, 11, 12, 2, ASP); out["bird"] = img
    img, d = base()                                          # 렌치
    for k in range(8): R(d, 4 + k, 11 - k, 2, 2, BLD)
    R(d, 10, 2, 4, 2, BLD); R(d, 12, 4, 2, 2, BLD); out["wrench"] = img
    img, d = base()                                          # 커피
    R(d, 4, 6, 7, 7, WHITE); R(d, 11, 8, 2, 3, WHITE); R(d, 5, 7, 5, 2, (110, 70, 40))
    for x in (5, 8): R(d, x, 2, 1, 3, (200, 200, 210))
    out["coffee"] = img
    img, d = base()                                          # 콤보 (번개)
    pts = [(9, 1), (4, 8), (8, 8), (6, 14), (12, 6), (8, 6)]
    d.polygon(pts, fill=GOLD); out["combo"] = img
    img, d = base()                                          # 별 (VIP·평가)
    d.polygon([(8, 1), (10, 6), (15, 6), (11, 9), (12, 14), (8, 11), (4, 14), (5, 9), (1, 6), (6, 6)], fill=GOLD)
    out["star"] = img
    img, d = base()                                          # 달 (야간)
    d.ellipse([3, 3, 12, 12], fill=(250, 240, 200)); d.ellipse([6, 2, 14, 10], fill=(34, 38, 50)); out["night"] = img
    img, d = base()                                          # 알고리즘 (칩)
    R(d, 4, 4, 8, 8, GREEN2); R(d, 6, 6, 4, 4, GREEN)
    for k in range(4, 12, 2): P(d, k, 2, BLD); P(d, k, 13, BLD); P(d, 2, k, BLD); P(d, 13, k, BLD)
    out["algo"] = img
    img, d = base()                                          # 방패 (안전·유예)
    d.polygon([(8, 1), (14, 3), (13, 10), (8, 14), (3, 10), (2, 3)], fill=BLUE)
    R(d, 7, 4, 2, 7, WHITE); R(d, 5, 6, 6, 2, WHITE); out["shield"] = img
    img, d = base()                                          # 바람·안개
    for y in (4, 8, 12): R(d, 2, y, 10, 1, (200, 210, 230)); R(d, 12, y - 1, 2, 1, (200, 210, 230))
    out["wind"] = img
    img, d = base()                                          # 화물
    R(d, 3, 5, 10, 8, (190, 140, 80)); R(d, 3, 8, 10, 1, (120, 80, 40)); R(d, 7, 5, 2, 8, (120, 80, 40))
    out["cargo"] = img
    img, d = base()                                          # 대형기
    img.alpha_composite(plane(14, 8, WHITE, GREEN2, "large"), (1, 4)); out["large"] = img
    img, d = base()                                          # 확장 (빌딩 + 화살표)
    R(d, 2, 7, 5, 7, BLD); R(d, 8, 4, 5, 10, BLD2)
    for x in (3, 5, 9, 11): P(d, x, 9, GLASS); P(d, x, 11, GLASS)
    R(d, 12, 1, 3, 1, GREEN); R(d, 13, 0, 1, 3, GREEN); out["expand"] = img
    img, d = base()                                          # 탈출 유도로
    R(d, 1, 10, 14, 3, ASP); d.line([6, 10, 12, 4], fill=ASP, width=2); R(d, 3, 11, 2, 1, WHITE)
    out["taxi"] = img
    for k, v in out.items():
        save(v, f"icons/upgrade_{k}.png")

def main():
    for f in range(3):
        save(fire(f), f"effects/fire_{f}.png")
    for f in range(2):
        save(firetruck(f), f"effects/firetruck_{f}.png")
        save(debris(f), f"effects/debris_{f}.png")
    save(vip_strip(False), "ui/strip_vip.png")
    save(vip_strip(True), "ui/strip_vip_selected.png")
    save(icon("slowmo"), "icons/cmd_slowmo.png")
    save(icon("truck"), "icons/cmd_truck.png")
    cargo_planes()
    extra_upgrade_icons()

if __name__ == "__main__":
    main()
