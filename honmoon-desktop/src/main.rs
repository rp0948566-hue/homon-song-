mod ui;
mod yt;

use eframe::egui::{self, Color32, Pos2, Rect, RichText, Rounding, Stroke, TextureHandle, TextureId, Vec2};
use rodio::{Decoder, OutputStream, OutputStreamHandle, Sink};
use std::{collections::{HashMap, HashSet}, io::Cursor, sync::mpsc::{channel, Receiver, Sender}, time::Duration};
use yt::Song;

const BG: Color32 = Color32::from_rgb(12, 12, 14);
const CARD: Color32 = Color32::from_rgb(30, 28, 32);
const ACCENT: Color32 = Color32::from_rgb(255, 160, 90);
const MUTED: Color32 = Color32::from_rgb(160, 156, 162);
const MOBILE_W: f32 = 720.0;

#[derive(PartialEq, Clone, Copy)]
enum Tab { Home, Recommended, Search, Library }

enum Msg { Results(Vec<Song>), Img(String, Vec<u8>, [usize; 2]), Audio(String, Vec<u8>, f32), Err(String) }

// shortcut: no disk persistence, likes/plays reset on restart; add serde_json file if wanted.
struct App {
    tab: Tab,
    query: String,
    results: Vec<Song>,
    searching: bool,
    recent: Vec<Song>,
    liked: Vec<Song>,
    plays: HashMap<String, u32>,
    queue: Vec<Song>,
    qi: usize,
    cur: Option<Song>,
    loading: Option<String>,
    dur: f32,
    status: String,
    tex: HashMap<String, TextureHandle>,
    pending: HashSet<String>,
    tx: Sender<Msg>,
    rx: Receiver<Msg>,
    ctx: egui::Context,
    _stream: Option<OutputStream>,
    handle: Option<OutputStreamHandle>,
    sink: Option<Sink>,
}

impl App {
    fn new(cc: &eframe::CreationContext) -> Self {
        let mut v = egui::Visuals::dark();
        v.panel_fill = BG;
        v.window_fill = BG;
        for w in [&mut v.widgets.inactive, &mut v.widgets.hovered, &mut v.widgets.active] { w.rounding = Rounding::same(14.0); }
        v.selection.bg_fill = ACCENT;
        cc.egui_ctx.set_visuals(v);
        let (s, h) = match OutputStream::try_default() { Ok((s, h)) => (Some(s), Some(h)), Err(_) => (None, None) };
        let (tx, rx) = channel();
        let mut a = Self { tab: Tab::Home, query: String::new(), results: vec![], searching: false, recent: vec![], liked: vec![],
            plays: HashMap::new(), queue: vec![], qi: 0, cur: None, loading: None, dur: 0.0, status: String::new(), tex: HashMap::new(),
            pending: HashSet::new(), tx, rx, ctx: cc.egui_ctx.clone(), _stream: s, handle: h, sink: None };
        a.search("trending songs");
        a
    }

