use crate::chord_dsp::FloatFft;
use std::sync::atomic::{AtomicBool, AtomicU32, AtomicU64, Ordering};
use std::sync::Mutex;

pub const BAND_COUNT: usize = 32;
const FFT_SIZE: usize = 1024;
const HOP_SAMPLES: usize = 128;
const HALF_FFT: usize = FFT_SIZE / 2;

struct AudioState {
    fft: FloatFft,
    ring: [f32; FFT_SIZE],
    frame: [f32; FFT_SIZE],
    power: [f32; HALF_FFT + 1],
    ring_pos: usize,
    since_fft: usize,
    sample_rate: i32,
    band_stops_bin: [f32; BAND_COUNT + 1],
    band_start: [usize; BAND_COUNT],
    band_end: [usize; BAND_COUNT],
    band_tilt: [f32; BAND_COUNT],
}

// Exact constants from https://github.com/lixiaolin94/AudioLevelAnalyzer
const ALA_MIN_HZ: f32 = 20.0;
const ALA_MAX_HZ: f32 = 10_000.0;
const ALA_INPUT_GAIN: f32 = 4.0;
const ALA_AMPLITUDE_GAIN: f32 = 0.6;
const ALA_EXPONENTIAL_GAIN: f32 = 0.4;
const ALA_TILT_END: f32 = 0.25;
const ALA_POLY_C1: f32 = 3.840_823;
const ALA_POLY_C2: f32 = -8.182_433;
const ALA_POLY_C3: f32 = 7.772_333;
const ALA_POLY_C4: f32 = -2.430_722;

#[inline(always)]
fn ala_polynomial_gain(x: f32) -> f32 {
    let xc = x.clamp(0.0, 1.0);
    // Horner evaluation of c0 + c1*x + c2*x^2 + c3*x^3 + c4*x^4 (c0 = 0.0)
    ((((ALA_POLY_C4 * xc + ALA_POLY_C3) * xc + ALA_POLY_C2) * xc) + ALA_POLY_C1) * xc
}

impl AudioState {
    fn new() -> Self {
        let mut s = Self {
            fft: FloatFft::new(FFT_SIZE),
            ring: [0.0; FFT_SIZE],
            frame: [0.0; FFT_SIZE],
            power: [0.0; HALF_FFT + 1],
            ring_pos: 0,
            since_fft: 0,
            sample_rate: 0,
            band_stops_bin: [0.0; BAND_COUNT + 1],
            band_start: [0; BAND_COUNT],
            band_end: [0; BAND_COUNT],
            band_tilt: [1.0; BAND_COUNT],
        };
        s.configure(48_000);
        s
    }

    fn clear(&mut self) {
        self.ring.fill(0.0);
        self.frame.fill(0.0);
        self.power.fill(0.0);
        self.ring_pos = 0;
        self.since_fft = 0;
    }

    fn configure(&mut self, sr: i32) {
        let safe_sr = sr.clamp(16_000, 96_000);
        if safe_sr == self.sample_rate {
            return;
        }
        self.sample_rate = safe_sr;
        let ln_min = ALA_MIN_HZ.ln();
        let ln_span = ALA_MAX_HZ.ln() - ln_min;
        let bin_hz = safe_sr as f32 / FFT_SIZE as f32;
        for i in 0..=BAND_COUNT {
            let hz = (ln_min + ln_span * (i as f32 / BAND_COUNT as f32)).exp();
            self.band_stops_bin[i] = (hz / bin_hz).clamp(0.0, (HALF_FFT - 1) as f32);
        }
        let denom = (BAND_COUNT.saturating_sub(1)).max(1) as f32;
        for b in 0..BAND_COUNT {
            let s = (self.band_stops_bin[b].ceil() as usize).clamp(0, HALF_FFT);
            let e = (self.band_stops_bin[b + 1].ceil() as usize).clamp(0, HALF_FFT);
            self.band_start[b] = s;
            self.band_end[b] = e;
            // Linear tilt from 1.0 (bass) down to ALA_TILT_END (0.25 at high bands)
            self.band_tilt[b] = 1.0 + (ALA_TILT_END - 1.0) * (b as f32 / denom);
        }
    }

