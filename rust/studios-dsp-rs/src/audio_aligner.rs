//! Unit 17: VersionAudioAligner — RMS energy envelope + FFT-accelerated normalized cross-correlation.
//! Bit-exact port of `com.music.bitchord.playback.smart.VersionAudioAligner`.

use std::f64::consts::PI;

pub fn compute_energy_envelope(
    samples: &[f32],
    sample_rate: f64,
    hop_ms: f64,
    win_ms: f64,
) -> Vec<f32> {
    let hop_samples = ((sample_rate * (hop_ms / 1000.0)) as isize).max(1) as usize;
    let win_samples = ((sample_rate * (win_ms / 1000.0)) as isize).max(hop_samples as isize) as usize;
    if samples.len() < win_samples {
        return Vec::new();
    }
    let num_frames = (samples.len() - win_samples) / hop_samples;
    if num_frames == 0 {
        return Vec::new();
    }
    let mut env = vec![0.0f32; num_frames];
    for i in 0..num_frames {
        let start = i * hop_samples;
        let end = (start + win_samples).min(samples.len());
        let mut sum_sq = 0.0f64;
        for &s in &samples[start..end] {
            sum_sq += (s * s) as f64;
        }
        env[i] = (sum_sq / (end - start) as f64).sqrt() as f32;
    }
    env
}

fn fft(re: &mut [f64], im: &mut [f64], inverse: bool) {
    let n = re.len();
    let mut j = 0usize;
    for i in 1..n {
        let mut bit = n >> 1;
        while (j & bit) != 0 {
            j ^= bit;
            bit >>= 1;
        }
        j |= bit;
        if i < j {
            re.swap(i, j);
            im.swap(i, j);
        }
    }

    let mut len = 2usize;
    while len <= n {
        let angle = 2.0 * PI / (len as f64) * if inverse { 1.0 } else { -1.0 };
        let step_re = angle.cos();
        let step_im = angle.sin();
        let half = len >> 1;
        let mut start = 0usize;
        while start < n {
            let mut tw_re = 1.0f64;
            let mut tw_im = 0.0f64;
            for k in 0..half {
                let even_idx = start + k;
                let odd_idx = even_idx + half;
                let even_re = re[even_idx];
                let even_im = im[even_idx];
                let o_re = re[odd_idx];
                let o_im = im[odd_idx];
                let odd_re = o_re * tw_re - o_im * tw_im;
                let odd_im = o_re * tw_im + o_im * tw_re;
                re[even_idx] = even_re + odd_re;
                im[even_idx] = even_im + odd_im;
                re[odd_idx] = even_re - odd_re;
                im[odd_idx] = even_im - odd_im;
                let next_re = tw_re * step_re - tw_im * step_im;
                tw_im = tw_re * step_im + tw_im * step_re;
                tw_re = next_re;
            }
            start += len;
        }
        len <<= 1;
    }

    if inverse {
        let inv_n = 1.0 / (n as f64);
        for i in 0..n {
            re[i] *= inv_n;
            im[i] *= inv_n;
        }
    }
}

fn cross_terms_by_lag(source: &[f32], target: &[f32]) -> Vec<f64> {
    let n = source.len();
    let m = target.len();
    let mut fft_len = 1usize;
    while fft_len < n + m {
        fft_len <<= 1;
    }

    let mut src_re = vec![0.0f64; fft_len];
    let mut src_im = vec![0.0f64; fft_len];
    for (i, &v) in source.iter().enumerate() {
        src_re[i] = v as f64;
    }
    let mut tgt_re = vec![0.0f64; fft_len];
    let mut tgt_im = vec![0.0f64; fft_len];
    for (i, &v) in target.iter().enumerate() {
        tgt_re[i] = v as f64;
    }

    fft(&mut src_re, &mut src_im, false);
    fft(&mut tgt_re, &mut tgt_im, false);

    for i in 0..fft_len {
        let a = src_re[i];
        let b = -src_im[i];
        let c = tgt_re[i];
        let d = tgt_im[i];
        src_re[i] = a * c - b * d;
        src_im[i] = a * d + b * c;
    }
    fft(&mut src_re, &mut src_im, true);

    let mut result = vec![0.0f64; n + m - 1];
    let fft_len_i = fft_len as isize;
    let n_i = n as isize;
    let m_i = m as isize;
    for lag in -(n_i - 1)..m_i {
        let bin = (((lag % fft_len_i) + fft_len_i) % fft_len_i) as usize;
        result[(lag + n_i - 1) as usize] = src_re[bin];
    }
    result
}

