//! Karaoke DSP engine ported to Rust for zero-allocation real-time audio cutting
//! (4096-pt radix-2 FFT, Hann STFT/ISTFT overlap-add, 4-stem spectral masking),
//! SCNet STFT pre/post-processing, and open-unmix vocal mask expansion.

use std::f32::consts::PI;
use std::sync::OnceLock;

pub const FFT_SIZE: usize = 4096;
pub const HALF_FFT: usize = FFT_SIZE / 2;
pub const HOP: usize = 1024;
pub const BINS: usize = FFT_SIZE / 2 + 1;
pub const CHANNELS: usize = 2;
pub const STEMS: usize = 4;
pub const PADDED_SAMPLES: usize = 345_088;
pub const FRAMES: usize = PADDED_SAMPLES / HOP + 1; // 338
pub const SEGMENT_SAMPLES: usize = 343_980;
const OVERLAP: f32 = 1.5;
const GLIDE: f32 = 0.5;
const SETTLED: f32 = 0.01;
const OTHER_STEM: usize = 2;
const VOCALS_STEM: usize = 3;

struct FftTables {
    cos_tbl: Vec<f32>,
    sin_tbl: Vec<f32>,
    reversed: Vec<u16>,
    hann: Vec<f32>,
}

fn tables() -> &'static FftTables {
    static TABLES: OnceLock<FftTables> = OnceLock::new();
    TABLES.get_or_init(|| {
        let mut cos_tbl = Vec::with_capacity(HALF_FFT);
        let mut sin_tbl = Vec::with_capacity(HALF_FFT);
        for i in 0..HALF_FFT {
            let angle = (2.0 * std::f64::consts::PI * (i as f64)) / (FFT_SIZE as f64);
            cos_tbl.push(angle.cos() as f32);
            sin_tbl.push(angle.sin() as f32);
        }
        let mut reversed = vec![0u16; FFT_SIZE];
        let mut j = 0usize;
        for i in 1..FFT_SIZE {
            let mut bit = HALF_FFT;
            while (j & bit) != 0 {
                j ^= bit;
                bit >>= 1;
            }
            j ^= bit;
            reversed[i] = j as u16;
        }
        let mut hann = Vec::with_capacity(FFT_SIZE);
        for i in 0..FFT_SIZE {
            let w = 0.5 - 0.5 * ((2.0 * std::f64::consts::PI * (i as f64)) / (FFT_SIZE as f64)).cos();
            hann.push(w as f32);
        }
        FftTables {
            cos_tbl,
            sin_tbl,
            reversed,
            hann,
        }
    })
}

#[inline]
pub fn fft_inplace(re: &mut [f32], im: &mut [f32], inverse: bool) {
    let tbl = tables();
    for i in 0..FFT_SIZE {
        let j = tbl.reversed[i] as usize;
        if i < j {
            re.swap(i, j);
            im.swap(i, j);
        }
    }
    let sign = if inverse { 1.0f32 } else { -1.0f32 };
    let mut length = 2usize;
    while length <= FFT_SIZE {
        let half = length / 2;
        let stride = FFT_SIZE / length;
        let mut start = 0usize;
        while start < FFT_SIZE {
            for k in 0..half {
                let tw = k * stride;
                let wr = tbl.cos_tbl[tw];
                let wi = sign * tbl.sin_tbl[tw];
                let a = start + k;
                let b = a + half;
                let tr = re[b] * wr - im[b] * wi;
                let ti = re[b] * wi + im[b] * wr;
                re[b] = re[a] - tr;
                im[b] = im[a] - ti;
                re[a] += tr;
                im[a] += ti;
            }
            start += length;
        }
        length <<= 1;
    }
    if inverse {
        let inv = 1.0f32 / (FFT_SIZE as f32);
        for i in 0..FFT_SIZE {
            re[i] *= inv;
            im[i] *= inv;
        }
    }
}