    fn spawn<F: FnOnce() -> Msg + Send + 'static>(&self, f: F) {
        let (tx, ctx) = (self.tx.clone(), self.ctx.clone());
        std::thread::spawn(move || { let _ = tx.send(f()); ctx.request_repaint(); });
    }

    fn search(&mut self, q: &str) {
        if q.trim().is_empty() { return }
        self.searching = true;
        let q = q.to_string();
        self.spawn(move || match yt::search(&q) { Ok(v) => Msg::Results(v), Err(e) => Msg::Err(format!("search: {e}")) });
    }

    fn play_from(&mut self, list: Vec<Song>, i: usize) {
        let Some(s) = list.get(i).cloned() else { return };
        self.queue = list;
        self.qi = i;
        if let Some(k) = self.sink.take() { k.stop(); }
        self.status = String::new();
        self.loading = Some(s.id.clone());
        self.cur = Some(s.clone());
        self.recent.retain(|x| x.id != s.id);
        self.recent.insert(0, s.clone());
        self.recent.truncate(20);
        *self.plays.entry(s.id.clone()).or_insert(0) += 1;
        self.spawn(move || match yt::audio(&s.id) { Ok((b, d)) => Msg::Audio(s.id, b, d), Err(e) => Msg::Err(format!("audio: {e}")) });
    }

    fn next(&mut self) {
        if self.queue.is_empty() { return }
        let n = (self.qi + 1) % self.queue.len();
        let q = self.queue.clone();
        self.play_from(q, n);
    }

    fn toggle(&self) { if let Some(s) = &self.sink { if s.is_paused() { s.play() } else { s.pause() } } }

    fn is_liked(&self, id: &str) -> bool { self.liked.iter().any(|x| x.id == id) }

    fn like(&mut self, s: &Song) {
        if self.is_liked(&s.id) { self.liked.retain(|x| x.id != s.id) } else { self.liked.insert(0, s.clone()) }
    }

    fn recommended(&self) -> Vec<Song> {
        let mut seen = HashSet::new();
        let mut v: Vec<Song> = self.recent.iter().chain(self.liked.iter()).filter(|s| seen.insert(s.id.clone())).cloned().collect();
        let score = |s: &Song| self.plays.get(&s.id).copied().unwrap_or(0) * 2 + self.is_liked(&s.id) as u32 * 3;
        v.retain(|s| self.plays.get(&s.id).copied().unwrap_or(0) >= 2 || self.is_liked(&s.id));
        v.sort_by_key(|s| std::cmp::Reverse(score(s)));
        v
    }

    fn drain(&mut self, ctx: &egui::Context) {
        while let Ok(m) = self.rx.try_recv() {
            match m {
                Msg::Results(v) => { self.results = v; self.searching = false; }
                Msg::Img(url, raw, size) => {
                    let img = egui::ColorImage::from_rgba_unmultiplied(size, &raw);
                    self.tex.insert(url.clone(), ctx.load_texture(url, img, egui::TextureOptions::LINEAR));
                }
                Msg::Audio(id, bytes, dur) => {
                    if self.loading.as_deref() != Some(id.as_str()) { continue }
                    self.loading = None;
                    self.dur = dur;
                    let (Some(h), Ok(dec)) = (&self.handle, Decoder::new(Cursor::new(bytes))) else { self.status = "cannot decode / no audio device".into(); continue };
                    if let Ok(sink) = Sink::try_new(h) { sink.append(dec); self.sink = Some(sink); }
                }
                Msg::Err(e) => { self.status = e; self.searching = false; self.loading = None; }
            }
        }
    }

    /// Texture for a cover url; starts a download the first time it is asked for.
    fn art(&mut self, url: &str) -> Option<(TextureId, Vec2)> {
        if url.is_empty() { return None }
        if let Some(t) = self.tex.get(url) { return Some((t.id(), t.size_vec2())) }
        if self.pending.insert(url.to_string()) {
            let u = url.to_string();
            self.spawn(move || match yt::image(&u) { Ok((b, s)) => Msg::Img(u, b, s), Err(_) => Msg::Img(u, vec![0; 4], [1, 1]) });
        }
        None
    }
}

fn hue(s: &str) -> Color32 {
    let h = s.bytes().fold(7u32, |a, b| a.wrapping_mul(31).wrapping_add(b as u32));
    Color32::from_rgb(80 + (h & 127) as u8, 60 + ((h >> 8) & 127) as u8, 80 + ((h >> 16) & 127) as u8)
}

fn cols(avail: f32, min: f32) -> usize { ((avail / min).floor() as usize).max(1) }

