"""Miniatura del bestiario: renderiza solo algunas piezas del modelo actual (o todas).
Uso: blender -b -P modelo.py -P miniatura.py -- salida.png [piezas]   (piezas: "1,2" o vacío)"""
import bpy, sys, math
from mathutils import Vector
args = sys.argv[sys.argv.index('--') + 1:]
salida = args[0]
piezas = None
cadena = 0.0
viejo = None
m3g = None
for a in args[1:]:
    if a.startswith('m3g='):
        # an atlas creature: draw it from the game's own file (exact UVs into the atlas)
        m3g = a[4:]
        continue
    if a.startswith('atlas='):
        # the committed atlas description (the script just rewrote it, maybe packed differently)
        viejo = a[6:]
        continue
    if a.startswith('cadena='):
        # serpents: segment k is drawn k * paso behind the head, as the game does
        cadena = float(a[7:])
    elif a:
        piezas = [int(x) for x in a.split(',')]
esc = bpy.context.scene


def numero(ob):
    n = ob.name.split('.')[0]
    if '#' in n:
        try:
            return int(n.rsplit('#', 1)[1])
        except ValueError:
            return None
    return None


for ob in list(esc.objects):
    if ob.type == 'MESH' and piezas is not None and numero(ob) not in piezas:
        bpy.data.objects.remove(ob, do_unlink=True)
import json, os
if m3g:
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import m3g_leer
    for ob in list(esc.objects):
        bpy.data.objects.remove(ob, do_unlink=True)
    mat = bpy.data.materials.new("atlas")
    mat.use_nodes = True
    nt = mat.node_tree
    tx = nt.nodes.new("ShaderNodeTexImage")
    tx.image = bpy.data.images.load(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..",
                                                 "assets", "modelos", "atlas_criaturas.png"))
    tx.interpolation = 'Closest'
    bs = nt.nodes["Principled BSDF"]
    nt.links.new(tx.outputs["Color"], bs.inputs["Base Color"])
    bs.inputs["Roughness"].default_value = 0.85
    for pz in m3g_leer.leer(m3g):
        if piezas is not None and pz['id'] not in piezas:
            continue
        M = pz['matriz']
        vs = []
        for x, y, z in pz['pos']:
            gx = M[0] * x + M[1] * y + M[2] * z + M[3]
            gy = M[4] * x + M[5] * y + M[6] * z + M[7]
            gz = M[8] * x + M[9] * y + M[10] * z + M[11]
            vs.append((gx, -gz, gy))  # game Y-up -> Blender Z-up
        me = bpy.data.meshes.new(f"p#{pz['id']}")
        me.from_pydata(vs, [], pz['tris'])
        me.update()
        if pz['uv']:
            lay = me.uv_layers.new()
            for pol in me.polygons:
                for li in pol.loop_indices:
                    s_, t_ = pz['uv'][me.loops[li].vertex_index]
                    lay.data[li].uv = (s_, 1 - t_)
        me.materials.append(mat)
        ob = bpy.data.objects.new(f"p#{pz['id']}", me)
        esc.collection.objects.link(ob)
    viejo = None
if viejo and os.path.exists(viejo):
    # the faces are moved from where this run packed them to where the shipped atlas has them
    nombre = json.load(open(viejo))["modelo"]
    raiz = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "assets", "modelos", "atlas")
    nrects = json.load(open(os.path.join(raiz, nombre + ".json")))["rects"]
    orects = json.load(open(viejo))["rects"]
    clave = lambda r: (r["w"], r["h"], r["estilo"], r["c1"], r["c2"], r.get("cara"))
    libres = {}
    for r in orects:
        libres.setdefault(clave(r), []).append(r)
    mapa = []
    for r in nrects:
        lst = libres.get(clave(r))
        o = lst.pop(0) if lst else r
        mapa.append((r, o["x"] - r["x"], o["y"] - r["y"]))

    def buscar(x, y):
        for r, dx, dy in mapa:
            if r["x"] - 0.01 <= x <= r["x"] + r["w"] + 0.01 and r["y"] - 0.01 <= y <= r["y"] + r["h"] + 0.01:
                return dx, dy
        return None

    for ob in esc.objects:
        if ob.type != 'MESH' or not ob.data.uv_layers:
            continue
        uv = ob.data.uv_layers.active.data
        for pol in ob.data.polygons:
            us = [uv[li].uv.copy() for li in pol.loop_indices]
            cu = sum(u.x for u in us) / len(us) * 512
            cv = sum(u.y for u in us) / len(us) * 512
            d = buscar(cu, 512 - cv)
            flip = True
            if d is None:
                d = buscar(cu, cv)
                flip = False
            if d is None:
                continue
            for li in pol.loop_indices:
                uv[li].uv.x += d[0] / 512
                uv[li].uv.y += (-d[1] if flip else d[1]) / 512
if cadena:
    seg = sorted((o for o in esc.objects if o.type == 'MESH' and numero(o) is not None), key=numero)
    for k, o in enumerate(seg):
        o.location.y += cadena * k
esc.render.engine = 'CYCLES'
esc.cycles.device = 'CPU'
esc.cycles.samples = 12
esc.cycles.use_denoising = False
esc.render.resolution_x, esc.render.resolution_y = 192, 144
esc.render.film_transparent = False
if esc.world is None:
    esc.world = bpy.data.worlds.new("mundo")
esc.world.use_nodes = True
bg = esc.world.node_tree.nodes["Background"]
# the bestiary panel's own colour, so the picture sits in it without a frame
bg.inputs[0].default_value = (0.004, 0.017, 0.03, 1)
bg.inputs[1].default_value = 1.0
for nombre, energia, rot in (("sol", 3.5, (40, 10, 30)), ("relleno", 1.8, (-120, -20, 200)), ("cielo", 1.2, (0, 0, 0))):
    l = bpy.data.lights.new(nombre, 'SUN')
    l.energy = energia
    l.use_shadow = False
    o = bpy.data.objects.new(nombre, l)
    esc.collection.objects.link(o)
    o.rotation_euler = tuple(math.radians(a) for a in rot)
cam = bpy.data.cameras.new("cam")
cam.lens = 50
co = bpy.data.objects.new("cam", cam)
esc.collection.objects.link(co)
esc.camera = co
bpy.context.view_layer.update()
pts = [ob.matrix_world @ Vector(c) for ob in esc.objects if ob.type == 'MESH' for c in ob.bound_box]
lo = Vector((min(p.x for p in pts), min(p.y for p in pts), min(p.z for p in pts)))
hi = Vector((max(p.x for p in pts), max(p.y for p in pts), max(p.z for p in pts)))
centro = (lo + hi) / 2
radio = max((hi - lo).length / 2, 0.05)
cam.clip_end = radio * 20
pos = centro + Vector((1.0, -1.05, 0.5)).normalized() * radio * 2.6
co.location = pos
co.rotation_euler = (centro - pos).to_track_quat('-Z', 'Y').to_euler()
esc.render.filepath = salida
bpy.ops.render.render(write_still=True)
print("MINIATURA OK", salida)
