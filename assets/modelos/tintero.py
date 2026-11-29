"""Tintero en estilo bloque (la molestia de los bajíos, ~0,7 m): un calamar pequeño, rosado y
curioso, con dos ojos grandes, aletas laterales y ocho tentáculos cortos; si te acercas te
lanza tinta a la cara y escapa. Textura pixel art Texturas.piedra().
Pieza: "tintero#1" (mira hacia +z)."""
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import bloque, palo
limpiar()
ROSA = material("rosa", 0xe07a9a)
ROSA2 = material("rosa2", 0xc05a80)
CLARO = material("claro", 0xf4c0d0)
OJO = material("ojo", 0x101018)
BRILLO = material("brillo", 0xffffff, emision=3)
TINTA = material("tinta", 0x2a1a40)
MATS = [ROSA, ROSA2, CLARO, OJO, BRILLO, TINTA]
RO, R2, CL, OJ, BR, TI = range(len(MATS))
p = PiezaJ("tintero#1", MATS)
p.cajaJ((0, 0, -0.08), (0.22, 0.22, 0.42), RO)                 # manto
p.cajaJ((0, 0.02, -0.33), (0.15, 0.15, 0.12), R2)             # punta del manto
p.cajaJ((0, 0.12, -0.05), (0.16, 0.04, 0.3), R2)              # lomo más oscuro
p.cajaJ((0, -0.11, -0.05), (0.18, 0.02, 0.32), CL)            # vientre claro
p.cajaJ((0, 0, 0.17), (0.2, 0.18, 0.1), CL)                   # cabeza
for s in (1, -1):
    p.cajaJ((s * 0.11, 0.03, 0.17), (0.02, 0.08, 0.08), OJ)  # ojos grandes
    p.cajaJ((s * 0.12, 0.05, 0.19), (0.01, 0.03, 0.03), BR)
    bloque(p, (s * 0.17, 0, -0.25), (0.14, 0.02, 0.12), R2, 0, 0, s * -15)   # aletas
p.cajaJ((0, -0.06, 0.12), (0.05, 0.04, 0.05), TI)             # sifón de tinta
for k in range(8):                                             # tentáculos cortos
    a = k * math.tau / 8
    x, y = math.cos(a) * 0.06, math.sin(a) * 0.06
    palo(p, (x, y, 0.22), (x * 2.2, y * 2.2, 0.44 + (k % 2) * 0.06), 0.035, RO if k % 2 else R2)
p.crear()
print("TRIS", triangulos())