/// Real-time STFT/ISTFT 4-stem Karaoke mixer state (one instance per audio sink).
pub struct KaraokeCut {
    channels: usize,
    position: i64,
    filled: usize,
    cut_frames: i32,
    levels: [f32; STEMS],
    applied: [f32; STEMS],
    history: Vec<f32>, // [channels * FFT_SIZE]
    sum: Vec<f32>,     // [channels * FFT_SIZE]
    ready: Vec<f32>,   // [channels * HOP]
    re: Vec<f32>,      // [FFT_SIZE]
    im: Vec<f32>,      // [FFT_SIZE]
}

impl KaraokeCut {
    pub fn new(channels: usize) -> Self {
        let ch = channels.max(1);
        Self {
            channels: ch,
            position: 0,
            filled: 0,
            cut_frames: 0,
            levels: [1.0; STEMS],
            applied: [1.0; STEMS],
            history: vec![0.0; ch * FFT_SIZE],
            sum: vec![0.0; ch * FFT_SIZE],
            ready: vec![0.0; ch * HOP],
            re: vec![0.0; FFT_SIZE],
            im: vec![0.0; FFT_SIZE],
        }
    }

    pub fn reset(&mut self, start_sample: i64, levels: &[f32]) {
        self.position = start_sample;
        self.filled = 0;
        self.cut_frames = 0;
        for s in 0..STEMS {
            let v = if s < levels.len() { levels[s] } else { 1.0 };
            self.levels[s] = v;
            self.applied[s] = v;
        }
        self.history.fill(0.0);
        self.sum.fill(0.0);
        self.ready.fill(0.0);
    }

    /// Consumes interleaved frames from `input` (starting at `in_frame_offset`) into `output`
    /// until either `max_frames` are processed or a `HOP` boundary is reached.
    ///
    /// Return value packs `(consumed_frames << 1) | (hop_ready as i64)`.
    pub fn push_until_hop(
        &mut self,
        input: &[f32],
        output: &mut [f32],
        in_frame_offset: usize,
        max_frames: usize,
    ) -> i64 {
        let ch = self.channels;
        let mut consumed = 0usize;
        let mut hop_ready = false;
        while consumed < max_frames {
            let src_base = (in_frame_offset + consumed) * ch;
            if src_base + ch > input.len() || src_base + ch > output.len() {
                break;
            }
            let f = self.filled;
            for c in 0..ch {
                self.history[c * FFT_SIZE + (FFT_SIZE - HOP) + f] = input[src_base + c];
                output[src_base + c] = self.ready[c * HOP + f];
            }
            consumed += 1;
            self.filled += 1;
            if self.filled == HOP {
                self.filled = 0;
                self.position += HOP as i64;
                hop_ready = true;
                break;
            }
        }
        ((consumed as i64) << 1) | (hop_ready as i64)
    }

    #[inline]
    pub fn current_centre_sample(&self) -> i64 {
        self.position - (HALF_FFT as i64)
    }

