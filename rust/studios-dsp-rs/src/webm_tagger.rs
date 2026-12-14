//! Unit 23 (Wave 5): WebmTagger — Matroska/WebM EBML binary tag & attachment appender.
//! Byte-exact port of `com.music.bitchord.download.WebmTagger`.

const EBML_HEADER_ID: &[u8] = &[0x1A, 0x45, 0xDF, 0xA3];
const SEGMENT_ID: &[u8] = &[0x18, 0x53, 0x80, 0x67];

const ID_TAGS: &[u8] = &[0x12, 0x54, 0xC3, 0x67];
const ID_TAG: &[u8] = &[0x73, 0x73];
const ID_TARGETS: &[u8] = &[0x63, 0xC0];
const ID_SIMPLETAG: &[u8] = &[0x67, 0xC8];
const ID_TAGNAME: &[u8] = &[0x45, 0xA3];
const ID_TAGSTRING: &[u8] = &[0x44, 0x87];
const ID_ATTACHMENTS: &[u8] = &[0x19, 0x41, 0xA4, 0x69];
const ID_ATTACHEDFILE: &[u8] = &[0x61, 0xA7];
const ID_FILENAME: &[u8] = &[0x46, 0x6E];
const ID_FILEDESCRIPTION: &[u8] = &[0x46, 0x7E];
const ID_FILEMIMETYPE: &[u8] = &[0x46, 0x60];
const ID_FILEDATA: &[u8] = &[0x46, 0x5C];
const ID_FILEUID: &[u8] = &[0x46, 0xAE];
const WORD_LYRICS_FIELD: &str = "BITCHORD_LYRICS";

struct EbmlSize {
    value: u64,
    width: usize,
    is_unknown: bool,
}

fn is_blank(s: &str) -> bool {
    s.chars().all(|c| c.is_whitespace())
}

fn read_size(bytes: &[u8], offset: usize) -> Option<EbmlSize> {
    if offset >= bytes.len() {
        return None;
    }
    let first = bytes[offset];
    let mut width = 1usize;
    let mut mask = 0x80u8;
    while mask != 0 && (first & mask) == 0 {
        mask >>= 1;
        width += 1;
    }
    if mask == 0 || offset + width > bytes.len() {
        return None;
    }
    let mut value = (first & (mask - 1)) as u64;
    for i in 1..width {
        value = (value << 8) | (bytes[offset + i] as u64);
    }
    let max_val = (1u64 << (7 * width)) - 1;
    Some(EbmlSize {
        value,
        width,
        is_unknown: value == max_val,
    })
}

fn write_vint(buf: &mut [u8], offset: usize, mut value: u64, width: usize) {
    for i in (0..width).rev() {
        buf[offset + i] = (value & 0xFF) as u8;
        value >>= 8;
    }
    buf[offset] |= 0x80u8 >> (width - 1);
}

fn encode_vint(value: u64) -> Vec<u8> {
    let mut width = 1usize;
    while width < 8 && value > (1u64 << (7 * width)) - 2 {
        width += 1;
    }
    let mut buf = vec![0u8; width];
    write_vint(&mut buf, 0, value, width);
    buf
}

fn elem(id: &[u8], payload: &[u8]) -> Vec<u8> {
    let vint = encode_vint(payload.len() as u64);
    let mut out = Vec::with_capacity(id.len() + vint.len() + payload.len());
    out.extend_from_slice(id);
    out.extend_from_slice(&vint);
    out.extend_from_slice(payload);
    out
}

fn simple_tag(name: &str, value: &str) -> Vec<u8> {
    let name_elem = elem(ID_TAGNAME, name.as_bytes());
    let str_elem = elem(ID_TAGSTRING, value.as_bytes());
    let mut payload = Vec::with_capacity(name_elem.len() + str_elem.len());
    payload.extend_from_slice(&name_elem);
    payload.extend_from_slice(&str_elem);
    elem(ID_SIMPLETAG, &payload)
}

#[allow(clippy::too_many_arguments)]
pub fn tag_webm(
    bytes: &[u8],
    title: &str,
    artist: &str,
    album: Option<&str>,
    lyrics: Option<&str>,
    cover: Option<&[u8]>,
    cover_mime: &str,
    word_lyrics: Option<&str>,
) -> Option<Vec<u8>> {
    let mut tail = Vec::new();

    let mut simple: Vec<Vec<u8>> = Vec::new();
    if !is_blank(title) {
        simple.push(simple_tag("TITLE", title));
    }
    if !is_blank(artist) {
        simple.push(simple_tag("ARTIST", artist));
    }
    if let Some(a) = album {
        if !is_blank(a) {
            simple.push(simple_tag("ALBUM", a));
        }
    }
    if let Some(l) = lyrics {
        if !is_blank(l) {
            simple.push(simple_tag("LYRICS", l));
        }
    }
    if let Some(wl) = word_lyrics {
        if !is_blank(wl) {
            simple.push(simple_tag(WORD_LYRICS_FIELD, wl));
        }
    }
    if !simple.is_empty() {
        let mut tag_payload = elem(ID_TARGETS, &[]);
        for s in simple {
            tag_payload.extend_from_slice(&s);
        }
        let tag_elem = elem(ID_TAG, &tag_payload);
        tail.extend_from_slice(&elem(ID_TAGS, &tag_elem));
    }

    if let Some(cov) = cover {
        if !cov.is_empty() {
            let mut att_payload = Vec::new();
            att_payload.extend_from_slice(&elem(ID_FILENAME, b"cover.jpg"));
            att_payload.extend_from_slice(&elem(ID_FILEDESCRIPTION, b"Cover (front)"));
            att_payload.extend_from_slice(&elem(ID_FILEMIMETYPE, cover_mime.as_bytes()));
            att_payload.extend_from_slice(&elem(ID_FILEUID, &[0, 0, 0, 0, 0, 0, 0, 1]));
            att_payload.extend_from_slice(&elem(ID_FILEDATA, cov));
            let att_file = elem(ID_ATTACHEDFILE, &att_payload);
            tail.extend_from_slice(&elem(ID_ATTACHMENTS, &att_file));
        }
    }

    if tail.is_empty() {
        return None;
    }
    if bytes.len() < 16 || !bytes.starts_with(EBML_HEADER_ID) {
        return None;
    }
    let header_size = read_size(bytes, EBML_HEADER_ID.len())?;
    let seg_id_off = EBML_HEADER_ID.len() + header_size.width + (header_size.value as usize);
    if seg_id_off + 4 > bytes.len() || &bytes[seg_id_off..seg_id_off + 4] != SEGMENT_ID {
        return None;
    }
    let seg_size = read_size(bytes, seg_id_off + SEGMENT_ID.len())?;
    let seg_content_start = seg_id_off + SEGMENT_ID.len() + seg_size.width;

    if seg_size.is_unknown {
        let mut out = Vec::with_capacity(bytes.len() + tail.len());
        out.extend_from_slice(bytes);
        out.extend_from_slice(&tail);
        return Some(out);
    }

    let declared_end = seg_content_start as u64 + seg_size.value;
    if declared_end != bytes.len() as u64 {
        return None;
    }

    let new_size = seg_size.value + tail.len() as u64;
    let max_for_width = (1u64 << (7 * seg_size.width)) - 2;
    if new_size > max_for_width {
        return None;
    }

    let mut out = Vec::with_capacity(bytes.len() + tail.len());
    out.extend_from_slice(bytes);
    out.extend_from_slice(&tail);
    write_vint(&mut out, seg_id_off + SEGMENT_ID.len(), new_size, seg_size.width);
    Some(out)
}
