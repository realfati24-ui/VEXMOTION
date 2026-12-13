// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

//! Reads an Alight Motion project (its scene XML, the file the app's
//! Export > XML writes) and makes of it the JSON of an edit that
//! [`crate::import`] already knows how to open. Going through that one
//! door keeps every rule of the model: what the XML held that this
//! version cannot play comes out as a plain note, never as a broken
//! document.
//!
//! # What is carried over
//!
//! The frame (its size, its rate, its background colour); the layers that
//! show a picture, a video or a sound, a text or a basic shape, each at
//! its start and end, on lanes that keep the stacking order; where it
//! sits, how big and how turned it is, and its opacity, with their keys
//! and the cubic easing between them; a layer's blend mode (the ones this
//! version has), its in-point and its speed; a text's words, size, colour,
//! alignment, wrapping, outline and shadow; a shape's figure, size, fill,
//! gradient and outline; the layers of a nested scene, placed on the one
//! timeline.
//!
//! # What is not
//!
//! The XML holds no media, only where it was. Each file becomes a
//! placeholder, a stand-in for the person's own to replace. Effects,
//! masks, cameras, null layers, freehand drawings, outline shapes and
//! speed curves are not carried over; each layer that had one is named in
//! a note. Nothing is dropped without a note.
//!
//! The XML is read by a small reader of its own: no DTD, no entities but
//! the five of XML and numbers, and nothing is fetched.

use std::collections::{HashMap, HashSet};

use serde_json::{Map, Value, json};

/// How deep a nested scene may sit in another before it is left out.
const MAX_NESTING: usize = 8;
/// How many layers one project may bring; past it the rest are left out.
const MAX_LAYERS: usize = 4000;
/// The cap height of a letter as a share of its font size.
const CAP_HEIGHT: f64 = 0.72;

/// A project of Alight Motion, made the JSON of an edit.
#[derive(Debug)]
pub struct Converted {
    /// The edit, in the JSON an earlier Concat saved: [`crate::import`]
    /// opens it as it opens a project of that Concat.
    pub edit: Value,
    /// The frame's width in pixels.
    pub width: u32,
    /// The frame's height in pixels.
    pub height: u32,
    /// The frame rate's numerator.
    pub rate_num: u32,
    /// The frame rate's denominator.
    pub rate_den: u32,
    /// What was carried over approximately or not at all: the place in
    /// the project, and what became of it.
    pub notes: Vec<(String, String)>,
}

/// Whether `text` is an Alight Motion scene: XML whose first element,
/// within the first few thousand letters, is `scene`.
pub fn is_alight_xml(text: &str) -> bool {
    let head = match text.char_indices().nth(65_536) {
        Some((end, _)) => &text[..end],
        None => text,
    };
    let head = head.trim_start_matches('\u{feff}').trim_start();
    if !head.starts_with('<') {
        return false;
    }
    let mut rest = head;
    // Past the declaration, comments and a doctype, to the first element.
    loop {
        rest = rest.trim_start();
        if let Some(after) = rest.strip_prefix("<?") {
            match after.find("?>") {
                Some(end) => rest = &after[end + 2..],
                None => return false,
            }
        } else if let Some(after) = rest.strip_prefix("<!--") {
            match after.find("-->") {
                Some(end) => rest = &after[end + 3..],
                None => return false,
            }
        } else if let Some(after) = rest.strip_prefix("<!") {
            match after.find('>') {
                Some(end) => rest = &after[end + 1..],
                None => return false,
            }
        } else {
            break;
        }
    }
    match rest.strip_prefix("<scene") {
        Some(after) => after
            .chars()
            .next()
            .is_some_and(|c| c.is_whitespace() || c == '>' || c == '/'),
        None => false,
    }
}

// --- A small XML reader --------------------------------------------------------

/// One element of the XML.
#[derive(Debug, Default, Clone)]
struct Node {
    name: String,
    attrs: Vec<(String, String)>,
    children: Vec<Node>,
    text: String,
}

impl Node {
    fn attr(&self, key: &str) -> Option<&str> {
        self.attrs
            .iter()
            .find(|(name, _)| name == key)
            .map(|(_, value)| value.as_str())
    }

    fn child(&self, name: &str) -> Option<&Node> {
        self.children.iter().find(|child| child.name == name)
    }

    fn kids<'a>(&'a self, name: &'a str) -> impl Iterator<Item = &'a Node> + 'a {
        self.children.iter().filter(move |child| child.name == name)
    }
}

/// How deep the XML itself may nest.
const MAX_DEPTH: usize = 128;

struct Reader<'a> {
    src: &'a str,
    pos: usize,
}

