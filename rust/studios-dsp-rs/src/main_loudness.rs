//! Exact Rust port of `com.music.bitchord.playback.LoudnessProcessor`
//! Float32 normalization + crossfade blend trim + peak catcher limiter.

const LIMIT: f32 = 0.985;

/// Processes interleaved Float32 samples in-place.
/// `state` = `[current_gain, current_trim, reduction]`.
#[allow(clippy::too_many_arguments)]
pub fn process_main_loudness(
    samples: &mut [f32],
    frames: usize,
    channels: usize,
    target_gain: f32,
    target_trim: f32,
    glide_coef: f32,
    release_coef: f32,
    state: &mut [f32; 3],
) {
    if frames == 0 || channels == 0 || samples.len() < frames * channels {
        return;
    }
    let mut gain = state[0];
    let mut trim = state[1];
    let mut gr = state[2];
    let mut index = 0usize;

    for _ in 0..frames {
        gain += (target_gain - gain) * glide_coef;
        trim += (target_trim - trim) * glide_coef;
        let scale = gain * trim;
        let mut peak = 0.0_f32;
        for ch in 0..channels {
            let mag = samples[index + ch].abs();
            if mag > peak {
                peak = mag;
            }
        }
        peak *= scale;
        let wanted = if peak > LIMIT { LIMIT / peak } else { 1.0_f32 };
        gr = if wanted < gr {
            wanted
        } else {
            gr + (wanted - gr) * release_coef
        };
        let applied = scale * gr;
        for ch in 0..channels {
            samples[index + ch] *= applied;
        }
        index += channels;
    }

    state[0] = gain;
    state[1] = trim;
    state[2] = gr;
}
