"""Baliza superficial en estilo bloque (~2,4 m): la baliza de rescate del Acto I ya lanzada.
Flotador naranja con franja reflectante, mástil, antena y dos luces que parpadean.
Piezas: "boya#1" (flotador y mástil; la línea de flotación en y = 0), "roja#2" y "azul#3"
(las luces de la antena, se alternan). Textura Texturas.piedra()."""
import sys, os, math
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tools", "blender"))
from abisal_bm import *
limpiar()
NARANJA = material("naranja", 0xf07018)
BLANCO = material("blanco", 0xeeeae0)
GRIS = material("gris", 0x5a6066)
NEGRO = material("negro", 0x1c1c1c)
ROJA = material("roja", 0xff3020, emision=4)
AZUL = material("azul", 0x30a0ff, emision=4)
MATS = [NARANJA, BLANCO, GRIS, NEGRO, ROJA, AZUL]
NA, BL, GR, NE, RO, AZ = range(len(MATS))
p = PiezaJ("boya#1", MATS)
# flotador: un octógono de cajas, más ancho en la línea de flotación
p.cajaJ((0, 0.05, 0), (1.3, 0.52, 1.3), NA)
p.cajaJ((0, 0.05, 0), (1.3, 0.52, 1.3), NA, rot=(0, 0, 45))
p.cajaJ((0, 0.12, 0), (1.34, 0.1, 1.34), BL)            # franja reflectante
p.cajaJ((0, 0.12, 0), (1.34, 0.1, 1.34), BL, rot=(0, 0, 45))
p.cajaJ((0, -0.35, 0), (0.7, 0.4, 0.7), NE)             # quilla de lastre
p.cajaJ((0, -0.75, 0), (0.25, 0.5, 0.25), GR)
p.cajaJ((0, 0.36, 0), (0.8, 0.12, 0.8), GR)             # cubierta
# mástil y caja de electrónica
p.cajaJ((0, 0.6, 0), (0.36, 0.36, 0.36), BL)
p.cajaJ((0, 0.6, 0.185), (0.2, 0.12, 0.01), NE)
p.cajaJ((0, 1.25, 0), (0.08, 1.0, 0.08), GR)
p.cajaJ((0, 1.78, 0), (0.22, 0.06, 0.22), GR)
p.cajaJ((0, 2.0, 0), (0.03, 0.4, 0.03), NE)             # antena
p.crear()
r = PiezaJ("roja#2", MATS)
r.cajaJ((0.12, 1.86, 0), (0.22, 0.22, 0.22), RO)
r.crear()
z = PiezaJ("azul#3", MATS)
z.cajaJ((-0.12, 1.86, 0), (0.22, 0.22, 0.22), AZ)
z.cajaJ((0, 2.24, 0), (0.12, 0.12, 0.12), AZ)
z.crear()