fn tile(ui: &mut egui::Ui, w: f32, title: &str, sub: &str, color: Color32) -> egui::Response {
    let (rect, resp) = ui.allocate_exact_size(Vec2::new(w, 84.0), egui::Sense::click());
    let fill = if resp.hovered() { CARD.gamma_multiply(1.4) } else { CARD };
    ui.painter().rect_filled(rect, Rounding::same(18.0), fill);
    let ic = Rect::from_min_size(rect.min + Vec2::splat(14.0), Vec2::splat(40.0));
    ui::grad(ui.painter(), ic, 12.0, color, color.gamma_multiply(0.6));
    ui.painter().text(rect.min + Vec2::new(66.0, 28.0), egui::Align2::LEFT_CENTER, title, egui::FontId::proportional(16.0), Color32::WHITE);
    ui.painter().text(rect.min + Vec2::new(66.0, 52.0), egui::Align2::LEFT_CENTER, sub, egui::FontId::proportional(12.5), MUTED);
    resp
}

const CATS: [&str; 9] = ["Bollywood", "Hip-hop", "Podcasts", "Workout", "Romance", "Party", "Focus", "Sad", "Chill"];

impl App {
    /// Song grid: square art + title + artist. Click plays the whole list from that song.
    fn grid(&mut self, ui: &mut egui::Ui, list: &[Song], min: f32) {
        let gap = 14.0;
        let n = cols(ui.available_width(), min);
        let w = (ui.available_width() - gap * (n as f32 - 1.0)) / n as f32;
        let mut clicked = None;
        for (ri, row) in list.chunks(n).enumerate() {
            ui.horizontal(|ui| {
                ui.spacing_mut().item_spacing.x = gap;
                for (ci, s) in row.iter().enumerate() {
                    ui.vertical(|ui| {
                        ui.set_width(w);
                        let (rect, resp) = ui.allocate_exact_size(Vec2::splat(w), egui::Sense::click());
                        match self.art(&s.thumb) {
                            Some((id, sz)) if sz.x > 1.0 => ui::image_rr(ui.painter(), rect, 18.0, id, sz, Color32::WHITE),
                            _ => ui::grad(ui.painter(), rect, 18.0, hue(&s.title), hue(&s.artist).gamma_multiply(0.5)),
                        }
                        if self.cur.as_ref().map_or(false, |c| c.id == s.id) {
                            ui.painter().rect_stroke(rect, Rounding::same(18.0), Stroke::new(2.5, ACCENT));
                        }
                        if resp.clicked() { clicked = Some(ri * n + ci); }
                        ui.add(egui::Label::new(RichText::new(&s.title).strong()).truncate());
                        ui.add(egui::Label::new(RichText::new(&s.artist).color(MUTED).small()).truncate());
                    });
                }
            });
            ui.add_space(10.0);
        }
        if let Some(i) = clicked { self.play_from(list.to_vec(), i); }
    }

    fn head(ui: &mut egui::Ui, t: &str) {
        ui.add_space(14.0);
        ui.label(RichText::new(t).size(22.0).strong());
        ui.add_space(6.0);
    }

    fn home(&mut self, ui: &mut egui::Ui) {
        ui.label(RichText::new("Honmoon").size(30.0).strong().color(ACCENT));
        ui.label(RichText::new("What's the mood?").color(MUTED));
        ui.add_space(8.0);
        ui.horizontal_wrapped(|ui| {
            for m in ["Chill", "Gym", "Focus", "Party", "Sad", "Romance"] {
                if ui.add(egui::Button::new(RichText::new(m).color(Color32::WHITE)).fill(CARD).rounding(Rounding::same(20.0))).clicked() {
                    self.query = format!("{m} songs");
                    let q = self.query.clone();
                    self.search(&q);
                    self.tab = Tab::Search;
                }
            }
        });
        Self::head(ui, "Shortcuts");
        let gap = 12.0;
        let n = cols(ui.available_width(), 260.0);
        let w = (ui.available_width() - gap * (n as f32 - 1.0)) / n as f32;
        let items = [("Liked Music", "Songs you like", Color32::from_rgb(200, 90, 180), 0), ("Recommended", "Your replays", ACCENT, 1),
                     ("Search", "Find anything", Color32::from_rgb(120, 110, 100), 2), ("Library", "Everything saved", Color32::from_rgb(110, 100, 120), 3)];
        for row in items.chunks(n) {
            ui.horizontal(|ui| {
                ui.spacing_mut().item_spacing.x = gap;
                for (t, s, c, k) in row {
                    if tile(ui, w, t, s, *c).clicked() { self.tab = [Tab::Library, Tab::Recommended, Tab::Search, Tab::Library][*k]; }
                }
            });
            ui.add_space(gap);
        }
        Self::head(ui, "Recently played");
        let r = self.recent.clone();
        if r.is_empty() { ui.label(RichText::new("Nothing yet. Tap a song in Search.").color(MUTED)); } else { self.grid(ui, &r, 170.0); }
        Self::head(ui, "Trending");
        let t = self.results.clone();
        if t.is_empty() && self.searching { ui.spinner(); } else { self.grid(ui, &t, 170.0); }
    }

