"""Fundidor en estilo bloque (enemigo mediano de la meseta roja y las grietas termales,
~4,5 m): bestia acorazada como un cangrejo-tortuga, caparazón de placas de basalto con
grietas de lava, cabeza baja con mandíbulas de pinza y ojos de brasa. Pesado y lento al
girar, pero su carga hace mucho daño. Textura pixel art Texturas.piedra().
Piezas: "cuerpo#1" (mira hacia +z) y "cola#2" (las patas de atrás y la cola: el juego
las mece desde su unión)."""
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import bloque, palo
limpiar()
BAS = material("basalto", 0x2c2426)
BAS2 = material("basalto2", 0x3e3230)
ROJA = material("roja", 0x6a3022)
LAVA = material("lava", 0xff7a1e, emision=5)
LAVA2 = material("lava2", 0xffc060, emision=6)
PINZA = material("pinza", 0x8a5a40)
MATS = [BAS, BAS2, ROJA, LAVA, LAVA2, PINZA]
BA, B2, RO, LA, L2, PI = range(len(MATS))
c = PiezaJ("cuerpo#1", MATS)
c.cajaJ((0, 0, 0), (2.0, 0.9, 2.4), RO)                     # cuerpo
c.cajaJ((0, 0.55, 0), (2.2, 0.35, 2.2), BA)                 # caparazón escalonado
c.cajaJ((0, 0.85, -0.1), (1.6, 0.3, 1.7), B2)
c.cajaJ((0, 1.1, -0.2), (0.9, 0.25, 1.0), BA)
for k in range(3):                                          # grietas de lava en el caparazón
    c.cajaJ((-0.6 + k * 0.6, 0.735, 0.3 - k * 0.3), (0.08, 0.04, 0.9), LA)
c.cajaJ((0, 1.235, -0.2), (0.5, 0.02, 0.08), L2)
# cabeza baja, ojos de brasa y mandíbulas de pinza
c.cajaJ((0, -0.05, 1.45), (1.1, 0.6, 0.7), B2)
for s in (1, -1):
    c.cajaJ((s * 0.35, 0.18, 1.8), (0.16, 0.12, 0.06), L2)
    palo(c, (s * 0.35, -0.2, 1.7), (s * 0.15, -0.25, 2.35), 0.2, PI)
    c.cajaJ((s * 0.1, -0.2, 2.35), (0.12, 0.12, 0.2), L2)
    # patas delanteras gruesas
    for k in range(2):
        palo(c, (s * 0.9, -0.2, 0.7 - k * 0.8), (s * 1.6, -0.9, 0.9 - k * 0.8), 0.28, BA)
c.crear()
t = PiezaJ("cola#2", MATS)
t.cajaJ((0, 0.05, -0.5), (1.2, 0.6, 1.0), BA)
t.cajaJ((0, 0.1, -1.2), (0.7, 0.4, 0.7), B2)
t.cajaJ((0, 0.32, -1.2), (0.5, 0.04, 0.5), LA)
for s in (1, -1):
    palo(t, (s * 0.6, -0.1, -0.5), (s * 1.3, -0.8, -0.8), 0.24, BA)
ob = t.crear()
ob.location = J(0, 0, -1.2)
print("TRIS", triangulos())
