//! Exact Rust port of `com.music.bitchord.playback.mochy.EightDAudioProcessor`
//! stereo 8D rotation panning DSP loop.

use std::f64::consts::PI;

const TRIG_BLOCK_FRAMES: usize = 16;
const SMOOTHING_SECONDS: f32 = 0.01;
const TWO_PI: f64 = 2.0 * PI;

#[inline(always)]
fn java_round_f64(x: f64) -> i32 {
    if x.is_nan() {
        0
    } else {
        (x + 0.5).floor() as i32
    }
}

#[inline(always)]
fn approach(current: f32, target: f32, step: f32) -> f32 {
    if current < target {
        target.min(current + step)
    } else if current > target {
        target.max(current - step)
    } else {
        current
    }
}

/// Processes interleaved stereo 16-bit PCM in-place.
/// `state` = `[phase, smoothed_enabled, smoothed_depth]`.
pub fn process_eight_d(
    pcm: &mut [i16],
    frame_count: usize,
    sample_rate: i32,
    target_enabled: f32,
    target_depth: f32,
    speed_hz: f64,
    state: &mut [f64; 3],
) {
    if frame_count == 0 || sample_rate <= 0 || pcm.len() < frame_count * 2 {
        return;
    }
    let target_depth = target_depth.clamp(0.0, 1.0);
    let speed = speed_hz.clamp(0.05, 0.5);
    let smoothing_step = 1.0_f32 / ((sample_rate as f32) * SMOOTHING_SECONDS).max(1.0_f32);
    let phase_step = TWO_PI * speed / (sample_rate as f64);

    let mut phase = state[0];
    let mut smoothed_enabled = state[1] as f32;
    let mut smoothed_depth = state[2] as f32;

    let mut idx = 0usize;
    let mut frame = 0usize;
    while frame < frame_count {
        let block = TRIG_BLOCK_FRAMES.min(frame_count - frame);
        let pan = phase.sin() * (smoothed_depth as f64);
        let theta = (pan + 1.0) * PI / 4.0;
        let gain_left = theta.cos();
        let gain_right = theta.sin();
        for _ in 0..block {
            smoothed_enabled = approach(smoothed_enabled, target_enabled, smoothing_step);
            smoothed_depth = approach(smoothed_depth, target_depth, smoothing_step);
            let left = pcm[idx] as i32 as f64;
            let right = pcm[idx + 1] as i32 as f64;
            let se = smoothed_enabled as f64;
            let processed_left = left + (left * gain_left - left) * se;
            let processed_right = right + (right * gain_right - right) * se;
            pcm[idx] = java_round_f64(processed_left).clamp(-32768, 32767) as i16;
            pcm[idx + 1] = java_round_f64(processed_right).clamp(-32768, 32767) as i16;
            idx += 2;
        }
        phase = (phase + phase_step * (block as f64)) % TWO_PI;
        frame += block;
    }

    state[0] = phase;
    state[1] = smoothed_enabled as f64;
    state[2] = smoothed_depth as f64;
}
