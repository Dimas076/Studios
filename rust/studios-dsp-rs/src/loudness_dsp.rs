//! Exact Rust port of `com.music.bitchord.playback.mochy.LoudnessAudioProcessor`
//! stereo-linked compressor + track normalization boost + peak limiter + soft knee.

const BLOCK: usize = 32;
const TOGGLE_SECONDS: f32 = 0.15;
const CEILING: f32 = 0.944;
const KNEE: f32 = 0.95;

#[inline(always)]
fn java_round_f32(x: f32) -> i32 {
    if x.is_nan() {
        0
    } else {
        (x + 0.5).floor() as i32
    }
}

#[inline(always)]
fn to_pcm(sample: f32) -> i16 {
    let a = sample.abs();
    let shaped = if a <= KNEE {
        sample
    } else {
        let sign = if sample < 0.0 { -1.0_f32 } else { 1.0_f32 };
        (KNEE + (1.0 - KNEE) * ((a - KNEE) / (1.0 - KNEE)).tanh()) * sign
    };
    java_round_f32(shaped * 32767.0).clamp(-32768, 32767) as i16
}

/// Processes interleaved 16-bit PCM in-place for Loudness FX + track normalization.
/// `state` = `[amount, envelope, gain, norm_gain, limiter_gain]`.
/// Returns `loudness_reduction_db`.
#[allow(clippy::too_many_arguments)]
pub fn process_loudness(
    pcm: &mut [i16],
    frames: usize,
    channels: usize,
    sample_rate: i32,
    enabled: bool,
    boost_db: f32,
    compression: f32,
    target_norm_gain: f32,
    attack: f32,
    release: f32,
    limiter_release: f32,
    state: &mut [f32; 5],
) -> f32 {
    if frames == 0 || channels == 0 || sample_rate <= 0 || pcm.len() < frames * channels {
        return 0.0;
    }

    let target = if enabled { 1.0_f32 } else { 0.0_f32 };
    let mut amount = state[0];
    let mut envelope = state[1];
    let mut gain = state[2];
    let mut norm_gain = state[3];
    let mut limiter_gain = state[4];
    let scale = 1.0_f32 / 32768.0_f32;

    // Pure in-app track normalization boost path
    if target == 0.0 && amount == 0.0 {
        let norm_step = (target_norm_gain - norm_gain) / (frames.max(1) as f32);
        let mut idx = 0usize;
        if channels == 2 {
            for _ in 0..frames {
                norm_gain += norm_step;
                let mut l = (pcm[idx] as f32) * scale * norm_gain;
                let mut r = (pcm[idx + 1] as f32) * scale * norm_gain;
                let peak_out = l.abs().max(r.abs()) * limiter_gain;
                limiter_gain = if peak_out > CEILING {
                    limiter_gain * CEILING / peak_out
                } else {
                    limiter_gain + (1.0 - limiter_gain) * limiter_release
                };
                l *= limiter_gain;
                r *= limiter_gain;
                pcm[idx] = to_pcm(l);
                pcm[idx + 1] = to_pcm(r);
                idx += 2;
            }
        } else {
            for _ in 0..frames {
                norm_gain += norm_step;
                let mut l = (pcm[idx] as f32) * scale * norm_gain;
                let peak_out = l.abs() * limiter_gain;
                limiter_gain = if peak_out > CEILING {
                    limiter_gain * CEILING / peak_out
                } else {
                    limiter_gain + (1.0 - limiter_gain) * limiter_release
                };
                l *= limiter_gain;
                pcm[idx] = to_pcm(l);
                idx += 1;
            }
        }
        norm_gain = target_norm_gain;
        state[3] = norm_gain;
        state[4] = limiter_gain;
        return 0.0;
    }

    let compression = compression.clamp(0.0, 1.0);
    let threshold = -10.0 - 24.0 * compression;
    let slope = 1.0 - 1.0 / (1.0 + 3.0 * compression);
    let makeup = -threshold * slope * 0.5 * (if compression > 0.0 { 1.0 } else { 0.0 });
    let boost = boost_db.clamp(0.0, 12.0);
    let toggle_step = 1.0_f32 / ((sample_rate as f32) * TOGGLE_SECONDS);

    let mut deepest = 1.0_f32;
    let mut most_reduction = 0.0_f32;
    let mut f = 0usize;
    let mut idx = 0usize;
    while f < frames {
        let block = BLOCK.min(frames - f);
        let level_db = 20.0 * envelope.max(1e-6_f32).log10();
        let reduction = if compression > 0.0 && level_db > threshold {
            (threshold - level_db) * slope
        } else {
            0.0
        };
        if reduction < most_reduction {
            most_reduction = reduction;
        }
        let target_gain = 10.0_f32.powf((boost + makeup + reduction) / 20.0);
        let gain_step = (target_gain - gain) / (block as f32);
        let norm_step = (target_norm_gain - norm_gain) / (block as f32);
        for _ in 0..block {
            norm_gain += norm_step;
            let raw_l = (pcm[idx] as f32) * scale;
            let raw_r = if channels == 2 {
                (pcm[idx + 1] as f32) * scale
            } else {
                raw_l
            };
            let in_l = raw_l * norm_gain;
            let in_r = raw_r * norm_gain;
            let peak_in = in_l.abs().max(in_r.abs());
            envelope = if peak_in > envelope {
                envelope + (peak_in - envelope) * attack
            } else {
                envelope + (peak_in - envelope) * release
            };
            gain += gain_step;
            amount = if target > amount {
                target.min(amount + toggle_step)
            } else {
                target.max(amount - toggle_step)
            };

            let mut l = in_l * gain;
            let mut r = in_r * gain;
            let peak_out = l.abs().max(r.abs()) * limiter_gain;
            limiter_gain = if peak_out > CEILING {
                limiter_gain * CEILING / peak_out
            } else {
                limiter_gain + (1.0 - limiter_gain) * limiter_release
            };
            if limiter_gain < deepest {
                deepest = limiter_gain;
            }
            l *= limiter_gain;
            r *= limiter_gain;

            pcm[idx] = to_pcm(in_l + (l - in_l) * amount);
            if channels == 2 {
                pcm[idx + 1] = to_pcm(in_r + (r - in_r) * amount);
                idx += 2;
            } else {
                idx += 1;
            }
        }
        f += block;
    }

    state[0] = amount;
    state[1] = envelope;
    state[2] = gain;
    state[3] = norm_gain;
    state[4] = limiter_gain;

    (most_reduction + 20.0 * deepest.max(1e-6_f32).log10()) * amount
}
