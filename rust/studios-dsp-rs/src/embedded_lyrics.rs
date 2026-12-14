//! Unit 22 (Wave 5): EmbeddedLyrics — Multi-container binary embedded lyrics extractor.
//! Byte-exact port of `com.music.bitchord.data.lyrics.EmbeddedLyrics.fromBytes`
//! supporting FLAC (VorbisComment), Matroska/WebM (EBML VINT), MP4/M4A (`©lyr` / freeform),
//! and MP3 (ID3v2.2/2.3/2.4 `USLT`/`ULT` with unsynchronisation).

const FLAC_VORBIS_COMMENT: u8 = 4;
const FLAC_MAGIC: &[u8] = b"fLaC";
const ID3_MAGIC: &[u8] = b"ID3";
const MATROSKA_MAGIC: &[u8] = &[0x1A, 0x45, 0xDF, 0xA3];
const DATA_ATOM: &[u8] = b"data";
const LYR_ATOM: &[u8] = &[0xA9, b'l', b'y', b'r'];
const ID_TAGNAME: &[u8] = &[0x45, 0xA3];
const ID_TAGSTRING: &[u8] = &[0x44, 0x87];
const WORD_LYRICS_FIELD: &str = "BITCHORD_LYRICS";

#[inline]
fn read_u32(b: &[u8], off: usize) -> Option<u64> {
    if off + 4 > b.len() {
        return None;
    }
    Some(
        ((b[off] as u64) << 24)
            | ((b[off + 1] as u64) << 16)
            | ((b[off + 2] as u64) << 8)
            | (b[off + 3] as u64),
    )
}

#[inline]
fn read_u64(b: &[u8], off: usize) -> Option<u64> {
    if off + 8 > b.len() {
        return None;
    }
    let mut v = 0u64;
    for i in 0..8 {
        v = (v << 8) | (b[off + i] as u64);
    }
    Some(v)
}

fn find_subslice(haystack: &[u8], needle: &[u8], from: usize, until: usize) -> Option<usize> {
    let until = until.min(haystack.len());
    if needle.is_empty() || from >= until || needle.len() > until - from {
        return None;
    }
    let slice = &haystack[from..until];
    slice
        .windows(needle.len())
        .position(|w| w == needle)
        .map(|p| from + p)
}

fn is_blank(s: &str) -> bool {
    s.chars().all(|c| c.is_whitespace())
}

// ---- MP4 / M4A ----

fn top_level_box(bytes: &[u8], btype: &[u8; 4]) -> Option<(usize, usize)> {
    let mut pos = 0usize;
    while pos + 8 <= bytes.len() {
        let declared = read_u32(bytes, pos)?;
        let mut header_len = 8usize;
        let mut size = declared;
        if declared == 1 {
            if pos + 16 > bytes.len() {
                return None;
            }
            size = read_u64(bytes, pos + 8)?;
            header_len = 16;
        } else if declared == 0 {
            size = (bytes.len() - pos) as u64;
        }
        if size < header_len as u64 || size > i32::MAX as u64 {
            return None;
        }
        let end = (pos + size as usize).min(bytes.len());
        if &bytes[pos + 4..pos + 8] == btype {
            return Some((pos, end));
        }
        pos += size as usize;
    }
    None
}

fn data_text(bytes: &[u8], data_at: usize, end_exclusive: usize) -> Option<String> {
    if data_at < 4 || data_at + 12 > end_exclusive {
        return None;
    }
    let start = data_at - 4;
    let size = read_u32(bytes, start)? as i32;
    if size <= 16 || start + (size as usize) > end_exclusive {
        return None;
    }
    if read_u32(bytes, data_at + 4)? as i32 != 1 {
        return None;
    }
    let text_start = data_at + 12;
    let text_end = start + (size as usize);
    Some(String::from_utf8_lossy(&bytes[text_start..text_end]).into_owned())
}

fn ilst_text(bytes: &[u8], from: usize, end_exclusive: usize, freeform: bool) -> Option<String> {
    let marker = if freeform {
        WORD_LYRICS_FIELD.as_bytes()
    } else {
        LYR_ATOM
    };
    let mut at = from;
    loop {
        let found = find_subslice(bytes, marker, at, end_exclusive)?;
        let data = find_subslice(bytes, DATA_ATOM, found, end_exclusive)?;
        if let Some(txt) = data_text(bytes, data, end_exclusive) {
            return Some(txt);
        }
        at = found + marker.len();
    }
}

fn parse_mp4(bytes: &[u8]) -> Option<String> {
    let (start, end) = top_level_box(bytes, b"moov")?;
    ilst_text(bytes, start, end, true).or_else(|| ilst_text(bytes, start, end, false))
}

// ---- FLAC ----

