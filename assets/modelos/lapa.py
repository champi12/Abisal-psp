"""Lapa de arena en estilo bloque (~0,5 m; la llanura exterior): pez plano que vive enterrado,
con el lomo del color de la arena, dos ojos en lo alto, un disco de ventosa con anillos de
dientes en la panza y una cola corta. Salta y se pega al traje. Textura Texturas.piedra().
Pieza: "lapa#1" (mira hacia +z; la ventosa hacia -y)."""
import sys, os, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import bloque, palo
limpiar()
ARENA = material("arena", 0xb4a888)
ARENA2 = material("arena2", 0x8c8268)
MOTA = material("mota", 0x5a5244)
DISCO = material("disco", 0xc06070)
DIENTE = material("diente", 0xf4f0e0)
OJO = material("ojo", 0xffe040, emision=3)
PUPILA = material("pupila", 0x100c08)
MATS = [ARENA, ARENA2, MOTA, DISCO, DIENTE, OJO, PUPILA]
AR, A2, MO, DI, DE, OJ, PU = range(len(MATS))
p = PiezaJ("lapa#1", MATS)
p.cajaJ((0, 0, 0.02), (0.3, 0.08, 0.34), AR)                   # cuerpo plano
p.cajaJ((0, 0.01, 0.2), (0.22, 0.07, 0.08), A2)                # cabeza
p.cajaJ((0, 0, -0.2), (0.16, 0.06, 0.12), A2)
for s in (1, -1):
    p.cajaJ((s * 0.17, 0, 0.0), (0.06, 0.03, 0.22), A2)       # bordes como faldones
    p.cajaJ((s * 0.06, 0.06, 0.18), (0.05, 0.04, 0.05), OJ)   # ojos en lo alto
    p.cajaJ((s * 0.06, 0.08, 0.19), (0.025, 0.015, 0.025), PU)
    p.cajaJ((s * 0.08, 0.042, -0.05), (0.04, 0.006, 0.04), MO)
p.cajaJ((0, 0.042, 0.06), (0.05, 0.006, 0.05), MO)
# la ventosa: un disco rojo con dos anillos de dientes
p.cajaJ((0, -0.045, 0.04), (0.2, 0.01, 0.2), DI)
for k in range(8):
    a = k * math.tau / 8
    p.cajaJ((math.cos(a) * 0.08, -0.055, 0.04 + math.sin(a) * 0.08), (0.015, 0.02, 0.015), DE)
for k in range(4):
    a = k * math.tau / 4 + 0.4
    p.cajaJ((math.cos(a) * 0.035, -0.055, 0.04 + math.sin(a) * 0.035), (0.012, 0.016, 0.012), DE)
# cola corta en abanico
bloque(p, (0, 0, -0.32), (0.16, 0.012, 0.1), A2, 0, 0, 0)
p.crear()
print("TRIS", triangulos())
