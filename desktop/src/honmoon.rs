//! Honmoon phone-app rules ported from the Android build (Opentune/core data/reco):
//! the 32-song starter set as a Home shelf, and the RegionFilter that keeps Bhojpuri,
//! Haryanvi and old songs out of picks and radio until the listener plays them. Seeds: `assets/honmoon/seeds.json`.

use crate::model::{Link, Shelf, ShelfKind, Thumb, Track};

const SEEDS: &str = include_str!("../assets/honmoon/seeds.json");
pub const TITLE: &str = "Curated for you";
pub const STRAP: &str = "From the Honmoon starter set";

const BUCKETS: &[(&str, &[&str])] = &[
    ("bhojpuri", &["bhojpuri", "khesari", "pawan singh", "neelkamal singh", "arvind akela", "kallu", "samar singh", "ritesh pandey", "shilpi raj", "dinesh lal", "bhojpuriya"]),
    ("haryanvi", &["haryanvi", "sapna choudhary", "renuka panwar", "masoom sharma", "ajay hooda", "vijay varma"]),
    ("old", &["old is gold", "old song", "old hindi", "evergreen", "purane", "purani", "60s", "70s", "80s", "90s", "kishore kumar", "mohammed rafi", "lata mangeshkar", "asha bhosle", "kumar sanu", "udit narayan", "alka yagnik", "r d burman"]),
];

/// Songs of a bucket played through in 30 days that unlock it (the phone's number).
const UNLOCK_THROUGHS: usize = 15;

#[derive(serde::Deserialize)]
struct Seed {
    #[serde(rename = "videoId")]
    id: String,
    title: String,
    artist: String,
    #[serde(rename = "thumbnailUrl")]
    thumb: String,
    #[serde(rename = "durationText")]
    dur: String,
}

fn secs(t: &str) -> Option<u32> {
    t.split(':').try_fold(0u32, |a, p| p.parse::<u32>().ok().map(|n| a * 60 + n))
}

/// The starter set as tracks.
pub fn seeds() -> Vec<Track> {
    let list: Vec<Seed> = serde_json::from_str(SEEDS).unwrap_or_default();
    list.into_iter()
        .map(|s| Track {
            id: s.id,
            title: s.title,
            artists: vec![Link { name: s.artist, id: None }],
            duration: secs(&s.dur),
            thumbs: vec![Thumb { url: s.thumb, width: 720, height: 405 }],
            ..Track::default()
        })
        .collect()
}

/// Home's "Curated for you" shelf.
pub fn shelf() -> Shelf {
    Shelf { title: TITLE.into(), strapline: Some(STRAP.into()), strap_thumb: None, own: false, speed_dial: false, kind: ShelfKind::Songs { tracks: seeds(), rows: 4, episodes: false } }
}

/// The wild regional bucket the text belongs to.
pub fn bucket_of(text: &str) -> Option<&'static str> {
    let t = text.to_lowercase();
    BUCKETS.iter().find(|(_, w)| w.iter().any(|k| t.contains(k))).map(|(b, _)| *b)
}

/// Buckets the listener plays enough to be shown them.
fn unlocked(dir: &std::path::Path) -> Vec<&'static str> {
    let query = || -> anyhow::Result<Vec<String>> {
        let db = rusqlite::Connection::open_with_flags(dir.join("history.db"), rusqlite::OpenFlags::SQLITE_OPEN_READ_ONLY)?;
        let since = std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH)?.as_millis() as i64 - 30 * 86_400_000;
        // Played through: 30 s at least, and 60% of the song or two minutes.
        let mut q = db.prepare(
            "SELECT s.title || ' ' || coalesce((SELECT group_concat(name, ' ') FROM song_artists a WHERE a.song_id = s.id), '')
             FROM plays p JOIN songs s ON s.id = p.song_id
             WHERE p.started_ms > ?1 AND p.heard_ms >= 30000 AND p.heard_ms >= min(coalesce(p.length_ms, s.length_ms) * 6 / 10, 120000)",
        )?;
        Ok(q.query_map([since], |r| r.get(0))?.collect::<Result<_, _>>()?)
    };
    let played = query().unwrap_or_default();
    BUCKETS.iter().map(|(b, _)| *b).filter(|b| played.iter().filter(|p| bucket_of(p) == Some(*b)).count() >= UNLOCK_THROUGHS).collect()
}

/// Drop songs of a bucket that is neither unlocked nor `asked` for (the bucket of the song the
/// user searched and started).
pub fn filter(dir: &std::path::Path, tracks: &mut Vec<Track>, asked: Option<&str>) {
    let open = unlocked(dir);
    tracks.retain(|t| bucket_of(&format!("{} {}", t.title, t.artist_line())).is_none_or(|b| open.contains(&b) || asked == Some(b)));
}

