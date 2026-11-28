"""Segador abisal en estilo bloque (enemigo mediano de las zonas profundas, ~6 m): cuerpo
largo y acorazado, cabeza ancha con mandíbula de colmillos, cuatro ojos que brillan,
aletas como cuchillas y líneas laterales luminosas. El detalle lo pone la textura pixel art
Texturas.piedra() que el juego proyecta encima.
Piezas: "cuerpo#1" (mira hacia +z, origen en el centro) y "cola#2" (su origen es la unión
con el cuerpo: el juego la mece)."""
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import bloque, palo
limpiar()
PIEL = material("piel", 0x2a2f3a)
PIEL2 = material("piel2", 0x363c4a)
PLACA = material("placa", 0x4a5262)
VIENTRE = material("vientre", 0x6a6070)
HUESO = material("colmillo", 0xe8e0d0)
BOCA = material("boca", 0x140a10)
OJO = material("ojo", 0xff5030, emision=5)
LINEA = material("linea", 0x40d0ff, emision=4)
MATS = [PIEL, PIEL2, PLACA, VIENTRE, HUESO, BOCA, OJO, LINEA]
PI, P2, PL, VI, HU, BO, OJ, LI = range(len(MATS))

c = PiezaJ("cuerpo#1", MATS)
# tronco: tres tramos que se estrechan hacia atrás (z de -2,4 a 1,6)
c.cajaJ((0, 0, 0.4), (1.3, 1.2, 2.2), PI)
c.cajaJ((0, -0.05, -1.4), (1.05, 0.95, 1.6), P2)
c.cajaJ((0, -0.42, 0.2), (1.1, 0.25, 3.2), VI)                 # vientre claro
for k in range(4):                                             # placas del lomo
    c.cajaJ((0, 0.66, 1.2 - k * 0.8), (0.9 - k * 0.1, 0.16, 0.6), PL)
    c.cajaJ((0, 0.82, 1.2 - k * 0.8), (0.12, 0.2 - k * 0.02, 0.4), PL)
# cabeza ancha y aplanada, mandíbula abierta con colmillos
c.cajaJ((0, 0.12, 2.15), (1.55, 0.8, 1.3), P2)
c.cajaJ((0, 0.48, 2.3), (1.3, 0.2, 1.1), PL)                   # coraza de la cabeza
c.cajaJ((0, -0.42, 2.25), (1.4, 0.32, 1.2), PI)                # mandíbula
c.cajaJ((0, -0.18, 2.6), (1.2, 0.2, 0.5), BO)                  # la boca
for s in (1, -1):
    for k in range(3):
        c.cajaJ((s * (0.15 + k * 0.2), -0.12, 2.78), (0.07, 0.24, 0.07), HU)   # colmillos de arriba
        c.cajaJ((s * (0.25 + k * 0.18), -0.3, 2.72), (0.06, 0.2, 0.06), HU)    # de abajo
    for k in range(2):                                          # cuatro ojos rojos
        c.cajaJ((s * 0.79, 0.25 - k * 0.22, 2.35 - k * 0.3), (0.04, 0.14, 0.18), OJ)
    # línea lateral luminosa a lo largo del cuerpo
    for k in range(5):
        c.cajaJ((s * 0.66, 0.05, 1.3 - k * 0.65), (0.03, 0.08, 0.4), LI)
    # aletas pectorales como cuchillas y las de atrás
    bloque(c, (s * 1.25, -0.25, 0.9), (1.4, 0.08, 0.7), PL, 0, 0, s * -18)
    bloque(c, (s * 0.95, -0.2, -1.5), (0.9, 0.07, 0.5), PL, 0, 0, s * -14)
# aleta dorsal alta, inclinada hacia atrás
bloque(c, (0, 1.2, -0.1), (0.1, 1.1, 0.9), PL, 0, -25)
c.crear()

t = PiezaJ("cola#2", MATS)
t.cajaJ((0, 0, -0.55), (0.75, 0.7, 1.2), P2)
t.cajaJ((0, 0, -1.4), (0.5, 0.45, 0.8), PI)
for s in (1, -1):
    t.cajaJ((s * 0.38, 0.05, -0.6), (0.03, 0.07, 0.6), LI)
# aleta caudal en media luna, de bloques
bloque(t, (0, 0.55, -2.05), (0.08, 1.2, 0.5), PL, 0, -35)
bloque(t, (0, -0.45, -2.0), (0.08, 0.9, 0.45), PL, 0, 30)
ob = t.crear()
ob.location = J(0, 0, -2.2)
print("TRIS", triangulos())
