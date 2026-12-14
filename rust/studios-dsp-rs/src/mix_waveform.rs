//! Exact Rust port of `com.music.bitchord.playback.smart.MixWaveform`
//! 3-band 12 dB/oct crossover peak envelope accumulator.

/// Accumulates 3-band peak envelopes into `low`, `mid`, `high` bins from decoded mono `samples`.
/// `filter_state` = `[l1, l2, h1, h2]`.
#[allow(clippy::too_many_arguments)]
pub fn accumulate_mix_waveform(
    samples: &[f32],
    low_a: f32,
    high_a: f32,
    first_bin: f64,
    bin_step: f64,
    low: &mut [f32],
    mid: &mut [f32],
    high: &mut [f32],
    filter_state: &mut [f32; 4],
) {
    let bins = low.len().min(mid.len()).min(high.len());
    if bins == 0 || samples.is_empty() {
        return;
    }
    let mut l1 = filter_state[0];
    let mut l2 = filter_state[1];
    let mut h1 = filter_state[2];
    let mut h2 = filter_state[3];

    for (index, &x) in samples.iter().enumerate() {
        l1 += low_a * (x - l1);
        l2 += low_a * (l1 - l2);
        h1 += high_a * (x - h1);
        h2 += high_a * (h1 - h2);
        let position = first_bin + (index as f64) * bin_step;
        if position < 0.0 {
            continue;
        }
        let bin = position as usize;
        if bin >= bins {
            break;
        }
        let lo = l2.abs();
        let mi = (h2 - l2).abs();
        let hi = (x - h2).abs();
        if lo > low[bin] {
            low[bin] = lo;
        }
        if mi > mid[bin] {
            mid[bin] = mi;
        }
        if hi > high[bin] {
            high[bin] = hi;
        }
    }

    filter_state[0] = l1;
    filter_state[1] = l2;
    filter_state[2] = h1;
    filter_state[3] = h2;
}
