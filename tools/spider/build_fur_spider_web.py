import bpy, math

# ---------- clean ----------
for o in list(bpy.data.objects):
    bpy.data.objects.remove(o, do_unlink=True)
for blk in (bpy.data.meshes, bpy.data.curves, bpy.data.materials, bpy.data.particles):
    for b in list(blk):
        if b.users == 0:
            blk.remove(b)

COL = (0.035, 0.025, 0.06)
RIM = (0.13, 0.08, 0.22)

def mat(name, c, rough=0.6, **k):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*c, 1)
    b.inputs["Roughness"].default_value = rough
    for kk, v in k.items():
        b.inputs[kk].default_value = v
    return m

# fur shader: Principled Hair, colour ramp along strand (dark root -> lighter tip)
fm = bpy.data.materials.new("fur")
fm.use_nodes = True
nt = fm.node_tree
nt.nodes.clear()
out = nt.nodes.new("ShaderNodeOutputMaterial")
h = nt.nodes.new("ShaderNodeBsdfHairPrincipled")
h.parametrization = "COLOR"
h.inputs["Roughness"].default_value = 0.25
h.inputs["Radial Roughness"].default_value = 0.4
h.inputs["Coat"].default_value = 0.0
hi = nt.nodes.new("ShaderNodeHairInfo")
cr = nt.nodes.new("ShaderNodeValToRGB")
cr.color_ramp.elements[0].color = (*[c * 0.5 for c in COL], 1)
cr.color_ramp.elements[1].color = (*RIM, 1)
nt.links.new(hi.outputs["Intercept"], cr.inputs[0])
nt.links.new(cr.outputs[0], h.inputs["Color"])
nt.links.new(h.outputs[0], out.inputs[0])

skin_m = mat("skin", tuple(c * 0.6 for c in COL), 0.9)

def fur_on(obj, count, length, radius_scale=0.003, child=30, vgroup=None):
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
    ps.roughness_1 = 0.08
    ps.roughness_2 = 0.05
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

def face_clear(o, centres, r_in=0.22, r_out=0.5, wmin=0.06):
    """short fur around the eyes, like the reference creature."""
    vg = o.vertex_groups.new(name="len")
    inv = o.matrix_world.inverted()
    for v in o.data.vertices:
        p = o.matrix_world @ v.co
        w = 1.0
        for c in centres:
            d = ((p.x - c[0]) ** 2 + (p.y - c[1]) ** 2 + (p.z - c[2]) ** 2) ** 0.5
            if d < r_out:
                w = min(w, max(wmin, (d - r_in) / (r_out - r_in)))
        vg.add([v.index], w, "REPLACE")

# ---------- body (hanging, head toward camera) ----------
abd = sphere("abdomen", (0, 0.35, 0.55), (0.66, 0.74, 0.66))
head = sphere("head", (0, -0.45, 0.2), (0.54, 0.48, 0.48))
eye_pos = [(-0.22, -0.88, 0.3), (0.22, -0.88, 0.3)]
face_clear(head, eye_pos)
fur_on(abd, 38000, 0.2, 0.0035)
fur_on(head, 30000, 0.16, 0.003, vgroup="len")

# red hourglass mark: glossy bean on the back
m_red = mat("mark", (0.8, 0.02, 0.03), 0.25)
bpy.ops.mesh.primitive_uv_sphere_add(segments=48, ring_count=32, location=(0, 0.38, 1.22))
mk = bpy.context.object
mk.scale = (0.13, 0.2, 0.04)
bpy.ops.object.shade_smooth()
mk.data.materials.append(m_red)

# ---------- eyes: big glossy, highlight, fur brows ----------
m_w = mat("eyew", (0.96, 0.96, 0.96), 0.12)
m_p = mat("pup", (0, 0, 0), 0.02)
m_h = mat("hl", (1, 1, 1), 0.0, **{"Emission Color": (1, 1, 1, 1), "Emission Strength": 4})
for s in (-1, 1):
    x = s * 0.22
    bpy.ops.mesh.primitive_uv_sphere_add(radius=0.2, location=(x, -0.9, 0.3), segments=64, ring_count=40)
    e = bpy.context.object
    e.scale = (1, 0.6, 1.1)
    bpy.ops.object.shade_smooth()
    e.data.materials.append(m_w)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=0.15, location=(x * 0.9, -1.04, 0.28), segments=48, ring_count=32)
    p = bpy.context.object
    p.scale = (1, 0.4, 1.05)
    bpy.ops.object.shade_smooth()
    p.data.materials.append(m_p)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=0.035, location=(x * 0.9 + 0.045, -1.1, 0.35), segments=24, ring_count=16)
    bpy.context.object.data.materials.append(m_h)
    # small side eyes
    bpy.ops.mesh.primitive_uv_sphere_add(radius=0.085, location=(s * 0.46, -0.76, 0.26), segments=32, ring_count=24)
    e2 = bpy.context.object
    bpy.ops.object.shade_smooth()
    e2.data.materials.append(m_w)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=0.055, location=(s * 0.46, -0.83, 0.25), segments=24, ring_count=16)
    p2 = bpy.context.object
    bpy.ops.object.shade_smooth()
    p2.data.materials.append(m_p)
    # fuzzy brow
    bpy.ops.mesh.primitive_uv_sphere_add(radius=0.2, location=(x, -0.84, 0.5), segments=48, ring_count=32)
    b = bpy.context.object
    b.scale = (1.1, 0.55, 0.35)
    b.rotation_euler = (0, math.radians(s * -18), 0)
    bpy.ops.object.shade_smooth()
    fur_on(b, 3500, 0.14, 0.004, child=20)