    /// Runs one STFT/mask/ISTFT hop frame using optional per-channel share slices
    /// (`STEMS * BINS` floats each, in 0..1).
    pub fn process_hop(
        &mut self,
        levels: &[f32],
        left_shares: Option<&[f32]>,
        right_shares: Option<&[f32]>,
    ) {
        let tbl = tables();
        let hann = &tbl.hann;
        let mut untouched = true;
        for s in 0..STEMS {
            let target = if s < levels.len() { levels[s] } else { 1.0 };
            self.levels[s] = target;
            let step = target - self.applied[s];
            self.applied[s] = if step.abs() < SETTLED {
                target
            } else {
                self.applied[s] + step * GLIDE
            };
            if self.applied[s] != 1.0 {
                untouched = false;
            }
        }

        let mut cut = false;
        let ch = self.channels;
        for c in 0..ch {
            let hist_base = c * FFT_SIZE;
            let sum_base = c * FFT_SIZE;
            let ch_shares = match c {
                0 => left_shares,
                1 => right_shares,
                _ => None,
            };
            if let Some(sh) = ch_shares.filter(|_| !untouched) {
                if sh.len() >= STEMS * BINS {
                    cut = true;
                    for t in 0..FFT_SIZE {
                        self.re[t] = self.history[hist_base + t] * hann[t];
                        self.im[t] = 0.0;
                    }
                    fft_inplace(&mut self.re, &mut self.im, false);
                    for k in 0..BINS {
                        let mut kept = 0.0f32;
                        let mut total = 0.0f32;
                        for s in 0..STEMS {
                            let share = sh[s * BINS + k];
                            kept += self.applied[s] * share;
                            total += share;
                        }
                        let keep = if total > 0.0 { kept / total } else { 1.0 };
                        self.re[k] *= keep;
                        self.im[k] *= keep;
                    }
                    for k in 1..HALF_FFT {
                        self.re[FFT_SIZE - k] = self.re[k];
                        self.im[FFT_SIZE - k] = -self.im[k];
                    }
                    fft_inplace(&mut self.re, &mut self.im, true);
                    for t in 0..FFT_SIZE {
                        self.sum[sum_base + t] += (self.re[t] * hann[t]) / OVERLAP;
                    }
                    continue;
                }
            }
            for t in 0..FFT_SIZE {
                let w = hann[t];
                self.sum[sum_base + t] += (self.history[hist_base + t] * w * w) / OVERLAP;
            }
        }

        if cut {
            self.cut_frames = (FFT_SIZE / HOP) as i32;
        }
        for c in 0..ch {
            let hist_base = c * FFT_SIZE;
            let sum_base = c * FFT_SIZE;
            let ready_base = c * HOP;
            if self.cut_frames > 0 {
                self.ready[ready_base..ready_base + HOP]
                    .copy_from_slice(&self.sum[sum_base..sum_base + HOP]);
            } else {
                self.ready[ready_base..ready_base + HOP]
                    .copy_from_slice(&self.history[hist_base..hist_base + HOP]);
            }
            self.sum.copy_within(sum_base + HOP..sum_base + FFT_SIZE, sum_base);
            self.sum[sum_base + FFT_SIZE - HOP..sum_base + FFT_SIZE].fill(0.0);
            self.history.copy_within(hist_base + HOP..hist_base + FFT_SIZE, hist_base);
        }
        if self.cut_frames > 0 {
            self.cut_frames -= 1;
        }
    }
}

/// Computes SCNet normalized rectangular STFT into `out_spectrum` (`[1, 4, BINS, FRAMES]`).
/// Returns `(mean, std)`.
pub fn sep_prepare_input(left: &[f32], right: &[f32], out_spectrum: &mut [f32]) -> (f32, f32) {
    let count = 4 * BINS * FRAMES;
    if left.is_empty() || left.len() != right.len() || left.len() > SEGMENT_SAMPLES || out_spectrum.len() < count {
        return (0.0, 1.0);
    }
    let norm = 1.0f32 / (FFT_SIZE as f32).sqrt();
    let mut padded = vec![0.0f32; PADDED_SAMPLES + FFT_SIZE];
    let mut re = vec![0.0f32; FFT_SIZE];
    let mut im = vec![0.0f32; FFT_SIZE];

    for (ch, samples) in [left, right].iter().enumerate() {
        let len = samples.len();
        padded.fill(0.0);
        let copy_len = len.min(PADDED_SAMPLES);
        padded[HALF_FFT..HALF_FFT + copy_len].copy_from_slice(&samples[..copy_len]);
        for i in 1..=HALF_FFT {
            let l_idx = i;
            padded[HALF_FFT - i] = if l_idx < len { samples[l_idx] } else { 0.0 };
            let r_idx = PADDED_SAMPLES - 1 - i;
            padded[HALF_FFT + PADDED_SAMPLES - 1 + i] = if r_idx < len { samples[r_idx] } else { 0.0 };
        }
        let real_base = (2 * ch) * BINS * FRAMES;
        let imag_base = (2 * ch + 1) * BINS * FRAMES;
        for frame in 0..FRAMES {
            let start = frame * HOP;
            re.copy_from_slice(&padded[start..start + FFT_SIZE]);
            im.fill(0.0);
            fft_inplace(&mut re, &mut im, false);
            for bin in 0..BINS {
                out_spectrum[real_base + bin * FRAMES + frame] = re[bin] * norm;
                out_spectrum[imag_base + bin * FRAMES + frame] = im[bin] * norm;
            }
        }
    }

    let mut sum = 0.0f64;
    for v in &out_spectrum[..count] {
        sum += *v as f64;
    }
    let mean = (sum / (count as f64)) as f32;
    let mut squares = 0.0f64;
    for v in &out_spectrum[..count] {
        let d = (*v - mean) as f64;
        squares += d * d;
    }
    let std = (squares / ((count - 1) as f64)).sqrt() as f32;
    let scale = 1.0f32 / (1e-5f32 + std);
    for v in &mut out_spectrum[..count] {
        *v = (*v - mean) * scale;
    }
    (mean, std)
}