impl<'a> Reader<'a> {
    fn rest(&self) -> &'a str {
        &self.src[self.pos..]
    }

    fn skip_space(&mut self) {
        let rest = self.rest();
        self.pos += rest.len() - rest.trim_start().len();
    }

    fn starts_with(&self, prefix: &str) -> bool {
        self.rest().starts_with(prefix)
    }

    /// Moves past the next `end`, or fails.
    fn skip_past(&mut self, end: &str, what: &str) -> Result<(), String> {
        match self.rest().find(end) {
            Some(at) => {
                self.pos += at + end.len();
                Ok(())
            }
            None => Err(format!("the XML ends inside {what}")),
        }
    }

    /// A name: up to a space, `=`, `/` or `>`.
    fn name(&mut self) -> String {
        let rest = self.rest();
        let end = rest
            .find(|c: char| c.is_whitespace() || matches!(c, '=' | '/' | '>'))
            .unwrap_or(rest.len());
        self.pos += end;
        rest[..end].to_owned()
    }

    fn element(&mut self, depth: usize) -> Result<Node, String> {
        if depth > MAX_DEPTH {
            return Err("the XML nests deeper than a project does".to_owned());
        }
        if !self.starts_with("<") {
            return Err("the XML has text where an element should be".to_owned());
        }
        self.pos += 1;
        let mut node = Node {
            name: self.name(),
            ..Node::default()
        };
        if node.name.is_empty() {
            return Err("the XML has an element with no name".to_owned());
        }
        // Its attributes.
        loop {
            self.skip_space();
            if self.starts_with("/>") {
                self.pos += 2;
                return Ok(node);
            }
            if self.starts_with(">") {
                self.pos += 1;
                break;
            }
            if self.rest().is_empty() {
                return Err(format!("the XML ends inside <{}>", node.name));
            }
            let key = self.name();
            if key.is_empty() {
                return Err(format!("the XML has a stray letter inside <{}>", node.name));
            }
            self.skip_space();
            if !self.starts_with("=") {
                return Err(format!("the attribute {key} of <{}> has no value", node.name));
            }
            self.pos += 1;
            self.skip_space();
            let quote = match self.rest().chars().next() {
                Some(q @ ('"' | '\'')) => q,
                _ => {
                    return Err(format!(
                        "the attribute {key} of <{}> is not quoted",
                        node.name
                    ));
                }
            };
            self.pos += 1;
            let rest = self.rest();
            let Some(end) = rest.find(quote) else {
                return Err(format!("the attribute {key} of <{}> is not closed", node.name));
            };
            let value = unescape(&rest[..end]);
            self.pos += end + 1;
            node.attrs.push((key, value));
        }
        // Its content.
        loop {
            if self.rest().is_empty() {
                return Err(format!("the XML ends inside <{}>", node.name));
            }
            if self.starts_with("</") {
                self.pos += 2;
                let close = self.name();
                self.skip_space();
                if !self.starts_with(">") {
                    return Err(format!("the end of <{}> is not closed", node.name));
                }
                self.pos += 1;
                if close != node.name {
                    return Err(format!(
                        "<{}> is closed by </{close}>, which does not match",
                        node.name
                    ));
                }
                return Ok(node);
            } else if self.starts_with("<!--") {
                self.skip_past("-->", "a comment")?;
            } else if self.starts_with("<![CDATA[") {
                self.pos += "<![CDATA[".len();
                let rest = self.rest();
                let Some(end) = rest.find("]]>") else {
                    return Err("the XML ends inside a CDATA section".to_owned());
                };
                node.text.push_str(&rest[..end]);
                self.pos += end + 3;
            } else if self.starts_with("<?") {
                self.skip_past("?>", "an instruction")?;
            } else if self.starts_with("<") {
                let child = self.element(depth + 1)?;
                node.children.push(child);
            } else {
                let rest = self.rest();
                let end = rest.find('<').unwrap_or(rest.len());
                node.text.push_str(&unescape(&rest[..end]));
                self.pos += end;
            }
        }
    }
}

/// The text with the five entities of XML and numeric references read.
fn unescape(text: &str) -> String {
    if !text.contains('&') {
        return text.to_owned();
    }
    let mut out = String::with_capacity(text.len());
    let mut rest = text;
    while let Some(at) = rest.find('&') {
        out.push_str(&rest[..at]);
        let after = &rest[at + 1..];
        let read = after.find(';').filter(|end| *end <= 10).and_then(|end| {
            let entity = &after[..end];
            let letter = match entity {
                "amp" => Some('&'),
                "lt" => Some('<'),
                "gt" => Some('>'),
                "quot" => Some('"'),
                "apos" => Some('\''),
                other => other.strip_prefix('#').and_then(|number| {
                    let code = match number.strip_prefix(['x', 'X']) {
                        Some(hex) => u32::from_str_radix(hex, 16).ok(),
                        None => number.parse::<u32>().ok(),
                    };
                    code.and_then(char::from_u32)
                }),
            };
            letter.map(|letter| (letter, end))
        });
        match read {
            Some((letter, end)) => {
                out.push(letter);
                rest = &after[end + 1..];
            }
            None => {
                out.push('&');
                rest = after;
            }
        }
    }
    out.push_str(rest);
    out
}

/// The document's root element.
fn parse(text: &str) -> Result<Node, String> {
    let mut reader = Reader {
        src: text.trim_start_matches('\u{feff}'),
        pos: 0,
    };
    loop {
        reader.skip_space();
        if reader.starts_with("<?") {
            reader.skip_past("?>", "the declaration")?;
        } else if reader.starts_with("<!--") {
            reader.skip_past("-->", "a comment")?;
        } else if reader.starts_with("<!") {
            reader.skip_past(">", "the doctype")?;
        } else {
            break;
        }
    }
    reader.element(0)
}

// --- Reading values ------------------------------------------------------------

/// Milliseconds written in an attribute, as seconds; zero when there are
/// none or they are no number.
fn secs(text: Option<&str>) -> f64 {
    text.and_then(|t| t.trim().parse::<f64>().ok())
        .filter(|v| v.is_finite())
        .unwrap_or(0.0)
        / 1000.0
}

/// A list of numbers, `x,y,z`.
fn numbers(text: &str) -> Vec<f64> {
    text.split(',')
        .filter_map(|part| part.trim().parse::<f64>().ok())
        .filter(|v| v.is_finite())
        .collect()
}

/// A pair written `x,y`, or `or` for what is missing.
fn pair(text: &str, or: (f64, f64)) -> (f64, f64) {
    let n = numbers(text);
    (
        n.first().copied().unwrap_or(or.0),
        n.get(1).copied().unwrap_or(or.1),
    )
}

