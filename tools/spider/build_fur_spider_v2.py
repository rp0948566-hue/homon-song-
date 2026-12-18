import bpy, math

# ---------- clean ----------
for o in list(bpy.data.objects):
    bpy.data.objects.remove(o, do_unlink=True)
for blk in (bpy.data.meshes, bpy.data.curves, bpy.data.materials, bpy.data.particles):
    for b in list(blk):
        if b.users == 0:
            blk.remove(b)


# v2: cute chubby warm-lilac spider
LO = (0.13, 0.05, 0.2)   # fur root
HI = (0.46, 0.22, 0.56)   # fur tip (warm lilac-pink)

def mat(name, c, rough=0.6, **k):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*c, 1)
    b.inputs["Roughness"].default_value = rough
    for kk, v in k.items():
        b.inputs[kk].default_value = v
    return m

fm = bpy.data.materials.new("fur")
fm.use_nodes = True
nt = fm.node_tree
nt.nodes.clear()
out = nt.nodes.new("ShaderNodeOutputMaterial")
h = nt.nodes.new("ShaderNodeBsdfHairPrincipled")
h.parametrization = "COLOR"
h.inputs["Roughness"].default_value = 0.3
h.inputs["Radial Roughness"].default_value = 0.5
h.inputs["Coat"].default_value = 0.0
hi = nt.nodes.new("ShaderNodeHairInfo")
cr = nt.nodes.new("ShaderNodeValToRGB")
cr.color_ramp.elements[0].color = (*LO, 1)
cr.color_ramp.elements[1].color = (*HI, 1)
nt.links.new(hi.outputs["Intercept"], cr.inputs[0])
nt.links.new(cr.outputs[0], h.inputs["Color"])
nt.links.new(h.outputs[0], out.inputs[0])

skin_m = mat("skin", (0.3, 0.13, 0.38), 0.9)

def fur_on(obj, count, length, radius_scale=0.003, child=40, vgroup=None):
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    obj.data.materials.append(skin_m)
    obj.data.materials.append(fm)
    bpy.ops.object.particle_system_add()
    ps = obj.particle_systems[-1].settings
    ps.type = "HAIR"
    ps.count = count
    ps.hair_length = length
    ps.child_type = "INTERPOLATED"
    ps.rendered_child_count = child
    ps.child_parting_factor = 0
    ps.hair_step = 5
    ps.child_length = 0.9
    ps.child_radius = 0.03
    ps.child_roundness = 0.6
    ps.clump_factor = 0
    ps.kink = "NO"
    ps.root_radius = 0.5
    ps.tip_radius = 0.05
    ps.radius_scale = radius_scale
    ps.roughness_1 = 0.1
    ps.roughness_2 = 0.06
    ps.use_advanced_hair = True
    ps.display_step = 3
    ps.render_step = 3
    ps.material = 2
    if vgroup:
        obj.particle_systems[-1].vertex_group_length = vgroup
        obj.particle_systems[-1].vertex_group_density = vgroup
    obj.select_set(False)

def sphere(name, loc, scale, seg=96):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=seg, ring_count=seg // 2 + 8, location=loc)
    o = bpy.context.object
    o.name = name
    o.scale = scale
    bpy.ops.object.shade_smooth()
    return o

def face_clear(o, centres, r_in=0.14, r_out=0.4, wmin=0.05):
    """short fur around eyes/cheeks/mouth so features read."""
    vg = o.vertex_groups.new(name="len")
    for v in o.data.vertices:
        p = o.matrix_world @ v.co
        w = 1.0
        for c in centres:
            d = ((p.x - c[0]) ** 2 + (p.y - c[1]) ** 2 + (p.z - c[2]) ** 2) ** 0.5
            if d < r_out:
                w = min(w, max(wmin, (d - r_in) / (r_out - r_in)))
        vg.add([v.index], w, "REPLACE")

# ---------- body: chubby, head merged into big round abdomen ----------
abd = sphere("abdomen", (0, 0.4, 0.62), (0.82, 0.86, 0.8))
head = sphere("head", (0, -0.5, 0.15), (0.7, 0.6, 0.62))
EX = 0.28
cheek_pos = [(-0.5, -0.82, -0.08), (0.5, -0.82, -0.08)]
face_clear(head, [(-EX, -1.0, 0.28), (EX, -1.0, 0.28), (0, -1.05, -0.12)] + cheek_pos)
fur_on(abd, 60000, 0.22, 0.0035)
fur_on(head, 50000, 0.17, 0.003, vgroup="len")

# rose hourglass mark on back
m_red = mat("mark", (0.95, 0.2, 0.38), 0.25)
bpy.ops.mesh.primitive_uv_sphere_add(segments=48, ring_count=32, location=(0, 0.42, 1.38))
mk = bpy.context.object
mk.scale = (0.14, 0.22, 0.04)
bpy.ops.object.shade_smooth()
mk.data.materials.append(m_red)

