"""Destellador en estilo bloque (~0,35 m; bajíos de noche): medusa diminuta, casi transparente,
con una corona de puntos de luz azul en el borde de la campana que estallan en un destello
cuando algo la roza a oscuras. Piezas: "campana#1" y "filamentos#2" (cuelgan desde y = 0).
Textura Texturas.piedra()."""
import sys, os, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
limpiar()
CAMPANA = material("campana", 0x9ab8d8)
INTERIOR = material("interior", 0x5a7898)
LUZ = material("luz", 0x60c8ff, emision=4)
NUCLEO = material("nucleo", 0xc8f0ff, emision=3)
FILA = material("fila", 0x7aa0c8)
MATS = [CAMPANA, INTERIOR, LUZ, NUCLEO, FILA]
CA, IN, LU, NU, FI = range(len(MATS))
p = PiezaJ("campana#1", MATS)
p.cajaJ((0, 0.06, 0), (0.24, 0.1, 0.24), CA)
p.cajaJ((0, 0.13, 0), (0.16, 0.06, 0.16), CA)
p.cajaJ((0, 0.03, 0), (0.18, 0.04, 0.18), IN)
p.cajaJ((0, 0.08, 0), (0.07, 0.07, 0.07), NU)            # el núcleo que se enciende
for k in range(8):
    a = k * math.tau / 8
    p.cajaJ((math.cos(a) * 0.12, 0.015, math.sin(a) * 0.12), (0.035, 0.03, 0.035), LU)
p.crear()
f = PiezaJ("filamentos#2", MATS)
for k in range(6):
    a = k * math.tau / 6 + 0.3
    x, z = math.cos(a) * 0.07, math.sin(a) * 0.07
    f.cajaJ((x, -0.1, z), (0.012, 0.2, 0.012), FI)
    f.cajaJ((x * 1.2, -0.24, z * 1.2), (0.01, 0.1, 0.01), FI)
f.cajaJ((0, -0.08, 0), (0.05, 0.14, 0.05), IN)
f.crear()
print("TRIS", triangulos())
