import bpy, math, random
random.seed(11)
H = 4.0                 # tile height (world units); image is seamless vertically
PERIOD = H / 10         # helix period divides H so the tile repeats

for o in list(bpy.data.objects):
    bpy.data.objects.remove(o, do_unlink=True)
for blk in (bpy.data.meshes, bpy.data.curves, bpy.data.materials):
    for b in list(blk):
        if b.users == 0:
            blk.remove(b)

def silk(name, emit=0.25, rough=0.22):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (0.93, 0.96, 1.0, 1)
    b.inputs["Roughness"].default_value = rough
    if "Emission Color" in b.inputs: b.inputs["Emission Color"].default_value = (0.7, 0.8, 1.0, 1)
    if "Emission Strength" in b.inputs: b.inputs["Emission Strength"].default_value = emit
    if "Specular IOR Level" in b.inputs: b.inputs["Specular IOR Level"].default_value = 0.8
    return m

def glass():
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

M_MAIN, M_FINE, M_WISP, M_DEW = silk("main", 0.08, 0.28), silk("fine", 0.1), silk("wisp", 0.1, 0.4), glass()

def curve(name, pts3, depth, mat):
    c = bpy.data.curves.new(name, "CURVE")
    c.dimensions = "3D"
    c.bevel_depth = depth
    c.bevel_resolution = 3
    c.resolution_u = 2
    c.use_fill_caps = True
    s = c.splines.new("POLY")
    s.points.add(len(pts3) - 1)
    for p, q in zip(s.points, pts3):
        p.co = (q[0], q[1], q[2], 1.0)
    o = bpy.data.objects.new(name, c)
    bpy.context.collection.objects.link(o)
    o.data.materials.append(mat)
    return o

# ---- main dragline: 5 fibres twisted into a rope (periodic) ----
R = 0.036
N_F = 7
for f in range(N_F):
    ph = 2 * math.pi * f / N_F
    pts = []
    z = -PERIOD
    while z <= H + PERIOD:
        a = 2 * math.pi * z / PERIOD + ph
        pts.append((R * math.cos(a), R * math.sin(a), z))
        z += 0.012
    curve("fibre", pts, 0.0085, M_MAIN)
# core
curve("core", [(0, 0, -0.5), (0, 0, H + 0.5)], 0.016, M_MAIN)

# ---- fine fibres peeling off and rejoining (periodic via copies at +-H) ----
def bow(z0, z1, side, amp, thick, mat, jitter=0.0):
    pts = []
    n = 34
    for i in range(n + 1):
        u = i / n
        x = side * amp * math.sin(math.pi * u) ** 1.2 + math.sin(u * 17 + z0 * 9) * jitter
        y = 0.01 * math.sin(u * 23 + z0 * 5)
        pts.append((x + (R * 0.6 if side > 0 else -R * 0.6) * (1 - math.sin(math.pi * u)), y, z0 + (z1 - z0) * u))
    return pts

bows = []
for i in range(9):
    z0 = H * i / 9 + random.uniform(-0.1, 0.1)
    z1 = z0 + random.uniform(0.5, 1.3)
    side = random.choice([-1, 1])
    amp = random.uniform(0.09, 0.30)
    bows.append((z0, z1, side, amp))
for (z0, z1, side, amp) in bows:
    for off in (-H, 0, H):
        pts = bow(z0 + off, z1 + off, side, amp, 0, None, 0.004)
        curve("branch", pts, 0.0034, M_FINE)

# ---- loose wisps: tiny fibres drifting off the rope ----
for i in range(46):
    z0 = random.uniform(0, H)
    side = random.choice([-1, 1])
    L = random.uniform(0.06, 0.26)
    h = random.uniform(0.1, 0.5) * random.choice([-1, 1])
    for off in (-H, 0, H):
        pts = []
        for k in range(16):
            u = k / 15
            pts.append((side * (R + L * u ** 0.8), 0.012 * math.sin(u * 9 + i), z0 + off + h * u ** 1.4))
        curve("wisp", pts, 0.0016, M_WISP)

