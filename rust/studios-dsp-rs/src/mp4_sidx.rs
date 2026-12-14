//! Unit 21 (Wave 5): Mp4Sidx — Fragmented MP4 box walker & `sidx` segment index builder.
//! Byte-exact port of `com.music.bitchord.download.Mp4Sidx` + `Mp4Boxes`.

#[derive(Clone, Copy)]
struct Mp4Box {
    offset: usize,
    header_len: usize,
    size: usize,
    btype: [u8; 4],
}

impl Mp4Box {
    #[inline]
    fn content(&self) -> usize {
        self.offset + self.header_len
    }
    #[inline]
    fn end(&self) -> usize {
        self.offset + self.size
    }
}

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

#[inline]
fn write_u32(b: &mut [u8], off: usize, val: u64) {
    b[off] = ((val >> 24) & 0xFF) as u8;
    b[off + 1] = ((val >> 16) & 0xFF) as u8;
    b[off + 2] = ((val >> 8) & 0xFF) as u8;
    b[off + 3] = (val & 0xFF) as u8;
}

#[inline]
fn write_u64(b: &mut [u8], off: usize, val: u64) {
    for i in 0..8 {
        b[off + i] = ((val >> (8 * (7 - i))) & 0xFF) as u8;
    }
}

fn parse_boxes(bytes: &[u8], start: usize, end: usize) -> Vec<Mp4Box> {
    let mut out = Vec::new();
    let end = end.min(bytes.len());
    let mut pos = start;
    while pos + 8 <= end {
        let Some(mut size) = read_u32(bytes, pos) else {
            break;
        };
        let mut header = 8usize;
        if size == 1 {
            if pos + 16 > end {
                break;
            }
            let Some(s64) = read_u64(bytes, pos + 8) else {
                break;
            };
            size = s64;
            header = 16;
        } else if size == 0 {
            size = (end - pos) as u64;
        }
        if size < header as u64 || size > (end - pos) as u64 {
            break;
        }
        let btype = [bytes[pos + 4], bytes[pos + 5], bytes[pos + 6], bytes[pos + 7]];
        out.push(Mp4Box {
            offset: pos,
            header_len: header,
            size: size as usize,
            btype,
        });
        pos += size as usize;
    }
    out
}

fn find_child(bytes: &[u8], parent: Mp4Box, btype: &[u8; 4]) -> Option<Mp4Box> {
    parse_boxes(bytes, parent.content(), parent.end())
        .into_iter()
        .find(|b| &b.btype == btype)
}

fn box_flags(bytes: &[u8], b: Mp4Box) -> Option<u32> {
    Some((read_u32(bytes, b.content())? as u32) & 0x00FF_FFFF)
}

fn moof_samples_total_duration(
    bytes: &[u8],
    moof: Mp4Box,
    track_id: u64,
    trex_duration: u64,
    trex_size: u64,
) -> Option<u64> {
    let mut total_ticks = 0u64;
    for traf in parse_boxes(bytes, moof.content(), moof.end())
        .into_iter()
        .filter(|b| &b.btype == b"traf")
    {
        let parts = parse_boxes(bytes, traf.content(), traf.end());
        let Some(tfhd) = parts.iter().find(|b| &b.btype == b"tfhd").copied() else {
            continue;
        };
        if read_u32(bytes, tfhd.content() + 4)? != track_id {
            continue;
        }
        let tf = box_flags(bytes, tfhd)?;
        if (tf & 0x1) != 0 {
            return None;
        }
        let mut p = tfhd.content() + 8;
        if (tf & 0x2) != 0 {
            p += 4;
        }
        let default_duration = if (tf & 0x8) != 0 {
            let v = read_u32(bytes, p)?;
            p += 4;
            v
        } else {
            trex_duration
        };
        let default_size = if (tf & 0x10) != 0 {
            read_u32(bytes, p)?
        } else {
            trex_size
        };

        let mut cursor = parse_boxes(bytes, moof.end(), bytes.len())
            .into_iter()
            .find(|b| &b.btype == b"mdat")?
            .content() as i64;

        for trun in parts.iter().filter(|b| &b.btype == b"trun") {
            let f = box_flags(bytes, *trun)?;
            let count = read_u32(bytes, trun.content() + 4)? as usize;
            let mut q = trun.content() + 8;
            if (f & 0x1) != 0 {
                let data_off = read_u32(bytes, q)? as u32 as i32 as i64;
                cursor = (moof.offset as i64).wrapping_add(data_off);
                q += 4;
            }
            if (f & 0x4) != 0 {
                q += 4;
            }
            for _ in 0..count {
                let duration = if (f & 0x100) != 0 {
                    let v = read_u32(bytes, q)?;
                    q += 4;
                    v
                } else {
                    default_duration
                };
                let size = if (f & 0x200) != 0 {
                    let v = read_u32(bytes, q)?;
                    q += 4;
                    v
                } else {
                    default_size
                };
                if (f & 0x400) != 0 {
                    q += 4;
                }
                if (f & 0x800) != 0 {
                    q += 4;
                }
                if size == 0 || cursor < 0 || (cursor as u64) + size > bytes.len() as u64 {
                    return None;
                }
                total_ticks = total_ticks.wrapping_add(duration);
                cursor += size as i64;
            }
        }
    }
    Some(total_ticks)
}