/// [`filter`] over Home: songs and cards go, and so does a shelf of such a bucket or left empty.
pub fn filter_shelves(dir: &std::path::Path, shelves: &mut Vec<Shelf>) {
    let open = unlocked(dir);
    let ok = |text: &str| bucket_of(text).is_none_or(|b| open.contains(&b));
    shelves.retain_mut(|s| {
        ok(&s.title)
            && match &mut s.kind {
                ShelfKind::Cards(cs) => {
                    cs.retain(|c| ok(&format!("{} {}", c.title, c.subtitle)));
                    !cs.is_empty()
                }
                ShelfKind::Songs { tracks, .. } => {
                    tracks.retain(|t| ok(&format!("{} {}", t.title, t.artist_line())));
                    !tracks.is_empty()
                }
            }
    });
}

/// The phone's mixing rule: the same artist doesn't play twice in a row where another can go between.
pub fn spread_artists(tracks: &mut Vec<Track>) {
    let key = |t: &Track| t.artists.first().map_or_else(|| t.id.clone(), |a| a.name.to_lowercase());
    for i in 1..tracks.len() {
        let last = key(&tracks[i - 1]);
        if let Some(j) = (i..tracks.len()).find(|&j| key(&tracks[j]) != last) {
            tracks[i..=j].rotate_right(1);
        }
    }
}

/// The phone's rule: nothing heard in the last three hours comes up again, unless that
/// would leave fewer than three.
pub fn not_recent(dir: &std::path::Path, tracks: &mut Vec<Track>) {
    let recent = || -> anyhow::Result<std::collections::HashSet<String>> {
        let db = rusqlite::Connection::open_with_flags(dir.join("history.db"), rusqlite::OpenFlags::SQLITE_OPEN_READ_ONLY)?;
        let since = std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH)?.as_millis() as i64 - 3 * 60 * 60_000;
        let mut q = db.prepare("SELECT song_id FROM plays WHERE started_ms > ?1")?;
        Ok(q.query_map([since], |r| r.get(0))?.collect::<Result<_, _>>()?)
    };
    let Ok(recent) = recent() else { return };
    if tracks.iter().filter(|t| !recent.contains(&t.id)).count() >= 3 {
        tracks.retain(|t| !recent.contains(&t.id));
    }
}

// ---- Taste: what the user plays, how often and how recently, from the local history. ----

use std::collections::HashMap;
use std::path::Path;
use std::sync::{Arc, Mutex};
use std::time::{Duration, Instant};

#[derive(Default)]
pub struct Taste {
    /// Words from titles and artists heard, weighted by completion and recency.
    pub words: HashMap<String, f64>,
    /// Distinct songs, newest first.
    pub recent: Vec<Track>,
    /// Counted plays in all.
    pub plays: usize,
}

static CACHE: Mutex<Option<(Instant, Arc<Taste>)>> = Mutex::new(None);

/// The taste profile, rebuilt from history.db at most every 4 seconds.
pub fn taste(dir: &Path) -> Arc<Taste> {
    let mut c = CACHE.lock().unwrap_or_else(|e| e.into_inner());
    if let Some((at, t)) = c.as_ref()
        && at.elapsed() < Duration::from_secs(4)
    {
        return t.clone();
    }
    let t = Arc::new(build(dir).unwrap_or_default());
    *c = Some((Instant::now(), t.clone()));
    t
}

fn words(text: &str) -> impl Iterator<Item = String> + '_ {
    text.to_lowercase().split(|c: char| !c.is_alphanumeric()).filter(|w| w.chars().count() >= 3 && !STOP.contains(w)).map(str::to_owned).collect::<Vec<_>>().into_iter()
}

const STOP: &[&str] = &["the", "and", "feat", "official", "video", "audio", "song", "songs", "lyrical", "lyrics", "full", "music", "from", "with", "for", "hits", "hit", "top", "best", "new"];

fn build(dir: &Path) -> anyhow::Result<Taste> {
    let db = rusqlite::Connection::open_with_flags(dir.join("history.db"), rusqlite::OpenFlags::SQLITE_OPEN_READ_ONLY)?;
    let now = std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH)?.as_millis() as f64;
    let mut q = db.prepare(
        "SELECT p.song_id, s.title, s.art, s.length_ms, p.started_ms, p.heard_ms, p.ended,
                (SELECT group_concat(name, ' & ') FROM song_artists a WHERE a.song_id = s.id)
         FROM plays p JOIN songs s ON s.id = p.song_id ORDER BY p.started_ms DESC LIMIT 3000",
    )?;
    let rows = q.query_map([], |r| {
        Ok((r.get::<_, String>(0)?, r.get::<_, String>(1)?, r.get::<_, Option<String>>(2)?, r.get::<_, Option<i64>>(3)?, r.get::<_, i64>(4)?, r.get::<_, i64>(5)?, r.get::<_, String>(6)?, r.get::<_, Option<String>>(7)?))
    })?;
    let mut t = Taste::default();
    let mut seen = std::collections::HashSet::new();
    for r in rows.flatten() {
        let (id, title, art, len, started, heard, ended, artists) = r;
        let artists = artists.unwrap_or_default();
        if seen.insert(id.clone()) && t.recent.len() < 12 && !heard.eq(&0) {
            t.recent.push(Track {
                id: id.clone(),
                title: title.clone(),
                artists: artists.split(" & ").filter(|a| !a.is_empty()).map(|a| Link { name: a.to_owned(), id: None }).collect(),
                duration: len.map(|l| (l / 1000) as u32),
                thumbs: art.map(|url| vec![Thumb { url, width: 720, height: 405 }]).unwrap_or_default(),
                ..Track::default()
            });
        }
        // Completion: a song heard through counts 1, a skip counts nothing.
        let done = len.filter(|&l| l > 0).map_or(0.5, |l| (heard as f64 / l as f64).min(1.0));
        if crate::history::skipped(heard.max(0) as u64, &ended) || done < 0.15 {
            continue;
        }
        let age_days = ((now - started as f64) / 86_400_000.0).max(0.0);
        // Half-life two weeks: new moods outweigh old ones; each replay adds on top.
        let w = done * 0.5f64.powf(age_days / 14.0);
        t.plays += 1;
        for k in words(&title).chain(words(&artists)) {
            *t.words.entry(k).or_default() += w;
        }
    }
    Ok(t)
}