    #[inline(always)]
    fn sample_mag_linear(&self, pos: f32, scale: f32) -> f32 {
        let max_idx = HALF_FFT - 1;
        let lo = (pos.floor() as usize).clamp(1, max_idx);
        let hi = (lo + 1).min(max_idx);
        let frac = (pos - lo as f32).clamp(0.0, 1.0);
        let m0 = self.power[lo].max(0.0).sqrt();
        let m1 = self.power[hi].max(0.0).sqrt();
        (m0 + (m1 - m0) * frac) * scale
    }

    fn compute_frame(&mut self, published: &[AtomicU32; BAND_COUNT], epoch: &AtomicU64) {
        // Linearize rolling ring into frame buffer without allocating
        let tail = FFT_SIZE - self.ring_pos;
        self.frame[..tail].copy_from_slice(&self.ring[self.ring_pos..]);
        if self.ring_pos > 0 {
            self.frame[tail..].copy_from_slice(&self.ring[..self.ring_pos]);
        }

        // Remove tiny DC offset so sub-bass bins don't sit artificially elevated
        let mut mean = 0.0_f32;
        for &v in &self.frame {
            mean += v;
        }
        mean /= FFT_SIZE as f32;
        if mean.abs() > 1e-5 {
            for v in &mut self.frame {
                *v -= mean;
            }
        }

        // Periodic Hann window + real FFT (matches AudioLevelAnalyzer HannWindow + FFT)
        self.fft.power(&self.frame, &mut self.power);

        // Exact AudioLevelAnalyzer scaling: (4.0 / complexCount) * inputGain
        let scale = (4.0 / HALF_FFT as f32) * ALA_INPUT_GAIN;

        for b in 0..BAND_COUNT {
            let start = self.band_start[b];
            let end = self.band_end[b];
            let band_sum = if end > start {
                let mut acc = 0.0_f32;
                for k in start..end {
                    acc += self.power[k].max(0.0).sqrt() * scale;
                }
                acc
            } else {
                // Sub-bass bands narrower than one FFT bin: sample interpolated bin so bass stays alive
                let mid = (self.band_stops_bin[b] + self.band_stops_bin[b + 1]) * 0.5;
                self.sample_mag_linear(mid, scale)
            };

            let v = (band_sum * ALA_AMPLITUDE_GAIN).max(0.0).powf(ALA_EXPONENTIAL_GAIN);
            let tilted = v * self.band_tilt[b];
            let poly = ala_polynomial_gain(tilted);
            let out = (tilted * poly).clamp(0.0, 1.0);
            published[b].store(out.to_bits(), Ordering::Relaxed);
        }
        epoch.fetch_add(1, Ordering::Release);
    }
}

/// Zero-cache, real-time 1024-point FFT audio spectrum analyzer.
/// Stores only a rolling 1024-sample window (no history, no disk or song cache).
pub struct LiveSpectrumAnalyzer {
    audio: Mutex<AudioState>,
    published: [AtomicU32; BAND_COUNT],
    stage1: [AtomicU32; BAND_COUNT],
    epoch: AtomicU64,
    pending_reset: AtomicBool,
}

impl LiveSpectrumAnalyzer {
    pub fn new() -> Self {
        Self {
            audio: Mutex::new(AudioState::new()),
            published: std::array::from_fn(|_| AtomicU32::new(0)),
            stage1: std::array::from_fn(|_| AtomicU32::new(0)),
            epoch: AtomicU64::new(0),
            pending_reset: AtomicBool::new(false),
        }
    }

    pub fn request_reset(&self) {
        for slot in &self.published {
            slot.store(0, Ordering::Relaxed);
        }
        for slot in &self.stage1 {
            slot.store(0, Ordering::Relaxed);
        }
        self.epoch.store(0, Ordering::Release);
        self.pending_reset.store(true, Ordering::Release);
    }

