import bpy, bmesh, math, sys
from mathutils import Vector
out = sys.argv[sys.argv.index('--')+1]
bpy.ops.wm.read_factory_settings(use_empty=True)
sc = bpy.context.scene
sc.render.engine = 'CYCLES'; sc.cycles.samples = 640; sc.cycles.use_denoising = True
sc.cycles.device = 'CPU'
sc.render.resolution_x = 2400; sc.render.resolution_y = 2400
sc.render.film_transparent = True
sc.render.image_settings.file_format = 'PNG'; sc.render.image_settings.color_mode = 'RGBA'
sc.render.filepath = out
sc.view_settings.view_transform = 'Filmic' if 'Filmic' in bpy.types.ColorManagedViewSettings.bl_rna.properties['view_transform'].enum_items.keys() else 'Standard'

def mat_rubber():
    m = bpy.data.materials.new('rubber'); m.use_nodes = True
    n = m.node_tree.nodes; l = m.node_tree.links
    b = n['Principled BSDF']; b.inputs['Base Color'].default_value = (0.012,0.012,0.014,1)
    b.inputs['Roughness'].default_value = 0.38
    for k in ('Specular IOR Level','Specular'):
        if k in b.inputs: b.inputs[k].default_value = 0.35
    tc = n.new('ShaderNodeTexCoord'); no = n.new('ShaderNodeTexNoise'); no.inputs['Scale'].default_value = 1800; no.inputs['Detail'].default_value = 12
    bu = n.new('ShaderNodeBump'); bu.inputs['Strength'].default_value = 0.22
    l.new(tc.outputs['Object'], no.inputs['Vector']); l.new(no.outputs['Fac'], bu.inputs['Height']); l.new(bu.outputs['Normal'], b.inputs['Normal'])
    return m
def mat_steel():
    m = bpy.data.materials.new('steel'); m.use_nodes = True
    n = m.node_tree.nodes; l = m.node_tree.links
    b = n['Principled BSDF']; b.inputs['Base Color'].default_value = (0.78,0.79,0.82,1)
    b.inputs['Metallic'].default_value = 1.0; b.inputs['Roughness'].default_value = 0.16
    tc = n.new('ShaderNodeTexCoord')
    w1 = n.new('ShaderNodeTexWave'); w2 = n.new('ShaderNodeTexWave')
    for w,rot in ((w1,0.0),(w2,1.0)):
        w.wave_type='BANDS'; w.bands_direction='DIAGONAL'; w.inputs['Scale'].default_value=90; w.inputs['Distortion'].default_value=0
    w2.bands_direction='DIAGONAL'
    mp = n.new('ShaderNodeMapping'); mp.inputs['Scale'].default_value=(1,-1,1)
    l.new(tc.outputs['Object'], w1.inputs['Vector']); l.new(tc.outputs['Object'], mp.inputs['Vector']); l.new(mp.outputs['Vector'], w2.inputs['Vector'])
    mx = n.new('ShaderNodeMath'); mx.operation='MULTIPLY'
    l.new(w1.outputs['Fac'], mx.inputs[0]); l.new(w2.outputs['Fac'], mx.inputs[1])
    bu = n.new('ShaderNodeBump'); bu.inputs['Strength'].default_value=0.5; bu.inputs['Distance'].default_value=0.01
    l.new(mx.outputs['Value'], bu.inputs['Height']); l.new(bu.outputs['Normal'], b.inputs['Normal'])
    return m
rub, ste = mat_rubber(), mat_steel()

