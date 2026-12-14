pub struct BeatsResult {
    pub times: Vec<f64>,
    pub bpm: f64,
    pub confident: bool,
}

pub fn track_beats(onset: &[f32], rate: f64, start: f64, seconds: f64) -> BeatsResult {
    let n = onset.len();
    if n < (rate * 4.0) as usize {
        return grid(seconds, 0.5, 120.0);
    }

    let win = ((rate * 0.25) as usize).max(1);
    let mut prefix = vec![0.0_f64; n + 1];
    for i in 0..n {
        prefix[i + 1] = prefix[i] + onset[i] as f64;
    }

    let mut env = vec![0.0_f64; n];
    let mut sq = 0.0_f64;
    for i in 0..n {
        let a = i.saturating_sub(win);
        let b = (i + win + 1).min(n);
        let mean = (prefix[b] - prefix[a]) / ((b - a) as f64);
        let v = (onset[i] as f64 - mean).max(0.0);
        env[i] = v;
        sq += v * v;
    }

    let std = (sq / (n as f64)).sqrt();
    if std < 1e-9 {
        return grid(seconds, 0.5, 120.0);
    }
    let inv_std = 1.0 / std;
    let mut zero = 0.0_f64;
    for v in &mut env {
        *v *= inv_std;
        zero += *v * *v;
    }
    zero /= n as f64;

    let min_lag = ((rate * 60.0 / 200.0) as usize).max(2);
    let max_lag = ((rate * 60.0 / 50.0) as usize).min(n / 2);
    if max_lag <= min_lag + 2 {
        return grid(seconds, 0.5, 120.0);
    }

    let mut ac = vec![0.0_f64; max_lag + 2];
    for lag in (min_lag - 1)..=(max_lag + 1) {
        let mut s = 0.0_f64;
        for i in lag..n {
            s += env[i] * env[i - lag];
        }
        ac[lag] = s / ((n - lag) as f64);
    }

    let ln2 = 2.0_f64.ln();
    let mut best = min_lag;
    let mut best_score = f64::NEG_INFINITY;
    for lag in min_lag..=max_lag {
        let bpm = 60.0 * rate / (lag as f64);
        let oct = (bpm / 115.0).ln() / ln2;
        let prior = (-0.5 * oct * oct / (0.9 * 0.9)).exp();
        let score = ac[lag] * prior;
        if score > best_score {
            best_score = score;
            best = lag;
        }
    }

    let y0 = ac[best - 1];
    let y1 = ac[best];
    let y2 = ac[best + 1];
    let den = y0 - 2.0 * y1 + y2;
    let period = best as f64
        + if den < 0.0 {
            (0.5 * (y0 - y2) / den).clamp(-0.5, 0.5)
        } else {
            0.0
        };
    let bpm = 60.0 * rate / period;
    let confident = zero > 0.0 && (ac[best] / zero) > 0.08;

    let mut score = vec![0.0_f64; n];
    let mut back = vec![-1_i32; n];
    let lo = ((period / 2.0) as usize).max(1);
    let hi = (period * 2.0) as usize;
    let mut penalty = vec![0.0_f64; hi + 1];
    for d in 1..=hi {
        let r = ((d as f64) / period).ln();
        penalty[d] = 100.0 * r * r;
    }

    for t in 0..n {
        let mut best_prev = -1_i32;
        let mut best_val = 0.0_f64;
        if t >= lo {
            let from = t.saturating_sub(hi);
            let to = t - lo;
            let mut tau = to;
            loop {
                let v = score[tau] - penalty[t - tau];
                if best_prev < 0 || v > best_val {
                    best_val = v;
                    best_prev = tau as i32;
                }
                if tau == from {
                    break;
                }
                tau -= 1;
            }
        }
        if best_prev >= 0 && best_val > 0.0 {
            score[t] = env[t] + best_val;
            back[t] = best_prev;
        } else {
            score[t] = env[t];
            back[t] = -1;
        }
    }

    let mut end = n - 1;
    let mut end_val = f64::NEG_INFINITY;
    let search_start = n.saturating_sub(period as usize + 1);
    for t in search_start..n {
        if score[t] > end_val {
            end_val = score[t];
            end = t;
        }
    }

    let mut frames = Vec::new();
    let mut cur = end as i32;
    while cur >= 0 {
        frames.push(cur as usize);
        cur = back[cur as usize];
    }
    frames.reverse();

    if frames.len() < 4 {
        return grid(seconds, 60.0 / bpm.clamp(50.0, 200.0), bpm);
    }

    let mut beats = Vec::new();
    let step = period / rate;
    let mut first = start + (frames[0] as f64) / rate;
    let mut lead = Vec::new();
    while first - step > 0.02 {
        first -= step;
        lead.push(first);
    }
    lead.reverse();
    beats.extend(lead);
    for &f in &frames {
        beats.push(start + (f as f64) / rate);
    }
    let mut last = *beats.last().unwrap();
    while last + step < seconds - 0.02 {
        last += step;
        beats.push(last);
    }

    let mut clean = Vec::with_capacity(beats.len());
    for b in beats {
        if clean.is_empty() || b - *clean.last().unwrap() > step / 3.0 {
            clean.push(b);
        }
    }

    BeatsResult {
        times: clean,
        bpm,
        confident,
    }
}

pub fn grid(seconds: f64, step: f64, bpm: f64) -> BeatsResult {
    let count = ((seconds / step) as usize).max(1);
    let times = (0..count).map(|i| (i as f64) * step).collect();
    BeatsResult {
        times,
        bpm,
        confident: false,
    }
}