/// How much the user's taste fits a Home shelf: its title and everything on it against the
/// words they play.
pub fn relevance(t: &Taste, s: &Shelf) -> f64 {
    let mut text = s.title.clone();
    match &s.kind {
        ShelfKind::Cards(cs) => {
            for c in cs {
                text.push(' ');
                text.push_str(&c.title);
                text.push(' ');
                text.push_str(&c.subtitle);
            }
        }
        ShelfKind::Songs { tracks, .. } => {
            for k in tracks {
                text.push(' ');
                text.push_str(&k.title);
                text.push(' ');
                text.push_str(&k.artist_line());
            }
        }
    }
    let mut seen = std::collections::HashSet::new();
    words(&text).filter(|w| seen.insert(w.clone())).map(|w| t.words.get(&w).copied().unwrap_or(0.0)).sum()
}

const NICHE: &[&str] = &[
    "tamil", "telugu", "tollywood", "kollywood", "punjabi", "haryanvi", "bhojpuri", "kannada", "malayalam", "marathi", "bengali", "gujarati", "bollywood", "hindi", "indian", "india's", "90s", "80s", "70s", "60s", "00s", "sentimental", "devotional", "ghazal", "k-pop", "kpop", "latin", "country", "classical",
];

/// Whether a shelf is a genre/language/era one the user must have shown interest in.
fn niche(title: &str) -> bool {
    let t = title.to_lowercase();
    NICHE.iter().any(|k| t.contains(k))
}

/// Shelf indexes in the order Home shows them: the user's vibe first, shuffled among
/// equals each launch; niche shelves they never touched are left out.
pub fn order(t: &Taste, shelves: &[Shelf]) -> Vec<usize> {
    if t.plays < 5 {
        return (0..shelves.len()).collect();
    }
    let seed = *SEED.get_or_init(|| std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).map_or(7, |d| d.as_nanos() as u64));
    let mut v: Vec<(usize, f64)> = shelves
        .iter()
        .enumerate()
        .filter_map(|(i, s)| {
            if s.title == TITLE {
                return Some((i, f64::MAX));
            }
            let r = relevance(t, s);
            if niche(&s.title) && r < 0.5 {
                return None;
            }
            let jitter = ((seed ^ (i as u64).wrapping_mul(0x9E37_79B9_7F4A_7C15)) >> 40) as f64 / 16_777_216.0;
            Some((i, r.min(1e6) + jitter))
        })
        .collect();
    v.sort_by(|a, b| b.1.total_cmp(&a.1));
    v.into_iter().map(|(i, _)| i).collect()
}

static SEED: std::sync::OnceLock<u64> = std::sync::OnceLock::new();

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn seeds_load() {
        assert_eq!(seeds().len(), 32);
        assert_eq!(secs("2:57"), Some(177));
    }
    #[test]
    fn filters_and_spreads() {
        let t = |id: &str, title: &str, artist: &str| Track { id: id.into(), title: title.into(), artists: vec![Link { name: artist.into(), id: None }], ..Track::default() };
        let none = std::path::Path::new("/nonexistent");
        let list = vec![t("1", "A", "X"), t("2", "B", "X"), t("3", "C", "Y"), t("4", "90s Hits", "Z"), t("5", "D", "Khesari Lal")];
        let mut v = list.clone();
        filter(none, &mut v, None);
        spread_artists(&mut v);
        assert_eq!(v.iter().map(|t| t.id.as_str()).collect::<Vec<_>>(), ["1", "3", "2"]);
        let mut v = list;
        filter(none, &mut v, Some("bhojpuri"));
        assert_eq!(v.len(), 4);
    }
    #[test]
    fn region_blocks() {
        assert_eq!(bucket_of("Sapna Choudhary live"), Some("haryanvi"));
        assert_eq!(bucket_of("Kalaastar Yo Yo Honey Singh"), None);
    }
}