/// A colour written `#AARRGGBB` (or `#RRGGBB`), as the `#rrggbbaa` this
/// version reads; a fully opaque one is `#rrggbb`.
fn colour(text: &str) -> Option<String> {
    let hex = text.trim().strip_prefix('#')?;
    if !hex.chars().all(|c| c.is_ascii_hexdigit()) {
        return None;
    }
    match hex.len() {
        6 => Some(format!("#{}", hex.to_ascii_lowercase())),
        8 => {
            let (alpha, rgb) = hex.split_at(2);
            if alpha.eq_ignore_ascii_case("ff") {
                Some(format!("#{}", rgb.to_ascii_lowercase()))
            } else {
                Some(format!(
                    "#{}{}",
                    rgb.to_ascii_lowercase(),
                    alpha.to_ascii_lowercase()
                ))
            }
        }
        _ => None,
    }
}

/// The frame rate as an exact fraction: a slowed rate is its fraction
/// over 1001.
fn rate_of(fps: f64) -> (u32, u32) {
    for base in [24_u32, 30, 48, 60, 120] {
        let slowed = f64::from(base) * 1000.0 / 1001.0;
        if (fps - slowed).abs() < 0.005 {
            return (base * 1000, 1001);
        }
    }
    if (fps - fps.round()).abs() < 0.001 {
        (fps.round() as u32, 1)
    } else {
        ((fps * 1000.0).round() as u32, 1000)
    }
}

/// One key of a keyable value.
struct Key {
    t: f64,
    v: String,
    e: Option<String>,
}

/// A keyable value: where it starts, and its keys.
struct Keyable {
    first: String,
    keys: Vec<Key>,
}

fn keyable(node: &Node) -> Option<Keyable> {
    let mut keys = Vec::new();
    for key in node.kids("kf") {
        if let Some(v) = key.attr("v") {
            keys.push(Key {
                t: key
                    .attr("t")
                    .and_then(|t| t.trim().parse::<f64>().ok())
                    .filter(|t| t.is_finite())
                    .unwrap_or(0.0),
                v: v.to_owned(),
                e: key.attr("e").map(str::to_owned),
            });
        }
    }
    let first = node
        .attr("value")
        .map(str::to_owned)
        .or_else(|| keys.first().map(|key| key.v.clone()))?;
    Some(Keyable { first, keys })
}

/// A property of a layer by its name.
fn property<'a>(node: &'a Node, name: &str) -> Option<&'a Node> {
    node.kids("property")
        .find(|property| property.attr("name") == Some(name))
}

/// An easing, `cubicBezier x1 y1 x2 y2`, as four numbers; `None` for
/// linear and for what is not read.
fn easing(text: &str) -> Option<Value> {
    let mut words = text.split_whitespace();
    if words.next()? != "cubicBezier" {
        return None;
    }
    let n: Vec<f64> = words.filter_map(|w| w.parse::<f64>().ok()).collect();
    match n.as_slice() {
        [a, b, c, d] if n.iter().all(|v| v.is_finite()) => Some(json!([a, b, c, d])),
        _ => None,
    }
}

/// What a file is, from its MIME type or else its extension.
fn kind_of(uri: &str, mime: &str) -> &'static str {
    if mime.starts_with("image/") {
        return "image";
    }
    if mime.starts_with("audio/") {
        return "audio";
    }
    if mime.starts_with("video/") {
        return "video";
    }
    let tail = uri.rsplit(['/', '?']).next().unwrap_or(uri).to_ascii_lowercase();
    let extension = tail.rsplit('.').next().unwrap_or("");
    match extension {
        "jpg" | "jpeg" | "png" | "webp" | "gif" | "bmp" | "heic" | "heif" => "image",
        "mp3" | "wav" | "aac" | "m4a" | "ogg" | "flac" | "opus" => "audio",
        _ => "video",
    }
}

/// What a `<media>` element says of a file.
#[derive(Default)]
struct Info {
    name: String,
    mime: String,
    duration: f64,
    width: f64,
    height: f64,
}

impl Info {
    fn of(node: &Node) -> Info {
        let number = |key: &str| {
            node.attr(key)
                .and_then(|v| v.trim().parse::<f64>().ok())
                .filter(|v| v.is_finite() && *v > 0.0)
                .unwrap_or(0.0)
        };
        let name = node
            .attr("title")
            .filter(|t| !t.trim().is_empty())
            .or_else(|| node.attr("filename"))
            .unwrap_or("")
            .to_owned();
        Info {
            name,
            mime: node.attr("type").unwrap_or("").to_owned(),
            duration: number("duration") / 1000.0,
            width: number("width"),
            height: number("height"),
        }
    }
}

// --- The conversion --------------------------------------------------------------

/// A layer made into a clip, not yet on a lane.
struct Pending {
    value: Map<String, Value>,
    start: f64,
    end: f64,
    audio: bool,
    hidden: bool,
}

/// A lane being filled.
struct Lane {
    audio: bool,
    hidden: bool,
    end: f64,
}

struct Ctx {
    width: f64,
    height: f64,
    media: Vec<Value>,
    media_ids: HashMap<String, String>,
    media_sizes: HashMap<String, (f64, f64)>,
    clips: Vec<Pending>,
    notes: Vec<(String, String)>,
    said: HashSet<String>,
    full: bool,
}

impl Ctx {
    fn note(&mut self, place: &str, what: impl Into<String>) {
        self.notes.push((place.to_owned(), what.into()));
    }

    /// Says something once, however many layers it holds for.
    fn note_once(&mut self, place: &str, what: &str) {
        if self.said.insert(format!("{place}|{what}")) {
            self.note(place, what);
        }
    }

