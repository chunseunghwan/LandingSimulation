"""Pixel Tower placeholder pixel-art asset generator (internal res 320x180)."""
import os, random, math
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets")
random.seed(7)

def new(w, h, c=(0, 0, 0, 0)):
    return Image.new("RGBA", (w, h), c)

def R(d, x, y, w, h, c):
    if w > 0 and h > 0:
        d.rectangle([x, y, x + w - 1, y + h - 1], fill=c)

def P(d, x, y, c):
    d.point((x, y), fill=c)

def save(img, path):
    full = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)

# ---------------- palette ----------------
SKY_D = [(86, 146, 212), (104, 164, 224), (128, 184, 234), (164, 208, 242)]
SKY_N = [(12, 14, 34), (20, 24, 52), (30, 36, 72), (46, 52, 96)]
GRASS = (92, 150, 74); GRASS2 = (78, 132, 64); GRASS_F = (118, 166, 96)
ASP = (72, 74, 82); ASP2 = (56, 58, 66); WHITE = (234, 234, 224); YEL = (234, 200, 84)
BLD = (196, 198, 208); BLD2 = (150, 152, 168); BLD3 = (110, 112, 130)
GLASS = (92, 144, 196); LIT = (252, 222, 120)
CON = (44, 48, 60); CON2 = (64, 70, 86); CON3 = (28, 30, 38); CONH = (92, 100, 120)
RED = (226, 64, 56); RED2 = (150, 30, 30); ORANGE = (242, 150, 50)
GREEN = (84, 186, 96); GREEN2 = (44, 120, 60); BLUE = (70, 130, 220); BLUE2 = (40, 80, 160)
GOLD = (250, 200, 60); GOLD2 = (200, 140, 30); GOLD3 = (255, 240, 150)
INK = (24, 22, 30)

# ---------------- tiny bitmap font 5x7 ----------------
FONT = {
 'A': ["01110","10001","10001","11111","10001","10001","10001"],
 'B': ["11110","10001","10001","11110","10001","10001","11110"],
 'C': ["01111","10000","10000","10000","10000","10000","01111"],
 'D': ["11110","10001","10001","10001","10001","10001","11110"],
 'E': ["11111","10000","10000","11110","10000","10000","11111"],
 'F': ["11111","10000","10000","11110","10000","10000","10000"],
 'G': ["01111","10000","10000","10011","10001","10001","01111"],
 'I': ["11111","00100","00100","00100","00100","00100","11111"],
 'L': ["10000","10000","10000","10000","10000","10000","11111"],
 'M': ["10001","11011","10101","10101","10001","10001","10001"],
 'O': ["01110","10001","10001","10001","10001","10001","01110"],
 'P': ["11110","10001","10001","11110","10000","10000","10000"],
 'R': ["11110","10001","10001","11110","10100","10010","10001"],
 'S': ["01111","10000","10000","01110","00001","00001","11110"],
 'T': ["11111","00100","00100","00100","00100","00100","00100"],
 'V': ["10001","10001","10001","10001","10001","01010","00100"],
 'W': ["10001","10001","10001","10101","10101","11011","10001"],
 'X': ["10001","10001","01010","00100","01010","10001","10001"],
 'U': ["10001","10001","10001","10001","10001","10001","01110"],
 'N': ["10001","11001","10101","10011","10001","10001","10001"],
 '!': ["00100","00100","00100","00100","00100","00000","00100"],
 ' ': ["00000"] * 7,
}

