"""Tejedor en estilo bloque (enemigo mediano del bosque, las praderas y el arrecife, ~4 m):
cuerpo segmentado y fino, cabeza triangular con dos garras plegadas como una mantis,
espinas violetas que brillan y patas finas colgando. Textura pixel art Texturas.piedra().
Piezas: "cuerpo#1" (mira hacia +z) y "cola#2" (origen en la unión: el juego la mece)."""
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import bloque, palo
limpiar()
VERDE = material("verde", 0x3a5a3a)
VERDE2 = material("verde2", 0x4e7048)
CLARO = material("claro", 0x8aa070)
GARRA = material("garra", 0xd8d0b0)
OJO = material("ojo", 0xffe060, emision=5)
ESPINA = material("espina", 0xc070ff, emision=4)
MATS = [VERDE, VERDE2, CLARO, GARRA, OJO, ESPINA]
VE, V2, CL, GA, OJ, ES = range(len(MATS))
c = PiezaJ("cuerpo#1", MATS)
for k in range(3):                                  # tórax en tres segmentos
    c.cajaJ((0, 0, 0.9 - k * 0.7), (0.62 - k * 0.06, 0.55 - k * 0.04, 0.66), VE if k % 2 == 0 else V2)
    c.cajaJ((0, 0.32, 0.9 - k * 0.7), (0.08, 0.25, 0.08), ES)          # espina del lomo
    c.cajaJ((0, -0.22, 0.9 - k * 0.7), (0.5, 0.12, 0.6), CL)           # vientre claro
# cabeza triangular escalonada con ojos
c.cajaJ((0, 0.05, 1.55), (0.7, 0.42, 0.5), V2)
c.cajaJ((0, 0.02, 1.9), (0.45, 0.3, 0.35), VE)
c.cajaJ((0, -0.02, 2.12), (0.22, 0.2, 0.2), CL)
for s in (1, -1):
    c.cajaJ((s * 0.3, 0.15, 1.7), (0.12, 0.14, 0.18), OJ)
    # garras de mantis: brazo, antebrazo plegado y cuchilla dentada
    palo(c, (s * 0.3, -0.1, 1.3), (s * 0.55, -0.35, 1.95), 0.14, V2)
    palo(c, (s * 0.55, -0.35, 1.95), (s * 0.45, 0.0, 2.45), 0.12, GA)
    for k in range(3):
        c.cajaJ((s * 0.47, -0.08 + k * 0.1, 2.2 + k * 0.08), (0.05, 0.05, 0.1), GA)
    # patas finas colgando
    for k in range(3):
        palo(c, (s * 0.3, -0.2, 0.9 - k * 0.6), (s * 0.7, -0.75, 1.0 - k * 0.6), 0.07, V2)
c.crear()
t = PiezaJ("cola#2", MATS)
for k in range(3):
    t.cajaJ((0, 0, -0.35 - k * 0.55), (0.42 - k * 0.1, 0.38 - k * 0.08, 0.55), VE if k % 2 else V2)
    t.cajaJ((0, 0.24 - k * 0.04, -0.35 - k * 0.55), (0.06, 0.18, 0.06), ES)
bloque(t, (0, 0.1, -1.9), (0.06, 0.6, 0.4), ES, 0, -30)
ob = t.crear()
ob.location = J(0, 0, -0.8)
print("TRIS", triangulos())