    fn recommended_tab(&mut self, ui: &mut egui::Ui) {
        ui.label(RichText::new("Recommended").size(28.0).strong());
        ui.label(RichText::new("Ranks up songs you replay or like, not one-off plays.").color(MUTED));
        ui.add_space(10.0);
        let v = self.recommended();
        if v.is_empty() { ui.label(RichText::new("Play a song 2+ times, or like one, to start learning.").color(MUTED)); } else { self.grid(ui, &v, 170.0); }
    }

    fn search_tab(&mut self, ui: &mut egui::Ui) {
        let r = ui.add(egui::TextEdit::singleline(&mut self.query).hint_text("Songs, artists, albums").desired_width(f32::INFINITY).margin(Vec2::new(14.0, 12.0)));
        if r.lost_focus() && ui.input(|i| i.key_pressed(egui::Key::Enter)) { let q = self.query.clone(); self.search(&q); }
        ui.add_space(12.0);
        if self.query.trim().is_empty() {
            Self::head(ui, "Browse all");
            let gap = 12.0;
            let n = cols(ui.available_width(), 170.0);
            let w = (ui.available_width() - gap * (n as f32 - 1.0)) / n as f32;
            for (ri, row) in CATS.chunks(n).enumerate() {
                ui.horizontal(|ui| {
                    ui.spacing_mut().item_spacing.x = gap;
                    for (ci, name) in row.iter().enumerate() {
                        let (rect, resp) = ui.allocate_exact_size(Vec2::new(w, 86.0), egui::Sense::click());
                        let k = ri * n + ci;
                        let c = hue(name);
                        ui::grad(ui.painter(), rect, 16.0, c, c.gamma_multiply(0.55));
                        ui.painter().text(rect.min + Vec2::new(14.0, 16.0), egui::Align2::LEFT_TOP, name, egui::FontId::proportional(17.0), Color32::WHITE);
                        ui::cat_icon(ui.painter(), k % 9, rect.max - Vec2::new(34.0, 30.0), 56.0);
                        if resp.clicked() { self.query = format!("{name} songs"); let q = self.query.clone(); self.search(&q); }
                    }
                });
                ui.add_space(gap);
            }
        } else if self.searching { ui.spinner(); } else {
            let v = self.results.clone();
            self.grid(ui, &v, 170.0);
        }
    }

    fn library_tab(&mut self, ui: &mut egui::Ui) {
        ui.label(RichText::new("Library").size(28.0).strong());
        Self::head(ui, "Liked Music");
        let l = self.liked.clone();
        if l.is_empty() { ui.label(RichText::new("Tap the star in the player to like a song.").color(MUTED)); } else { self.grid(ui, &l, 170.0); }
        Self::head(ui, "Recents");
        let r = self.recent.clone();
        if r.is_empty() { ui.label(RichText::new("Nothing played yet.").color(MUTED)); } else { self.grid(ui, &r, 170.0); }
    }