    /// Feeds interleaved signed 16-bit PCM directly from the audio thread without blocking.
    pub fn feed_pcm16_bytes(&self, bytes: &[u8], sample_rate: i32, channels: i32) {
        if channels <= 0 || bytes.len() < (channels as usize) * 2 {
            return;
        }
        let Ok(mut st) = self.audio.try_lock() else {
            return;
        };
        if self.pending_reset.swap(false, Ordering::AcqRel) {
            st.clear();
        }
        if sample_rate > 0 {
            st.configure(sample_rate);
        }
        let ch = channels as usize;
        let frame_bytes = ch * 2;
        let inv = 1.0_f32 / 32768.0_f32;
        let mut pos = 0usize;
        while pos + frame_bytes <= bytes.len() {
            let l = i16::from_le_bytes([bytes[pos], bytes[pos + 1]]) as f32;
            let mono = if ch >= 2 {
                let r = i16::from_le_bytes([bytes[pos + 2], bytes[pos + 3]]) as f32;
                (l + r) * 0.5 * inv
            } else {
                l * inv
            };
            let rp = st.ring_pos;
            st.ring[rp] = mono;
            st.ring_pos = (rp + 1) & (FFT_SIZE - 1);
            st.since_fft += 1;
            if st.since_fft >= HOP_SAMPLES {
                st.since_fft = 0;
                st.compute_frame(&self.published, &self.epoch);
            }
            pos += frame_bytes;
        }
    }

    /// Feeds interleaved normalized Float32 PCM (-1.0..1.0) directly from PrecisionAudioSink
    /// with zero heap allocation and zero audio modification.
    pub fn feed_f32(&self, samples: &[f32], frames: usize, sample_rate: i32, channels: i32) {
        if channels <= 0 || frames == 0 {
            return;
        }
        let Ok(mut st) = self.audio.try_lock() else {
            return;
        };
        if self.pending_reset.swap(false, Ordering::AcqRel) {
            st.clear();
        }
        if sample_rate > 0 {
            st.configure(sample_rate);
        }
        let ch = channels as usize;
        let max_frames = samples.len() / ch;
        let count = frames.min(max_frames);
        let mut pos = 0usize;
        for _ in 0..count {
            let mono = if ch >= 2 {
                (samples[pos] + samples[pos + 1]) * 0.5
            } else {
                samples[pos]
            };
            let clamped = if mono.is_finite() { mono.clamp(-1.5, 1.5) } else { 0.0 };
            let rp = st.ring_pos;
            st.ring[rp] = clamped;
            st.ring_pos = (rp + 1) & (FFT_SIZE - 1);
            st.since_fft += 1;
            if st.since_fft >= HOP_SAMPLES {
                st.since_fft = 0;
                st.compute_frame(&self.published, &self.epoch);
            }
            pos += ch;
        }
    }

