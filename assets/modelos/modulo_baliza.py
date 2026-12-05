"""Módulo de baliza en estilo bloque (~0,45 m): la pieza que el buzo saca del Contenedor 7.
Carcasa naranja de rescate con asa, antena plegada y luz de estado.
Pieza: "modulo#1" (centrada en el origen, el asa hacia +y). Textura Texturas.piedra()."""
import sys, os, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
limpiar()
NARANJA = material("naranja", 0xe86a18)
GRIS = material("gris", 0x50565c)
NEGRO = material("negro", 0x181818)
BLANCO = material("blanco", 0xe8e4d8)
LUZ = material("luz", 0x40ff60, emision=3)
MATS = [NARANJA, GRIS, NEGRO, BLANCO, LUZ]
NA, GR, NE, BL, LU = range(len(MATS))
p = PiezaJ("modulo#1", MATS)
p.cajaJ((0, 0, 0), (0.34, 0.22, 0.26), NA)              # carcasa
p.cajaJ((0, 0, 0), (0.36, 0.06, 0.28), GR)              # junta central
p.cajaJ((0, -0.12, 0), (0.30, 0.03, 0.22), NE)          # base de goma
for s in (1, -1):
    p.cajaJ((s * 0.11, 0.15, 0), (0.03, 0.08, 0.03), GR)  # patas del asa
p.cajaJ((0, 0.19, 0), (0.25, 0.03, 0.035), GR)          # asa
p.cajaJ((0.0, 0.06, 0.135), (0.22, 0.05, 0.01), BL)     # franja reflectante
p.cajaJ((-0.12, 0.12, -0.08), (0.03, 0.03, 0.03), LU)   # luz de estado
p.cajaJ((0.12, 0.125, -0.08), (0.04, 0.03, 0.04), NE)   # base de antena
p.cajaJ((0.12, 0.145, 0.0), (0.015, 0.015, 0.17), GR)   # antena plegada
p.cajaJ((0.13, 0.0, 0.14), (0.05, 0.05, 0.01), NE)     # conector
p.crear()