fn decode_time(bytes: &[u8], moof: Mp4Box) -> Option<u64> {
    let traf = find_child(bytes, moof, b"traf")?;
    let tfdt = find_child(bytes, traf, b"tfdt")?;
    if tfdt.content() >= bytes.len() {
        return None;
    }
    if bytes[tfdt.content()] == 1 {
        read_u64(bytes, tfdt.content() + 4)
    } else {
        read_u32(bytes, tfdt.content() + 4)
    }
}

/// Returns `Some(new_bytes)` with `sidx` inserted right after `moov`, or `None` if nothing to do.
pub fn ensure_sidx(bytes: &[u8]) -> Option<Vec<u8>> {
    let top = parse_boxes(bytes, 0, bytes.len());
    if top.iter().any(|b| &b.btype == b"sidx") {
        return None;
    }
    let moov = top.iter().find(|b| &b.btype == b"moov").copied()?;
    let moofs: Vec<Mp4Box> = top.into_iter().filter(|b| &b.btype == b"moof").collect();
    if moofs.is_empty() || moofs[0].offset < moov.end() {
        return None;
    }

    let moov_children = parse_boxes(bytes, moov.content(), moov.end());
    let mvex = moov_children.iter().find(|b| &b.btype == b"mvex").copied()?;
    let traks: Vec<Mp4Box> = moov_children
        .into_iter()
        .filter(|b| &b.btype == b"trak")
        .collect();
    if traks.len() != 1 {
        return None;
    }
    let mdia = find_child(bytes, traks[0], b"mdia")?;
    let mdhd = find_child(bytes, mdia, b"mdhd")?;
    if mdhd.content() >= bytes.len() {
        return None;
    }
    let timescale = read_u32(
        bytes,
        mdhd.content() + if bytes[mdhd.content()] == 1 { 20 } else { 12 },
    )?;
    if timescale == 0 {
        return None;
    }
    let tkhd = find_child(bytes, traks[0], b"tkhd")?;
    if tkhd.content() >= bytes.len() {
        return None;
    }
    let track_id = read_u32(
        bytes,
        tkhd.content() + if bytes[tkhd.content()] == 1 { 20 } else { 12 },
    )?;
    let trex = parse_boxes(bytes, mvex.content(), mvex.end())
        .into_iter()
        .find(|b| &b.btype == b"trex" && read_u32(bytes, b.content() + 4) == Some(track_id));
    let trex_duration = trex
        .and_then(|b| read_u32(bytes, b.content() + 12))
        .unwrap_or(0);
    let trex_size = trex
        .and_then(|b| read_u32(bytes, b.content() + 16))
        .unwrap_or(0);

    struct Frag {
        offset: usize,
        end: usize,
        ticks: u64,
        decode_time: Option<u64>,
    }

    let mut fragments = Vec::with_capacity(moofs.len());
    for moof in moofs {
        let ticks = moof_samples_total_duration(bytes, moof, track_id, trex_duration, trex_size)?;
        fragments.push(Frag {
            offset: moof.offset,
            end: moof.end(),
            ticks,
            decode_time: decode_time(bytes, moof),
        });
    }
    let n = fragments.len();
    for i in 0..n {
        fragments[i].end = if i + 1 < n {
            fragments[i + 1].offset
        } else {
            bytes.len()
        };
    }
    if fragments
        .iter()
        .any(|f| f.ticks == 0 || f.end <= f.offset)
    {
        return None;
    }

    let sidx_size = 40 + 12 * n;
    let first_offset = (fragments[0].offset - moov.end()) as u64;
    let mut sidx = vec![0u8; sidx_size];
    write_u32(&mut sidx, 0, sidx_size as u64);
    sidx[4..8].copy_from_slice(b"sidx");
    sidx[8] = 1; // version 1: 64-bit times & offset
    write_u32(&mut sidx, 12, track_id);
    write_u32(&mut sidx, 16, timescale);
    write_u64(&mut sidx, 20, fragments[0].decode_time.unwrap_or(0));
    write_u64(&mut sidx, 28, first_offset);
    sidx[38] = ((n >> 8) & 0xFF) as u8;
    sidx[39] = (n & 0xFF) as u8;

    for (i, f) in fragments.iter().enumerate() {
        let at = 40 + 12 * i;
        write_u32(&mut sidx, at, (f.end - f.offset) as u64);
        write_u32(&mut sidx, at + 4, f.ticks);
        write_u32(&mut sidx, at + 8, 0x9000_0000u64);
    }

    let mut out = Vec::with_capacity(bytes.len() + sidx_size);
    out.extend_from_slice(&bytes[..moov.end()]);
    out.extend_from_slice(&sidx);
    out.extend_from_slice(&bytes[moov.end()..]);
    Some(out)
}
