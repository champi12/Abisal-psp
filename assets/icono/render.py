"""renders the current model alone on a transparent background.
blender -b -P modelo.py -P render.py -- out.png W H yaw pitch dist [solo_pieza]"""
import bpy, sys, math
from mathutils import Vector
a = sys.argv[sys.argv.index('--') + 1:]
out, W, H, yaw, pitch, dist = a[0], int(a[1]), int(a[2]), float(a[3]), float(a[4]), float(a[5])
solo = a[6] if len(a) > 6 else None
esc = bpy.context.scene
esc.render.engine = 'BLENDER_EEVEE_NEXT' if 'BLENDER_EEVEE_NEXT' in [e.identifier for e in bpy.types.RenderSettings.bl_rna.properties['engine'].enum_items] else 'BLENDER_EEVEE'
esc.render.resolution_x, esc.render.resolution_y = W, H
esc.render.film_transparent = True
if esc.world is None:
    esc.world = bpy.data.worlds.new("w")
esc.world.use_nodes = True
bg = esc.world.node_tree.nodes["Background"]
bg.inputs[0].default_value = (0.1, 0.35, 0.45, 1); bg.inputs[1].default_value = 1.0
sol = bpy.data.lights.new("sol", 'SUN'); sol.energy = 3.2
so = bpy.data.objects.new("sol", sol); esc.collection.objects.link(so)
so.rotation_euler = (math.radians(30), math.radians(-20), math.radians(20))
obs = [o for o in esc.objects if o.type == 'MESH']
for o in obs:
    if solo and not o.name.startswith(solo):
        o.hide_render = True
obs = [o for o in obs if not o.hide_render]
bpy.context.view_layer.update()
pts = [o.matrix_world @ Vector(c) for o in obs for c in o.bound_box]
lo = Vector((min(p.x for p in pts), min(p.y for p in pts), min(p.z for p in pts)))
hi = Vector((max(p.x for p in pts), max(p.y for p in pts), max(p.z for p in pts)))
c = (lo + hi) / 2; r = (hi - lo).length / 2
cam = bpy.data.cameras.new("c"); cam.lens = 50
co = bpy.data.objects.new("c", cam); esc.collection.objects.link(co); esc.camera = co
y, p = math.radians(yaw), math.radians(pitch)
d = Vector((math.sin(y) * math.cos(p), -math.cos(y) * math.cos(p), math.sin(p)))
co.location = c + d * r * dist
co.rotation_euler = (c - co.location).to_track_quat('-Z', 'Y').to_euler()
esc.render.filepath = out
bpy.ops.render.render(write_still=True)
print("RENDER OK")
