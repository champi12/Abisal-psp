"""ICON0.PNG (144x80) and PIC1.PNG (480x272) for the PSP menu, from block renders."""
import sys, random
from PIL import Image, ImageDraw, ImageFilter
D = sys.argv[1]
FONT = {  # 5x7 block letters
 'A': ["01110","10001","10001","11111","10001","10001","10001"],
 'B': ["11110","10001","10001","11110","10001","10001","11110"],
 'I': ["11111","00100","00100","00100","00100","00100","11111"],
 'S': ["01111","10000","10000","01110","00001","00001","11110"],
 'L': ["10000","10000","10000","10000","10000","10000","11111"],
}
def titulo(img, txt, x, y, px, col=(235, 250, 255), sombra=(4, 18, 28), borde=(30, 120, 150)):
    d = ImageDraw.Draw(img)
    for capa, (dx, dy, c) in enumerate(((px, px, sombra), (0, 0, col))):
        cx = x
        for ch in txt:
            g = FONT[ch]
            for j, fila in enumerate(g):
                for i, b in enumerate(fila):
                    if b == "1":
                        x0, y0 = cx + i * px + dx, y + j * px + dy
                        d.rectangle((x0, y0, x0 + px - 1, y0 + px - 1), fill=c)
                        if capa == 1 and j < 2:
                            d.rectangle((x0, y0, x0 + px - 1, y0 + max(1, px // 3) - 1), fill=(255, 255, 255))
            cx += 6 * px
def fondo(w, h, sup):
    img = Image.new("RGB", (w, h))
    p = img.load()
    for y in range(h):
        for x in range(w):
            if y < sup:
                t = y / max(1, sup)
                p[x, y] = (int(150 + 40 * t), int(205 + 20 * t), int(235 + 10 * t))
            else:
                t = (y - sup) / (h - sup)
                p[x, y] = (int(28 * (1 - t) + 3 * t), int(120 * (1 - t) + 18 * t), int(150 * (1 - t) + 40 * t))
    d = ImageDraw.Draw(img, "RGBA")
    rnd = random.Random(3)
    for k in range(6):  # light shafts
        x0 = rnd.uniform(0, w)
        d.polygon([(x0, sup), (x0 + w * 0.04, sup), (x0 + w * 0.2, h), (x0 + w * 0.1, h)], fill=(200, 245, 255, 22))
    # block sea floor: stepped dark rocks at the bottom
    for k in range(30):
        bw = rnd.uniform(w * 0.04, w * 0.12)
        bh = rnd.uniform(h * 0.04, h * 0.14)
        bx = rnd.uniform(-bw, w)
        tone = rnd.randint(14, 30)
        d.rectangle((bx, h - bh, bx + bw, h), fill=(tone, tone + 20, tone + 34, 255))
    # bubbles as tiny squares
    for k in range(int(w * 0.12)):
        bx, by = rnd.uniform(0, w), rnd.uniform(sup + 4, h)
        s = rnd.choice((1, 1, 2, 3)) * max(1, w // 160)
        d.rectangle((bx, by, bx + s, by + s), outline=(220, 250, 255, 150))
    return img
def pegar(img, ruta, alto, cx, cy, flip=False):
    a = Image.open(ruta).convert("RGBA")
    bb = a.getbbox()
    a = a.crop(bb)
    k = alto / a.height
    a = a.resize((max(1, int(a.width * k)), max(1, int(alto))), Image.LANCZOS)
    if flip:
        a = a.transpose(Image.FLIP_LEFT_RIGHT)
    img.paste(a, (int(cx - a.width / 2), int(cy - a.height / 2)), a)
# ---- PIC1 480x272
W, H = 480, 272
pic = fondo(W, H, 40)
pegar(pic, D + "/capsula.png", 120, 95, 62)
pegar(pic, D + "/pez.png", 34, 395, 205)
pegar(pic, D + "/pez2.png", 40, 70, 225, True)
pegar(pic, D + "/remora.png", 150, 300, 160)
dd = ImageDraw.Draw(pic, "RGBA")
dd.rectangle((0, 39, W, 41), fill=(220, 250, 255, 110))  # water line
pic.save(D + "/PIC1.PNG")
# ---- ICON0 144x80
w, h = 144, 80
ic = fondo(w, h, 14)
pegar(ic, D + "/remora.png", 46, 98, 52)
pegar(ic, D + "/pez.png", 13, 24, 62)
pegar(ic, D + "/capsula.png", 30, 22, 18)
d = ImageDraw.Draw(ic, "RGBA")
d.rectangle((0, 13, w, 14), fill=(220, 250, 255, 120))
titulo(ic, "ABISAL", 38, 3, 2)
ic.save(D + "/ICON0.PNG")
big = ic.resize((w * 4, h * 4), Image.NEAREST); big.save(D + "/icon_big.png")
print("OK")
