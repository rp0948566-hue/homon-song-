//! The sign-in card: form on the left (logo, welcome, one-click Google button), art on the right.

use std::sync::atomic::Ordering;

use egui::{vec2, Align2, Color32, CornerRadius, Rect, Sense, Ui};

use super::{theme, widgets, App};
use crate::tr;

const ART: &[u8] = include_bytes!("../../assets/login_art.jpg");
const LOGO: &[u8] = include_bytes!("../../assets/icon/icon.png");

/// Draws the card at the width of `ui`. Starts the Google sign-in on the button.
pub(super) fn card(app: &mut App, ui: &mut Ui) {
    let busy = app.signing_in.load(Ordering::Relaxed);
    let w = ui.available_width().min(980.0);
    let h = 520.0;
    let (rect, _) = ui.allocate_exact_size(vec2(w, h), Sense::hover());
    let two = w >= 640.0;
    let left = if two { Rect::from_min_max(rect.min, egui::pos2(rect.center().x, rect.max.y)) } else { rect };
    let r = CornerRadius::same(20);
    ui.painter().rect_filled(rect, r, theme::glass_panel(0.55));
    if two {
        let right = Rect::from_min_max(egui::pos2(rect.center().x, rect.min.y), rect.max);
        let img = egui::Image::from_bytes("bytes://login_art.jpg", ART)
            .fit_to_exact_size(right.size())
            .corner_radius(CornerRadius { nw: 0, sw: 0, ne: 20, se: 20 })
            .maintain_aspect_ratio(false);
        img.paint_at(ui, right);
        ui.painter().text(egui::pos2(right.center().x, right.max.y - 28.0), Align2::CENTER_CENTER, tr!("login-tagline"), theme::semibold(14.0), Color32::from_white_alpha(210));
    }
    let inner = left.shrink2(vec2(40.0, 36.0));
    let mut sign_in = false;
    ui.scope_builder(egui::UiBuilder::new().max_rect(inner), |ui| {
        ui.set_width(inner.width());
        let logo = egui::Image::from_bytes("bytes://login_logo.png", LOGO).fit_to_exact_size(vec2(44.0, 44.0)).corner_radius(10);
        ui.add(logo);
        ui.add_space(22.0);
        ui.label(egui::RichText::new(tr!("login-title")).font(theme::bold(26.0)).color(theme::text()));
        ui.add_space(6.0);
        widgets::note(ui, tr!("login-desc"), theme::regular(13.5), theme::text_dim());
        ui.add_space(26.0);
        if busy {
            widgets::loader(ui);
            ui.add_space(6.0);
            widgets::note(ui, tr!("settings-sign-in-finish"), theme::regular(12.5), theme::text_dim());
        } else {
            sign_in = widgets::pill(ui, tr!("login-continue"), Some(crate::theme::icon::CIRCLE_USER), true).clicked();
            ui.add_space(16.0);
            ui.label(egui::RichText::new(tr!("login-or")).font(theme::regular(12.5)).color(theme::text_faint()));
            ui.add_space(6.0);
            if widgets::pill(ui, tr!("settings-paste-cookies"), None, false).clicked() {
                app.cookie_import_open = !app.cookie_import_open;
            }
        }
    });
    if app.cookie_import_open && !busy {
        ui.add_space(8.0);
        if super::account::cookie_paste_box(ui, &mut app.cookie_input, tr!("settings-cookie-instructions"), tr!("settings-cookie-hint"), "https://www.youtube.com/", busy) {
            let cookie = super::account::normalize_cookie_header(&app.cookie_input);
            if !cookie.is_empty() {
                app.backend.request(crate::backend::Req::SetCookie(cookie));
                app.cookie_input.clear();
                app.cookie_import_open = false;
            }
        }
    }
    if sign_in {
        app.start_sign_in(ui.ctx());
    }
}