    fn scene(&mut self, node: &Node, offset: f64, limit: f64, depth: usize) {
        let mut info: HashMap<String, Info> = HashMap::new();
        for media in node.kids("media") {
            if let Some(uri) = media.attr("uri") {
                info.insert(uri.to_owned(), Info::of(media));
            }
        }
        for child in &node.children {
            if matches!(
                child.name.as_str(),
                "shape" | "text" | "drawing" | "embedScene" | "audio" | "camera" | "nullobj"
            ) {
                self.element(child, &info, offset, limit, depth);
            }
        }
    }

    /// A file of the bin, made once: a placeholder, since the XML holds
    /// where a file was and never the file.
    fn media_id(
        &mut self,
        info: &HashMap<String, Info>,
        uri: &str,
        kind: &str,
        length: f64,
    ) -> String {
        if let Some(id) = self.media_ids.get(uri) {
            return id.clone();
        }
        let id = format!("m{}", self.media.len() + 1);
        let found = info.get(uri);
        let tail = uri
            .rsplit(['/', '?', '='])
            .find(|part| !part.is_empty())
            .unwrap_or("media");
        let name = found
            .map(|i| i.name.clone())
            .filter(|n| !n.trim().is_empty())
            .unwrap_or_else(|| tail.to_owned());
        let mut record = Map::new();
        record.insert("id".to_owned(), json!(id));
        record.insert("name".to_owned(), json!(name));
        record.insert("path".to_owned(), json!(name));
        record.insert("kind".to_owned(), json!(kind));
        record.insert("placeholder".to_owned(), json!(true));
        if kind != "image" {
            let duration = found
                .map(|i| i.duration)
                .filter(|d| *d > 0.0)
                .unwrap_or(length);
            record.insert("duration".to_owned(), json!(duration.max(0.01)));
        }
        if kind == "audio" {
            record.insert("hasAudio".to_owned(), json!(true));
        }
        if kind != "audio"
            && let Some(i) = found
            && i.width >= 1.0
            && i.height >= 1.0
        {
            record.insert("width".to_owned(), json!(i.width.round() as u32));
            record.insert("height".to_owned(), json!(i.height.round() as u32));
            self.media_sizes.insert(id.clone(), (i.width, i.height));
        }
        self.media.push(Value::Object(record));
        self.media_ids.insert(uri.to_owned(), id.clone());
        id
    }

    fn element(
        &mut self,
        el: &Node,
        info: &HashMap<String, Info>,
        offset: f64,
        limit: f64,
        depth: usize,
    ) {
        let tag = el.name.as_str();
        let label = el
            .attr("label")
            .and_then(|l| l.split(';').next())
            .map(str::trim)
            .filter(|l| !l.is_empty())
            .unwrap_or(tag);
        let place = format!("layer \"{label}\" ({})", el.attr("id").unwrap_or("?"));
        if self.clips.len() >= MAX_LAYERS {
            if !self.full {
                self.full = true;
                self.note(
                    "",
                    format!("the project has more than {MAX_LAYERS} layers; the rest are left out"),
                );
            }
            return;
        }
        let start = offset + secs(el.attr("startTime"));
        let end = (offset + secs(el.attr("endTime"))).min(limit);
        if !start.is_finite() || !end.is_finite() || end <= start {
            self.note(&place, "it shows for no time; it is left out");
            return;
        }
        match tag {
            "camera" => {
                self.note(&place, "a camera is not carried over; it is left out");
                return;
            }
            "nullobj" => {
                self.note(&place, "a null layer is not carried over; it is left out");
                return;
            }
            "drawing" => {
                self.note(&place, "a freehand drawing is not carried over; it is left out");
                return;
            }
            "embedScene" => {
                if depth >= MAX_NESTING {
                    self.note(&place, "it nests scenes deeper than this version reads; it is left out");
                    return;
                }
                match el.child("scene") {
                    Some(inner) => {
                        self.note(
                            &place,
                            "a nested scene: its layers are placed on this timeline, without the scene's own transform or effects",
                        );
                        self.scene(inner, start, end, depth + 1);
                    }
                    None => self.note(&place, "a nested scene with no scene in it; it is left out"),
                }
                return;
            }
            _ => {}
        }

        // What it is: a file, a text, a shape.
        let named = if tag == "audio" {
            el.attr("src")
        } else {
            el.attr("fillVideo")
                .or_else(|| el.attr("fillImage"))
                .or_else(|| el.attr("src"))
        };
        let uri = named.filter(|u| !u.trim().is_empty());
        let kind: &str = match (tag, uri) {
            ("audio", _) => "audio",
            (_, Some(uri)) => {
                if el.attr("fillVideo").is_some() {
                    "video"
                } else if el.attr("fillImage").is_some() {
                    "image"
                } else {
                    let mime = info.get(uri).map(|i| i.mime.as_str()).unwrap_or("");
                    kind_of(uri, mime)
                }
            }
            ("text", None) => "text",
            ("shape", None) if el.attr("s").is_some() => "shape",
            _ => {
                self.note(
                    &place,
                    "an outline shape drawn from a path is not carried over; it is left out",
                );
                return;
            }
        };
        if kind == "audio" && uri.is_none() {
            self.note(&place, "a sound with no file named; it is left out");
            return;
        }

        let length = end - start;
        let mut c = Map::new();
        self.count_clip(&mut c, label, start, length);

        match (kind, uri) {
            ("video" | "image" | "audio", Some(uri)) => {
                let mid = self.media_id(info, uri, kind, length);
                c.insert("kind".to_owned(), json!(kind));
                c.insert("mediaId".to_owned(), json!(mid));
                let in_point = secs(el.attr("inTime"));
                if kind != "image" && in_point > 0.0 {
                    c.insert("sourceStart".to_owned(), json!(in_point));
                }
                if let Some(speed) = el
                    .attr("speed")
                    .and_then(|s| s.trim().parse::<f64>().ok())
                    .filter(|s| s.is_finite() && *s > 0.0)
                    && kind != "image"
                {
                    c.insert("speed".to_owned(), json!(speed));
                }
                if let Some(gain) = el
                    .child("gain")
                    .and_then(keyable)
                    .and_then(|k| k.first.trim().parse::<f64>().ok())
                    .filter(|g| g.is_finite() && *g >= 0.0)
                {
                    c.insert("volume".to_owned(), json!(gain));
                }
            }
            ("text", _) => {
                c.insert("kind".to_owned(), json!("text"));
                c.insert("mediaId".to_owned(), json!(""));
                let text = self.text(el, &place);
                c.insert("text".to_owned(), text);
            }
            _ => {
                c.insert("kind".to_owned(), json!("shape"));
                c.insert("mediaId".to_owned(), json!(""));
                let shape = self.shape(el, &place);
                c.insert("shape".to_owned(), shape);
            }
        }

        if kind != "audio" {
            let fit = if matches!(kind, "video" | "image") {
                c.get("mediaId")
                    .and_then(Value::as_str)
                    .and_then(|id| self.media_sizes.get(id))
                    .map(|(w, h)| (w / self.width).max(h / self.height))
                    .filter(|k| k.is_finite() && *k > 0.0)
                    .unwrap_or(1.0)
            } else {
                1.0
            };
            self.picture(&mut c, &place, el, fit, length);
            if let Some(blend) = el.attr("blending") {
                match blend {
                    "normal" | "" => {}
                    "multiply" | "screen" | "add" | "lighten" | "darken" => {
                        c.insert("blend".to_owned(), json!(blend));
                    }
                    other => self.note(
                        &place,
                        format!("its blend mode \"{other}\" is not one this version has; it is normal now"),
                    ),
                }
            }
        }

        // What this version has no place for.
        let effects: Vec<&str> = el
            .kids("effect")
            .filter_map(|e| e.attr("id"))
            .map(|id| id.rsplit('.').next().unwrap_or(id))
            .collect();
        if !effects.is_empty() {
            self.note(
                &place,
                format!(
                    "its effects ({}) are not carried over",
                    effects.join(", ")
                ),
            );
        }
        if el.child("speedMap").is_some() {
            self.note(&place, "its speed curve is not carried over; it plays at one speed");
        }
        if el.attr("clippingMask") == Some("true") {
            self.note(&place, "it is a clipping mask, which is not carried over");
        }
        if el.attr("parent").is_some() {
            self.note(
                &place,
                "it hung under another layer; it keeps its own position, not the parent's",
            );
        }

        self.clips.push(Pending {
            value: c,
            start,
            end,
            audio: kind == "audio",
            hidden: el.attr("hidden") == Some("true"),
        });
    }

