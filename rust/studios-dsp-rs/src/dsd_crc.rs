//! Exact Rust port of `com.music.bitchord.playback.dsd.DstFrameCrc`
//! (CRC-32 polynomial 0x80000011, MSB-first, 256-entry compile-time lookup table).

const POLY: u32 = 0x8000_0011;

const fn build_table() -> [u32; 256] {
    let mut table = [0_u32; 256];
    let mut i = 0usize;
    while i < 256 {
        let mut crc = (i as u32) << 24;
        let mut b = 0;
        while b < 8 {
            if (crc & 0x8000_0000) != 0 {
                crc = (crc << 1) ^ POLY;
            } else {
                crc <<= 1;
            }
            b += 1;
        }
        table[i] = crc;
        i += 1;
    }
    table
}

static CRC_TABLE: [u32; 256] = build_table();

pub fn dst_frame_crc(bytes: &[u8]) -> i32 {
    let mut crc: u32 = 0;
    for &b in bytes {
        let idx = ((crc >> 24) as u8) ^ b;
        crc = (crc << 8) ^ CRC_TABLE[idx as usize];
    }
    crc as i32
}
