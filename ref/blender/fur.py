import bpy, math, sys
from mathutils import Vector
mood = float(sys.argv[sys.argv.index('--')+1]) if '--' in sys.argv else 0.0
out = sys.argv[sys.argv.index('--')+2] if '--' in sys.argv else 'C:/tmp/fur.png'
def lerp(a,b,t): return tuple(a[i]+(b[i]-a[i])*t for i in range(3))
red=(.6,.0,.0); amber=(.85,.28,.0); green=(.12,.55,.02)
col = lerp(red,amber,mood*2) if mood<.5 else lerp(amber,green,(mood-.5)*2)
bpy.ops.wm.read_factory_settings(use_empty=True)
sc=bpy.context.scene
sc.render.engine='CYCLES'; sc.cycles.samples=128; sc.cycles.use_denoising=True
try:
    p=bpy.context.preferences.addons['cycles'].preferences; p.compute_device_type='OPTIX'; p.get_devices()
    for d in p.devices: d.use=True
    sc.cycles.device='GPU'
except Exception as e: print('gpu fail',e)
R=int(sys.argv[sys.argv.index('--')+3]) if '--' in sys.argv and len(sys.argv)>sys.argv.index('--')+3 else 1024
sc.render.resolution_x=sc.render.resolution_y=R
sc.render.film_transparent=False
w=bpy.data.worlds.new('w'); sc.world=w; w.use_nodes=True
w.node_tree.nodes['Background'].inputs[0].default_value=(.92,.86,.82,1); w.node_tree.nodes['Background'].inputs[1].default_value=.2
def mat(name,c,rough=.6,**k):
    m=bpy.data.materials.new(name); m.use_nodes=True; b=m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value=(*c,1); b.inputs['Roughness'].default_value=rough
    for kk,v in k.items(): b.inputs[kk].default_value=v
    return m
# ground
bpy.ops.mesh.primitive_plane_add(size=40,location=(0,0,-1)); bpy.context.object.data.materials.append(mat('g',(.9,.84,.8),.9))
# body
bpy.ops.mesh.primitive_uv_sphere_add(radius=1,segments=96,ring_count=64,location=(0,0,0)); body=bpy.context.object
bpy.ops.object.shade_smooth()
body.data.materials.append(mat('skin',tuple(c*.6 for c in col),.9))
# fur: dense hair particles + children
bpy.ops.object.particle_system_add(); ps=body.particle_systems[0].settings
ps.type='HAIR'; ps.count=60000; ps.hair_length=.36; ps.child_type='INTERPOLATED'; ps.rendered_child_count=30; ps.child_parting_factor=0; ps.hair_step=5
ps.child_length=.9; ps.child_radius=.03; ps.child_roundness=.6; ps.clump_factor=0; ps.kink='NO'; ps.root_radius=.5; ps.tip_radius=.05; ps.radius_scale=.003; ps.roughness_1=.08; ps.roughness_2=.05
ps.use_advanced_hair=True; ps.display_step=3; ps.render_step=3
fm=bpy.data.materials.new('fur'); fm.use_nodes=True; nt=fm.node_tree; nt.nodes.clear()
o=nt.nodes.new('ShaderNodeOutputMaterial'); h=nt.nodes.new('ShaderNodeBsdfHairPrincipled')
h.parametrization='COLOR'; h.inputs['Color'].default_value=(*col,1); h.inputs['Roughness'].default_value=.2; h.inputs['Radial Roughness'].default_value=.4; h.inputs['Coat'].default_value=0
hi=nt.nodes.new('ShaderNodeHairInfo'); cr=nt.nodes.new('ShaderNodeValToRGB')
cr.color_ramp.elements[0].color=(*[c*.5 for c in col],1); cr.color_ramp.elements[1].color=(*[min(1,c*1.2+.02) for c in col],1)
nt.links.new(hi.outputs['Intercept'],cr.inputs[0]); nt.links.new(cr.outputs[0],h.inputs['Color'])
nt.links.new(h.outputs[0],o.inputs[0]); body.data.materials.append(fm)
body.particle_systems[0].settings.material=2
vg=body.vertex_groups.new(name='len')
for v in body.data.vertices:
    w=1.0
    for ex in (-.33,.33):
        d=((v.co.x-ex)**2+(v.co.y+.94)**2*0+(v.co.z-.12)**2)**.5 if v.co.y<0 else 9
        if d<.42: w=min(w,max(.08,(d-.18)/.24))
    vg.add([v.index],w,'REPLACE')
psys=body.particle_systems[0]; psys.vertex_group_length='len'; psys.vertex_group_density='len'
# eyes
ang=1-mood  # 1 = angry
ew=1+.0*mood
def eye(x):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=.2*(1+.35*mood),location=(x,-.97,.12),segments=48,ring_count=32); e=bpy.context.object; e.scale=(1,.55,1.05+.15*mood); bpy.ops.object.shade_smooth()
    e.data.materials.append(mat('eyew',(.95,.95,.95),.15))
    bpy.ops.mesh.primitive_uv_sphere_add(radius=.15*(1+.35*mood),location=(x*.9,-1.13,.1-.03*ang),segments=32,ring_count=24); p=bpy.context.object; p.scale=(1,.4,1); bpy.ops.object.shade_smooth(); p.data.materials.append(mat('pup',(0,0,0),.02))
    bpy.ops.mesh.primitive_uv_sphere_add(radius=.035,location=(x*.9+.04,-1.19,.15),segments=16,ring_count=12); s=bpy.context.object; s.data.materials.append(mat('hl',(1,1,1),.0,**{'Emission Color':(1,1,1,1),'Emission Strength':3}))
eye(-.33); eye(.33)
# brows: furry slanted ellipsoids that cover top of eye when angry
for s in (-1,1):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=.2,location=(s*.33,-.9,.3-.1*mood),segments=48,ring_count=32); b=bpy.context.object
    b.scale=(1.35,.6,.42); b.rotation_euler=(0,math.radians(s*-28*ang+ s*8*mood*0),0); bpy.ops.object.shade_smooth()
    b.rotation_euler[1]=math.radians(s*(-1)*(28*ang-14*mood))
    b.data.materials.append(mat('brow',tuple(c*.8 for c in col),.9))
    bpy.ops.object.particle_system_add(); q=b.particle_systems[0].settings; q.type='HAIR'; q.count=1500; q.hair_length=.2; q.child_type='INTERPOLATED'; q.rendered_child_count=30; q.child_length=.7; q.count=4000; q.radius_scale=.004; q.child_radius=.02
    b.data.materials.append(fm); q.material=2
# lights/camera
bpy.ops.object.light_add(type='AREA',location=(0,4,4)); l3=bpy.context.object; l3.data.energy=500; l3.data.size=3; l3.rotation_euler=(math.radians(-130),0,0)
bpy.ops.object.light_add(type='AREA',location=(-3,-4,5)); l=bpy.context.object; l.data.energy=1700; l.data.size=4; l.rotation_euler=(math.radians(50),0,math.radians(-35))
bpy.ops.object.light_add(type='AREA',location=(4,-2,3)); l2=bpy.context.object; l2.data.energy=500; l2.data.size=5; l2.rotation_euler=(math.radians(60),0,math.radians(60))
bpy.ops.object.camera_add(location=(0,-6.2,.3)); c=bpy.context.object; c.rotation_euler=(math.radians(88),0,0); c.data.lens=70; sc.camera=c
sc.render.filepath=out; bpy.ops.render.render(write_still=True)
