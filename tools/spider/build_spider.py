import bpy, math

# clean scene
for o in list(bpy.data.objects):
    bpy.data.objects.remove(o, do_unlink=True)

def mat(name, rgb, rough=0.35, spec=0.6):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*rgb, 1)
    b.inputs["Roughness"].default_value = rough
    return m

body_m = mat("body", (0.05, 0.05, 0.08), 0.3)
red_m = mat("mark", (0.75, 0.04, 0.05), 0.4)
eye_m = mat("eye", (0.97, 0.97, 1.0), 0.1)
pupil_m = mat("pupil", (0.0, 0.0, 0.0), 0.05)
thread_m = mat("thread", (0.92, 0.94, 1.0), 0.5)

def sphere(name, loc, scale, m, seg=48):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=seg, ring_count=seg // 2, location=loc)
    o = bpy.context.object
    o.name = name
    o.scale = scale
    bpy.ops.object.shade_smooth()
    o.data.materials.append(m)
    return o

# body: hanging head-down view from front, abdomen up (back faces camera top)
abdomen = sphere("abdomen", (0, 0.35, 0.55), (0.62, 0.7, 0.62), body_m)
sphere("mark", (0, 0.35, 1.08), (0.14, 0.2, 0.05), red_m, 24)
head = sphere("head", (0, -0.45, 0.2), (0.5, 0.45, 0.45), body_m)

# big cute eyes
for sx in (-1, 1):
    sphere("eye", (sx * 0.2, -0.82, 0.3), (0.17, 0.12, 0.17), eye_m, 32)
    sphere("pupil", (sx * 0.2, -0.93, 0.3), (0.085, 0.06, 0.085), pupil_m, 24)
    sphere("eye2", (sx * 0.42, -0.72, 0.28), (0.09, 0.07, 0.09), eye_m, 24)
    sphere("pupil2", (sx * 0.42, -0.78, 0.28), (0.045, 0.035, 0.045), pupil_m, 16)

# legs: curved tubes, 4 per side
def leg(side, i):
    pts_y = -0.35 + i * 0.33
    spread = 1.2 + (0.15 if i in (1, 2) else 0)
    p0 = (side * 0.4, pts_y, 0.25)
    p1 = (side * (0.9 + 0.1 * i % 2), pts_y - 0.15 + 0.1 * i, 0.95)
    p2 = (side * spread * 1.25, pts_y + (i - 1.5) * 0.45, 0.6)
    p3 = (side * spread * 1.55, pts_y + (i - 1.5) * 0.75, -0.55)
    c = bpy.data.curves.new("leg", "CURVE")
    c.dimensions = "3D"
    c.bevel_depth = 0.055
    c.bevel_resolution = 6
    c.use_fill_caps = True
    s = c.splines.new("BEZIER")
    s.bezier_points.add(3)
    for bp, p in zip(s.bezier_points, (p0, p1, p2, p3)):
        bp.co = p
        bp.handle_left_type = bp.handle_right_type = "AUTO"
    o = bpy.data.objects.new("leg", c)
    bpy.context.collection.objects.link(o)
    o.data.materials.append(body_m)
    # tapered tip
    c.bevel_factor_end = 1.0

for side in (-1, 1):
    for i in range(4):
        leg(side, i)

# silk thread out of the back (straight up; app draws the long web live)
c = bpy.data.curves.new("thread", "CURVE")
c.dimensions = "3D"
c.bevel_depth = 0.012
s = c.splines.new("POLY")
s.points.add(1)
s.points[0].co = (0, 0.4, 1.1, 1)
s.points[1].co = (0, 0.45, 6.0, 1)
t = bpy.data.objects.new("thread", c)
bpy.context.collection.objects.link(t)
t.data.materials.append(thread_m)

# camera + light
cam_d = bpy.data.cameras.new("cam")
cam_d.type = "ORTHO"
cam_d.ortho_scale = 4.6
cam = bpy.data.objects.new("cam", cam_d)
bpy.context.collection.objects.link(cam)
cam.location = (0, -8, 0.6)
cam.rotation_euler = (math.radians(90), 0, 0)
bpy.context.scene.camera = cam

for name, loc, e in (("key", (3, -5, 5), 900), ("fill", (-4, -4, 1), 300)):
    ld = bpy.data.lights.new(name, "AREA")
    ld.energy = e
    ld.size = 4
    lo = bpy.data.objects.new(name, ld)
    bpy.context.collection.objects.link(lo)
    lo.location = loc
    lo.rotation_euler = (math.radians(60), 0, math.radians(30 if loc[0] > 0 else -30))

sc = bpy.context.scene
sc.render.engine = "BLENDER_EEVEE"
sc.render.resolution_x = 768
sc.render.resolution_y = 768
sc.render.film_transparent = True
sc.render.image_settings.file_format = "PNG"
sc.render.image_settings.color_mode = "RGBA"
"built"
