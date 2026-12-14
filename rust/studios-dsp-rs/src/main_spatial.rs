//! Exact Rust port of `com.music.bitchord.playback.SpatialAudioProcessor`
//! Float32 stereo mid/side widener + delayed 1-pole lowpass crossfeed.

const WIDTH_GAIN: f32 = 2.5;
const OUTPUT_GAIN: f32 = 0.82;
const CROSSFEED_GAIN: f32 = 0.2;
const LOWPASS_COEFF: f32 = 0.3;

/// Processes interleaved stereo Float32 samples in-place.
/// `state` = `[delay_index_as_f32, lowpass_left, lowpass_right]`.
pub fn process_main_spatial(
    samples: &mut [f32],
    frames: usize,
    delay_left: &mut [f32],
    delay_right: &mut [f32],
    state: &mut [f32; 3],
) {
    let delay_size = delay_left.len();
    if frames == 0
        || delay_size == 0
        || delay_right.len() < delay_size
        || samples.len() < frames * 2
    {
        return;
    }

    let mut d_idx = (state[0] as usize) % delay_size;
    let mut lp_l = state[1];
    let mut lp_r = state[2];
    let total = frames * 2;
    let mut idx = 0usize;

    while idx < total {
        let left = samples[idx];
        let right = samples[idx + 1];

        let mid = (left + right) * 0.5;
        let side = (left - right) * 0.5 * WIDTH_GAIN;
        let mut widened_left = mid + side;
        let mut widened_right = mid - side;

        let delayed_right = delay_right[d_idx];
        let delayed_left = delay_left[d_idx];
        lp_l += LOWPASS_COEFF * (delayed_right - lp_l);
        lp_r += LOWPASS_COEFF * (delayed_left - lp_r);
        widened_left += lp_l * CROSSFEED_GAIN;
        widened_right += lp_r * CROSSFEED_GAIN;

        delay_left[d_idx] = left;
        delay_right[d_idx] = right;
        d_idx += 1;
        if d_idx == delay_size {
            d_idx = 0;
        }

        samples[idx] = widened_left * OUTPUT_GAIN;
        samples[idx + 1] = widened_right * OUTPUT_GAIN;
        idx += 2;
    }

    state[0] = d_idx as f32;
    state[1] = lp_l;
    state[2] = lp_r;
}