    fn mini_player(&mut self, ui: &mut egui::Ui) {
        let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 64.0), egui::Sense::hover());
        let p = ui.painter().clone();
        ui::grad(&p, rect, 22.0, Color32::from_rgb(110, 70, 48), Color32::from_rgb(70, 44, 34));
        let cover = Rect::from_min_size(rect.min + Vec2::splat(10.0), Vec2::splat(44.0));
        let cur = self.cur.clone();
        match cur.as_ref().and_then(|s| self.art(&s.thumb)) {
            Some((id, sz)) if sz.x > 1.0 => ui::image_rr(&p, cover, 10.0, id, sz, Color32::WHITE),
            _ => ui::vinyl(&p, cover.center(), 22.0),
        }
        let (title, artist) = cur.as_ref().map_or(("Nothing playing".to_string(), String::new()), |s| (s.title.clone(), s.artist.clone()));
        let sub = if !self.status.is_empty() { self.status.clone() } else if self.loading.is_some() { "Loading…".into() } else { artist };
        let clip = p.with_clip_rect(Rect::from_min_max(rect.min + Vec2::new(62.0, 0.0), rect.max - Vec2::new(150.0, 0.0)));
        clip.text(rect.min + Vec2::new(64.0, 22.0), egui::Align2::LEFT_CENTER, title, egui::FontId::proportional(15.0), Color32::WHITE);
        clip.text(rect.min + Vec2::new(64.0, 42.0), egui::Align2::LEFT_CENTER, sub, egui::FontId::proportional(12.0), Color32::from_white_alpha(170));

        let paused = self.sink.as_ref().map_or(true, |s| s.is_paused());
        let y = rect.center().y;
        let (cs, cp, cn) = (Pos2::new(rect.max.x - 120.0, y), Pos2::new(rect.max.x - 75.0, y), Pos2::new(rect.max.x - 30.0, y));
        if let Some(s) = &cur {
            let liked = self.is_liked(&s.id);
            ui::star(&p, cs, 10.0, if liked { ACCENT } else { Color32::from_white_alpha(120) });
            if ui::icon_btn(ui, cs, 16.0, "like").clicked() { let s = s.clone(); self.like(&s); }
        }
        if paused { p.add(egui::Shape::convex_polygon(vec![cp + Vec2::new(-6.0, -9.0), cp + Vec2::new(-6.0, 9.0), cp + Vec2::new(9.0, 0.0)], Color32::WHITE, Stroke::NONE)); }
        else { for dx in [-6.0, 2.0] { p.rect_filled(Rect::from_min_size(cp + Vec2::new(dx, -9.0), Vec2::new(4.0, 18.0)), 1.0, Color32::WHITE); } }
        if ui::icon_btn(ui, cp, 18.0, "pp").clicked() { self.toggle(); }
        p.add(egui::Shape::convex_polygon(vec![cn + Vec2::new(-8.0, -8.0), cn + Vec2::new(-8.0, 8.0), cn + Vec2::new(5.0, 0.0)], Color32::WHITE, Stroke::NONE));
        p.rect_filled(Rect::from_min_size(cn + Vec2::new(6.0, -8.0), Vec2::new(2.5, 16.0)), 1.0, Color32::WHITE);
        if ui::icon_btn(ui, cn, 16.0, "nx").clicked() { self.next(); }

        if let (Some(s), true) = (&self.sink, self.dur > 0.0) {
            let f = (s.get_pos().as_secs_f32() / self.dur).clamp(0.0, 1.0);
            let bar = Rect::from_min_size(Pos2::new(rect.min.x + 18.0, rect.max.y - 5.0), Vec2::new((rect.width() - 36.0) * f, 2.5));
            p.rect_filled(bar, 1.0, ACCENT);
        }
    }

    fn nav(&mut self, ui: &mut egui::Ui, vertical: bool) {
        let tabs = [(Tab::Home, "Home"), (Tab::Recommended, "Recommended"), (Tab::Search, "Search"), (Tab::Library, "Library")];
        let (w, h) = if vertical { (ui.available_width(), 44.0) } else { (ui.available_width() / 4.0, 52.0) };
        let place = |ui: &mut egui::Ui, k: usize, t: Tab, n: &str, this: &mut Self| {
            let (rect, resp) = ui.allocate_exact_size(Vec2::new(w - if vertical { 0.0 } else { 6.0 }, h), egui::Sense::click());
            let on = this.tab == t;
            let col = if on { Color32::BLACK } else { Color32::from_gray(200) };
            if on { ui.painter().rect_filled(rect, Rounding::same(18.0), ACCENT); }
            if vertical {
                ui::nav_icon(ui.painter(), k, rect.left_center() + Vec2::new(22.0, 0.0), 8.0, col);
                ui.painter().text(rect.left_center() + Vec2::new(46.0, 0.0), egui::Align2::LEFT_CENTER, n, egui::FontId::proportional(15.0), col);
            } else {
                ui::nav_icon(ui.painter(), k, rect.center_top() + Vec2::new(0.0, 18.0), 8.0, col);
                ui.painter().text(rect.center_bottom() - Vec2::new(0.0, 10.0), egui::Align2::CENTER_CENTER, n, egui::FontId::proportional(11.5), col);
            }
            if resp.clicked() { this.tab = t; }
        };
        if vertical { for (k, (t, n)) in tabs.into_iter().enumerate() { place(ui, k, t, n, self); } }
        else { ui.horizontal(|ui| { ui.spacing_mut().item_spacing.x = 6.0; for (k, (t, n)) in tabs.into_iter().enumerate() { place(ui, k, t, n, self); } }); }
    }
}

