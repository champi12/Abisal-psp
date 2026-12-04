"""Mordisquero en estilo bloque (~0,3 m; bajíos de noche): pececillo rechoncho de ojos enormes
que brillan con la linterna, boca de dientes de sierra y aletas cortas. Lo atrae la luz.
Piezas: "mordisquero#1" (cuerpo, mira hacia +z) y "cola#2" (bate desde z = -0.1).
Textura Texturas.piedra()."""
import sys, os, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
limpiar()
LOMO = material("lomo", 0x3a4a6a)
VIENTRE = material("vientre", 0x8a9ab0)
OJO = material("ojo", 0xf0fff0, emision=2)
PUPILA = material("pupila", 0x081018)
BOCA = material("boca", 0x701828)
DIENTE = material("diente", 0xf4f0e0)
ALETA = material("aleta", 0x5a7aa0)
MATS = [LOMO, VIENTRE, OJO, PUPILA, BOCA, DIENTE, ALETA]
LO, VI, OJ, PU, BO, DI, AL = range(len(MATS))
p = PiezaJ("mordisquero#1", MATS)
p.cajaJ((0, 0.01, 0.02), (0.13, 0.13, 0.2), LO)          # cuerpo rechoncho
p.cajaJ((0, -0.05, 0.02), (0.11, 0.05, 0.18), VI)        # vientre claro
p.cajaJ((0, 0, 0.13), (0.12, 0.11, 0.06), LO)            # cabezota
for s in (1, -1):
    p.cajaJ((s * 0.065, 0.03, 0.12), (0.05, 0.07, 0.07), OJ)   # ojos enormes
    p.cajaJ((s * 0.09, 0.03, 0.135), (0.012, 0.035, 0.035), PU)
    p.cajaJ((s * 0.075, -0.01, 0.0), (0.03, 0.01, 0.07), AL)   # aletas pectorales
p.cajaJ((0, -0.025, 0.165), (0.08, 0.035, 0.02), BO)     # boca
for k in range(4):
    x = -0.03 + k * 0.02
    p.cajaJ((x, -0.01, 0.175), (0.01, 0.015, 0.01), DI)
    p.cajaJ((x + 0.01, -0.04, 0.175), (0.01, 0.015, 0.01), DI)
p.cajaJ((0, 0.085, 0.0), (0.015, 0.05, 0.1), AL)         # aleta dorsal
p.crear()
c = PiezaJ("cola#2", MATS)
c.cajaJ((0, 0.01, -0.13), (0.06, 0.08, 0.08), LO)
c.cajaJ((0, 0.01, -0.2), (0.012, 0.14, 0.07), AL)
c.crear()
print("TRIS", triangulos())