fn vorbis_comment(bytes: &[u8], start: usize, end: usize) -> Option<String> {
    let mut pos = start;
    let read_le_u32 = |p: &mut usize| -> Option<i32> {
        if *p + 4 > end {
            return None;
        }
        let v = (bytes[*p] as i32)
            | ((bytes[*p + 1] as i32) << 8)
            | ((bytes[*p + 2] as i32) << 16)
            | ((bytes[*p + 3] as i32) << 24);
        *p += 4;
        Some(v)
    };
    let vendor = read_le_u32(&mut pos)?;
    if vendor < 0 {
        return None;
    }
    pos = pos.checked_add(vendor as usize)?;
    if pos > end {
        return None;
    }
    let count = read_le_u32(&mut pos)?.clamp(0, 4096) as usize;
    let mut plain: Option<String> = None;
    for _ in 0..count {
        let Some(length) = read_le_u32(&mut pos) else {
            return plain;
        };
        if length < 0 || pos + (length as usize) > end {
            return plain;
        }
        let entry = String::from_utf8_lossy(&bytes[pos..pos + length as usize]);
        pos += length as usize;
        if let Some(eq) = entry.find('=') {
            let name = entry[..eq].to_ascii_uppercase();
            let value = &entry[eq + 1..];
            if name == WORD_LYRICS_FIELD && !is_blank(value) {
                return Some(value.to_string());
            }
            if name == "LYRICS" && plain.is_none() && !is_blank(value) {
                plain = Some(value.to_string());
            }
        }
    }
    plain
}

fn parse_flac(bytes: &[u8]) -> Option<String> {
    let mut pos = FLAC_MAGIC.len();
    while pos + 4 <= bytes.len() {
        let flags = bytes[pos];
        let length = ((bytes[pos + 1] as usize) << 16)
            | ((bytes[pos + 2] as usize) << 8)
            | (bytes[pos + 3] as usize);
        let start = pos + 4;
        if start + length > bytes.len() {
            return None;
        }
        if (flags & 0x7F) == FLAC_VORBIS_COMMENT {
            return vorbis_comment(bytes, start, start + length);
        }
        if (flags & 0x80) != 0 {
            return None;
        }
        pos = start + length;
    }
    None
}

// ---- Matroska / WebM ----

fn read_vint(bytes: &[u8], offset: usize) -> Option<(u64, usize)> {
    if offset >= bytes.len() {
        return None;
    }
    let first = bytes[offset];
    if first == 0 {
        return None;
    }
    let mut width = 1usize;
    let mut mask = 0x80u8;
    while (first & mask) == 0 {
        mask >>= 1;
        width += 1;
    }
    if offset + width > bytes.len() {
        return None;
    }
    let mut value = (first & !mask) as u64;
    for i in 1..width {
        value = (value << 8) | (bytes[offset + i] as u64);
    }
    Some((value, width))
}

fn parse_matroska(bytes: &[u8]) -> Option<String> {
    let mut plain: Option<String> = None;
    for name in [WORD_LYRICS_FIELD, "LYRICS"] {
        let needle = name.as_bytes();
        let mut from = 0usize;
        while let Some(at) = find_subslice(bytes, needle, from, bytes.len()) {
            from = at + needle.len();
            if at < 3 || bytes[at - 3] != ID_TAGNAME[0] || bytes[at - 2] != ID_TAGNAME[1] {
                continue;
            }
            if ((bytes[at - 1] & 0x7F) as usize) != needle.len() {
                continue;
            }
            let Some(string_pos) = find_subslice(bytes, ID_TAGSTRING, from, bytes.len()) else {
                continue;
            };
            let Some((val_len, width)) = read_vint(bytes, string_pos + 2) else {
                continue;
            };
            let value_at = string_pos + 2 + width;
            if val_len == 0 || value_at as u64 + val_len > bytes.len() as u64 {
                continue;
            }
            let value = String::from_utf8_lossy(&bytes[value_at..value_at + val_len as usize]);
            if is_blank(&value) {
                continue;
            }
            if name == WORD_LYRICS_FIELD {
                return Some(value.into_owned());
            }
            if plain.is_none() {
                plain = Some(value.into_owned());
            }
        }
    }
    plain
}

// ---- MP3 (ID3v2) ----

fn syncsafe(b: &[u8], off: usize) -> Option<usize> {
    if off + 4 > b.len() {
        return None;
    }
    Some(
        (((b[off] & 0x7F) as usize) << 21)
            | (((b[off + 1] & 0x7F) as usize) << 14)
            | (((b[off + 2] & 0x7F) as usize) << 7)
            | ((b[off + 3] & 0x7F) as usize),
    )
}