def head(z0, z1, flip):
    me = bpy.data.meshes.new('h'); ob = bpy.data.objects.new('head', me); sc.collection.objects.link(ob)
    bm = bmesh.new()
    bmesh.ops.create_cone(bm, cap_ends=True, cap_tris=False, segments=6, radius1=1.0, radius2=0.9, depth=z1-z0, matrix=__import__('mathutils').Matrix.Translation((0,0,(z0+z1)/2)))
    bm.faces.ensure_lookup_table()
    top = max(bm.faces, key=lambda f: f.calc_center_median().z*(1 if not flip else -1)*(-1 if False else 1))
    # outer end face: the one facing away from the bar
    side = -1 if flip else 1
    cap = [f for f in bm.faces if len(f.verts)==6 and f.normal.z*side>0.9][0]
    r = bmesh.ops.inset_region(bm, faces=[cap], thickness=0.2, depth=0.0)
    inner = [f for f in bm.faces if len(f.verts)==6 and f.normal.z*side>0.9][0]
    bmesh.ops.translate(bm, verts=inner.verts, vec=(0,0,-0.045*side))
    bmesh.ops.inset_region(bm, faces=[inner], thickness=0.07, depth=0.0)
    in2 = [f for f in bm.faces if len(f.verts)==6 and f.normal.z*side>0.9 and abs(f.calc_center_median().z-inner.calc_center_median().z)<1e-4]
    in2 = [f for f in in2 if f is not inner] or [inner]
    bmesh.ops.translate(bm, verts=in2[0].verts, vec=(0,0,0.02*side))
    bm.to_mesh(me); bm.free()
    bv = ob.modifiers.new('bev','BEVEL'); bv.width=0.06; bv.segments=5; bv.limit_method='ANGLE'; bv.angle_limit=math.radians(25)
    ob.modifiers.new('sub','SUBSURF').levels=2
    for p in me.polygons: p.use_smooth=True
    ob.data.materials.append(rub)
    # number
    cu = bpy.data.curves.new('t','FONT'); cu.body='50'; cu.size=0.5; cu.extrude=0.022; cu.bevel_depth=0.004; cu.bevel_resolution=3; cu.align_x='CENTER'; cu.align_y='CENTER'
    t = bpy.data.objects.new('num', cu); sc.collection.objects.link(t)
    zz = (z1 if not flip else z0) - 0.03*side + 0.002*side
    t.location=(0,0,zz); 
    if flip: t.rotation_euler=(math.pi,0,math.pi/2)
    else: t.rotation_euler=(0,0,math.pi/2)
    t.data.materials.append(rub)
    return ob
L = 1.9
head(-L-0.0, -L+1.0, True); head(L-1.0, L+0.0, False)
# fix: heads occupy |z| in [0.9,1.9]
# handle
bpy.ops.mesh.primitive_cylinder_add(vertices=256, radius=0.17, depth=2*(L-1.0)+0.2, location=(0,0,0))
h = bpy.context.active_object; h.data.materials.append(ste)
for p in h.data.polygons: p.use_smooth=True
bv = h.modifiers.new('b','BEVEL'); bv.width=0.012; bv.segments=3
h.modifiers.new('s','SUBSURF').levels=1
# collars
for s in (-1,1):
    bpy.ops.mesh.primitive_cylinder_add(vertices=64, radius=0.26, depth=0.09, location=(0,0,s*(L-1.0+0.045)))
    c=bpy.context.active_object; c.data.materials.append(ste)
    for p in c.data.polygons: p.use_smooth=True
    c.modifiers.new('b','BEVEL').width=0.012
# whole: stand it upright (axis already Z), tilt slightly for dynamism
root = bpy.data.objects.new('root', None); sc.collection.objects.link(root)
for o in list(bpy.data.objects):
    if o is not root and o.parent is None: o.parent = root
root.rotation_euler = (math.radians(-12), math.radians(18), math.radians(0))
# camera
cam = bpy.data.objects.new('cam', bpy.data.cameras.new('cam')); sc.collection.objects.link(cam); sc.camera = cam
cam.data.lens = 70
cam.location = (5.8, -9.5, 6.2)
d = Vector((0,0,0)) - cam.location; cam.rotation_euler = d.to_track_quat('-Z','Y').to_euler()
cam.data.dof.use_dof=True; cam.data.dof.focus_object=root; cam.data.dof.aperture_fstop=14
def light(loc, e, size, col=(1,1,1)):
    ld = bpy.data.lights.new('l','AREA'); ld.energy=e; ld.size=size; ld.color=col
    o = bpy.data.objects.new('l', ld); sc.collection.objects.link(o); o.location=loc
    o.rotation_euler = (Vector((0,0,0))-Vector(loc)).to_track_quat('-Z','Y').to_euler()
light((6,-6,9), 1400, 6); light((-8,-3,3), 1600, 4, (0.7,0.85,1)); light((7,7,4), 2200, 3, (1,0.8,0.55)); light((-2,-9,-2), 500, 6); light((0,0,12), 900, 5)
w = bpy.data.worlds.new('w'); sc.world=w; w.use_nodes=True
bg = w.node_tree.nodes['Background']; bg.inputs['Color'].default_value=(0.12,0.12,0.14,1); bg.inputs['Strength'].default_value=1.6
bpy.ops.render.render(write_still=True)