    /// The fields every clip has: its id, name, start and length.
    fn count_clip(&mut self, c: &mut Map<String, Value>, label: &str, start: f64, length: f64) {
        let id = format!("c{}", self.clips.len() + 1);
        c.insert("id".to_owned(), json!(id));
        c.insert("name".to_owned(), json!(label));
        c.insert("start".to_owned(), json!(start));
        c.insert("duration".to_owned(), json!(length));
    }

    /// Where a layer sits, how big, how turned and how clear, and the
    /// keys of each.
    fn picture(&mut self, c: &mut Map<String, Value>, place: &str, el: &Node, fit: f64, length: f64) {
        let (w, h) = (self.width, self.height);
        let transform = el.child("transform");
        let find = |name: &str| transform.and_then(|t| t.child(name)).and_then(keyable);
        let location = find("location");
        let scale = find("scale");
        let rotation = find("rotation");
        let opacity = find("opacity");

        let share_x = |x: f64| (x - w / 2.0) / w;
        let share_y = |y: f64| (y - h / 2.0) / h;
        let (lx, ly) = location
            .as_ref()
            .map_or((0.0, 0.0), |k| pair(&k.first, (0.0, 0.0)));
        c.insert("offsetX".to_owned(), json!(share_x(lx)));
        c.insert("offsetY".to_owned(), json!(share_y(ly)));

        let (sx, sy) = scale
            .as_ref()
            .map_or((1.0, 1.0), |k| pair(&k.first, (1.0, 1.0)));
        let base = if sx.abs() > 1e-6 { sx.abs() } else { 1.0 };
        c.insert("scale".to_owned(), json!(base * fit));
        if (sy.abs() - base).abs() > 1e-6 && sy.abs() > 1e-6 {
            c.insert("stretchY".to_owned(), json!(sy.abs() / base));
        }
        if sx < 0.0 {
            c.insert("flipH".to_owned(), json!(true));
        }
        if sy < 0.0 {
            c.insert("flipV".to_owned(), json!(true));
        }
        let turn = rotation
            .as_ref()
            .and_then(|k| k.first.trim().parse::<f64>().ok())
            .unwrap_or(0.0);
        if turn != 0.0 && turn.is_finite() {
            c.insert("rotation".to_owned(), json!(turn));
        }
        let clear = opacity
            .as_ref()
            .and_then(|k| k.first.trim().parse::<f64>().ok())
            .unwrap_or(1.0);
        if clear.is_finite() {
            c.insert("opacity".to_owned(), json!(clear.clamp(0.0, 1.0)));
        }

        // Keys: each at a share of the clip's length.
        let mut keys: Vec<Value> = Vec::new();
        let mut lost = false;
        let mut late = false;
        let push = |keys: &mut Vec<Value>,
                        lost: &mut bool,
                        late: &mut bool,
                        property: &str,
                        key: &Key,
                        value: f64| {
            let at = key.t / length;
            if !at.is_finite() || !(-1e-9..=1.0 + 1e-9).contains(&at) || !value.is_finite() {
                *late = true;
                return;
            }
            let mut one = Map::new();
            one.insert("property".to_owned(), json!(property));
            one.insert("at".to_owned(), json!(at.clamp(0.0, 1.0)));
            one.insert("value".to_owned(), json!(value));
            if let Some(text) = key.e.as_deref() {
                match easing(text) {
                    Some(ease) => {
                        one.insert("ease".to_owned(), ease);
                    }
                    None if text != "linear" => *lost = true,
                    None => {}
                }
            }
            keys.push(Value::Object(one));
        };
        if let Some(k) = &location {
            for key in &k.keys {
                let (x, y) = pair(&key.v, (0.0, 0.0));
                push(&mut keys, &mut lost, &mut late, "offsetX", key, share_x(x));
                push(&mut keys, &mut lost, &mut late, "offsetY", key, share_y(y));
            }
        }
        if let Some(k) = &scale {
            for key in &k.keys {
                let (x, _) = pair(&key.v, (1.0, 1.0));
                if x.abs() > 1e-6 {
                    push(&mut keys, &mut lost, &mut late, "scale", key, x.abs() * fit);
                }
            }
        }
        if let Some(k) = &rotation {
            for key in &k.keys {
                if let Ok(v) = key.v.trim().parse::<f64>() {
                    push(&mut keys, &mut lost, &mut late, "rotation", key, v);
                }
            }
        }
        if let Some(k) = &opacity {
            for key in &k.keys {
                if let Ok(v) = key.v.trim().parse::<f64>() {
                    push(&mut keys, &mut lost, &mut late, "opacity", key, v.clamp(0.0, 1.0));
                }
            }
        }
        if !keys.is_empty() {
            c.insert("keys".to_owned(), Value::Array(keys));
        }
        if lost {
            self.note(
                place,
                "some of its keys ease in a way this version does not have; they are linear now",
            );
        }
        if late {
            self.note(place, "some of its keys fall outside the layer's time; they are left out");
        }
    }