def text(d, s, x, y, c, scale=1, shadow=None):
    cx = x
    for ch in s:
        g = FONT[ch]
        for r, row in enumerate(g):
            for k, b in enumerate(row):
                if b == "1":
                    if shadow:
                        R(d, cx + k * scale + max(1, scale // 2), y + r * scale + max(1, scale // 2), scale, scale, shadow)
        for r, row in enumerate(g):
            for k, b in enumerate(row):
                if b == "1":
                    R(d, cx + k * scale, y + r * scale, scale, scale, c)
        cx += 6 * scale
    return cx

def text_w(s, scale=1):
    return len(s) * 6 * scale - scale

# ================= BACKGROUNDS =================
VIEW_W, VIEW_H, HORIZON = 320, 108, 46

TIERS = [
    ("tier1_low",      3, 0),
    ("tier2_general",  3, 1),
    ("tier3_domestic", 4, 2),
    ("tier4_intl",     5, 3),
    ("tier5_hub",      6, 4),
    ("tier6_megahub",  8, 5),
]

def sky(d, night):
    cols = SKY_N if night else SKY_D
    band = HORIZON // len(cols)
    for i, c in enumerate(cols):
        R(d, 0, i * band, VIEW_W, band + 1 if i < len(cols) - 1 else HORIZON - i * band, c)
    # dithered band edges
    for i in range(1, len(cols)):
        y = i * band
        for x in range(0, VIEW_W, 2):
            P(d, x + (y % 2), y, cols[i - 1])
    if night:
        rnd = random.Random(3)
        for _ in range(60):
            P(d, rnd.randrange(VIEW_W), rnd.randrange(HORIZON - 12), (230, 230, 255) if rnd.random() < .7 else (180, 180, 220))
        # moon
        R(d, 270, 8, 8, 8, (240, 236, 210)); R(d, 268, 10, 12, 4, (240, 236, 210))
        R(d, 273, 9, 5, 5, SKY_N[0])
    else:
        rnd = random.Random(5)
        for _ in range(5):
            cx, cy = rnd.randrange(10, 300), rnd.randrange(4, 24)
            w = rnd.randrange(18, 34)
            R(d, cx, cy + 3, w, 4, (240, 246, 252))
            R(d, cx + 4, cy, w - 10, 4, (248, 250, 255))
            R(d, cx + 2, cy + 7, w - 4, 1, (210, 226, 242))

def hills(d, night, tier):
    c1 = (64, 90, 70) if night else (120, 160, 130)
    c2 = (44, 64, 54) if night else (96, 138, 108)
    for x in range(VIEW_W):
        h = int(6 + 4 * math.sin(x / 23.0) + 3 * math.sin(x / 9.0 + 1))
        R(d, x, HORIZON - h, 1, h, c1)
        h2 = int(3 + 2 * math.sin(x / 13.0 + 2))
        R(d, x, HORIZON - h2, 1, h2, c2)
    if tier >= 4:  # city skyline
        rnd = random.Random(11 + tier)
        x = 0
        while x < VIEW_W:
            w = rnd.randrange(5, 12); h = rnd.randrange(6, 14 + tier * 3)
            col = (40, 46, 70) if night else (150, 160, 180)
            R(d, x, HORIZON - h, w, h, col)
            for wy in range(HORIZON - h + 2, HORIZON - 1, 3):
                for wx in range(x + 1, x + w - 1, 2):
                    if rnd.random() < (.45 if night else .25):
                        P(d, wx, wy, LIT if night else (190, 205, 225))
            x += w + rnd.randrange(0, 4)

def building(d, x, y_base, w, h, night, kind="terminal"):
    y = y_base - h
    body = (70, 74, 92) if night else BLD
    shade = (50, 54, 70) if night else BLD2
    R(d, x, y, w, h, body)
    R(d, x, y, w, 1, shade); R(d, x + w - 1, y, 1, h, shade)
    if kind == "terminal":
        for gy in range(y + 2, y_base - 1, 3):
            R(d, x + 2, gy, w - 4, 1, LIT if night else GLASS)
    elif kind == "hangar":
        R(d, x - 1, y - 1, w + 2, 2, shade)
        R(d, x + 2, y + 3, w - 4, h - 3, (40, 42, 52) if night else BLD3)
        for gx in range(x + 2, x + w - 2, 3):
            R(d, gx, y + 3, 1, h - 3, shade)
    elif kind == "shed":
        R(d, x - 1, y - 2, w + 2, 2, (150, 70, 60))
        R(d, x + w // 2 - 1, y_base - 3, 3, 3, BLD3)
    elif kind == "glass":
        R(d, x + 1, y + 1, w - 2, h - 2, (60, 80, 120) if night else GLASS)
        for gx in range(x + 2, x + w - 2, 4):
            R(d, gx, y + 1, 1, h - 2, body)
        if night:
            for gy in range(y + 2, y_base - 1, 2):
                for gx in range(x + 3, x + w - 3, 4):
                    if (gx + gy) % 3:
                        P(d, gx, gy, LIT)
    elif kind == "cargo":
        for gx in range(x + 1, x + w - 3, 5):
            R(d, gx, y + h - 4, 4, 3, [(200, 90, 60), (70, 120, 180), (220, 180, 60)][gx % 3])

def trees(d, xs, night):
    for x in xs:
        c = (40, 70, 50) if night else (60, 110, 60)
        R(d, x, HORIZON - 5, 3, 4, c); R(d, x - 1, HORIZON - 4, 5, 2, c); P(d, x + 1, HORIZON - 1, (90, 60, 40))

def scenery(d, tier, night):
    B = HORIZON
    if tier == 0:
        building(d, 40, B, 14, 6, night, "shed")
        building(d, 220, B, 20, 7, night, "hangar")
        trees(d, [10, 18, 90, 140, 150, 260, 290, 300], night)
    elif tier == 1:
        building(d, 30, B, 40, 8, night, "terminal")
        building(d, 210, B, 22, 8, night, "hangar")
        trees(d, [100, 110, 280, 300], night)
    elif tier == 2:
        building(d, 20, B, 60, 10, night, "terminal")
        building(d, 90, B, 18, 7, night, "shed")
        building(d, 200, B, 24, 9, night, "hangar")
        building(d, 230, B, 24, 9, night, "hangar")
    elif tier == 3:
        building(d, 10, B, 90, 12, night, "glass")
        building(d, 110, B, 30, 8, night, "terminal")
        building(d, 220, B, 28, 10, night, "hangar")
        building(d, 255, B, 40, 6, night, "cargo")
    elif tier == 4:
        building(d, 6, B, 100, 14, night, "glass")
        building(d, 120, B, 70, 12, night, "glass")
        building(d, 210, B, 30, 11, night, "hangar")
        building(d, 250, B, 60, 7, night, "cargo")
    else:
        building(d, 2, B, 120, 18, night, "glass")
        building(d, 130, B, 90, 15, night, "glass")
        building(d, 226, B, 30, 12, night, "hangar")
        building(d, 262, B, 56, 8, night, "cargo")
    # tower antenna / windsock
    R(d, 312, B - 8, 1, 8, BLD3)
    R(d, 313, B - 8, 4, 2, ORANGE)

def runways(d, n, night):
    ground = (34, 56, 40) if night else GRASS
    ground2 = (28, 48, 34) if night else GRASS2
    R(d, 0, HORIZON, VIEW_W, VIEW_H - HORIZON, ground)
    for y in range(HORIZON, VIEW_H, 2):
        for x in range((y // 2) % 4, VIEW_W, 4):
            P(d, x, y, ground2)
    R(d, 150, HORIZON, 4, VIEW_H - HORIZON, (40, 42, 50) if night else (88, 90, 98))  # taxiway
    top, bot = HORIZON + 4, VIEW_H - 4
    span = bot - top
    hmax = 12 - n * 0.7
    for i in range(n):
        t = (i + 0.5) / n
        h = max(2, round(2 + t * hmax))
        yc = top + round((t ** 1.15) * span)
        y = yc - h // 2
        R(d, 0, y, VIEW_W, h, ASP2 if night else ASP)
        R(d, 0, y, VIEW_W, 1, ASP2)
        if h >= 4:
            dash, gap = (4 + int(t * 8)), (4 + int(t * 6))
            for x in range(0, VIEW_W, dash + gap):
                R(d, x, y + h // 2, dash, 1, WHITE)
        # threshold bars
        for k in range(0, max(1, h - 1), 2):
            R(d, 6, y + k, 6, 1, WHITE)
            R(d, VIEW_W - 12, y + k, 6, 1, WHITE)
        # runway number marker spot (game draws number here)
        if night:
            for x in range(0, VIEW_W, 8):
                P(d, x, y, YEL); P(d, x, y + h - 1, YEL)

def make_bg(name, n, tier, night):
    img = new(VIEW_W, VIEW_H); d = ImageDraw.Draw(img)
    sky(d, night); hills(d, night, tier); scenery(d, tier, night); runways(d, n, night)
    save(img, f"backgrounds/{name}_{'night' if night else 'day'}.png")
    return img

def window_frame():
    img = new(VIEW_W, VIEW_H); d = ImageDraw.Draw(img)
    F, F2 = (36, 40, 52), (58, 64, 80)
    R(d, 0, 0, VIEW_W, 6, F); R(d, 0, 6, VIEW_W, 1, F2)
    R(d, 0, VIEW_H - 4, VIEW_W, 4, F); R(d, 0, VIEW_H - 5, VIEW_W, 1, F2)
    for x in (0, 106, 212, 316):
        R(d, x, 0, 4, VIEW_H, F); R(d, x + 4 if x < 316 else x - 1, 0, 1, VIEW_H, F2)
    # glare streaks
    for (x, y) in ((30, 10), (140, 14), (250, 12)):
        for k in range(10):
            P(d, x + k, y + k, (255, 255, 255, 60)); P(d, x + k + 2, y + k, (255, 255, 255, 40))
    # ceiling beacon mount (center top)
    R(d, 156, 0, 8, 7, (24, 26, 34))
    save(img, "ui/window_frame.png")

def console():
    W, H = 320, 72
    img = new(W, H); d = ImageDraw.Draw(img)
    R(d, 0, 0, W, H, CON)
    R(d, 0, 0, W, 2, CONH); R(d, 0, 2, W, 1, CON2)
    # strip board (left)
    R(d, 4, 6, 196, 62, CON3)
    for i in range(4):
        R(d, 6, 8 + i * 15, 192, 13, (36, 40, 50))
        R(d, 6, 8 + i * 15 + 12, 192, 1, CON2)
    # right panel: radio buttons area + clock
    R(d, 206, 6, 110, 62, CON2)
    R(d, 206, 6, 110, 1, CONH)
    R(d, 212, 10, 98, 14, CON3)               # clock / LCD slot
    R(d, 213, 11, 96, 12, (30, 50, 40))
    # speaker grille
    for y in range(52, 64, 2):
        R(d, 212, y, 30, 1, CON3)
    # small leds
    for i, c in enumerate((GREEN, YEL, RED)):
        R(d, 290 + i * 7, 56, 4, 4, c); P(d, 290 + i * 7, 56, (255, 255, 255))
    save(img, "ui/console_panel.png")

# ================= PLANES =================
LIVERIES = {"small": ((236, 236, 240), BLUE), "medium": ((240, 240, 244), RED), "large": ((232, 234, 240), GREEN2)}

def plane(w, h, body, stripe, size):
    img = new(w, h); d = ImageDraw.Draw(img)
    by = h // 2 - 1
    bh = max(3, h // 3)
    outline = (120, 124, 140)
    # tail fin
    R(d, 1, by - bh - 1, 3, bh + 1, stripe); R(d, 2, by - bh - 2, 2, 1, stripe)
    # body
    R(d, 1, by, w - 4, bh, body)
    R(d, w - 3, by + 1, 2, bh - 1, body); P(d, w - 1, by + bh - 1, body)
    R(d, 1, by + bh - 1, w - 3, 1, outline)
    # cockpit
    R(d, w - 4, by + 1, 2, 1, INK)
    # windows
    for x in range(5, w - 6, 2):
        P(d, x, by + 1, GLASS)
    # stripe
    R(d, 3, by + bh - 2, w - 7, 1, stripe)
    # wing
    wx = w // 2 - 2
    R(d, wx, by + bh - 1, max(4, w // 4), 2, outline)
    R(d, wx + 1, by + bh + 1, max(3, w // 4 - 2), 1, (90, 94, 110))
    # engine
    if size != "small":
        R(d, wx + 1, by + bh, 3, 2, (170, 172, 184))
    # stabilizer
    R(d, 1, by + 1, 4, 1, outline)
    return img

def planes():
    specs = {"small": (16, 9), "medium": (24, 11), "large": (32, 13)}
    sheet = []
    for size, (w, h) in specs.items():
        body, stripe = LIVERIES[size]
        img = plane(w, h, body, stripe, size)
        save(img, f"planes/plane_{size}.png")
        # emergency variant: red tint + smoke handled by effect
        em = plane(w, h, (250, 210, 205), RED, size)
        save(em, f"planes/plane_{size}_emergency.png")
        sheet.append(img)
    # simple 2-frame blinking nav light overlay for night (1x1 dots in game) -> skip

# ================= UI =================
def strip(kind, selected=False):
    W, H = 56, 14
    img = new(W, H); d = ImageDraw.Draw(img)
    base = {"landing": (226, 232, 246), "takeoff": (226, 244, 228), "emergency": (252, 222, 218)}[kind]
    band = {"landing": BLUE, "takeoff": GREEN, "emergency": RED}[kind]
    R(d, 0, 0, W, H, (40, 40, 48))
    R(d, 1, 1, W - 2, H - 2, base)
    R(d, 1, 1, 5, H - 2, band)
    # fuel bar slot (game fills)
    R(d, 9, H - 4, 30, 2, (180, 180, 190))
    # arrow icon
    ax, ay = W - 10, 4
    if kind == "takeoff":
        for k in range(5): P(d, ax + k, ay + 5 - k, band)
        R(d, ax + 3, ay, 2, 1, band); R(d, ax + 4, ay, 1, 2, band)
    else:
        for k in range(5): P(d, ax + k, ay + k, band)
        R(d, ax + 3, ay + 4, 2, 1, band); R(d, ax + 4, ay + 3, 1, 2, band)
    if kind == "emergency":
        R(d, W - 4, 2, 2, 5, RED); R(d, W - 4, 8, 2, 2, RED)
    if selected:
        d.rectangle([0, 0, W - 1, H - 1], outline=GOLD)
    return img

def beacon(frame):
    img = new(14, 12); d = ImageDraw.Draw(img)
    R(d, 2, 9, 10, 3, (60, 60, 70))
    on = frame > 0
    glass = (255, 90, 70) if frame == 1 else ((255, 160, 140) if frame == 2 else (110, 40, 40))
    R(d, 3, 2, 8, 7, glass); R(d, 4, 1, 6, 1, glass)
    if on:
        R(d, 4, 3, 2, 2, (255, 230, 220))
    return img

def button(pressed, color):
    img = new(44, 14); d = ImageDraw.Draw(img)
    dark = tuple(max(0, c - 60) for c in color)
    light = tuple(min(255, c + 50) for c in color)
    R(d, 0, 0, 44, 14, INK)
    if pressed:
        R(d, 1, 2, 42, 11, dark); R(d, 1, 3, 42, 10, color)
    else:
        R(d, 1, 1, 42, 12, dark); R(d, 1, 1, 42, 10, color); R(d, 2, 1, 40, 1, light)
    return img

def icon12(kind):
    img = new(12, 12); d = ImageDraw.Draw(img)
    if kind == "land":
        R(d, 0, 10, 12, 1, WHITE)
        for k in range(7): R(d, 1 + k, 1 + k, 2, 1, WHITE)
        R(d, 5, 8, 4, 1, WHITE); R(d, 8, 5, 1, 4, WHITE)
    elif kind == "takeoff":
        R(d, 0, 10, 12, 1, WHITE)
        for k in range(7): R(d, 1 + k, 8 - k, 2, 1, WHITE)
        R(d, 5, 1, 4, 1, WHITE); R(d, 8, 1, 1, 4, WHITE)
    elif kind == "hold":
        d.ellipse([1, 1, 10, 10], outline=WHITE); R(d, 9, 1, 2, 3, WHITE)
    elif kind == "goaround":
        R(d, 5, 2, 2, 8, WHITE); R(d, 3, 4, 6, 1, WHITE); R(d, 4, 3, 4, 1, WHITE); R(d, 5, 2, 2, 1, WHITE)
        R(d, 1, 10, 10, 1, WHITE)
    elif kind == "binocular":
        d.ellipse([0, 4, 5, 9], outline=WHITE); d.ellipse([6, 4, 11, 9], outline=WHITE); R(d, 4, 5, 4, 2, WHITE)
    return img

def coin(frame):
    img = new(8, 8); d = ImageDraw.Draw(img)
    widths = [6, 4, 2, 4]
    w = widths[frame]; x = (8 - w) // 2
    R(d, x, 1, w, 6, GOLD); R(d, x + 1, 0, max(1, w - 2), 8, GOLD)
    R(d, x, 6, w, 1, GOLD2)
    if w >= 4: R(d, x + 1, 2, 1, 3, GOLD3)
    return img

def stamp(letter):
    S = 44
    img = new(S, S); d = ImageDraw.Draw(img)
    col = {"S": (220, 40, 60), "A": (230, 110, 30), "B": (60, 140, 220), "C": (80, 170, 90), "D": (120, 120, 130)}[letter]
    d.ellipse([1, 1, S - 2, S - 2], outline=col, width=3)
    d.ellipse([5, 5, S - 6, S - 6], outline=col, width=1)
    text(d, letter, S // 2 - 7, S // 2 - 10, col, scale=3)
    rot = img.rotate(-12, resample=Image.NEAREST)
    return rot
    return img

def label(s, col, scale, shadow=INK):
    w = text_w(s, scale) + scale + 2; h = 7 * scale + scale + 2
    img = new(w, h); d = ImageDraw.Draw(img)
    text(d, s, 1, 1, col, scale, shadow)
    return img

def explosion(frame):
    S = 24
    img = new(S, S); d = ImageDraw.Draw(img)
    rnd = random.Random(42)
    blobs = [(rnd.randrange(-5, 6), rnd.randrange(-5, 6), rnd.randrange(3, 7)) for _ in range(7)]
    grow = [0.45, 0.8, 1.0, 1.1][frame]
    layers = [[(255, 246, 190), (255, 200, 60), (240, 110, 40)],
              [(255, 200, 60), (240, 110, 40), (200, 60, 40)],
              [(240, 110, 40), (160, 60, 50), (90, 80, 84)],
              [(110, 100, 104), (80, 74, 80), (60, 56, 62)]][frame]
    for li, c in enumerate(reversed(layers)):
        shrink = [1.0, 0.7, 0.4][2 - li]
        for bx, by, br in blobs:
            r = max(1, int(br * grow * shrink))
            cx, cy = 12 + int(bx * grow), 12 + int(by * grow)
            d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=c)
    if frame >= 1:
        for _ in range(6 + frame * 3):
            a = rnd.random() * 6.28; dist = 6 + frame * 2 + rnd.random() * 3
            P(d, int(12 + math.cos(a) * dist), int(12 + math.sin(a) * dist), (255, 220, 120) if frame < 3 else (90, 86, 90))
    return img

def smoke(frame):
    img = new(8, 8); d = ImageDraw.Draw(img)
    r = [2, 3, 3][frame]; a = [220, 170, 100][frame]
    d.ellipse([4 - r, 4 - r, 3 + r, 3 + r], fill=(120, 120, 130, a))
    return img

def upgrade_icon(kind):
    img = new(16, 16); d = ImageDraw.Draw(img)
    R(d, 0, 0, 16, 16, (34, 38, 50)); d.rectangle([0, 0, 15, 15], outline=CONH)
    if kind == "runway":
        R(d, 2, 5, 12, 6, ASP); R(d, 3, 8, 2, 1, WHITE); R(d, 7, 8, 2, 1, WHITE); R(d, 11, 8, 2, 1, WHITE)
        R(d, 12, 1, 3, 1, GREEN); R(d, 13, 0, 1, 3, GREEN)
    elif kind == "traffic":
        img.alpha_composite(plane(12, 7, WHITE, BLUE, "small"), (2, 7))
        img.alpha_composite(plane(12, 7, WHITE, RED, "small"), (3, 2))
    elif kind == "fuel":
        R(d, 4, 4, 7, 10, RED); R(d, 5, 5, 5, 3, (255, 200, 190)); R(d, 11, 5, 2, 1, BLD3); R(d, 12, 5, 1, 5, BLD3)
        R(d, 5, 2, 4, 2, BLD3)
    elif kind == "pay":
        img.alpha_composite(coin(0), (2, 6)); img.alpha_composite(coin(0), (6, 3)); img.alpha_composite(coin(0), (8, 8))
    elif kind == "queue":
        for i in range(3): R(d, 3, 3 + i * 4, 10, 2, BLUE if i < 2 else GREEN)
    elif kind == "radar":
        d.ellipse([2, 2, 13, 13], outline=GREEN); d.ellipse([5, 5, 10, 10], outline=GREEN2)
        d.line([7, 7, 12, 3], fill=GREEN); P(d, 10, 9, YEL)
    elif kind == "assistant":
        R(d, 5, 2, 6, 5, (240, 200, 170)); R(d, 5, 2, 6, 2, (80, 50, 40)); R(d, 3, 8, 10, 6, BLUE)
        R(d, 2, 4, 2, 4, INK); R(d, 12, 4, 2, 4, INK)
    elif kind == "slowmo":
        d.ellipse([2, 2, 13, 13], outline=WHITE); R(d, 7, 4, 1, 4, WHITE); R(d, 7, 7, 3, 1, WHITE)
        R(d, 11, 11, 3, 3, (120, 200, 255))
    return img

def tier_badge(i):
    img = new(24, 24); d = ImageDraw.Draw(img)
    cols = [(150, 110, 80), (170, 170, 180), (120, 180, 120), (90, 150, 230), (180, 110, 230), (250, 200, 60), (60, 70, 140)]
    c = cols[i]; dk = tuple(max(0, v - 70) for v in c)
    pts = [(12, 1), (22, 6), (22, 17), (12, 22), (2, 17), (2, 6)]
    d.polygon(pts, fill=dk); d.polygon([(12, 3), (20, 7), (20, 16), (12, 20), (4, 16), (4, 7)], fill=c)
    stars = i + 1
    for k in range(stars):
        x = 12 - (min(stars, 3) * 4) // 2 + (k % 3) * 4 + 1
        y = 8 + (k // 3) * 5
        R(d, x, y, 2, 2, (255, 255, 255)); P(d, x - 1, y, (255, 255, 255, 140)); P(d, x + 2, y + 1, (255, 255, 255, 140))
    return img

def overlays():
    # binocular mask
    img = new(320, 180, (0, 0, 0, 255)); d = ImageDraw.Draw(img)
    d.ellipse([60, 20, 200, 160], fill=(0, 0, 0, 0)); d.ellipse([120, 20, 260, 160], fill=(0, 0, 0, 0))
    save(img, "overlays/binocular_mask.png")
    # emergency vignette
    img = new(320, 180); d = ImageDraw.Draw(img)
    for k in range(12):
        a = int(150 * (1 - k / 12))
        d.rectangle([k, k, 319 - k, 179 - k], outline=(230, 30, 30, a))
    save(img, "overlays/emergency_vignette.png")
    # fog
    img = new(VIEW_W, VIEW_H); d = ImageDraw.Draw(img)
    rnd = random.Random(21)
    for y in range(VIEW_H):
        base = 70 + int(60 * (1 - abs(y - HORIZON) / VIEW_H))
        for x in range(VIEW_W):
            if (x + y) % 2 == 0 or rnd.random() < .3:
                P(d, x, y, (220, 224, 230, min(200, base + rnd.randrange(-20, 20))))
    save(img, "overlays/fog.png")
    # night tint
    save(new(320, 180, (10, 14, 40, 110)), "overlays/night_tint.png")

def logo():
    s1, s2 = "PIXEL", "TOWER"
    sc = 3
    w = max(text_w(s1, sc), text_w(s2, sc)) + 60
    img = new(w, 54); d = ImageDraw.Draw(img)
    text(d, s1, 4, 2, GOLD, sc, shadow=(120, 60, 20))
    text(d, s2, 4 + 18, 28, WHITE, sc, shadow=(40, 60, 120))
    img.alpha_composite(plane(24, 11, WHITE, RED, "medium").resize((48, 22), Image.NEAREST), (w - 50, 2))
    save(img, "ui/logo.png")

def menu_bg(bg):
    img = new(320, 180, (14, 16, 30));
    big = bg.resize((320, 108), Image.NEAREST)
    img.alpha_composite(big, (0, 36))
    d = ImageDraw.Draw(img)
    R(d, 0, 0, 320, 36, (14, 16, 34))
    R(d, 0, 144, 320, 36, CON)
    R(d, 0, 144, 320, 2, CONH)
    save(img, "backgrounds/main_menu_bg.png")

def main():
    os.makedirs(OUT, exist_ok=True)
    mega_night = None
    for name, n, tier in TIERS:
        make_bg(name, n, tier, False)
        im = make_bg(name, n, tier, True)
        if tier == 5: mega_night = im
    menu_bg(mega_night)
    window_frame(); console(); planes(); overlays(); logo()
    for k in ("landing", "takeoff", "emergency"):
        save(strip(k), f"ui/strip_{k}.png")
        save(strip(k, True), f"ui/strip_{k}_selected.png")
    for f in range(3):
        save(beacon(f), f"ui/beacon_{['off', 'on1', 'on2'][f]}.png")
    for nm, col in (("blue", BLUE), ("green", GREEN), ("red", RED), ("gray", (110, 116, 132))):
        save(button(False, col), f"ui/button_{nm}.png"); save(button(True, col), f"ui/button_{nm}_pressed.png")
    for k in ("land", "takeoff", "hold", "goaround", "binocular"):
        save(icon12(k), f"icons/cmd_{k}.png")
    for f in range(4):
        save(coin(f), f"effects/coin_{f}.png")
        save(explosion(f), f"effects/explosion_{f}.png")
    for f in range(3):
        save(smoke(f), f"effects/smoke_{f}.png")
    for L in "SABCD":
        save(stamp(L), f"ui/grade_{L}.png")
    save(label("PERFECT!", GOLD, 2), "ui/text_perfect.png")
    save(label("COMBO", ORANGE, 2), "ui/text_combo.png")
    save(label("GAME OVER", RED, 3), "ui/text_gameover.png")
    save(label("TIER UP!", GOLD, 3), "ui/text_tierup.png")
    for k in ("runway", "traffic", "fuel", "pay", "queue", "radar", "assistant", "slowmo"):
        save(upgrade_icon(k), f"icons/upgrade_{k}.png")
    names = ["low", "general", "domestic", "intl", "hub", "megahub", "space"]
    for i in range(7):
        save(tier_badge(i), f"icons/tier_{i+1}_{names[i]}.png")

if __name__ == "__main__":
    main()
