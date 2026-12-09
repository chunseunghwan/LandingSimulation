"""Pixel Tower v2 위에서 본 시점 에셋 (요청서 v2 + 사용자 결정 3).
실행: python tools/gen_top.py  → assets/top/*.png
비행기는 모두 오른쪽(+x)을 향한다. 게임이 회전해서 그린다.
"""
import random
from PIL import Image, ImageDraw
from gen import new, R, P, save, WHITE, RED, RED2, ORANGE, YEL, GOLD, GOLD2, INK, BLUE, BLUE2, GREEN, GREEN2, \
    BLD, BLD2, BLD3, GLASS, LIT, ASP, ASP2

def top_plane(w, h, body, stripe, wing, tail):
    """w×h, 기수 = 오른쪽. 동체 가로, 주익 세로, 꼬리날개 왼쪽"""
    img = new(w, h); d = ImageDraw.Draw(img)
    cy = h // 2
    fw = 3 if h < 15 else 4                              # 동체 두께
    R(d, 1, cy - fw // 2, w - 3, fw, body)               # 동체
    R(d, w - 2, cy - fw // 2 + 1, 1, max(1, fw - 2), body)   # 기수 끝
    P(d, w - 3, cy - fw // 2 + (fw // 2), (130, 190, 240))   # 조종석 창
    wx = w // 2 - 1
    for k in range(cy):                                  # 주익 (뒤로 젖힌 모양: 끝이 뒤쪽)
        x = wx - (cy - 1 - k) // 2
        R(d, x, k, 3, 1, wing)
        R(d, x, h - 1 - k, 3, 1, wing)
    R(d, 1, cy - tail, 2, tail * 2 + 1, wing)            # 수평 꼬리날개
    R(d, 2, cy - fw // 2, w - 6, 1, stripe)              # 줄무늬
    return img

def planes():
    specs = {
        "small": (13, 11, WHITE, BLUE, (210, 214, 224), 2),
        "medium": (15, 13, WHITE, GREEN2, (210, 214, 224), 3),
        "large": (19, 17, (244, 244, 236), BLUE2, (200, 204, 216), 3),
        "cargo": (19, 17, (214, 170, 110), (120, 80, 40), (190, 150, 96), 3),
    }
    for name, (w, h, body, stripe, wing, tail) in specs.items():
        save(top_plane(w, h, body, stripe, wing, tail), f"top/plane_{name}.png")
        save(top_plane(w, h, (255, 214, 206), RED, (240, 150, 140), tail), f"top/plane_{name}_emergency.png")
        sh = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        src = top_plane(w, h, body, stripe, wing, tail)
        px = src.load(); sp = sh.load()
        for y in range(h):
            for x in range(w):
                if px[x, y][3] > 0: sp[x, y] = (0, 0, 0, 55)
        save(sh, f"top/plane_{name}_shadow.png")
        mask = Image.new("RGBA", (w, h), (0, 0, 0, 0)); mp = mask.load()
        for y in range(h):
            for x in range(w):
                if px[x, y][3] > 0: mp[x, y] = (255, 255, 255, 255)
        save(mask, f"top/plane_{name}_mask.png")       # 선택 외곽선 (색을 입혀 4방향으로 그린다)

def grass(night):
    rnd = random.Random(3)
    base = (40, 62, 48) if night else (96, 152, 78)
    tuft = (52, 78, 58) if night else (80, 134, 66)
    light = (60, 88, 64) if night else (120, 170, 98)
    img = new(32, 32, base); d = ImageDraw.Draw(img)
    for _ in range(26):
        x, y = rnd.randrange(32), rnd.randrange(32)
        P(d, x, y, tuft); P(d, (x + 1) % 32, y, tuft)
    for _ in range(14):
        P(d, rnd.randrange(32), rnd.randrange(32), light)
    return img

def runway_tile():
    """16×12 가로 타일: 아스팔트, 가장자리 흰 선, 가운데 점선"""
    img = new(16, 12, ASP); d = ImageDraw.Draw(img)
    rnd = random.Random(5)
    for _ in range(10): P(d, rnd.randrange(16), rnd.randrange(1, 11), ASP2)
    R(d, 0, 0, 16, 1, WHITE); R(d, 0, 11, 16, 1, WHITE)
    R(d, 2, 5, 8, 2, WHITE)
    return img

def runway_end():
    """8×12 활주로 끝 (피아노 건반 표시)"""
    img = new(8, 12, ASP); d = ImageDraw.Draw(img)
    R(d, 0, 0, 8, 1, WHITE); R(d, 0, 11, 8, 1, WHITE)
    for y in range(2, 10, 2): R(d, 1, y, 5, 1, WHITE)
    return img

def terminal(level):
    """시설 확대 단계 0..4: 넓어지고 탑이 높아진다"""
    w = [44, 60, 78, 98, 120][level]; h = [24, 28, 30, 34, 38][level]
    img = new(w, h + 14); d = ImageDraw.Draw(img)
    top = 14
    R(d, 0, top, w, h, BLD); R(d, 0, top, w, 2, BLD2); R(d, 0, top + h - 2, w, 2, BLD3)
    for x in range(3, w - 3, 5):                         # 창문 줄
        R(d, x, top + 5, 3, 3, GLASS); R(d, x, top + 12, 3, 3, GLASS)
        if h > 26: R(d, x, top + 19, 3, 3, GLASS)
    for k in range(level + 1):                           # 탑승교
        gx = 6 + k * (w - 12) // max(1, level + 1)
        R(d, gx, top + h - 1, 3, 4, BLD2)
    tx = w - 12                                          # 관제탑
    R(d, tx + 3, 4, 4, top, BLD2)
    R(d, tx, 0, 10, 5, GLASS); R(d, tx, 5, 10, 1, BLD3)
    P(d, tx + 5, 0, RED)
    return img

def staff():
    img = new(7, 9); d = ImageDraw.Draw(img)
    R(d, 2, 0, 3, 3, (240, 200, 160))                   # 얼굴
    R(d, 1, 0, 5, 1, INK); P(d, 1, 1, INK); P(d, 5, 1, INK)   # 머리·헤드셋
    P(d, 6, 2, INK)
    R(d, 1, 3, 5, 4, BLUE); R(d, 3, 3, 1, 3, WHITE)       # 제복
    R(d, 1, 7, 2, 2, INK); R(d, 4, 7, 2, 2, INK)
    return img

def dutyfree():
    img = new(24, 16); d = ImageDraw.Draw(img)
    R(d, 0, 4, 24, 12, (230, 220, 200)); R(d, 0, 4, 24, 2, GOLD2)
    for x in range(0, 24, 4): R(d, x, 0, 2, 4, RED); R(d, x + 2, 0, 2, 4, WHITE)   # 차양
    R(d, 3, 8, 6, 8, GLASS); R(d, 15, 8, 6, 6, GLASS)
    P(d, 12, 10, GOLD); P(d, 11, 11, GOLD); P(d, 13, 11, GOLD)
    return img

def warn():
    img = new(5, 9); d = ImageDraw.Draw(img)
    R(d, 0, 0, 5, 9, RED); R(d, 2, 1, 1, 5, WHITE); P(d, 2, 7, WHITE)
    return img

def ring():
    img = new(26, 26); d = ImageDraw.Draw(img)
    d.ellipse([1, 1, 24, 24], outline=(255, 255, 255, 60))
    return img

def main():
    planes()
    save(grass(False), "top/grass_day.png")
    save(grass(True), "top/grass_night.png")
    save(runway_tile(), "top/runway.png")
    save(runway_end(), "top/runway_end.png")
    for lv in range(5): save(terminal(lv), f"top/terminal_{lv}.png")
    save(staff(), "top/staff.png")
    save(dutyfree(), "top/dutyfree.png")
    save(warn(), "top/warn.png")
    save(ring(), "top/ring.png")

if __name__ == "__main__":
    main()
