"""Raya pálida de la llanura en estilo bloque (~1,4 m): disco en rombo escalonado, lomo gris
arena con manchas oscuras y anillos claros, vientre blanco, ojos saltones, espiráculos y una
cola de látigo con púa. Textura pixel art Texturas.piedra().
Piezas: "ala_der#1", "ala_izq#2" (giran en x = +-0,32) y "cuerpo#3"."""
import sys, os
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
from abisal_deco import bloque, palo
limpiar()
ARENA = material("arena", 0xa8a294)
ARENA2 = material("arena2", 0x8a8478)
MANCHA = material("mancha", 0x5a564e)
ANILLO = material("anillo", 0xd8d2c0)
VIENTRE = material("vientre", 0xe8ecea)
OJO = material("ojo", 0x2a2620)
BRILLO = material("brillo", 0xf0e8c0, emision=2)
PUA = material("pua", 0x3a3630)
MATS = [ARENA, ARENA2, MANCHA, ANILLO, VIENTRE, OJO, BRILLO, PUA]
AR, A2, MN, AN, VI, OJ, BR, PU = range(len(MATS))

c = PiezaJ("cuerpo#3", MATS)
# el disco central: tres tramos escalonados que forman el rombo
c.cajaJ((0, 0, 0.05), (0.62, 0.12, 0.6), AR)
c.cajaJ((0, 0, 0.42), (0.36, 0.1, 0.18), A2)
c.cajaJ((0, 0, 0.56), (0.16, 0.08, 0.1), AR)
c.cajaJ((0, 0, -0.32), (0.4, 0.1, 0.18), A2)
c.cajaJ((0, -0.065, 0.08), (0.58, 0.01, 0.7), VI)              # vientre blanco
c.cajaJ((0, 0.065, 0.0), (0.12, 0.02, 0.5), A2)                # lomo marcado
for s in (1, -1):
    c.cajaJ((s * 0.1, 0.09, 0.36), (0.07, 0.06, 0.07), AR)     # ojos saltones
    c.cajaJ((s * 0.1, 0.12, 0.37), (0.04, 0.02, 0.04), OJ)
    c.cajaJ((s * 0.11, 0.13, 0.38), (0.015, 0.008, 0.015), BR)
    c.cajaJ((s * 0.12, 0.07, 0.24), (0.04, 0.012, 0.03), MN)   # espiráculos
    c.cajaJ((s * 0.2, 0.062, -0.05), (0.08, 0.008, 0.08), MN)  # manchas
    c.cajaJ((s * 0.16, 0.062, 0.16), (0.05, 0.008, 0.05), AN)
# cola de látigo con púa
palo(c, (0, 0, -0.4), (0, 0.02, -0.85), 0.05, A2)
palo(c, (0, 0.02, -0.85), (0, 0.05, -1.3), 0.03, AR)
bloque(c, (0, 0.05, -0.72), (0.015, 0.03, 0.14), PU, 0, -10)
c.cajaJ((0, 0.02, -0.55), (0.1, 0.01, 0.06), A2)               # aletas pélvicas
c.crear()

for nombre, s in (("ala_der#1", 1), ("ala_izq#2", -1)):
    a = PiezaJ(nombre, MATS)
    # el ala: escalones que se afinan hacia la punta
    a.cajaJ((s * 0.42, 0, 0.05), (0.22, 0.08, 0.56), AR)
    a.cajaJ((s * 0.58, 0, 0.02), (0.14, 0.06, 0.38), A2)
    a.cajaJ((s * 0.7, 0, -0.02), (0.12, 0.04, 0.2), AR)
    a.cajaJ((s * 0.5, -0.045, 0.04), (0.42, 0.01, 0.48), VI)
    a.cajaJ((s * 0.46, 0.044, 0.12), (0.07, 0.008, 0.07), MN)
    a.cajaJ((s * 0.58, 0.034, -0.08), (0.06, 0.008, 0.06), MN)
    a.cajaJ((s * 0.5, 0.044, -0.06), (0.05, 0.008, 0.05), AN)
    a.cajaJ((s * 0.66, 0.024, 0.06), (0.04, 0.008, 0.04), AN)
    a.crear()
print("TRIS", triangulos())