fn de_unsync(b: &[u8], from: usize, until: usize) -> Vec<u8> {
    let mut out = Vec::with_capacity(until - from);
    let mut i = from;
    while i < until {
        out.push(b[i]);
        if b[i] == 0xFF && i + 1 < until && b[i + 1] == 0x00 {
            i += 2;
        } else {
            i += 1;
        }
    }
    out
}

fn decode_utf16_with_bom(bytes: &[u8]) -> String {
    if bytes.len() >= 2 && bytes[0] == 0xFF && bytes[1] == 0xFE {
        let units: Vec<u16> = bytes[2..]
            .chunks_exact(2)
            .map(|c| u16::from_le_bytes([c[0], c[1]]))
            .collect();
        String::from_utf16_lossy(&units)
    } else if bytes.len() >= 2 && bytes[0] == 0xFE && bytes[1] == 0xFF {
        let units: Vec<u16> = bytes[2..]
            .chunks_exact(2)
            .map(|c| u16::from_be_bytes([c[0], c[1]]))
            .collect();
        String::from_utf16_lossy(&units)
    } else {
        decode_utf16_be(bytes)
    }
}

fn decode_utf16_be(bytes: &[u8]) -> String {
    let units: Vec<u16> = bytes
        .chunks_exact(2)
        .map(|c| u16::from_be_bytes([c[0], c[1]]))
        .collect();
    String::from_utf16_lossy(&units)
}

fn uslt_text(bytes: &[u8], from: usize, until: usize) -> Option<String> {
    if until - from < 5 {
        return None;
    }
    let enc = bytes[from];
    if enc > 3 {
        return None;
    }
    let wide = enc == 1 || enc == 2;
    let mut at = from + 4;
    while at < until {
        if !wide && bytes[at] == 0 {
            at += 1;
            break;
        }
        if wide && at + 1 < until && bytes[at] == 0 && bytes[at + 1] == 0 {
            at += 2;
            break;
        }
        at += if wide { 2 } else { 1 };
    }
    if at >= until {
        return None;
    }
    let slice = &bytes[at..until];
    let decoded = match enc {
        0 => slice.iter().map(|&b| b as char).collect::<String>(),
        1 => decode_utf16_with_bom(slice),
        2 => decode_utf16_be(slice),
        3 => String::from_utf8_lossy(slice).into_owned(),
        _ => return None,
    };
    let trimmed = decoded.trim_end_matches('\0');
    if is_blank(trimmed) {
        None
    } else {
        Some(trimmed.to_string())
    }
}

fn parse_id3(head: &[u8]) -> Option<String> {
    if head.len() < 10 {
        return None;
    }
    let major = head[3];
    if !(2..=4).contains(&major) {
        return None;
    }
    let flags = head[5];
    let tag_end = head.len().min(10 + syncsafe(head, 6)?);
    let owned_bytes: Vec<u8>;
    let bytes: &[u8] = if (flags & 0x80) != 0 && major < 4 {
        owned_bytes = de_unsync(head, 10, tag_end);
        &owned_bytes
    } else {
        &head[10..tag_end]
    };
    let mut at = 0usize;
    if (flags & 0x40) != 0 && major >= 3 && bytes.len() >= 4 {
        at += if major == 4 {
            syncsafe(bytes, 0)?
        } else {
            read_u32(bytes, 0)? as usize + 4
        };
    }
    let id_len = if major == 2 { 3 } else { 4 };
    let header_len = if major == 2 { 6 } else { 10 };
    let wanted: &[u8] = if major == 2 { b"ULT" } else { b"USLT" };

    while at + header_len <= bytes.len() {
        if bytes[at] == 0 {
            break;
        }
        let id = &bytes[at..at + id_len];
        let size = match major {
            2 => {
                ((bytes[at + 3] as usize) << 16)
                    | ((bytes[at + 4] as usize) << 8)
                    | (bytes[at + 5] as usize)
            }
            4 => syncsafe(bytes, at + 4)?,
            _ => read_u32(bytes, at + 4)? as usize,
        };
        let body = at + header_len;
        if size == 0 || body + size > bytes.len() {
            break;
        }
        if id == wanted {
            if let Some(txt) = uslt_text(bytes, body, body + size) {
                return Some(txt);
            }
        }
        at = body + size;
    }
    None
}

pub fn extract_embedded_lyrics(head: &[u8]) -> Option<String> {
    let found = if head.starts_with(FLAC_MAGIC) {
        parse_flac(head)
    } else if head.starts_with(MATROSKA_MAGIC) {
        parse_matroska(head)
    } else if head.len() > 12 && &head[4..8] == b"ftyp" {
        parse_mp4(head)
    } else if head.starts_with(ID3_MAGIC) {
        parse_id3(head)
    } else {
        None
    };
    found.filter(|s| !is_blank(s))
}