# ---- fuzz: short fibres hugging the rope ----
for i in range(90):
    z0 = random.uniform(0, H); ph = random.uniform(0, 6.28); dirn = random.choice([-1, 1]); ln = random.uniform(0.08, 0.3)
    for off in (-H, 0, H):
        pts = []
        for k in range(14):
            u = k / 13
            a = ph + dirn * 2 * math.pi * u * ln / PERIOD * 0.9
            rr = R * (1.25 + 0.5 * math.sin(math.pi * u)) + random.uniform(0, 0.002)
            pts.append((rr * math.cos(a), rr * math.sin(a), z0 + off + ln * u))
        curve("fuzz", pts, 0.0013, M_WISP)

# ---- dew drops (shared mesh) on rope and on branches ----
bpy.ops.mesh.primitive_uv_sphere_add(radius=1, segments=32, ring_count=20)
tmpl = bpy.context.object
bpy.ops.object.shade_smooth()
tmpl.data.materials.append(M_DEW)
tmpl.location = (0, 0, 80)
tmpl.hide_render = True

def drop(x, y, z, r):
    for off in (-H, 0, H):
        o = bpy.data.objects.new("drop", tmpl.data)
        bpy.context.collection.objects.link(o)
        o.location = (x, y, z + off)
        o.scale = (r, r, r * 1.12)   # slightly teardrop-tall

for i in range(15):                          # on the rope
    z = H * (i + random.uniform(0.1, 0.9)) / 15
    side = random.choice([-1, 1])
    drop(side * random.uniform(0.0, 0.045), random.uniform(-0.02, 0.02), z, random.uniform(0.018, 0.034))
for (z0, z1, side, amp) in bows:             # beads on branches
    for k in range(random.randint(2, 4)):
        u = random.uniform(0.2, 0.8)
        z = z0 + (z1 - z0) * u
        x = side * amp * math.sin(math.pi * u) ** 1.2 + (R * 0.6 if side > 0 else -R * 0.6) * (1 - math.sin(math.pi * u))
        drop(x, 0.0, z, random.uniform(0.008, 0.016))

# ---- world, sun lights (uniform along the tile => seamless), camera ----
sc = bpy.context.scene
w = bpy.data.worlds.new("w")
sc.world = w
w.use_nodes = True
nt = w.node_tree
bgn = nt.nodes["Background"]
tc = nt.nodes.new("ShaderNodeTexCoord"); mp = nt.nodes.new("ShaderNodeMapping")
gr = nt.nodes.new("ShaderNodeTexGradient"); cr = nt.nodes.new("ShaderNodeValToRGB")
mp.inputs["Rotation"].default_value = (0, 0.6, 0.9)
cr.color_ramp.elements[0].color = (0.01, 0.015, 0.05, 1)
cr.color_ramp.elements[1].color = (1, 1, 1, 1)
e = cr.color_ramp.elements.new(0.55); e.color = (0.12, 0.2, 0.45, 1)
nt.links.new(tc.outputs["Generated"], mp.inputs[0]); nt.links.new(mp.outputs[0], gr.inputs[0])
nt.links.new(gr.outputs[0], cr.inputs[0]); nt.links.new(cr.outputs[0], bgn.inputs[0])
bgn.inputs[1].default_value = 3.0

def sun(rot, e):
    ld = bpy.data.lights.new("s", "SUN")
    ld.energy = e
    ld.angle = math.radians(1.2)
    lo = bpy.data.objects.new("s", ld)
    bpy.context.collection.objects.link(lo)
    lo.rotation_euler = tuple(math.radians(a) for a in rot)

sun((55, 0, -35), 5.0)
sun((105, 0, 40), 3.0)

cd = bpy.data.cameras.new("cam")
cd.type = "ORTHO"
cd.ortho_scale = H          # vertical extent = tile height
cam = bpy.data.objects.new("cam", cd)
bpy.context.collection.objects.link(cam)
cam.location = (0, -10, H / 2)
cam.rotation_euler = (math.radians(90), 0, 0)
sc.camera = cam

sc.render.engine = "CYCLES"
sc.cycles.samples = 160
sc.cycles.use_denoising = True
sc.render.film_transparent = True
sc.render.image_settings.file_format = "PNG"
sc.render.image_settings.color_mode = "RGBA"
sc.render.resolution_x, sc.render.resolution_y = 512, 2048
"strand built"