/// Converts SCNet normalized output (`[1, 4, 4, BINS, FRAMES]`) into quantized 0..255 power-share bytes.
pub fn sep_shares_from_output(
    out_spectrum: &[f32],
    mean: f32,
    std: f32,
    frames: usize,
    out_bytes: &mut [u8],
) -> bool {
    let needed_in = STEMS * 4 * BINS * FRAMES;
    let needed_out = STEMS * CHANNELS * BINS * frames;
    if frames == 0 || frames > FRAMES || out_spectrum.len() < needed_in || out_bytes.len() < needed_out {
        return false;
    }
    for ch in 0..CHANNELS {
        for bin in 0..BINS {
            for frame in 0..frames {
                let mut power = [0.0f32; STEMS];
                let mut total = 0.0f32;
                for stem in 0..STEMS {
                    let re = out_spectrum[((stem * 4 + 2 * ch) * BINS + bin) * FRAMES + frame] * std + mean;
                    let im = out_spectrum[((stem * 4 + 2 * ch + 1) * BINS + bin) * FRAMES + frame] * std + mean;
                    let p = re * re + im * im;
                    power[stem] = p;
                    total += p;
                }
                for stem in 0..STEMS {
                    let share = if total > 0.0 { power[stem] / total } else { 0.25 };
                    out_bytes[((stem * CHANNELS + ch) * BINS + bin) * frames + frame] =
                        (share * 255.0).round().clamp(0.0, 255.0) as u8;
                }
            }
        }
    }
    true
}

