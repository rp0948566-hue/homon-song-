use eframe::egui::{self, epaint::{Mesh, Vertex, WHITE_UV}, Color32, Painter, Pos2, Rect, Shape, Stroke, TextureId, Vec2};
use std::f32::consts::{PI, TAU};

pub fn rr_points(r: Rect, rad: f32) -> Vec<Pos2> {
    let rad = rad.min(r.width() / 2.0).min(r.height() / 2.0);
    let corners = [(Pos2::new(r.min.x + rad, r.min.y + rad), PI), (Pos2::new(r.max.x - rad, r.min.y + rad), 1.5 * PI),
                   (Pos2::new(r.max.x - rad, r.max.y - rad), 0.0), (Pos2::new(r.min.x + rad, r.max.y - rad), 0.5 * PI)];
    let mut v = vec![];
    for (c, a0) in corners { for i in 0..=8 { let a = a0 + i as f32 / 8.0 * 0.5 * PI; v.push(c + Vec2::new(a.cos(), a.sin()) * rad); } }
    v
}

pub fn lerp(a: Color32, b: Color32, t: f32) -> Color32 {
    let t = t.clamp(0.0, 1.0);
    let f = |x: u8, y: u8| (x as f32 + (y as f32 - x as f32) * t) as u8;
    Color32::from_rgba_unmultiplied(f(a.r(), b.r()), f(a.g(), b.g()), f(a.b(), b.b()), f(a.a(), b.a()))
}

/// Convex fan with per-vertex colour (diagonal gradient c1->c2) and optional texture (uv = uvr mapped over rect).
pub fn fan(p: &Painter, pts: &[Pos2], bounds: Rect, c1: Color32, c2: Color32, tex: Option<(TextureId, Rect)>, tint: Color32) {
    let mut m = Mesh::with_texture(tex.map(|t| t.0).unwrap_or_default());
    let col = |q: Pos2| {
        let t = ((q.x - bounds.min.x) / bounds.width().max(1.0) * 0.35 + (q.y - bounds.min.y) / bounds.height().max(1.0) * 0.65).clamp(0.0, 1.0);
        let c = lerp(c1, c2, t);
        Color32::from_rgba_premultiplied((c.r() as u16 * tint.r() as u16 / 255) as u8, (c.g() as u16 * tint.g() as u16 / 255) as u8,
            (c.b() as u16 * tint.b() as u16 / 255) as u8, (c.a() as u16 * tint.a() as u16 / 255) as u8)
    };
    let uv = |q: Pos2| match tex { Some((_, u)) => { let n = (q - bounds.min) / bounds.size(); Pos2::new(u.min.x + n.x * u.width(), u.min.y + n.y * u.height()) } None => WHITE_UV };
    let c = bounds.center();
    m.vertices.push(Vertex { pos: c, uv: uv(c), color: col(c) });
    for q in pts { m.vertices.push(Vertex { pos: *q, uv: uv(*q), color: col(*q) }); }
    let n = pts.len() as u32;
    for i in 0..n { m.indices.extend([0, 1 + i, 1 + (i + 1) % n]); }
    p.add(Shape::mesh(m));
}

pub fn grad(p: &Painter, r: Rect, rad: f32, c1: Color32, c2: Color32) { fan(p, &rr_points(r, rad), r, c1, c2, None, Color32::WHITE); }

pub fn image_rr(p: &Painter, r: Rect, rad: f32, tex: TextureId, size: Vec2, tint: Color32) {
    let (w, h) = (size.x.max(1.0), size.y.max(1.0));
    let uv = if w > h { let d = (1.0 - h / w) / 2.0; Rect::from_min_max(Pos2::new(d, 0.0), Pos2::new(1.0 - d, 1.0)) }
             else { let d = (1.0 - w / h) / 2.0; Rect::from_min_max(Pos2::new(0.0, d), Pos2::new(1.0, 1.0 - d)) };
    fan(p, &rr_points(r, rad), r, Color32::WHITE, Color32::WHITE, Some((tex, uv)), tint);
}