# ---------- furry legs ----------
def leg(side, i):
    y = -0.35 + i * 0.33
    spread = 1.2 + (0.15 if i in (1, 2) else 0)
    pts = [
        (side * 0.42, y, 0.25),
        (side * (0.95 + (0.1 if i % 2 else 0)), y - 0.15 + 0.1 * i, 1.0),
        (side * spread * 1.25, y + (i - 1.5) * 0.45, 0.6),
        (side * spread * 1.55, y + (i - 1.5) * 0.75, -0.55),
    ]
    c = bpy.data.curves.new("leg", "CURVE")
    c.dimensions = "3D"
    c.bevel_depth = 0.085
    c.bevel_resolution = 10
    c.resolution_u = 24
    c.use_fill_caps = True
    s = c.splines.new("BEZIER")
    s.bezier_points.add(3)
    for k, (bp, p) in enumerate(zip(s.bezier_points, pts)):
        bp.co = p
        bp.handle_left_type = bp.handle_right_type = "AUTO"
        bp.radius = 1.0 - 0.6 * (k / 3)
    o = bpy.data.objects.new("leg", c)
    bpy.context.collection.objects.link(o)
    bpy.context.view_layer.objects.active = o
    o.select_set(True)
    bpy.ops.object.convert(target="MESH")
    bpy.ops.object.shade_smooth()
    o.select_set(False)
    fur_on(o, 1800, 0.12, 0.0035, child=22)

for side in (-1, 1):
    for i in range(4):
        leg(side, i)

# ---------- silk thread ----------
c = bpy.data.curves.new("thread", "CURVE")
c.dimensions = "3D"
c.bevel_depth = 0.012
s = c.splines.new("POLY")
s.points.add(1)
s.points[0].co = (0, 0.4, 1.2, 1)
s.points[1].co = (0, 0.45, 7.0, 1)
t = bpy.data.objects.new("thread", c)
bpy.context.collection.objects.link(t)
t.data.materials.append(mat("thread", (0.95, 0.96, 1.0), 0.4))


# ---------- orb web behind spider, hub on the thread ----------
import random
random.seed(5)
wm = mat("web", (0.92, 0.94, 1.0), 0.35)
dm = mat("dew", (1, 1, 1), 0.0, **{"Transmission Weight": 1.0, "IOR": 1.33})
HUB = (0.0, 1.5, 2.6)
NS, TURNS = 14, 9
def strand(pts, r):
    cu = bpy.data.curves.new("w", "CURVE")
    cu.dimensions = "3D"
    cu.bevel_depth = r
    cu.bevel_resolution = 2
    sp = cu.splines.new("POLY")
    sp.points.add(len(pts) - 1)
    for p, q in zip(sp.points, pts):
        p.co = (*q, 1)
    ob = bpy.data.objects.new("w", cu)
    bpy.context.collection.objects.link(ob)
    ob.data.materials.append(wm)
ang = [2 * math.pi * k / NS + random.uniform(-0.08, 0.08) for k in range(NS)]
RMAX = 2.9
def at(a, r, sag=0.0):
    return (HUB[0] + math.cos(a) * r, HUB[1] + random.uniform(-0.02, 0.02), HUB[2] + math.sin(a) * r - sag)
for a in ang:
    strand([at(a, 0.0), at(a, RMAX)], 0.011)
n = 0
for t in range(1, TURNS * 4 + 1):
    pass
for ring in range(1, TURNS + 1):
    r = 0.35 + (RMAX - 0.35) * ring / TURNS
    for k in range(NS):
        a0, a1 = ang[k], ang[(k + 1) % NS] + (2 * math.pi if k == NS - 1 else 0)
        pts = []
        for j in range(7):
            u = j / 6
            aa = a0 + (a1 - a0) * u
            pts.append(at(aa, r * (1 - 0.05 * math.sin(math.pi * u))))
        strand(pts, 0.006)
        if random.random() < 0.35:
            bpy.ops.mesh.primitive_uv_sphere_add(radius=random.uniform(0.022, 0.04), location=at(a0, r), segments=16, ring_count=10)
            d = bpy.context.object
            bpy.ops.object.shade_smooth()
            d.data.materials.append(dm)

# ---------- lights + camera + render setup (like fur.py) ----------
sc = bpy.context.scene
w = bpy.data.worlds.new("w")
sc.world = w
w.use_nodes = True
w.node_tree.nodes["Background"].inputs[0].default_value = (0.9, 0.86, 0.9, 1)
w.node_tree.nodes["Background"].inputs[1].default_value = 0.12

def light(loc, energy, size, rot):
    ld = bpy.data.lights.new("l", "AREA")
    ld.energy = energy
    ld.size = size
    lo = bpy.data.objects.new("l", ld)
    bpy.context.collection.objects.link(lo)
    lo.location = loc
    lo.rotation_euler = tuple(math.radians(a) for a in rot)

light((0, 4, 5), 700, 3, (-130, 0, 0))     # back rim
light((-3, -5, 5), 1700, 4, (50, 0, -35))  # key
light((4, -3, 3), 600, 5, (60, 0, 60))     # fill

cam_d = bpy.data.cameras.new("cam")
cam_d.lens = 70
cam = bpy.data.objects.new("cam", cam_d)
bpy.context.collection.objects.link(cam)
cam.location = (0, -12.5, 0.7)
cam.rotation_euler = (math.radians(90), 0, 0)
sc.camera = cam

sc.render.engine = "CYCLES"
sc.cycles.samples = 256
sc.cycles.use_denoising = True
sc.render.film_transparent = True
sc.render.image_settings.file_format = "PNG"
sc.render.image_settings.color_mode = "RGBA"
sc.render.resolution_x = sc.render.resolution_y = 2048
"built"