/// Expands open-unmix stereo vocal mask (`[CHANNELS, BINS, mask_frames]`) into 4-stem share bytes.
pub fn vocal_mask_to_stems(mask: &[u8], mask_frames: usize, frames: usize, out_bytes: &mut [u8]) -> bool {
    let needed_in = CHANNELS * BINS * mask_frames;
    let needed_out = STEMS * CHANNELS * BINS * frames;
    if frames == 0 || mask.len() < needed_in || out_bytes.len() < needed_out {
        return false;
    }
    out_bytes[..needed_out].fill(0);
    let shared = frames.min(mask_frames);
    for ch in 0..CHANNELS {
        for bin in 0..BINS {
            let from = (ch * BINS + bin) * mask_frames;
            let vocals = ((VOCALS_STEM * CHANNELS + ch) * BINS + bin) * frames;
            let other = ((OTHER_STEM * CHANNELS + ch) * BINS + bin) * frames;
            for frame in 0..frames {
                let voice = if frame < shared { mask[from + frame] } else { 0 };
                out_bytes[vocals + frame] = voice;
                out_bytes[other + frame] = 255 - voice;
            }
        }
    }
    true
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn fft_roundtrip_sine() {
        let mut re = vec![0.0f32; FFT_SIZE];
        let mut im = vec![0.0f32; FFT_SIZE];
        let orig: Vec<f32> = (0..FFT_SIZE)
            .map(|i| ((2.0 * PI * 440.0 * i as f32) / 44_100.0).sin())
            .collect();
        re.copy_from_slice(&orig);
        fft_inplace(&mut re, &mut im, false);
        fft_inplace(&mut re, &mut im, true);
        let max_err = orig
            .iter()
            .zip(re.iter())
            .map(|(a, b)| (a - b).abs())
            .fold(0.0f32, f32::max);
        assert!(max_err < 1e-4, "max_err={max_err}");
    }

    #[test]
    fn karaoke_cut_passthrough_is_exact_after_latency() {
        let mut cut = KaraokeCut::new(2);
        let total_frames = FFT_SIZE + HOP * 4;
        let input: Vec<f32> = (0..total_frames * 2)
            .map(|i| ((i as f32) * 0.017).sin() * 0.5)
            .collect();
        let mut output = vec![0.0f32; input.len()];
        let mut offset = 0usize;
        while offset < total_frames {
            let packed = cut.push_until_hop(&input, &mut output, offset, total_frames - offset);
            let consumed = (packed >> 1) as usize;
            let hop_ready = (packed & 1) != 0;
            offset += consumed;
            if hop_ready {
                cut.process_hop(&[1.0, 1.0, 1.0, 1.0], None, None);
            }
        }
        for f in FFT_SIZE..total_frames {
            for c in 0..2 {
                let got = output[f * 2 + c];
                let expected = input[(f - FFT_SIZE) * 2 + c];
                assert!((got - expected).abs() < 1e-6, "frame={f} c={c} got={got} exp={expected}");
            }
        }
    }

    #[test]
    fn karaoke_cut_mutes_vocal_bins() {
        let mut cut = KaraokeCut::new(2);
        let total_frames = FFT_SIZE + HOP * 8;
        let input: Vec<f32> = (0..total_frames)
            .flat_map(|i| {
                let s = ((2.0 * PI * 1000.0 * i as f32) / 44_100.0).sin() * 0.6;
                [s, s]
            })
            .collect();
        let mut output = vec![0.0f32; input.len()];
        let mut shares = vec![0.0f32; STEMS * BINS];
        // 100% vocal mask across every bin
        shares[VOCALS_STEM * BINS..].fill(1.0);
        let mut offset = 0usize;
        while offset < total_frames {
            let packed = cut.push_until_hop(&input, &mut output, offset, total_frames - offset);
            let consumed = (packed >> 1) as usize;
            let hop_ready = (packed & 1) != 0;
            offset += consumed;
            if hop_ready {
                cut.process_hop(&[1.0, 1.0, 1.0, 0.0], Some(&shares), Some(&shares));
            }
        }
        let rms: f32 = output[(FFT_SIZE + HOP * 4) * 2..]
            .iter()
            .map(|x| x * x)
            .sum::<f32>()
            / ((total_frames - FFT_SIZE - HOP * 4) * 2) as f32;
        assert!(rms.sqrt() < 0.02, "expected muted vocal rms, got {}", rms.sqrt());
    }

    #[test]
    fn sep_prepare_and_shares_and_vocal_mask() {
        let left = vec![0.25f32; 4096];
        let right = vec![-0.25f32; 4096];
        let mut spec = vec![0.0f32; 4 * BINS * FRAMES];
        let (mean, std) = sep_prepare_input(&left, &right, &mut spec);
        assert!(std.is_finite() && std > 0.0 && mean.is_finite());
        let avg = spec.iter().map(|v| *v as f64).sum::<f64>() / spec.len() as f64;
        assert!(avg.abs() < 1e-3, "avg={avg}");

        let frames = 2usize;
        let out_spec = vec![1.0f32; STEMS * 4 * BINS * FRAMES];
        let mut out_bytes = vec![0u8; STEMS * CHANNELS * BINS * frames];
        assert!(sep_shares_from_output(&out_spec, 0.0, 1.0, frames, &mut out_bytes));
        let sum: u32 = (0..STEMS)
            .map(|s| out_bytes[((s * CHANNELS) * BINS) * frames] as u32)
            .sum();
        assert!((254..=258).contains(&sum), "sum={sum}");

        let mask = vec![180u8; CHANNELS * BINS * frames];
        let mut v_out = vec![0u8; STEMS * CHANNELS * BINS * frames];
        assert!(vocal_mask_to_stems(&mask, frames, frames, &mut v_out));
        let v = v_out[((VOCALS_STEM * CHANNELS) * BINS) * frames];
        let o = v_out[((OTHER_STEM * CHANNELS) * BINS) * frames];
        assert_eq!(v, 180);
        assert_eq!(o, 75);
    }
}