/// Textured quad rotated about its centre (stacked tilted covers).
pub fn image_rot(p: &Painter, c: Pos2, side: f32, ang: f32, tex: TextureId, size: Vec2) {
    let r = Rect::from_center_size(Pos2::ZERO, Vec2::splat(side));
    let pts: Vec<Pos2> = rr_points(r, side * 0.07).into_iter().map(|q| { let (s, co) = ang.sin_cos(); c + Vec2::new(q.x * co - q.y * s, q.x * s + q.y * co) }).collect();
    let (w, h) = (size.x.max(1.0), size.y.max(1.0));
    let uvr = if w > h { let d = (1.0 - h / w) / 2.0; Rect::from_min_max(Pos2::new(d, 0.0), Pos2::new(1.0 - d, 1.0)) }
              else { let d = (1.0 - w / h) / 2.0; Rect::from_min_max(Pos2::new(0.0, d), Pos2::new(1.0, 1.0 - d)) };
    let mut m = Mesh::with_texture(tex);
    m.vertices.push(Vertex { pos: c, uv: uvr.center(), color: Color32::WHITE });
    for (i, q) in pts.iter().enumerate() {
        let local = rr_points(r, side * 0.07)[i];
        let n = (local - r.min) / r.size();
        m.vertices.push(Vertex { pos: *q, uv: Pos2::new(uvr.min.x + n.x * uvr.width(), uvr.min.y + n.y * uvr.height()), color: Color32::WHITE });
    }
    let n = pts.len() as u32;
    for i in 0..n { m.indices.extend([0, 1 + i, 1 + (i + 1) % n]); }
    p.add(Shape::mesh(m));
}

pub fn vinyl(p: &Painter, c: Pos2, r: f32) {
    p.circle_filled(c, r, Color32::from_rgb(42, 42, 44));
    for i in 1..6 { p.circle_stroke(c, r * (0.35 + i as f32 * 0.11), Stroke::new(1.0, Color32::from_rgb(58, 58, 60))); }
    p.circle_filled(c, r * 0.18, Color32::from_rgb(90, 88, 92));
}

pub fn star(p: &Painter, c: Pos2, r: f32, col: Color32) {
    let pts: Vec<Pos2> = (0..10).map(|i| { let a = -PI / 2.0 + i as f32 * TAU / 10.0; let rr = if i % 2 == 0 { r } else { r * 0.45 }; c + Vec2::new(a.cos(), a.sin()) * rr }).collect();
    p.add(Shape::convex_polygon(pts, col, Stroke::NONE));
}

pub fn nav_icon(p: &Painter, kind: usize, c: Pos2, s: f32, col: Color32) {
    let st = Stroke::new(2.2, col);
    match kind {
        0 => { p.add(Shape::convex_polygon(vec![c + Vec2::new(0.0, -s), c + Vec2::new(s, -s * 0.1), c + Vec2::new(s * 0.7, -s * 0.1), c + Vec2::new(s * 0.7, s * 0.85), c + Vec2::new(-s * 0.7, s * 0.85), c + Vec2::new(-s * 0.7, -s * 0.1), c + Vec2::new(-s, -s * 0.1)], col, Stroke::NONE)); }
        1 => star(p, c, s * 1.1, col),
        2 => { p.circle_stroke(c - Vec2::splat(s * 0.15), s * 0.7, st); p.line_segment([c + Vec2::splat(s * 0.35), c + Vec2::splat(s * 0.95)], st); }
        _ => { p.rect_stroke(Rect::from_center_size(c, Vec2::splat(s * 1.7)), 4.0, st); p.circle_filled(c + Vec2::new(-s * 0.15, s * 0.3), s * 0.25, col); p.line_segment([c + Vec2::new(s * 0.1, s * 0.3), c + Vec2::new(s * 0.1, -s * 0.5)], st); }
    }
}