impl eframe::App for App {
    fn update(&mut self, ctx: &egui::Context, _: &mut eframe::Frame) {
        self.drain(ctx);
        let w = ctx.screen_rect().width();
        let mobile = w < MOBILE_W;
        if self.loading.is_none() && self.cur.is_some() && self.sink.as_ref().map_or(false, |s| s.empty()) { self.next(); }
        ctx.request_repaint_after(Duration::from_millis(500));

        if mobile {
            egui::TopBottomPanel::bottom("nav").frame(egui::Frame::none().fill(BG).inner_margin(egui::Margin::same(10.0))).show(ctx, |ui| {
                self.mini_player(ui);
                ui.add_space(6.0);
                self.nav(ui, false);
            });
        } else {
            egui::SidePanel::left("side").exact_width((w * 0.2).clamp(180.0, 260.0))
                .frame(egui::Frame::none().fill(BG).inner_margin(egui::Margin::same(14.0))).show(ctx, |ui| {
                ui.label(RichText::new("Honmoon").size(24.0).strong().color(ACCENT));
                ui.add_space(14.0);
                self.nav(ui, true);
            });
            egui::TopBottomPanel::bottom("mini").frame(egui::Frame::none().fill(BG).inner_margin(egui::Margin::same(12.0))).show(ctx, |ui| self.mini_player(ui));
        }
        egui::CentralPanel::default().frame(egui::Frame::none().fill(BG).inner_margin(egui::Margin::symmetric(if mobile { 14.0 } else { 28.0 }, 14.0))).show(ctx, |ui| {
            egui::ScrollArea::vertical().auto_shrink([false; 2]).show(ui, |ui| match self.tab {
                Tab::Home => self.home(ui),
                Tab::Recommended => self.recommended_tab(ui),
                Tab::Search => self.search_tab(ui),
                Tab::Library => self.library_tab(ui),
            });
        });
    }
}

fn main() -> eframe::Result {
    let opts = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default().with_inner_size([1100.0, 760.0]).with_min_inner_size([360.0, 560.0]).with_title("Honmoon"),
        ..Default::default()
    };
    eframe::run_native("Honmoon", opts, Box::new(|cc| Ok(Box::new(App::new(cc)))))
}
