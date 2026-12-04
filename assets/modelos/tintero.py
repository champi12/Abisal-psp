"""Tintero en estilo bloque (la molestia de los bajíos, ~0,8 m): un cefalópodo alienígena,
manto largo y translúcido con franjas que brillan, tres ojos (dos grandes y uno en la frente),
una corona de púas blandas y aletas como velos. Acecha, se acerca cuando no lo miras y te
lanza tinta a la cara. Textura pixel art Texturas.piedra().
Piezas: "tintero#1" (cuerpo, la cabeza mira hacia +z) y "tentaculos#2" (su origen es la
base de los brazos, en la cabeza: el juego los abre y los cierra al nadar a impulsos)."""
import sys, os, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import bloque, palo
limpiar()
MANTO = material("manto", 0xb05aa0)
MANTO2 = material("manto2", 0x7a3a88)
CLARO = material("claro", 0xf0b8e0)
OJO = material("ojo", 0x0a0a14)
IRIS = material("iris", 0x40ffd0, emision=4)
LUZ = material("luz", 0x60e8ff, emision=4)
TINTA = material("tinta", 0x1a1030)
MATS = [MANTO, MANTO2, CLARO, OJO, IRIS, LUZ, TINTA]
MA, M2, CL, OJ, IR, LU, TI = range(len(MATS))

p = PiezaJ("tintero#1", MATS)
# manto: tres tramos que se afinan hacia atrás, terminado en punta de flecha
p.cajaJ((0, 0, -0.05), (0.26, 0.24, 0.34), MA)
p.cajaJ((0, 0.01, -0.32), (0.2, 0.19, 0.24), M2)
p.cajaJ((0, 0.02, -0.52), (0.12, 0.12, 0.18), MA)
p.cajaJ((0, 0.02, -0.66), (0.05, 0.06, 0.1), M2)
p.cajaJ((0, -0.12, -0.15), (0.2, 0.02, 0.5), CL)               # vientre claro
# franjas luminosas en el lomo y los costados
for k in range(4):
    p.cajaJ((0, 0.125, 0.05 - k * 0.16), (0.04, 0.012, 0.08), LU)
for s in (1, -1):
    for k in range(3):
        p.cajaJ((s * 0.132 - s * k * 0.015, 0.03, -0.02 - k * 0.2), (0.01, 0.03, 0.07), LU)
    # aletas como velos a lo largo del manto
    bloque(p, (s * 0.2, 0, -0.42), (0.18, 0.015, 0.34), M2, 0, 0, s * -10)
    bloque(p, (s * 0.15, 0, -0.18), (0.1, 0.012, 0.18), MA, 0, 0, s * -6)
# cabeza ancha con tres ojos
p.cajaJ((0, 0, 0.17), (0.24, 0.2, 0.12), CL)
for s in (1, -1):
    p.cajaJ((s * 0.125, 0.04, 0.17), (0.02, 0.1, 0.1), OJ)        # ojos grandes
    p.cajaJ((s * 0.137, 0.05, 0.18), (0.008, 0.045, 0.045), IR)   # iris brillante
p.cajaJ((0, 0.105, 0.19), (0.06, 0.02, 0.05), OJ)                 # el ojo de la frente
p.cajaJ((0, 0.115, 0.2), (0.03, 0.008, 0.025), IR)
# corona de púas blandas detrás de la cabeza
for k in range(6):
    a = k * math.tau / 6 + 0.3
    x, y = math.cos(a) * 0.12, math.sin(a) * 0.11
    palo(p, (x, y, 0.1), (x * 1.6, y * 1.6, 0.02), 0.025, M2)
p.cajaJ((0, -0.09, 0.14), (0.06, 0.05, 0.06), TI)               # sifón de tinta
p.crear()

t = PiezaJ("tentaculos#2", MATS)
# ocho brazos de dos tramos (más largos los dos de caza), en coordenadas de su base (z = 0.22)
for k in range(8):
    a = k * math.tau / 8
    largo = 0.42 if k in (1, 5) else 0.3
    x, y = math.cos(a) * 0.07, math.sin(a) * 0.065
    m = (x * 1.8, y * 1.8, largo * 0.55)
    palo(t, (x, y, 0), m, 0.04, MA if k % 2 else M2)
    fin = (x * 2.3, y * 2.3, largo)
    palo(t, m, fin, 0.028, CL if k in (1, 5) else MA)
    if k in (1, 5):
        t.cajaJ(fin, (0.05, 0.05, 0.05), LU)                    # mazas luminosas
ob = t.crear()
ob.location = J(0, 0, 0.22)
print("TRIS", triangulos())
