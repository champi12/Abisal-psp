"""El Albatros: la nave de rescate que nunca llegó, partida en la plataforma exterior. Casco
de ~36 m hueco con PARED GRUESA, una brecha en el centro por la que se entra, puente sobre
la proa, mástil y planchas sueltas alrededor."""
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import PiezaB   # block style: round primitives become boxes
import random
limpiar()
CASCO = [material("casco1", 0x6b7073), material("casco2", 0x5f6467), material("oxido", 0x8c4a28), material("oxido2", 0x7a4426)]
DENTRO = material("dentro", 0x2e3234)
BORDE = material("borde", 0x8a8f92)
PUENTE = material("puente", 0x5f6669)
CUBIERTA = material("cubierta", 0x9aa0a2)
CRISTAL = material("cristal", 0x2a4a56)
NARANJA = material("caja_negra", 0xff7a1e)
LUZ = material("luz_caja", 0xff3020, emision=5)
PANTALLA = material("pantalla", 0x2a8a90, emision=2)
MATS = CASCO + [DENTRO, BORDE, PUENTE, CUBIERTA, CRISTAL, NARANJA, LUZ, PANTALLA]
p = PiezaB("pecio#1", MATS)
AN, PER = 19, 8      # an octagonal hull: block style, like the Remora
rnd = random.Random(7)
def radio(k):
    r = 3.7 - abs(k - 9) * 0.12
    return r * 0.7 if (k < 2 or k > 16) else r
ri = [[0] * (PER + 1) for _ in range(AN)]
interior, exterior = [], []
for k in range(AN):
    z = -18 + k * 2
    fi, fo = [], []
    for j in range(PER + 1):
        a = 2 * math.pi * (j + 0.5) / PER
        dz = rnd.uniform(-0.15, 0.15)
        r = radio(k)
        fo.append((math.cos(a) * r, math.sin(a) * r * 0.92, z + dz))
        fi.append((math.cos(a) * (r - 0.35), math.sin(a) * (r - 0.35) * 0.92, z + dz))
    interior.append(fi)
    exterior.append(fo)
hay = lambda k: not (8 <= k <= 10)
tono = lambda k, j: (k * 3 + j * 5) % 4
cascara(p, interior, exterior, lambda k, j: hay(k) and hay(k + 1), 4, tono, 5)
# tapas de proa y popa
for k, sentido in ((0, -1), (AN - 1, 1)):
    fila = exterior[k][:PER]
    vs = [p.bm.verts.new(J(*q)) for q in (fila if sentido > 0 else list(reversed(fila)))]
    p.bm.faces.new(vs).material_index = 0
# cuadernas rotas asomando en la brecha
for k in (7, 11):
    for j in range(PER):
        a = 2 * math.pi * (j + 0.5) / PER
        z = -18 + k * 2 + (1.2 if k == 7 else -1.2)
        p.cajaJ((math.cos(a) * 3.2, math.sin(a) * 2.9, z), (0.25, 0.25, 1.6 + rnd.random()), 5)
# puente de mando sobre la proa: una caseta HUECA en la que se entra por la puerta de atrás
# (con la escala 1,5 del juego mide 6 x 4,5 x 6,6 m por fuera). Dentro, la consola y la caja
# negra naranja. Las paredes son cajas finas; el juego tiene sus choques en Partida (PUENTE_*).
PX0, PX1, PY0, PY1, PZ0, PZ1 = -2.0, 2.0, 2.5, 5.5, 7.5, 11.9
G = 0.18                                                      # grosor de pared
p.cajaJ((0, PY0 + 0.05, (PZ0 + PZ1) / 2), (PX1 - PX0, 0.1, PZ1 - PZ0), 7)          # suelo
p.cajaJ((0, PY1 - G / 2, (PZ0 + PZ1) / 2), (PX1 - PX0 + 0.3, G, PZ1 - PZ0 + 0.3), 6)  # techo
for sx in (PX0 + G / 2, PX1 - G / 2):                                               # costados
    p.cajaJ((sx, (PY0 + PY1) / 2, (PZ0 + PZ1) / 2), (G, PY1 - PY0, PZ1 - PZ0), 6)
# frente con tres ventanas (marcos alrededor de los huecos)
p.cajaJ((0, PY0 + 0.6, PZ1 - G / 2), (PX1 - PX0, 1.2, G), 6)
p.cajaJ((0, PY1 - 0.45, PZ1 - G / 2), (PX1 - PX0, 0.9, G), 6)
for x in (-1.6, -0.55, 0.55, 1.6):
    p.cajaJ((x, PY0 + 1.65, PZ1 - G / 2), (0.25, 0.9, G), 6)
for x in (-1.08, 0.0, 1.08):
    p.cajaJ((x, PY0 + 1.65, PZ1 - G * 0.3), (0.8, 0.85, 0.04), 8)                   # cristal roto
# pared de atrás con la puerta abierta (1,6 de ancho y 2,3 de alto)
for sx in ((PX0 + -0.8) / 2, (PX1 + 0.8) / 2):
    p.cajaJ((sx, (PY0 + PY1) / 2, PZ0 + G / 2), (abs(PX0) - 0.8, PY1 - PY0, G), 6)
p.cajaJ((0, (PY0 + 2.3 + PY1) / 2, PZ0 + G / 2), (1.6, PY1 - PY0 - 2.3, G), 6)
p.cajaJ((0, PY0 + 2.35, PZ0 - 0.05), (1.8, 0.12, 0.12), 5)                         # dintel
# dentro: la consola bajo las ventanas, con pantallas apagadas, y la caja negra encima
p.cajaJ((0, PY0 + 0.5, PZ1 - 0.6), (3.2, 1.0, 0.8), 4)
for x in (-1.0, 0.0, 1.0):
    p.cajaJ((x, PY0 + 1.02, PZ1 - 0.75), (0.6, 0.04, 0.4), 10)
p.cajaJ((0.9, PY0 + 1.2, PZ1 - 0.55), (0.55, 0.35, 0.45), 9)                        # la caja negra
p.cajaJ((0.9, PY0 + 1.2, PZ1 - 0.55), (0.6, 0.06, 0.5), 5)                          # sus franjas
p.cajaJ((0.9, PY0 + 1.42, PZ1 - 0.55), (0.08, 0.08, 0.08), 10)
p.cajaJ((-0.6, PY0 + 0.6, PZ0 + 1.2), (0.5, 1.2, 0.5), 5)                           # silla volcada
# mástil sobre el techo
p.tubo([(0.9, PY1, 9.7, 0.08), (0.9, PY1 + 2.7, 9.7, 0.06)], 5, 2, True)
p.cajaJ((0.9, PY1 + 2.1, 9.7), (1.2, 0.08, 0.08), 2)
# hélice partida en la popa y planchas sueltas en el fondo
p.cuad((-2.6, 1.2, -17.5), (2.6, 1.2, -17.5), (1.6, 2.6, -21), (-1.6, 2.6, -21), 1, doble=True)
for i in range(8):
    a = math.radians(40 + i * 47)
    k0 = p.marca()
    p.cajaJ((math.cos(a) * (9 + i), 0.3, math.sin(a) * (9 + i * 1.3)), (1.4 + (i % 3) * 0.6, 0.12, 0.9), i % 4)
    p.girar(k0, (math.cos(a) * (9 + i), 0.3, math.sin(a) * (9 + i * 1.3)), i * 9 - 20, i * 23)
p.crear()
print("TRIS", triangulos())
