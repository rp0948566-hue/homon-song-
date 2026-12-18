import bpy, math, random
random.seed(7)

for o in list(bpy.data.objects):
    bpy.data.objects.remove(o, do_unlink=True)
for blk in (bpy.data.meshes, bpy.data.curves, bpy.data.materials):
    for b in list(blk):
        if b.users == 0:
            blk.remove(b)

def silk(name, emit=0.35):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (0.92, 0.95, 1.0, 1)
    b.inputs["Roughness"].default_value = 0.3
    for k in ("Emission Color",):
        if k in b.inputs: b.inputs[k].default_value = (0.65, 0.78, 1.0, 1)
    if "Emission Strength" in b.inputs: b.inputs["Emission Strength"].default_value = emit
    return m

def drop_mat():
    m = bpy.data.materials.new("dew")
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (1, 1, 1, 1)
    b.inputs["Roughness"].default_value = 0.0
    b.inputs["IOR"].default_value = 1.33
    for k in ("Transmission Weight", "Transmission"):
        if k in b.inputs:
            b.inputs[k].default_value = 1.0
            break
    return m

def curve_obj(name, splines, depth, mat):
    c = bpy.data.curves.new(name, "CURVE")
    c.dimensions = "3D"
    c.bevel_depth = depth
    c.bevel_resolution = 3
    c.resolution_u = 4
    c.use_fill_caps = True
    for pts in splines:
        s = c.splines.new("POLY")
        s.points.add(len(pts) - 1)
        for p, q in zip(s.points, pts):
            p.co = (q[0], 0.0, q[1], 1.0)
    o = bpy.data.objects.new(name, c)
    bpy.context.collection.objects.link(o)
    o.data.materials.append(mat)
    return o

N = 26                       # radial threads
R_IN, R_OUT = 0.10, 1.02
TURNS = 21
ang = sorted(random.uniform(0, 2 * math.pi) for _ in range(N))
# keep spacing fairly even but irregular, like a real orb web
ang = [(2 * math.pi * i / N) + random.uniform(-0.09, 0.09) for i in range(N)]
rad_len = [R_OUT * random.uniform(0.97, 1.05) for _ in range(N)]

def pol(a, r):
    return (r * math.cos(a), r * math.sin(a))

# radials + long anchor lines going off frame
radials = []
for i in range(N):
    a = ang[i]
    radials.append([pol(a, 0.0), pol(a, rad_len[i])])
anchors = []
for k in range(9):
    a = random.uniform(0, 2 * math.pi)
    r0 = R_OUT * random.uniform(0.9, 1.0)
    anchors.append([pol(a, r0), pol(a + random.uniform(-0.12, 0.12), 1.6)])

# sagging spiral: one continuous strand, chord between radials pulled inward
spiral = []
total = TURNS * N
for step in range(total):
    t = step / N
    j = step % N
    a0, a1 = ang[j], ang[(j + 1) % N]
    if a1 < a0:
        a1 += 2 * math.pi
    r0 = R_IN + (R_OUT - R_IN) * (step / total)
    r1 = R_IN + (R_OUT - R_IN) * ((step + 1) / total)
    p0, p1 = pol(a0, r0), pol(a1, r1)
    chord = math.hypot(p1[0] - p0[0], p1[1] - p0[1])
    for s in range(6):
        u = s / 6
        x = p0[0] + (p1[0] - p0[0]) * u
        y = p0[1] + (p1[1] - p0[1]) * u
        sag = math.sin(math.pi * u) * chord * 0.16 * (1 + 0.3 * random.random())
        d = math.hypot(x, y) + 1e-6
        spiral.append((x - x / d * sag, y - y / d * sag))
spiral.append(pol(ang[0], R_OUT))

# hub: tight tiny rings
hub = []
for k in range(5):
    r = 0.015 + 0.017 * k
    hub.append([pol(2 * math.pi * s / 40, r) for s in range(41)])

# outer frame threads between anchor tips
frame = []
for i in range(N):
    p = pol(ang[i], rad_len[i] * 1.0)
    q = pol(ang[(i + 1) % N], rad_len[(i + 1) % N])
    mid = ((p[0] + q[0]) / 2 * 0.985, (p[1] + q[1]) / 2 * 0.985)
    frame.append([p, mid, q])

m_silk = silk("silk", 0.5)
m_thin = silk("silk_thin", 0.35)
curve_obj("radials", radials + anchors, 0.0062, m_silk)
curve_obj("frame", frame, 0.0048, m_silk)
curve_obj("spiral", [spiral], 0.0034, m_thin)
curve_obj("hub", hub, 0.003, m_thin)

# dew drops on the spiral
bpy.ops.mesh.primitive_uv_sphere_add(radius=1, segments=24, ring_count=16)
tmpl = bpy.context.object
bpy.ops.object.shade_smooth()
tmpl.data.materials.append(drop_mat())
tmpl.hide_render = True
tmpl.location = (0, 0, 50)
for i in range(0, len(spiral), 3):
    if random.random() < 0.36:
        x, y = spiral[i]
        if math.hypot(x, y) < 0.14:
            continue
        r = random.uniform(0.007, 0.017)
        o = bpy.data.objects.new("drop", tmpl.data)
        bpy.context.collection.objects.link(o)
        o.location = (x, 0, y)
        o.scale = (r, r, r * 0.95)

# world + lights + camera
sc = bpy.context.scene
w = bpy.data.worlds.new("w")
sc.world = w
w.use_nodes = True
bg = w.node_tree.nodes["Background"]
bg.inputs[0].default_value = (0.5, 0.58, 0.8, 1)
bg.inputs[1].default_value = 1.0

def light(loc, energy, size, rot):
    ld = bpy.data.lights.new("l", "AREA")
    ld.energy = energy
    ld.size = size
    lo = bpy.data.objects.new("l", ld)
    bpy.context.collection.objects.link(lo)
    lo.location = loc
    lo.rotation_euler = tuple(math.radians(a) for a in rot)

light((-3, -4, 3), 900, 3, (60, 0, -35))
light((3.5, -4, -2), 500, 3, (110, 0, 35))

cd = bpy.data.cameras.new("cam")
cd.type = "ORTHO"
cd.ortho_scale = 2.4
cam = bpy.data.objects.new("cam", cd)
bpy.context.collection.objects.link(cam)
cam.location = (0, -10, 0)
cam.rotation_euler = (math.radians(90), 0, 0)
sc.camera = cam

sc.render.engine = "CYCLES"
sc.cycles.samples = 96
sc.cycles.use_denoising = True
sc.render.film_transparent = True
sc.render.image_settings.file_format = "PNG"
sc.render.image_settings.color_mode = "RGBA"
sc.render.resolution_x = sc.render.resolution_y = 2048
"web built"
