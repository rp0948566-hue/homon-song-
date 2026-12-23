//! Phone → desktop playlist transfer over the local Wi-Fi. The desktop shows a QR code with
//! its address and a one-time token; the phone app POSTs `{"playlists":[{"name","ids":[..]}]}`
//! to `/sync`. Progress (bytes, speed) is shared with the Settings page.

use std::io::{BufRead, BufReader, Read, Write};
use std::net::{TcpListener, TcpStream, UdpSocket};
use std::sync::{Mutex, OnceLock};
use std::time::Instant;

#[derive(Default)]
pub struct State {
    pub port: u16,
    pub ip: String,
    pub token: String,
    pub received: u64,
    pub total: u64,
    pub started: Option<Instant>,
    pub done: bool,
    pub from: String,
    /// Finished playlists waiting to be created: (name, video ids).
    pub inbox: Vec<(String, Vec<String>)>,
    pub error: Option<String>,
}

static STATE: OnceLock<Mutex<State>> = OnceLock::new();

pub fn state() -> &'static Mutex<State> {
    STATE.get_or_init(|| Mutex::new(State::default()))
}

fn lan_ip() -> String {
    UdpSocket::bind("0.0.0.0:0")
        .and_then(|s| s.connect("8.8.8.8:80").and_then(|_| s.local_addr()))
        .map(|a| a.ip().to_string())
        .unwrap_or_else(|_| "127.0.0.1".into())
}

/// Starts the receiver once; later calls do nothing.
pub fn ensure_started() {
    static ONCE: OnceLock<()> = OnceLock::new();
    ONCE.get_or_init(|| {
        let Ok(l) = TcpListener::bind("0.0.0.0:0") else { return };
        let port = l.local_addr().map(|a| a.port()).unwrap_or(0);
        let token = format!("{:016x}", rand_u64());
        {
            let mut s = state().lock().unwrap();
            s.port = port;
            s.ip = lan_ip();
            s.token = token;
        }
        std::thread::spawn(move || {
            for c in l.incoming().flatten() {
                std::thread::spawn(move || {
                    if let Err(e) = handle(c) {
                        state().lock().unwrap().error = Some(e.to_string());
                    }
                });
            }
        });
    });
}

fn rand_u64() -> u64 {
    use std::hash::{BuildHasher, Hasher};
    let mut h = std::collections::hash_map::RandomState::new().build_hasher();
    h.write_u128(std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).map_or(0, |d| d.as_nanos()));
    h.finish()
}

fn handle(mut c: TcpStream) -> std::io::Result<()> {
    let peer = c.peer_addr().map(|a| a.ip().to_string()).unwrap_or_default();
    let mut r = BufReader::new(c.try_clone()?);
    let mut line = String::new();
    r.read_line(&mut line)?;
    let ok_route = line.starts_with("POST /sync");
    let (mut len, mut token) = (0u64, String::new());
    loop {
        let mut h = String::new();
        if r.read_line(&mut h)? == 0 || h.trim().is_empty() {
            break;
        }
        if let Some((k, v)) = h.split_once(':') {
            match k.trim().to_ascii_lowercase().as_str() {
                "content-length" => len = v.trim().parse().unwrap_or(0),
                "x-token" => token = v.trim().to_owned(),
                _ => {}
            }
        }
    }
    let want = state().lock().unwrap().token.clone();
    if !ok_route || token != want {
        return c.write_all(b"HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\n\r\n");
    }
    {
        let mut s = state().lock().unwrap();
        (s.received, s.total, s.started, s.done, s.error, s.from) = (0, len, Some(Instant::now()), false, None, peer);
    }
    let mut body = Vec::with_capacity(len as usize);
    let mut buf = [0u8; 16 * 1024];
    while (body.len() as u64) < len {
        let n = r.read(&mut buf)?;
        if n == 0 {
            break;
        }
        body.extend_from_slice(&buf[..n]);
        state().lock().unwrap().received = body.len() as u64;
    }
    let v: serde_json::Value = serde_json::from_slice(&body).map_err(|e| std::io::Error::other(e.to_string()))?;
    let mut s = state().lock().unwrap();
    for p in v["playlists"].as_array().into_iter().flatten() {
        let name = p["name"].as_str().unwrap_or("Playlist").to_owned();
        let ids = p["ids"].as_array().into_iter().flatten().filter_map(|i| i.as_str().map(str::to_owned)).collect();
        s.inbox.push((name, ids));
    }
    s.done = true;
    drop(s);
    c.write_all(b"HTTP/1.1 200 OK\r\nContent-Length: 2\r\n\r\nok")
}
