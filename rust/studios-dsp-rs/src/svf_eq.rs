//! Exact Rust port of `com.music.bitchord.playback.EqualizerProcessor`
//! 10-band trapezoidal State-Variable Filter (SVF) Float32 sub-block loop.

const DENORMAL_FLOOR: f32 = 1e-12;

/// Processes `sub_block` interleaved Float32 frames starting at `frame_offset`
/// through `active_count` SVF slots, applies `channel_gain`, and flushes denormals.
#[allow(clippy::too_many_arguments)]
pub fn process_svf_eq_block(
    samples: &mut [f32],
    frame_offset: usize,
    sub_block: usize,
    channels: usize,
    slots: usize,
    active_slots: &[i32],
    active_count: usize,
    coeff_a1: &[f32],
    coeff_a2: &[f32],
    coeff_a3: &[f32],
    mix_input: &[f32],
    mix_band: &[f32],
    mix_low: &[f32],
    channel_gain: &[f32],
    state: &mut [f32],
) {
    if sub_block == 0 || channels == 0 || slots == 0 {
        return;
    }
    let end_sample = (frame_offset + sub_block) * channels;
    if samples.len() < end_sample
        || state.len() < channels * slots * 2
        || channel_gain.len() < channels
        || active_slots.len() < active_count
    {
        return;
    }

    for f in 0..sub_block {
        let base_idx = (frame_offset + f) * channels;
        for ch in 0..channels {
            let mut sample = samples[base_idx + ch];
            let ch_base = ch * slots;
            for idx in 0..active_count {
                let slot = active_slots[idx] as usize;
                let si = (ch_base + slot) * 2;
                let ic1 = state[si];
                let ic2 = state[si + 1];
                let v3 = sample - ic2;
                let a1 = coeff_a1[slot];
                let a2 = coeff_a2[slot];
                let a3 = coeff_a3[slot];
                let v1 = a1 * ic1 + a2 * v3;
                let v2 = ic2 + a2 * ic1 + a3 * v3;
                state[si] = 2.0 * v1 - ic1;
                state[si + 1] = 2.0 * v2 - ic2;
                sample = mix_input[slot] * sample + mix_band[slot] * v1 + mix_low[slot] * v2;
            }
            samples[base_idx + ch] = sample * channel_gain[ch];
        }
    }

    // Flush denormals
    for idx in 0..active_count {
        let slot = active_slots[idx] as usize;
        for ch in 0..channels {
            let si = (ch * slots + slot) * 2;
            if state[si].abs() < DENORMAL_FLOOR {
                state[si] = 0.0;
            }
            if state[si + 1].abs() < DENORMAL_FLOOR {
                state[si + 1] = 0.0;
            }
        }
    }
}