    fn text(&mut self, el: &Node, place: &str) -> Value {
        let h = self.height;
        let content = el
            .child("content")
            .map(|n| n.text.clone())
            .unwrap_or_default();
        let size = el
            .attr("size")
            .and_then(|s| s.trim().parse::<f64>().ok())
            .filter(|s| s.is_finite() && *s > 0.0)
            .unwrap_or(18.0);
        let font = el.attr("font").unwrap_or("");
        let (mut family, mut weight) = (String::new(), 700.0);
        if let Some(query) = font.strip_prefix("googlefonts?") {
            for part in query.split('&') {
                if let Some(name) = part.strip_prefix("name=") {
                    family = name.to_owned();
                } else if let Some(w) = part.strip_prefix("weight=")
                    && let Ok(w) = w.trim().parse::<f64>()
                {
                    weight = w.clamp(100.0, 900.0);
                }
            }
        } else if !font.trim().is_empty() {
            family = font.trim().to_owned();
        }
        if family.is_empty() {
            family = "Hanken Grotesk".to_owned();
        } else {
            self.note_once(
                "",
                &format!("the font \"{family}\" may not be on this device; the text shows in the nearest the device has"),
            );
        }
        let fill = el
            .child("fillColor")
            .and_then(|n| n.attr("value"))
            .and_then(colour)
            .unwrap_or_else(|| "#ffffff".to_owned());
        let align = match el.attr("align").map(str::to_ascii_lowercase).as_deref() {
            Some("left") => "left",
            Some("right") => "right",
            _ => "center",
        };
        let mut text = json!({
            "content": content,
            "fontFamily": family,
            "fontSize": size / h * CAP_HEIGHT,
            "fontWeight": weight,
            "color": fill,
            "align": align,
            "shadow": el.child("shadow").is_some(),
        });
        if let Some(wrap) = el
            .attr("wrapWidth")
            .and_then(|s| s.trim().parse::<f64>().ok())
            .filter(|s| s.is_finite() && *s > 0.0)
            && let Some(map) = text.as_object_mut()
        {
            map.insert("maxWidth".to_owned(), json!((wrap / self.width).min(1.0)));
        }
        if let Some(border) = el.child("border")
            && let Some(map) = text.as_object_mut()
        {
            let size = border
                .attr("size")
                .and_then(|s| s.trim().parse::<f64>().ok())
                .filter(|s| s.is_finite() && *s > 0.0)
                .unwrap_or(0.0);
            if size > 0.0 {
                map.insert("strokeWidth".to_owned(), json!(size / h));
                if let Some(stroke) = border.attr("color").and_then(colour) {
                    map.insert("strokeColor".to_owned(), json!(stroke));
                }
            }
        }
        if content.trim().is_empty() {
            self.note(place, "its text is empty");
        }
        text
    }