/// Returns `[best_lag as f64, best_correlation, min_lag as f64, max_lag as f64]`.
pub fn cross_correlate(
    source_env: &[f32],
    target_env: &[f32],
    hop_ms: f64,
    max_lag_sec: f64,
) -> [f64; 4] {
    if source_env.is_empty() || target_env.is_empty() {
        return [0.0, 0.0, 0.0, 0.0];
    }

    let max_lag_frames = (max_lag_sec * 1000.0 / hop_ms) as isize;
    let min_overlap_frames = (3.0 * 1000.0 / hop_ms) as isize;

    let mut best_lag = 0isize;
    let mut best_correlation = -1.0f64;

    let src_len = source_env.len() as isize;
    let tgt_len = target_env.len() as isize;
    let min_lag = (-max_lag_frames).max(-(src_len - min_overlap_frames));
    let max_lag = max_lag_frames.min(tgt_len - min_overlap_frames);

    let cross_terms = cross_terms_by_lag(source_env, target_env);

    let mut src_prefix = vec![0.0f64; source_env.len() + 1];
    let mut src_sq_prefix = vec![0.0f64; source_env.len() + 1];
    for (i, &x) in source_env.iter().enumerate() {
        let v = x as f64;
        src_prefix[i + 1] = src_prefix[i] + v;
        src_sq_prefix[i + 1] = src_sq_prefix[i] + v * v;
    }

    let mut tgt_prefix = vec![0.0f64; target_env.len() + 1];
    let mut tgt_sq_prefix = vec![0.0f64; target_env.len() + 1];
    for (i, &x) in target_env.iter().enumerate() {
        let v = x as f64;
        tgt_prefix[i + 1] = tgt_prefix[i] + v;
        tgt_sq_prefix[i + 1] = tgt_sq_prefix[i] + v * v;
    }

    for lag in min_lag..=max_lag {
        let src_start = (-lag).max(0) as usize;
        let tgt_start = lag.max(0) as usize;
        let overlap_len = (source_env.len() - src_start).min(target_env.len() - tgt_start);
        if (overlap_len as isize) < min_overlap_frames {
            continue;
        }
        let overlap_f = overlap_len as f64;
        let sum_src = src_prefix[src_start + overlap_len] - src_prefix[src_start];
        let sum_tgt = tgt_prefix[tgt_start + overlap_len] - tgt_prefix[tgt_start];
        let sum_src_sq = src_sq_prefix[src_start + overlap_len] - src_sq_prefix[src_start];
        let sum_tgt_sq = tgt_sq_prefix[tgt_start + overlap_len] - tgt_sq_prefix[tgt_start];

        let ct_idx = (lag + src_len - 1) as usize;
        let num = cross_terms[ct_idx] - sum_src * sum_tgt / overlap_f;
        let den_src = sum_src_sq - sum_src * sum_src / overlap_f;
        let den_tgt = sum_tgt_sq - sum_tgt * sum_tgt / overlap_f;

        let denom = (den_src * den_tgt).sqrt();
        if denom > 1e-6 {
            let r = num / denom;
            if r > best_correlation {
                best_correlation = r;
                best_lag = lag;
            }
        }
    }

    [best_lag as f64, best_correlation, min_lag as f64, max_lag as f64]
}
