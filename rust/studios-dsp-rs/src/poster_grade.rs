//! Unit 19: Effects.GradeMap.apply — Fixed-point Q12 colour grading, saturation, key-light/vignette
//! gain, Bayer 4x4 dithering, and deterministic hash film grain.
//! Exact 32-bit integer arithmetic matching Kotlin bit-for-bit (0 pixel diff).

const ALPHA: i32 = (0xFFu32 << 24) as i32;
// (((it + 0.5f) / 16f - 0.5f) * 256f).roundToInt()
const BAYER256: [i32; 16] = [
    -120, 8, -88, 40, 72, -56, 104, -24, -72, 56, -104, 24, 120, -8, 88, -40,
];

#[allow(clippy::too_many_arguments)]
pub fn apply_grade_map_rows(
    buf: &mut [i32],
    w: usize,
    y0: usize,
    n: usize,
    gain: &[i32],
    lr: &[i32],
    lg: &[i32],
    lb: &[i32],
    sat: i32,
    curve: bool,
    amp: i32,
    gs: u32,
    frame: i32,
) {
    if w == 0 || n == 0 || buf.len() < w * n || lr.len() < 256 || lg.len() < 256 || lb.len() < 256 {
        return;
    }
    let frame_term = frame.wrapping_mul(1013904223i32);
    for ry in 0..n {
        let y = y0 + ry;
        let brow = (y & 3) * 4;
        let off = ry * w;
        let grow = y * w;
        if grow + w > gain.len() {
            break;
        }
        let y_term = ((y as i32) >> gs).wrapping_mul(668265263i32).wrapping_add(frame_term);
        for x in 0..w {
            let c = buf[off + x];
            let mut r: i32;
            let mut g: i32;
            let mut b: i32;
            if curve {
                r = lr[((c >> 16) & 0xFF) as usize];
                g = lg[((c >> 8) & 0xFF) as usize];
                b = lb[(c & 0xFF) as usize];
                if sat != 256 {
                    let lum = (54 * r + 183 * g + 19 * b) >> 8;
                    r = lum + (((r - lum) * sat) >> 8);
                    g = lum + (((g - lum) * sat) >> 8);
                    b = lum + (((b - lum) * sat) >> 8);
                }
            } else {
                r = ((c >> 16) & 0xFF) << 4;
                g = ((c >> 8) & 0xFF) << 4;
                b = (c & 0xFF) << 4;
            }
            let m = gain[grow + x];
            let mut d = BAYER256[brow + (x & 3)] + 128;
            if amp != 0 {
                let mut hsh = ((x as i32) >> gs).wrapping_mul(374761393i32).wrapping_add(y_term);
                hsh = (hsh ^ ((hsh as u32) >> 13) as i32).wrapping_mul(1274126177i32);
                hsh ^= ((hsh as u32) >> 16) as i32;
                d += (((hsh & 0xFFFF) - 32768).wrapping_mul(amp)) >> 15;
            }
            let ir = ((((r.wrapping_mul(m)) >> 8) + d) >> 8).clamp(0, 255);
            let ig = ((((g.wrapping_mul(m)) >> 8) + d) >> 8).clamp(0, 255);
            let ib = ((((b.wrapping_mul(m)) >> 8) + d) >> 8).clamp(0, 255);
            buf[off + x] = (c & ALPHA) | (ir << 16) | (ig << 8) | ib;
        }
    }
}