# ---------- eyes: huge, glossy, two highlights ----------
m_w = mat("eyew", (0.98, 0.97, 0.98), 0.1)
m_i = mat("iris", (0.28, 0.1, 0.35), 0.15)
m_p = mat("pup", (0.01, 0.0, 0.02), 0.02)
m_h = mat("hl", (1, 1, 1), 0.0, **{"Emission Color": (1, 1, 1, 1), "Emission Strength": 6})
for s in (-1, 1):
    x = s * EX
    def sph(r, loc, sc, m, seg=64):
        bpy.ops.mesh.primitive_uv_sphere_add(radius=r, location=loc, segments=seg, ring_count=seg // 2 + 4)
        o = bpy.context.object
        o.scale = sc
        bpy.ops.object.shade_smooth()
        o.data.materials.append(m)
        return o
    sph(0.27, (x, -1.0, 0.28), (1, 0.62, 1.08), m_w)
    sph(0.2, (x * 0.96, -1.12, 0.27), (1, 0.4, 1.05), m_i)
    sph(0.135, (x * 0.96, -1.18, 0.27), (1, 0.35, 1.05), m_p)
    sph(0.05, (x * 0.96 + 0.07, -1.24, 0.37), (1, 0.4, 1), m_h, 24)
    sph(0.022, (x * 0.96 - 0.06, -1.23, 0.2), (1, 0.4, 1), m_h, 16)
    # tiny side eye
    sph(0.07, (s * 0.58, -0.78, 0.3), (1, 0.7, 1), m_w, 32)
    sph(0.045, (s * 0.58, -0.83, 0.3), (1, 0.5, 1), m_p, 24)

# rosy cheeks (soft translucent blush)
m_ch = mat("cheek", (1.0, 0.45, 0.55), 0.8, Alpha=0.55)
for c in cheek_pos:
    bpy.ops.mesh.primitive_uv_sphere_add(radius=0.15, location=c, segments=32, ring_count=20)
    ch = bpy.context.object
    ch.scale = (1.0, 0.35, 0.7)
    bpy.ops.object.shade_smooth()
    ch.data.materials.append(m_ch)

# smile
sm = bpy.data.curves.new("smile", "CURVE")
sm.dimensions = "3D"
sm.bevel_depth = 0.03
sm.bevel_resolution = 6
sm.use_fill_caps = True
sp = sm.splines.new("BEZIER")
sp.bezier_points.add(2)
for bp, p in zip(sp.bezier_points, [(-0.2, -1.1, -0.04), (0, -1.15, -0.2), (0.2, -1.1, -0.04)]):
    bp.co = p
    bp.handle_left_type = bp.handle_right_type = "AUTO"
so = bpy.data.objects.new("smile", sm)
bpy.context.collection.objects.link(so)
so.data.materials.append(mat("smilem", (0.12, 0.03, 0.14), 0.4))

# ---------- chubby short furry legs ----------
def leg(side, i):
    y = -0.3 + i * 0.3
    f = 0.8 + 0.28 * i          # each leg fans further out so all 4 read
    pts = [
        (side * 0.5, y, 0.25),
        (side * (0.8 + 0.2 * i), y - 0.1, 0.9 + 0.12 * i),
        (side * f * 1.3, y + (i - 1.5) * 0.45, 0.45 + 0.1 * i),
        (side * f * 1.55, y + (i - 1.5) * 0.7, -0.45 - 0.12 * i),
    ]
    c = bpy.data.curves.new("leg", "CURVE")
    c.dimensions = "3D"
    c.bevel_depth = 0.105
    c.bevel_resolution = 12
    c.resolution_u = 24
    c.use_fill_caps = True
    s = c.splines.new("BEZIER")
    s.bezier_points.add(3)
    for k, (bp, p) in enumerate(zip(s.bezier_points, pts)):
        bp.co = p
        bp.handle_left_type = bp.handle_right_type = "AUTO"
        bp.radius = 1.0 - 0.35 * (k / 3)
    o = bpy.data.objects.new("leg", c)
    bpy.context.collection.objects.link(o)
    bpy.context.view_layer.objects.active = o
    o.select_set(True)
    bpy.ops.object.convert(target="MESH")
    bpy.ops.object.shade_smooth()
    o.select_set(False)
    fur_on(o, 3000, 0.13, 0.0035, child=30)

for side in (-1, 1):
    for i in range(4):
        leg(side, i)

# ---------- silk thread ----------
c = bpy.data.curves.new("thread", "CURVE")
c.dimensions = "3D"
c.bevel_depth = 0.012
s = c.splines.new("POLY")
s.points.add(1)
s.points[0].co = (0, 0.4, 1.4, 1)
s.points[1].co = (0, 0.45, 7.0, 1)
t = bpy.data.objects.new("thread", c)
bpy.context.collection.objects.link(t)
t.data.materials.append(mat("thread", (0.95, 0.96, 1.0), 0.4))

# ---------- lights + camera ----------
sc = bpy.context.scene
w = bpy.data.worlds.new("w")
sc.world = w
w.use_nodes = True
w.node_tree.nodes["Background"].inputs[0].default_value = (0.95, 0.88, 0.95, 1)
w.node_tree.nodes["Background"].inputs[1].default_value = 0.1

def light(loc, energy, size, rot):
    ld = bpy.data.lights.new("l", "AREA")
    ld.energy = energy
    ld.size = size
    lo = bpy.data.objects.new("l", ld)
    bpy.context.collection.objects.link(lo)
    lo.location = loc
    lo.rotation_euler = tuple(math.radians(a) for a in rot)

light((0, 4, 5), 800, 3, (-130, 0, 0))
light((-3, -5, 5), 1900, 4, (50, 0, -35))
light((4, -3, 3), 800, 5, (60, 0, 60))

cam_d = bpy.data.cameras.new("cam")
cam_d.lens = 70
cam = bpy.data.objects.new("cam", cam_d)
bpy.context.collection.objects.link(cam)
cam.location = (0, -12.5, 0.7)
cam.rotation_euler = (math.radians(90), 0, 0)
sc.camera = cam

sc.render.engine = "CYCLES"
sc.cycles.samples = SAMPLES
sc.cycles.use_denoising = True
sc.render.film_transparent = True
sc.render.image_settings.file_format = "PNG"
sc.render.image_settings.color_mode = "RGBA"
sc.render.resolution_x = sc.render.resolution_y = RES
"built"
