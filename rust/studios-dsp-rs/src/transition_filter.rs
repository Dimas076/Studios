//! Exact Rust port of `com.music.bitchord.playback.TransitionFilterProcessor`
//! 24 dB/oct Butterworth SVF low-pass / high-pass + Automix tape feedback echo-out.

const STAGES: usize = 2;
const ECHO_FEEDBACK: f32 = 0.4;
const ECHO_WET: f32 = 0.5;

/// Processes `sub_block` interleaved Float32 frames starting at `frame_offset`
/// through 2-stage Butterworth SVF low-pass and/or high-pass filters.
#[allow(clippy::too_many_arguments)]
pub fn process_transition_filter_block(
    samples: &mut [f32],
    frame_offset: usize,
    sub_block: usize,
    channels: usize,
    low_on: bool,
    high_on: bool,
    low_a1: &[f32],
    low_a2: &[f32],
    low_a3: &[f32],
    high_a1: &[f32],
    high_a2: &[f32],
    high_a3: &[f32],
    high_k: &[f32],
    low_state: &mut [f32],
    high_state: &mut [f32],
) {
    if sub_block == 0 || channels == 0 {
        return;
    }
    let end = (frame_offset + sub_block) * channels;
    if samples.len() < end
        || low_state.len() < channels * STAGES * 2
        || high_state.len() < channels * STAGES * 2
    {
        return;
    }

    for f in 0..sub_block {
        let base_idx = (frame_offset + f) * channels;
        for ch in 0..channels {
            let mut val = samples[base_idx + ch];
            if low_on {
                for stage in 0..STAGES {
                    let i = (ch * STAGES + stage) * 2;
                    let ic1 = low_state[i];
                    let ic2 = low_state[i + 1];
                    let v3 = val - ic2;
                    let v1 = low_a1[stage] * ic1 + low_a2[stage] * v3;
                    let v2 = ic2 + low_a2[stage] * ic1 + low_a3[stage] * v3;
                    low_state[i] = 2.0 * v1 - ic1;
                    low_state[i + 1] = 2.0 * v2 - ic2;
                    val = v2;
                }
            }
            if high_on {
                for stage in 0..STAGES {
                    let i = (ch * STAGES + stage) * 2;
                    let ic1 = high_state[i];
                    let ic2 = high_state[i + 1];
                    let v3 = val - ic2;
                    let v1 = high_a1[stage] * ic1 + high_a2[stage] * v3;
                    let v2 = ic2 + high_a2[stage] * ic1 + high_a3[stage] * v3;
                    high_state[i] = 2.0 * v1 - ic1;
                    high_state[i + 1] = 2.0 * v2 - ic2;
                    val -= high_k[stage] * v1 + v2;
                }
            }
            samples[base_idx + ch] = val;
        }
    }
}

/// Tape-style Automix echo-out loop over `frame_count` interleaved Float32 frames.
/// Returns updated ring position.
#[allow(clippy::too_many_arguments)]
pub fn process_transition_echo(
    samples: &mut [f32],
    frame_count: usize,
    channels: usize,
    delay: usize,
    ring: &mut [f32],
    echo_low: &mut [f32],
    echo_high: &mut [f32],
    low_coeff: f32,
    high_coeff: f32,
    mut send: f32,
    target_send: f32,
    mut dry: f32,
    target_dry: f32,
    mut position: usize,
) -> usize {
    if frame_count == 0 || channels == 0 || delay == 0 {
        return position;
    }
    if samples.len() < frame_count * channels
        || ring.len() < delay * channels
        || echo_low.len() < channels
        || echo_high.len() < channels
    {
        return position;
    }

    let send_step = (target_send - send) / (frame_count as f32);
    let dry_step = (target_dry - dry) / (frame_count as f32);

    for f in 0..frame_count {
        send += send_step;
        dry += dry_step;
        let base = f * channels;
        let ring_base = position * channels;
        for c in 0..channels {
            let input = samples[base + c];
            let delayed = ring[ring_base + c];
            let darker = echo_low[c] + low_coeff * (delayed - echo_low[c]);
            echo_low[c] = darker;
            let rumble = echo_high[c] + high_coeff * (darker - echo_high[c]);
            echo_high[c] = rumble;
            ring[ring_base + c] = input * send + (darker - rumble) * ECHO_FEEDBACK;
            samples[base + c] = input * dry + delayed * ECHO_WET;
        }
        position += 1;
        if position == delay {
            position = 0;
        }
    }
    position
}