    fn shape(&mut self, el: &Node, place: &str) -> Value {
        let h = self.height;
        let slug = el.attr("s").unwrap_or("").trim_start_matches('.').to_ascii_lowercase();
        let (kind, known) = if slug.contains("round") || slug.contains("rect") || slug.contains("square") {
            ("square", true)
        } else if slug.contains("circle") || slug.contains("ellipse") || slug.contains("oval") {
            ("circle", true)
        } else if slug.contains("triangle") {
            ("triangle", true)
        } else if slug.contains("star") {
            ("star", true)
        } else if slug.contains("heart") {
            ("heart", true)
        } else if slug.contains("polygon") || slug.contains("hexagon") || slug.contains("pentagon") {
            ("polygon", true)
        } else if slug.contains("arrow") {
            ("arrow", true)
        } else if slug.contains("line") {
            ("line", true)
        } else {
            ("square", false)
        };
        if !known {
            self.note(
                place,
                format!("its figure \"{slug}\" is not one this version has; it is a square now"),
            );
        }
        let value_of = |name: &str| {
            property(el, name)
                .and_then(keyable)
                .map(|k| k.first)
                .unwrap_or_default()
        };
        let (sw, sh) = pair(&value_of("size"), (100.0, 100.0));
        let mut shape = Map::new();
        shape.insert("kind".to_owned(), json!(kind));
        shape.insert("width".to_owned(), json!((sw.abs() / h).max(1e-4)));
        shape.insert("height".to_owned(), json!((sh.abs() / h).max(1e-4)));
        if let Ok(radius) = value_of("cornerRadius").trim().parse::<f64>() {
            let half = (sw.abs().min(sh.abs()) / 2.0).max(1e-6);
            shape.insert("cornerRadius".to_owned(), json!((radius / half).clamp(0.0, 1.0)));
        }
        let fill = el
            .child("fillColor")
            .and_then(|n| n.attr("value"))
            .and_then(colour)
            .unwrap_or_else(|| "#ffffff".to_owned());
        match el.child("gradient") {
            Some(gradient) => {
                let start = gradient.attr("startColor").and_then(colour).unwrap_or(fill);
                let end = gradient
                    .attr("endColor")
                    .and_then(colour)
                    .unwrap_or_else(|| "#000000".to_owned());
                shape.insert("fill".to_owned(), json!(start));
                shape.insert(
                    "gradient".to_owned(),
                    json!({ "color": end, "angle": 90.0, "radial": gradient.attr("type") == Some("radial") }),
                );
            }
            None => {
                shape.insert("fill".to_owned(), json!(fill));
            }
        }
        if let Some(border) = el.child("border") {
            let size = border
                .attr("size")
                .and_then(|s| s.trim().parse::<f64>().ok())
                .filter(|s| s.is_finite() && *s > 0.0)
                .unwrap_or(0.0);
            if size > 0.0 {
                shape.insert("strokeWidth".to_owned(), json!(size / h));
                if let Some(stroke) = border.attr("color").and_then(colour) {
                    shape.insert("stroke".to_owned(), json!(stroke));
                }
                let align = match border.attr("direction") {
                    Some("inside") => "inside",
                    Some("outside") => "outside",
                    _ => "center",
                };
                shape.insert("strokeAlign".to_owned(), json!(align));
            }
        }
        Value::Object(shape)
    }
}

/// A frame side: a whole number of pixels, at least one.
fn side(text: Option<&str>, or: u32) -> u32 {
    text.and_then(|t| t.trim().parse::<f64>().ok())
        .filter(|v| v.is_finite() && *v >= 1.0)
        .map_or(or, |v| (v.round() as u32).clamp(1, 16_384))
}

