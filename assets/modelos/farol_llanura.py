"""Farol de la llanura en estilo bloque (~0,6 m): pez abisal de cabeza enorme, mandíbula de
colmillos, lomo pizarra con motas que brillan, vientre pálido, espinas dorsales y un señuelo
de luz fría colgando de una caña sobre la boca. Textura pixel art Texturas.piedra().
Piezas: "cola#1" (detrás de z = -0,18: el juego la bate) y "cuerpo#2"."""
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import bloque, palo
limpiar()
LOMO = material("lomo", 0x4a5868)
LOMO2 = material("lomo2", 0x3a4656)
VIENTRE = material("vientre", 0xc8d0d0)
ALETA = material("aleta", 0x7a8898)
BOCA = material("boca", 0x14101a)
DIENTE = material("diente", 0xf0ece0)
OJO = material("ojo", 0xe8f0f0)
PUPILA = material("pupila", 0x101018)
LUZ = material("luz", 0x9ff0ff, emision=5)
MOTA = material("mota", 0x60c8ff, emision=3)
MATS = [LOMO, LOMO2, VIENTRE, ALETA, BOCA, DIENTE, OJO, PUPILA, LUZ, MOTA]
LO, L2, VI, AL, BO, DI, OJ, PU, LU, MO = range(len(MATS))

c = PiezaJ("cuerpo#2", MATS)
# tronco que se ensancha hacia la cabeza
c.cajaJ((0, 0, -0.08), (0.2, 0.22, 0.2), L2)
c.cajaJ((0, 0.01, 0.1), (0.28, 0.3, 0.2), LO)
c.cajaJ((0, -0.11, 0.02), (0.22, 0.06, 0.34), VI)              # vientre pálido
# cabeza grande y mandíbula abierta, más ancha que el cuerpo
c.cajaJ((0, 0.06, 0.28), (0.34, 0.2, 0.18), LO)
c.cajaJ((0, -0.1, 0.3), (0.32, 0.08, 0.2), LO)                 # mandíbula
c.cajaJ((0, -0.03, 0.36), (0.26, 0.07, 0.06), BO)              # la boca
for s in (1, -1):
    for k in range(3):
        c.cajaJ((s * (0.04 + k * 0.045), 0.0, 0.38), (0.015, 0.05, 0.015), DI)     # colmillos arriba
        c.cajaJ((s * (0.06 + k * 0.04), -0.06, 0.38), (0.015, 0.045, 0.015), DI)   # abajo
    c.cajaJ((s * 0.17, 0.09, 0.3), (0.012, 0.06, 0.06), OJ)       # ojos pálidos
    c.cajaJ((s * 0.178, 0.09, 0.305), (0.006, 0.03, 0.03), PU)
    # motas luminosas en fila por el costado
    for k in range(4):
        c.cajaJ((s * 0.142 - s * k * 0.01, -0.01 + (k % 2) * 0.04, 0.16 - k * 0.08), (0.008, 0.025, 0.025), MO)
    # aletas pectorales
    bloque(c, (s * 0.17, -0.06, 0.06), (0.14, 0.012, 0.1), AL, 0, 0, s * -25)
# espinas del lomo, cada una más corta
for k in range(4):
    c.cajaJ((0, 0.19 - k * 0.015, 0.14 - k * 0.07), (0.012, 0.1 - k * 0.015, 0.012), AL)
c.cajaJ((0, 0.16, 0.06), (0.008, 0.06, 0.2), AL)              # membrana entre espinas
# la caña y el señuelo colgando delante de la boca
palo(c, (0, 0.16, 0.3), (0, 0.32, 0.38), 0.014, L2)
palo(c, (0, 0.32, 0.38), (0, 0.28, 0.5), 0.012, L2)
c.cajaJ((0, 0.25, 0.52), (0.05, 0.06, 0.05), LU)
c.cajaJ((0, 0.25, 0.52), (0.07, 0.025, 0.025), LU)
c.crear()

t = PiezaJ("cola#1", MATS)
t.cajaJ((0, 0, -0.22), (0.12, 0.14, 0.1), L2)
t.cajaJ((0, 0, -0.29), (0.06, 0.09, 0.06), LO)
bloque(t, (0, 0.06, -0.36), (0.012, 0.14, 0.09), AL, 0, -30)
bloque(t, (0, -0.06, -0.36), (0.012, 0.14, 0.09), AL, 0, 30)
t.cajaJ((0, 0, -0.33), (0.008, 0.04, 0.03), MO)
t.crear()
print("TRIS", triangulos())