    /// Reads lock-free spectrum bands and applies 2-stage silky ballistic damping
    /// plus subtle 3-tap Gaussian spatial blending (zero heap allocation, zero stutter).
    /// Returns true while real audio signal is present or decaying.
    pub fn tick_smoothed(&self, out_bands: &mut [f32], dt_sec: f32, playing: bool) -> bool {
        let n = out_bands.len().min(BAND_COUNT);
        let dt = dt_sec.clamp(0.001, 0.06);
        // Two cascaded one-pole filters form a critically-damped liquid curve (no sharp corners or jedug jumps)
        let rise_1 = 1.0 - (-dt / 0.032).exp();
        let fall_1 = 1.0 - (-dt / 0.125).exp();
        let rise_2 = 1.0 - (-dt / 0.042).exp();
        let fall_2 = 1.0 - (-dt / 0.155).exp();
        let has_epoch = playing && self.epoch.load(Ordering::Acquire) > 0;

        let mut raw = [0.0_f32; BAND_COUNT];
        let mut any_signal = false;
        if has_epoch {
            for b in 0..BAND_COUNT {
                let v = f32::from_bits(self.published[b].load(Ordering::Relaxed)).clamp(0.0, 1.0);
                raw[b] = v;
                if v > 0.010 {
                    any_signal = true;
                }
            }
        }

        let mut smoothed_1 = [0.0_f32; BAND_COUNT];
        for b in 0..BAND_COUNT {
            let target = if any_signal {
                let left = if b > 0 { raw[b - 1] } else { raw[b] };
                let right = if b + 1 < BAND_COUNT { raw[b + 1] } else { raw[b] };
                (raw[b] * 0.68 + (left + right) * 0.16).clamp(0.0, 1.0)
            } else {
                0.0
            };
            let prev1 = f32::from_bits(self.stage1[b].load(Ordering::Relaxed)).clamp(0.0, 1.0);
            let k1 = if target > prev1 { rise_1 } else { fall_1 };
            let next1 = prev1 + (target - prev1) * k1;
            let s1 = if next1 < 0.0015 { 0.0 } else { next1.min(1.0) };
            self.stage1[b].store(s1.to_bits(), Ordering::Relaxed);
            smoothed_1[b] = s1;
        }

        let mut any_active = any_signal;
        for b in 0..n {
            let s1 = smoothed_1[b];
            let cur = out_bands[b];
            let k2 = if s1 > cur { rise_2 } else { fall_2 };
            let next = cur + (s1 - cur) * k2;
            let clamped = if next < 0.002 { 0.0 } else { next.min(1.0) };
            out_bands[b] = clamped;
            if clamped > 0.003 {
                any_active = true;
            }
        }
        any_active
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn sine_wave_excites_target_band_dynamically() {
        let analyzer = LiveSpectrumAnalyzer::new();
        let sr = 48_000;
        let mut pcm = Vec::with_capacity(4096 * 2);
        for i in 0..4096 {
            let t = i as f32 / sr as f32;
            let s = ((2.0 * std::f32::consts::PI * 100.0 * t).sin() * 20_000.0) as i16;
            pcm.extend_from_slice(&s.to_le_bytes());
        }
        analyzer.feed_pcm16_bytes(&pcm, sr, 1);
        let mut out = [0.0_f32; BAND_COUNT];
        let active = analyzer.tick_smoothed(&mut out, 0.032, true);
        assert!(active);
        let bass_peak = out[0..10].iter().cloned().fold(0.0_f32, f32::max);
        let treble_peak = out[22..32].iter().cloned().fold(0.0_f32, f32::max);
        assert!(bass_peak > treble_peak * 2.5, "bass={bass_peak} treble={treble_peak}");
    }

    #[test]
    fn float32_sine_excites_target_band_dynamically() {
        let analyzer = LiveSpectrumAnalyzer::new();
        let sr = 48_000;
        let mut pcm = Vec::with_capacity(4096 * 2);
        for i in 0..4096 {
            let t = i as f32 / sr as f32;
            let s = (2.0 * std::f32::consts::PI * 120.0 * t).sin() * 0.6;
            pcm.push(s);
            pcm.push(s);
        }
        analyzer.feed_f32(&pcm, 4096, sr, 2);
        let mut out = [0.0_f32; BAND_COUNT];
        let active = analyzer.tick_smoothed(&mut out, 0.032, true);
        assert!(active);
        let bass_peak = out[0..10].iter().cloned().fold(0.0_f32, f32::max);
        let treble_peak = out[22..32].iter().cloned().fold(0.0_f32, f32::max);
        assert!(bass_peak > treble_peak * 2.5, "bass={bass_peak} treble={treble_peak}");
    }

    #[test]
    fn audio_level_analyzer_polynomial_matches_endpoints() {
        assert!((ala_polynomial_gain(0.0) - 0.0).abs() < 1e-5);
        assert!((ala_polynomial_gain(0.5) - 0.694_025).abs() < 2e-3);
        assert!((ala_polynomial_gain(1.0) - 1.0).abs() < 1e-4);
    }
}