/// Reads an Alight Motion project's XML and makes the JSON of an edit of
/// it, with notes on what did not come over.
pub fn convert(text: &str) -> Result<Converted, String> {
    let root = parse(text)?;
    if root.name != "scene" {
        return Err(format!(
            "the file is XML, and not a project of Alight Motion: its first element is <{}>, not <scene>",
            root.name
        ));
    }
    let width = side(root.attr("width"), 1080);
    let height = side(root.attr("height"), 1080);
    let fps = root
        .attr("fps")
        .and_then(|f| f.trim().parse::<f64>().ok())
        .filter(|f| f.is_finite() && (1.0..=240.0).contains(f))
        .unwrap_or(30.0);
    let (rate_num, rate_den) = rate_of(fps);
    let total = secs(root.attr("totalTime"));
    let limit = if total > 0.0 { total } else { f64::INFINITY };
    let canvas = root
        .attr("bgcolor")
        .and_then(colour)
        .unwrap_or_else(|| "#d8d8d8".to_owned());
    let title = root
        .attr("title")
        .map(str::trim)
        .filter(|t| !t.is_empty())
        .unwrap_or("Alight Motion project")
        .to_owned();

    let mut ctx = Ctx {
        width: f64::from(width),
        height: f64::from(height),
        media: Vec::new(),
        media_ids: HashMap::new(),
        media_sizes: HashMap::new(),
        clips: Vec::new(),
        notes: Vec::new(),
        said: HashSet::new(),
        full: false,
    };
    if root.attr("ffver").is_none() && root.attr("amver").is_none() {
        ctx.note(
            "",
            "the file does not say which version of Alight Motion wrote it; it is read as a current one",
        );
    }
    ctx.scene(&root, 0.0, limit, 0);
    if !ctx.media.is_empty() {
        ctx.note(
            "",
            format!(
                "the XML holds no media, only where each file was: its {} files are placeholders, for your own to replace",
                ctx.media.len()
            ),
        );
    }
    if ctx.clips.is_empty() {
        ctx.note("", "the project has no layer this version can carry over; the timeline is empty");
    }

    // The lanes, bottom to top: a layer shares the top lane of its kind
    // when it comes after what is on it, so the stacking order holds.
    let mut lanes: Vec<Lane> = Vec::new();
    let mut clips: Vec<Value> = Vec::with_capacity(ctx.clips.len());
    for mut pending in std::mem::take(&mut ctx.clips) {
        let reuse = lanes
            .iter()
            .rposition(|lane| lane.audio == pending.audio)
            .filter(|at| lanes[*at].hidden == pending.hidden && lanes[*at].end <= pending.start + 1e-4);
        let at = match reuse {
            Some(at) => {
                lanes[at].end = lanes[at].end.max(pending.end);
                at
            }
            None => {
                lanes.push(Lane {
                    audio: pending.audio,
                    hidden: pending.hidden,
                    end: pending.end,
                });
                lanes.len() - 1
            }
        };
        pending
            .value
            .insert("trackId".to_owned(), json!(format!("T{}", at + 1)));
        clips.push(Value::Object(pending.value));
    }
    let mut tracks: Vec<Value> = lanes
        .iter()
        .enumerate()
        .map(|(at, lane)| {
            json!({
                "id": format!("T{}", at + 1),
                "visible": lane.audio || !lane.hidden,
                "muted": lane.audio && lane.hidden,
            })
        })
        .collect();
    if tracks.is_empty() {
        tracks.push(json!({ "id": "T1", "visible": true, "muted": false }));
    }

    let edit = json!({
        "concat": env!("CARGO_PKG_VERSION"),
        "version": 2,
        "name": title,
        "video": {
            "width": width,
            "height": height,
            "rateNum": rate_num,
            "rateDen": rate_den,
            "canvas": canvas,
        },
        "media": ctx.media,
        "tracks": tracks,
        "clips": clips,
    });
    Ok(Converted {
        edit,
        width,
        height,
        rate_num,
        rate_den,
        notes: ctx.notes,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    const MINIMAL: &str = r##"<?xml version="1.0" encoding="UTF-8"?>
<scene title="Hello &amp; goodbye" width="1080" height="1920" bgcolor="#FF000000"
       totalTime="5000" fps="30" amver="1028425" ffver="106">
  <media uri="am-internal:///AbC.jpg" filename="AbC.JPG" title="photo" type="image/jpeg" width="2160" height="1920"/>
  <shape id="1" label="Photo" startTime="0" endTime="3000" fillType="media" fillImage="am-internal:///AbC.jpg" s=".rect">
    <transform>
      <location value="540.000000,960.000000,0.000000"/>
      <opacity>
        <kf t="0.000000" v="0.000000"/>
        <kf t="1.000000" v="1.000000" e="cubicBezier 0.42 0.0 0.58 1.0"/>
      </opacity>
    </transform>
  </shape>
  <text id="2" label="Title" startTime="500" endTime="4000" fillType="color" size="72"
        font="googlefonts?name=Archivo Black&amp;weight=400" wrapWidth="512" align="center">
    <transform><location value="540.0,300.0,0.0"/></transform>
    <fillColor value="#FFE3914C"/>
    <content>Hello world</content>
  </text>
  <shape id="3" label="Box" startTime="4000" endTime="5000" fillType="color" s=".rect">
    <transform><location value="540.0,960.0,0.0"/></transform>
    <fillColor value="#FF00FF00"/>
    <property name="size" type="vec2" value="540.0,540.0"/>
    <effect id="com.alightcreative.effects.box" locallyApplied="true"/>
  </shape>
</scene>
"##;

    #[test]
    fn the_reader_reads_attributes_text_and_entities() {
        let root = parse("<a x=\"1 &amp; 2\"><b/><c>t&lt;u</c><!-- no --></a>").expect("reads");
        assert_eq!(root.name, "a");
        assert_eq!(root.attr("x"), Some("1 & 2"));
        assert_eq!(root.children.len(), 2);
        assert_eq!(root.child("c").map(|c| c.text.as_str()), Some("t<u"));
        assert!(parse("<a><b></a>").is_err());
        assert!(parse("<a x=1/>").is_err());
    }

    #[test]
    fn a_scene_is_known_by_its_first_element() {
        assert!(is_alight_xml(MINIMAL));
        assert!(!is_alight_xml("{\"concat\": \"0.1.0\"}"));
        assert!(!is_alight_xml("<svg width=\"1\"/>"));
        assert!(!is_alight_xml("<scenery/>"));
    }

    #[test]
    fn a_colour_moves_its_alpha_to_the_end() {
        assert_eq!(colour("#FFE3914C").as_deref(), Some("#e3914c"));
        assert_eq!(colour("#80FF0000").as_deref(), Some("#ff000080"));
        assert_eq!(colour("#00ff00").as_deref(), Some("#00ff00"));
        assert_eq!(colour("red"), None);
    }

    #[test]
    fn a_slowed_rate_is_its_fraction_over_1001() {
        assert_eq!(rate_of(30.0), (30, 1));
        assert_eq!(rate_of(29.97), (30_000, 1001));
        assert_eq!(rate_of(23.976), (24_000, 1001));
        assert_eq!(rate_of(12.5), (12_500, 1000));
    }

    #[test]
    fn a_project_becomes_the_edit_of_an_earlier_concat() {
        let converted = convert(MINIMAL).expect("converts");
        assert_eq!((converted.width, converted.height), (1080, 1920));
        assert_eq!((converted.rate_num, converted.rate_den), (30, 1));
        let clips = converted.edit["clips"].as_array().expect("clips");
        assert_eq!(clips.len(), 3);
        assert_eq!(clips[0]["kind"], "image");
        assert_eq!(clips[1]["kind"], "text");
        assert_eq!(clips[2]["kind"], "shape");
        // The text overlaps the photo, so it has a lane above; the box comes
        // after the text ends and shares the top lane.
        assert_eq!(clips[0]["trackId"], "T1");
        assert_eq!(clips[1]["trackId"], "T2");
        assert_eq!(clips[2]["trackId"], "T2");
        assert_eq!(converted.edit["media"].as_array().map(Vec::len), Some(1));
        assert!(converted.notes.iter().any(|(_, what)| what.contains("effects")));
        assert_eq!(converted.edit["video"]["canvas"], "#000000");
    }

    #[test]
    fn the_converted_edit_opens_as_a_document() {
        let converted = convert(MINIMAL).expect("converts");
        let imported = crate::import(MINIMAL).expect("imports");
        assert_eq!(imported.sequences.len(), 1);
        assert_eq!(imported.items.len(), converted.edit["clips"].as_array().map_or(0, Vec::len));
    }

    #[test]
    fn xml_that_is_no_scene_is_refused_in_plain_words() {
        let error = convert("<project/>").expect_err("refused");
        assert!(error.contains("<scene>"), "{error}");
    }
}
