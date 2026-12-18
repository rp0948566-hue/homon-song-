use serde_json::{json, Value};

#[derive(Clone, Debug)]
pub struct Song { pub id: String, pub title: String, pub artist: String, pub thumb: String }

const UA: &str = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36";

fn walk<'a>(v: &'a Value, key: &str, out: &mut Vec<&'a Value>) {
    match v {
        Value::Object(m) => for (k, x) in m { if k == key { out.push(x) } else { walk(x, key, out) } },
        Value::Array(a) => for x in a { walk(x, key, out) },
        _ => {}
    }
}

pub fn big(url: &str) -> String {
    match url.find("=w") { Some(i) => format!("{}=w544-h544-l90-rj", &url[..i]), None => url.to_string() }
}

pub fn search(q: &str) -> Result<Vec<Song>, String> {
    let body = json!({
        "context": {"client": {"clientName": "WEB_REMIX", "clientVersion": "1.20250101.01.00", "hl": "en", "gl": "IN"}},
        "query": q, "params": "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"
    });
    let r: Value = ureq::post("https://music.youtube.com/youtubei/v1/search?prettyPrint=false")
        .set("User-Agent", UA).set("Origin", "https://music.youtube.com")
        .send_json(body).map_err(|e| e.to_string())?.into_json().map_err(|e| e.to_string())?;
    let mut items = vec![];
    walk(&r, "musicResponsiveListItemRenderer", &mut items);
    let mut out = vec![];
    for it in items {
        let mut ids = vec![]; walk(it, "videoId", &mut ids);
        let Some(id) = ids.first().and_then(|v| v.as_str()) else { continue };
        let cols = it["flexColumns"].as_array().cloned().unwrap_or_default();
        let runs = |i: usize| -> Vec<String> {
            cols.get(i).and_then(|c| c["musicResponsiveListItemFlexColumnRenderer"]["text"]["runs"].as_array())
                .map(|a| a.iter().filter_map(|r| r["text"].as_str().map(String::from)).collect()).unwrap_or_default()
        };
        let title = runs(0).join("");
        let sub = runs(1);
        let artist = sub.iter().filter(|s| s.as_str() != " • " && !s.contains(':') && !matches!(s.as_str(), "Song" | "Video")).take(2).cloned().collect::<Vec<_>>().join(", ");
        let mut th = vec![]; walk(&it["thumbnail"], "url", &mut th);
        let thumb = th.last().and_then(|v| v.as_str()).map(big).unwrap_or_default();
        if !title.is_empty() { out.push(Song { id: id.into(), title, artist, thumb }); }
    }
    Ok(out)
}

/// Returns (audio bytes, duration seconds). Uses the ANDROID_VR client, which serves direct URLs.
pub fn audio(id: &str) -> Result<(Vec<u8>, f32), String> {
    let body = json!({
        "context": {"client": {"clientName": "ANDROID_VR", "clientVersion": "1.60.19", "deviceMake": "Oculus", "deviceModel": "Quest 3",
            "androidSdkVersion": 32, "osName": "Android", "osVersion": "12L", "hl": "en", "gl": "IN",
            "userAgent": "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"}},
        "videoId": id, "contentCheckOk": true, "racyCheckOk": true
    });
    let r: Value = ureq::post("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
        .set("User-Agent", "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip")
        .send_json(body).map_err(|e| e.to_string())?.into_json().map_err(|e| e.to_string())?;
    let fmts = r["streamingData"]["adaptiveFormats"].as_array().ok_or("no streams")?;
    let f = fmts.iter().filter(|f| f["mimeType"].as_str().map_or(false, |m| m.starts_with("audio/mp4")) && f["url"].is_string())
        .max_by_key(|f| f["bitrate"].as_u64().unwrap_or(0)).ok_or("no direct m4a url")?;
    let url = f["url"].as_str().unwrap();
    let total: usize = f["contentLength"].as_str().and_then(|s| s.parse().ok()).ok_or("no length")?;
    let dur: f32 = f["approxDurationMs"].as_str().and_then(|s| s.parse::<f32>().ok()).unwrap_or(0.0) / 1000.0;
    let mut data = Vec::with_capacity(total);
    while data.len() < total {
        let end = (data.len() + 1_000_000).min(total) - 1;
        let resp = ureq::get(&format!("{url}&range={}-{}", data.len(), end))
            .set("User-Agent", "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip")
            .call().map_err(|e| e.to_string())?;
        let mut chunk = vec![]; resp.into_reader().read_to_end(&mut chunk).map_err(|e| e.to_string())?;
        if chunk.is_empty() { break }
        data.extend(chunk);
    }
    Ok((data, dur))
}

pub fn image(url: &str) -> Result<(Vec<u8>, [usize; 2]), String> {
    let mut b = vec![];
    ureq::get(url).set("User-Agent", UA).call().map_err(|e| e.to_string())?.into_reader().read_to_end(&mut b).map_err(|e| e.to_string())?;
    let im = ::image::load_from_memory(&b).map_err(|e| e.to_string())?.to_rgba8();
    let s = [im.width() as usize, im.height() as usize];
    Ok((im.into_raw(), s))
}

use std::io::Read;
