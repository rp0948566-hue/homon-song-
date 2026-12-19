from PIL import Image, ImageDraw, ImageFont
import os, sys
OUT = sys.argv[1]
S = 3
def font(sz):
    for f in ("C:/Windows/Fonts/segoeuib.ttf", "C:/Windows/Fonts/arialbd.ttf"):
        if os.path.exists(f): return ImageFont.truetype(f, int(sz*S))
    return ImageFont.load_default()
def grad(w, h, c1, c2):
    im = Image.new("RGB", (w, h)); px = im.load()
    for y in range(h):
        for x in range(w):
            t = (x/w + y/h)/2
            px[x, y] = tuple(int(c1[i]+(c2[i]-c1[i])*t) for i in range(3))
    return im
def rr(im, box, r, fill=None, img=None):
    m = Image.new("L", im.size, 0); ImageDraw.Draw(m).rounded_rectangle(box, r, fill=255)
    if img is not None: im.paste(img.resize(im.size), (0, 0), m)
    else: ImageDraw.Draw(im).rounded_rectangle(box, r, fill=fill)
def controls(d, cx, cy, size, col):
    g = size
    d.polygon([(cx-g*2.2, cy), (cx-g*1.4, cy-g*.55), (cx-g*1.4, cy+g*.55)], fill=col)
    d.rectangle([cx-g*2.3, cy-g*.55, cx-g*2.15, cy+g*.55], fill=col)
    d.polygon([(cx-g*.4, cy-g*.8), (cx+g*.7, cy), (cx-g*.4, cy+g*.8)], fill=col)
    d.polygon([(cx+g*2.2, cy), (cx+g*1.4, cy-g*.55), (cx+g*1.4, cy+g*.55)], fill=col)
    d.rectangle([cx+g*2.15, cy-g*.55, cx+g*2.3, cy+g*.55], fill=col)
def art(im, d, x, y, s, r):
    c = grad(int(s), int(s), (229, 57, 53), (75, 43, 255))
    m = Image.new("L", c.size, 0); ImageDraw.Draw(m).rounded_rectangle([0, 0, s-1, s-1], r, fill=255)
    im.paste(c, (int(x), int(y)), m)
def bars(d, x, y, w, col, sub):
    d.rounded_rectangle([x, y, x+w*.8, y+9*S], 4*S, fill=col)
    d.rounded_rectangle([x, y+16*S, x+w*.5, y+23*S], 3*S, fill=sub)
W = {  # name: (w_dp, h_dp, style)
 "album_art": (192, 240, "tall"), "studio": (180, 192, "tall"), "hub": (250, 250, "tall"),
 "nightstand": (110, 180, "night"), "tv": (140, 140, "tv"), "recognize": (110, 110, "rec"),
 "cassette": (250, 110, "cassette"), "frost": (250, 110, "frost"), "glass": (250, 110, "glass"),
 "marquee": (250, 110, "marquee"), "pocket": (250, 110, "wide"), "now_playing": (250, 56, "slim"),
}
for name, (wd, hd, st) in W.items():
    w, h = wd*S, hd*S
    bg = {"frost": (235, 238, 245), "glass": (60, 70, 95)}.get(st, (28, 28, 32))
    fg = (20, 20, 24) if st == "frost" else (255, 255, 255)
    sub = (110, 110, 120) if st == "frost" else (170, 170, 180)
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    if st == "glass":
        rr(im, [0, 0, w-1, h-1], 24*S, img=grad(w, h, (92, 70, 140), (40, 90, 150)))
        d = ImageDraw.Draw(im, "RGBA"); d.rounded_rectangle([1, 1, w-2, h-2], 24*S, outline=(255, 255, 255, 120), width=2)
    else:
        rr(im, [0, 0, w-1, h-1], 24*S, fill=bg)
    d = ImageDraw.Draw(im)
    pad = 12*S
    if st == "tall":
        s = min(w-2*pad, h*0.58); art(im, d, (w-s)/2, pad, s, 14*S)
        bars(d, pad, pad+s+10*S, w-2*pad, fg, sub); controls(d, w/2, h-18*S, 7*S, fg)
    elif st == "night":
        d.text((w/2, h*.3), "10:24", font=font(30), fill=fg, anchor="mm")
        art(im, d, w/2-24*S, h*.5, 48*S, 10*S); controls(d, w/2, h-18*S, 5*S, fg)
    elif st == "tv":
        d.rounded_rectangle([pad, pad, w-pad, h-pad-14*S], 10*S, fill=(10, 10, 12), outline=(90, 90, 100), width=3)
        art(im, d, pad+8*S, pad+8*S, h-2*pad-30*S, 6*S); controls(d, w/2, h-14*S, 4*S, fg)
    elif st == "rec":
        d.ellipse([w/2-30*S, h/2-30*S, w/2+30*S, h/2+30*S], fill=(229, 57, 53))
        d.rounded_rectangle([w/2-6*S, h/2-16*S, w/2+6*S, h/2+4*S], 6*S, fill=(255, 255, 255))
        d.arc([w/2-12*S, h/2-8*S, w/2+12*S, h/2+14*S], 0, 180, fill=(255, 255, 255), width=3*S)
    elif st == "cassette":
        for cx in (w*.32, w*.68):
            d.ellipse([cx-22*S, h*.4-22*S, cx+22*S, h*.4+22*S], outline=fg, width=3*S)
            d.ellipse([cx-7*S, h*.4-7*S, cx+7*S, h*.4+7*S], fill=fg)
        controls(d, w/2, h-20*S, 6*S, fg)
    elif st == "marquee":
        d.text((pad, h*.3), "Song title scrolling across the widget", font=font(18), fill=fg, anchor="lm")
        bars(d, pad, h*.5, w*.6, sub, sub); controls(d, w/2, h-18*S, 6*S, fg)
    elif st == "slim":
        art(im, d, pad, (h-36*S)/2, 36*S, 8*S); bars(d, pad+46*S, h/2-12*S, w*.5, fg, sub); controls(d, w-52*S, h/2, 5*S, fg)
    else:  # frost, glass, wide
        art(im, d, pad, pad, h-2*pad, 14*S); bars(d, pad*2+h-2*pad, pad+10*S, w-3*pad-h, fg, sub)
        controls(d, w*.65, h-22*S, 6*S, fg)
    im.save(os.path.join(OUT, f"widget_preview_{name}.png"), optimize=True)
print("ok")