pub fn cat_icon(p: &Painter, kind: usize, c: Pos2, s: f32) {
    let w = Color32::from_white_alpha(70); let st = Stroke::new(s * 0.07, Color32::from_white_alpha(120));
    match kind {
        0 => { p.rect_filled(Rect::from_center_size(c + Vec2::new(0.0, s * 0.2), Vec2::new(s * 0.9, s * 0.6)), 6.0, w); p.rect_filled(Rect::from_center_size(c + Vec2::new(0.0, -s * 0.3), Vec2::new(s * 0.9, s * 0.18)), 3.0, w); }
        1 => { p.rect_filled(Rect::from_center_size(c, Vec2::new(s * 0.8, s * 0.55)), s * 0.1, w); p.line_segment([c + Vec2::new(-s * 0.4, -s * 0.28), c + Vec2::new(0.0, s * 0.28)], st); p.line_segment([c + Vec2::new(s * 0.4, -s * 0.28), c + Vec2::new(0.0, s * 0.28)], st); }
        2 => { p.rect_filled(Rect::from_center_size(c + Vec2::new(0.0, -s * 0.15), Vec2::new(s * 0.4, s * 0.65)), s * 0.2, w); p.line_segment([c + Vec2::new(0.0, s * 0.35), c + Vec2::new(0.0, s * 0.6)], st); p.line_segment([c + Vec2::new(-s * 0.25, s * 0.6), c + Vec2::new(s * 0.25, s * 0.6)], st); }
        3 => { p.line_segment([c + Vec2::new(-s * 0.35, s * 0.2), c + Vec2::new(s * 0.35, -s * 0.2)], Stroke::new(s * 0.1, w)); p.circle_filled(c + Vec2::new(-s * 0.4, s * 0.23), s * 0.17, w); p.circle_filled(c + Vec2::new(s * 0.4, -s * 0.23), s * 0.17, w); }
        4 => { p.circle_stroke(c, s * 0.42, Stroke::new(s * 0.09, w)); p.circle_filled(c + Vec2::new(-s * 0.42, s * 0.15), s * 0.16, w); p.circle_filled(c + Vec2::new(s * 0.42, s * 0.15), s * 0.16, w); }
        5 => { p.circle_filled(c + Vec2::new(-s * 0.18, -s * 0.1), s * 0.25, w); p.circle_filled(c + Vec2::new(s * 0.18, -s * 0.1), s * 0.25, w); p.add(Shape::convex_polygon(vec![c + Vec2::new(-s * 0.4, 0.0), c + Vec2::new(s * 0.4, 0.0), c + Vec2::new(0.0, s * 0.5)], w, Stroke::NONE)); }
        6 => { p.circle_stroke(c, s * 0.42, st); p.line_segment([c - Vec2::new(s * 0.42, 0.0), c + Vec2::new(s * 0.42, 0.0)], st); p.line_segment([c - Vec2::new(0.0, s * 0.42), c + Vec2::new(0.0, s * 0.42)], st); p.circle_stroke(c, s * 0.2, st); }
        7 => { p.circle_filled(c + Vec2::new(0.0, -s * 0.05), s * 0.2, w); p.add(Shape::convex_polygon(vec![c + Vec2::new(-s * 0.5, s * 0.25), c + Vec2::new(s * 0.5, s * 0.25), c + Vec2::new(0.0, s * 0.45)], w, Stroke::NONE)); }
        _ => { p.circle_filled(c, s * 0.38, w); p.circle_filled(c + Vec2::new(s * 0.1, -s * 0.05), s * 0.12, Color32::from_white_alpha(40)); }
    }
}

pub fn icon_btn(ui: &mut egui::Ui, c: Pos2, r: f32, id: &str) -> egui::Response {
    ui.interact(Rect::from_center_size(c, Vec2::splat(r * 2.0)), ui.id().with(id), egui::Sense::click())
}
