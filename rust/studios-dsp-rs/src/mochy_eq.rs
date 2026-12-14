//! Exact Rust port of `com.music.bitchord.playback.mochy.MochyParametricEqProcessor`
//! hot-path DSP loop: 10-band cascaded Direct Form II Transposed biquads + preamp
//! headroom + soft-clip tanh limiter at ±0.98.

#[inline(always)]
fn java_round_f64(x: f64) -> i32 {
    if x.is_nan() {
        0
    } else {
        (x + 0.5).floor() as i32
    }
}

/// Processes interleaved 16-bit PCM in-place through `band_count` cascaded DF-II
/// transposed biquad filters with `coeffs` (stride 5: b0, b1, b2, a1, a2) and
/// per-(band, channel) state arrays `z1`, `z2`.
#[allow(clippy::too_many_arguments)]
pub fn process_parametric_eq(
    pcm: &mut [i16],
    count: usize,
    channels: usize,
    band_count: usize,
    preamp_linear: f64,
    coeffs: &[f64],
    z1: &mut [f64],
    z2: &mut [f64],
) {
    if count == 0 || channels == 0 || band_count == 0 {
        return;
    }
    if pcm.len() < count
        || coeffs.len() < band_count * 5
        || z1.len() < band_count * channels
        || z2.len() < band_count * channels
    {
        return;
    }

    let mut work = vec![0.0_f64; count];
    let inv32768 = 1.0_f64 / 32768.0_f64;
    for i in 0..count {
        work[i] = (pcm[i] as f64) * inv32768 * preamp_linear;
    }

    let frames = count / channels;
    for b in 0..band_count {
        let co = b * 5;
        let b0 = coeffs[co];
        let b1 = coeffs[co + 1];
        let b2 = coeffs[co + 2];
        let a1 = coeffs[co + 3];
        let a2 = coeffs[co + 4];
        let st_base = b * channels;
        for c in 0..channels {
            let mut s1 = z1[st_base + c];
            let mut s2 = z2[st_base + c];
            let mut idx = c;
            for _ in 0..frames {
                let x = work[idx];
                let y = b0 * x + s1;
                s1 = b1 * x - a1 * y + s2;
                s2 = b2 * x - a2 * y;
                work[idx] = y;
                idx += channels;
            }
            z1[st_base + c] = if s1.is_finite() { s1 } else { 0.0 };
            z2[st_base + c] = if s2.is_finite() { s2 } else { 0.0 };
        }
    }

    for i in 0..count {
        let v = work[i];
        let limited = if v > 0.98 {
            0.98 + 0.02 * ((v - 0.98) * 10.0).tanh()
        } else if v < -0.98 {
            -0.98 + 0.02 * ((v + 0.98) * 10.0).tanh()
        } else {
            v
        };
        pcm[i] = java_round_f64(limited * 32767.0).clamp(-32768, 32767) as i16;
    }
}
