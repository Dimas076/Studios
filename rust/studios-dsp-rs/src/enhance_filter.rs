//! Unit 20: EnhanceFilter — 5x5 Lee edge-preserving local-statistics denoise + Catmull-Rom 4-tap cubic upscale.
//! Exact arithmetic matching `com.auvalys.music.feature.poster.enhance.EnhanceFilter`.

const R: isize = 2;
const ONE_HALF: i32 = 2048;

#[inline(always)]
fn clamp_u8(v: i32) -> i32 {
    v.clamp(0, 255)
}

#[inline(always)]
#[allow(clippy::too_many_arguments)]
fn mix4(a: i32, b: i32, c: i32, d: i32, wa: i32, wb: i32, wc: i32, wd: i32) -> i32 {
    let r = (((a >> 16) & 0xFF) * wa
        + ((b >> 16) & 0xFF) * wb
        + ((c >> 16) & 0xFF) * wc
        + ((d >> 16) & 0xFF) * wd
        + ONE_HALF)
        >> 12;
    let g = (((a >> 8) & 0xFF) * wa
        + ((b >> 8) & 0xFF) * wb
        + ((c >> 8) & 0xFF) * wc
        + ((d >> 8) & 0xFF) * wd
        + ONE_HALF)
        >> 12;
    let bl = ((a & 0xFF) * wa
        + (b & 0xFF) * wb
        + (c & 0xFF) * wc
        + (d & 0xFF) * wd
        + ONE_HALF)
        >> 12;
    ((0xFFu32 << 24) as i32) | (clamp_u8(r) << 16) | (clamp_u8(g) << 8) | clamp_u8(bl)
}

fn box_mean_5x5(src: &[f32], dst: &mut [f32], tmp: &mut [f32], row_sum: &mut [f32], w: usize, h: usize) {
    let k = 1.0f32 / (2 * R + 1) as f32;
    let w_last = (w - 1) as isize;
    for y in 0..h {
        let o = y * w;
        let mut s = 0.0f32;
        for d in -R..=R {
            s += src[o + d.clamp(0, w_last) as usize];
        }
        for x in 0..w {
            tmp[o + x] = s * k;
            let xi = x as isize;
            let add_x = (xi + R + 1).min(w_last) as usize;
            let sub_x = (xi - R).max(0) as usize;
            s += src[o + add_x] - src[o + sub_x];
        }
    }
    row_sum[..w].fill(0.0f32);
    let h_last = (h - 1) as isize;
    for d in -R..=R {
        let o = (d.clamp(0, h_last) as usize) * w;
        for x in 0..w {
            row_sum[x] += tmp[o + x];
        }
    }
    for y in 0..h {
        let o = y * w;
        for x in 0..w {
            dst[o + x] = row_sum[x] * k;
        }
        let yi = y as isize;
        let add = ((yi + R + 1).min(h_last) as usize) * w;
        let sub = ((yi - R).max(0) as usize) * w;
        for x in 0..w {
            row_sum[x] += tmp[add + x] - tmp[sub + x];
        }
    }
}

/// Kotlin's Float.roundToInt() uses Java Math.round(x) = floor(x + 0.5).
#[inline(always)]
fn kotlin_round_to_int(x: f32) -> i32 {
    (x + 0.5f32).floor() as i32
}

pub fn denoise_lee(win: &mut [i32], w: usize, h: usize, noise: f32) {
    let n = w * h;
    if n == 0 || win.len() < n || noise <= 0.0f32 {
        return;
    }
    let mut fi = vec![0.0f32; n];
    let mut fii = vec![0.0f32; n];
    let mut fm = vec![0.0f32; n];
    let mut fc = vec![0.0f32; n];
    let mut ft = vec![0.0f32; n];
    let mut row_sum = vec![0.0f32; w];

    for i in 0..n {
        let c = win[i];
        let y = 0.299f32 * ((c >> 16) & 0xFF) as f32
            + 0.587f32 * ((c >> 8) & 0xFF) as f32
            + 0.114f32 * (c & 0xFF) as f32;
        fi[i] = y;
        fii[i] = y * y;
    }
    box_mean_5x5(&fi, &mut fm, &mut ft, &mut row_sum, w, h);
    box_mean_5x5(&fii, &mut fc, &mut ft, &mut row_sum, w, h);

    let e2 = noise * noise;
    for i in 0..n {
        let m = fm[i];
        let v = (fc[i] - m * m).max(0.0f32);
        let y = fi[i];
        let d = kotlin_round_to_int(m + v / (v + e2) * (y - m) - y);
        if d == 0 {
            continue;
        }
        let c = win[i];
        let r = clamp_u8(((c >> 16) & 0xFF) + d);
        let g = clamp_u8(((c >> 8) & 0xFF) + d);
        let b = clamp_u8((c & 0xFF) + d);
        win[i] = ((0xFFu32 << 24) as i32) | (r << 16) | (g << 8) | b;
    }
}

#[allow(clippy::too_many_arguments)]
pub fn upscale_cubic(
    win: &[i32],
    ww: usize,
    wy0: usize,
    wx0: usize,
    sy0: usize,
    sy1: usize,
    ux0: usize,
    ux1: usize,
    uw: usize,
    uy0: usize,
    uy1: usize,
    h_idx: &[i32],
    h_w: &[i32],
    v_idx: &[i32],
    v_w: &[i32],
    up: &mut [i32],
) {
    let h_rows = sy1.saturating_sub(sy0);
    if h_rows == 0 || uw == 0 || uy1 <= uy0 {
        return;
    }
    let mut h_buf = vec![0i32; h_rows * uw];
    for r in 0..h_rows {
        let srow = (sy0 + r - wy0) * ww;
        let orow = r * uw;
        for x in ux0..ux1 {
            let k = 4 * x;
            let p0 = win[srow + (h_idx[k] as usize - wx0)];
            let p1 = win[srow + (h_idx[k + 1] as usize - wx0)];
            let p2 = win[srow + (h_idx[k + 2] as usize - wx0)];
            let p3 = win[srow + (h_idx[k + 3] as usize - wx0)];
            h_buf[orow + (x - ux0)] = mix4(p0, p1, p2, p3, h_w[k], h_w[k + 1], h_w[k + 2], h_w[k + 3]);
        }
    }
    for y in uy0..uy1 {
        let k = 4 * y;
        let r0 = (v_idx[k] as usize - sy0) * uw;
        let r1 = (v_idx[k + 1] as usize - sy0) * uw;
        let r2 = (v_idx[k + 2] as usize - sy0) * uw;
        let r3 = (v_idx[k + 3] as usize - sy0) * uw;
        let w0 = v_w[k];
        let w1 = v_w[k + 1];
        let w2 = v_w[k + 2];
        let w3 = v_w[k + 3];
        let orow = (y - uy0) * uw;
        for x in 0..uw {
            up[orow + x] = mix4(
                h_buf[r0 + x],
                h_buf[r1 + x],
                h_buf[r2 + x],
                h_buf[r3 + x],
                w0,
                w1,
                w2,
                w3,
            );
        }
    }
}
