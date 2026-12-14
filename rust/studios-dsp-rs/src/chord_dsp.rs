use std::f64::consts::PI;

const MAX_PEAKS: usize = 48;

#[inline(always)]
fn java_round_f64(x: f64) -> i64 {
    // Java Math.round(double): floor(x + 0.5) for finite values
    (x + 0.5).floor() as i64
}

pub struct FloatFft {
    pub size: usize,
    pub bins: usize,
    half: usize,
    order: Vec<usize>,
    wr: Vec<f32>,
    wi: Vec<f32>,
    jc: Vec<f32>,
    js: Vec<f32>,
    hann: Vec<f32>,
    re: Vec<f32>,
    im: Vec<f32>,
}

impl FloatFft {
    pub fn new(size: usize) -> Self {
        assert!(size >= 8 && (size & (size - 1)) == 0);
        let bins = size / 2 + 1;
        let half = size / 2;
        let bits = half.trailing_zeros();
        let order = (0..half)
            .map(|i| ((i as u32).reverse_bits() >> (32 - bits)) as usize)
            .collect();
        let wr = (0..half / 2)
            .map(|i| (2.0 * PI * (i as f64) / (half as f64)).cos() as f32)
            .collect();
        let wi = (0..half / 2)
            .map(|i| (-(2.0 * PI * (i as f64) / (half as f64)).sin()) as f32)
            .collect();
        let jc = (0..bins)
            .map(|i| (2.0 * PI * (i as f64) / (size as f64)).cos() as f32)
            .collect();
        let js = (0..bins)
            .map(|i| (2.0 * PI * (i as f64) / (size as f64)).sin() as f32)
            .collect();
        let hann = (0..size)
            .map(|i| (0.5 - 0.5 * (2.0 * PI * (i as f64) / (size as f64)).cos()) as f32)
            .collect();
        Self {
            size,
            bins,
            half,
            order,
            wr,
            wi,
            jc,
            js,
            hann,
            re: vec![0.0; half],
            im: vec![0.0; half],
        }
    }

    pub fn power(&mut self, frame: &[f32], power: &mut [f32]) {
        let half = self.half;
        for n in 0..half {
            let to = self.order[n];
            self.re[to] = frame[2 * n] * self.hann[2 * n];
            self.im[to] = frame[2 * n + 1] * self.hann[2 * n + 1];
        }

        let mut span = 1usize;
        while span < half {
            let stride = half / (2 * span);
            let mut group = 0usize;
            while group < half {
                let mut w = 0usize;
                for j in 0..span {
                    let c = self.wr[w];
                    let s = self.wi[w];
                    let top = group + j;
                    let bot = top + span;
                    let tr = self.re[bot] * c - self.im[bot] * s;
                    let ti = self.re[bot] * s + self.im[bot] * c;
                    self.re[bot] = self.re[top] - tr;
                    self.im[bot] = self.im[top] - ti;
                    self.re[top] += tr;
                    self.im[top] += ti;
                    w += stride;
                }
                group += 2 * span;
            }
            span *= 2;
        }

        for k in 0..=half {
            let a = if k == half { 0 } else { k };
            let b = if k == 0 { 0 } else { half - k };
            let ar = self.re[a];
            let ai = self.im[a];
            let br = self.re[b];
            let bi = self.im[b];
            let er = 0.5_f32 * (ar + br);
            let ei = 0.5_f32 * (ai - bi);
            let or_ = 0.5_f32 * (ai + bi);
            let oi = 0.5_f32 * (br - ar);
            let c = self.jc[k];
            let s = self.js[k];
            let xr = er + c * or_ + s * oi;
            let xi = ei + c * oi - s * or_;
            power[k] = xr * xr + xi * xi;
        }
    }
}

struct Decimator {
    factor: usize,
    taps: Vec<f32>,
    len: usize,
    buf: Vec<f32>,
    result: Vec<f32>,
    fill: usize,
    pos: usize,
}

impl Decimator {
    fn new(factor: usize, cutoff: f64, half_taps: usize) -> Self {
        assert!(factor >= 1);
        let len = 2 * half_taps + 1;
        let fc = 0.5 * cutoff / (factor as f64);
        let mut t = vec![0.0_f64; len];
        let mut sum = 0.0_f64;
        for i in 0..len {
            let d = (i as isize - half_taps as isize) as f64;
            let x = 2.0 * fc * d;
            let sinc = if x.abs() < 1e-12 {
                1.0
            } else {
                (PI * x).sin() / (PI * x)
            };
            let w = 0.42
                + 0.5 * (PI * d / ((half_taps + 1) as f64)).cos()
                + 0.08 * (2.0 * PI * d / ((half_taps + 1) as f64)).cos();
            t[i] = sinc * w;
            sum += t[i];
        }
        let taps = t.into_iter().map(|v| (v / sum) as f32).collect();
        let buf_len = len + 8192;
        Self {
            factor,
            taps,
            len,
            buf: vec![0.0; buf_len],
            result: vec![0.0; buf_len / factor + 1],
            fill: half_taps,
            pos: 0,
        }
    }

    fn push<F: FnMut(&[f32])>(&mut self, input: &[f32], mut out: F) {
        if self.factor == 1 {
            out(input);
            return;
        }
        let n = input.len();
        let mut off = 0usize;
        while off < n {
            let take = (n - off).min(self.buf.len() - self.fill);
            self.buf[self.fill..self.fill + take].copy_from_slice(&input[off..off + take]);
            self.fill += take;
            off += take;

            let mut count = 0usize;
            while self.pos + self.len <= self.fill {
                let mut acc = 0.0_f32;
                let slice = &self.buf[self.pos..self.pos + self.len];
                for k in 0..self.len {
                    acc += slice[k] * self.taps[k];
                }
                self.result[count] = acc;
                count += 1;
                self.pos += self.factor;
            }
            if count > 0 {
                out(&self.result[..count]);
            }
            let keep = self.fill - self.pos;
            self.buf.copy_within(self.pos..self.fill, 0);
            self.fill = keep;
            self.pos = 0;
        }
    }
}

struct FrameSlicer {
    size: usize,
    hop: usize,
    ring: Vec<f32>,
    frame: Vec<f32>,
    filled: usize,
    since_last: usize,
    head: usize,
    frames: usize,
}

impl FrameSlicer {
    fn new(size: usize, hop: usize) -> Self {
        Self {
            size,
            hop,
            ring: vec![0.0; size],
            frame: vec![0.0; size],
            filled: 0,
            since_last: 0,
            head: 0,
            frames: 0,
        }
    }

    fn push<F: FnMut(&[f32])>(&mut self, input: &[f32], mut on_frame: F) {
        for &sample in input {
            self.ring[self.head] = sample;
            self.head += 1;
            if self.head == self.size {
                self.head = 0;
            }
            if self.filled < self.size {
                self.filled += 1;
            }
            self.since_last += 1;
            if self.filled == self.size
                && ((self.frames == 0 && self.since_last >= self.size)
                    || (self.frames > 0 && self.since_last >= self.hop))
            {
                self.since_last = 0;
                let mut from = self.head;
                for k in 0..self.size {
                    self.frame[k] = self.ring[from];
                    from += 1;
                    if from == self.size {
                        from = 0;
                    }
                }
                self.frames += 1;
                on_frame(&self.frame);
            }
        }
    }
}

pub struct ChordFeaturesOutput {
    pub onset: Vec<f32>,
    pub onset_rate: f64,
    pub onset_start: f64,
    pub treble: Vec<f32>,
    pub bass: Vec<f32>,
    pub energy: Vec<f32>,
    pub frame_rate: f64,
    pub frame_start: f64,
    pub tuning: f64,
    pub seconds: f64,
}

pub struct FeatureExtractor {
    input_rate: i32,
    rate1: f64,
    rate2: f64,
    dec1: Decimator,
    dec2: Decimator,
    input_samples: i64,
    // onsets
    on_n: usize,
    on_hop: usize,
    on_fft: FloatFft,
    on_power: Vec<f32>,
    band_of: Vec<i32>,
    band_e: [f32; 40],
    prev_log: [f32; 40],
    on_frames: usize,
    flux: Vec<f32>,
    on_slicer: FrameSlicer,
    // pitch
    p_n: usize,
    p_hop: usize,
    p_fft: FloatFft,
    p_power: Vec<f32>,
    mag: Vec<f32>,
    prefix: Vec<f64>,
    bin_hz: f64,
    lo_bin: usize,
    hi_bin: usize,
    peak_freq: Vec<f32>,
    peak_amp: Vec<f32>,
    frame_first: Vec<usize>,
    frame_energy: Vec<f32>,
    cand_f: Vec<f32>,
    cand_a: Vec<f32>,
    tun_cos: f64,
    tun_sin: f64,
    p_slicer: FrameSlicer,
}

impl FeatureExtractor {
    pub fn new(input_rate: i32) -> Self {
        let d1 = ((input_rate as f64 / 11025.0).round() as usize).max(1);
        let rate1 = (input_rate as f64) / (d1 as f64);
        let rate2 = rate1 / 2.0;

        let on_n = 1024usize;
        let on_hop = 256usize;
        let on_fft = FloatFft::new(on_n);
        let lo = 50.0_f64;
        let hi = (5000.0_f64).min(rate1 * 0.47);
        let denom = (hi / lo).ln();
        let band_of = (0..on_fft.bins)
            .map(|k| {
                let f = (k as f64) * rate1 / (on_n as f64);
                if f < lo || f > hi {
                    -1
                } else {
                    (((f / lo).ln() / denom) * 40.0).clamp(0.0, 39.0) as i32
                }
            })
            .collect();

        let p_n = 2048usize;
        let p_hop = 512usize;
        let p_fft = FloatFft::new(p_n);
        let bin_hz = rate2 / (p_n as f64);
        let lo_bin = ((34.0 / bin_hz) as usize).max(2);
        let hi_bin = ((2150.0 / bin_hz) as usize).min(p_fft.bins - 3);

        Self {
            input_rate,
            rate1,
            rate2,
            dec1: Decimator::new(d1, 0.9, 6 * d1),
            dec2: Decimator::new(2, 0.9, 12),
            input_samples: 0,
            on_n,
            on_hop,
            on_power: vec![0.0; on_fft.bins],
            on_fft,
            band_of,
            band_e: [0.0; 40],
            prev_log: [0.0; 40],
            on_frames: 0,
            flux: Vec::with_capacity(16384),
            on_slicer: FrameSlicer::new(on_n, on_hop),
            p_n,
            p_hop,
            p_power: vec![0.0; p_fft.bins],
            mag: vec![0.0; p_fft.bins],
            prefix: vec![0.0; p_fft.bins + 1],
            p_fft,
            bin_hz,
            lo_bin,
            hi_bin,
            peak_freq: Vec::with_capacity(65536),
            peak_amp: Vec::with_capacity(65536),
            frame_first: Vec::with_capacity(1024),
            frame_energy: Vec::with_capacity(4096),
            cand_f: vec![0.0; 1024],
            cand_a: vec![0.0; 1024],
            tun_cos: 0.0,
            tun_sin: 0.0,
            p_slicer: FrameSlicer::new(p_n, p_hop),
        }
    }

    pub fn seconds(&self) -> f64 {
        (self.input_samples as f64) / (self.input_rate as f64)
    }

    pub fn push(&mut self, mono: &[f32]) {
        self.input_samples += mono.len() as i64;
        // Split borrows cleanly
        let dec1 = &mut self.dec1;
        let dec2 = &mut self.dec2;
        let on_slicer = &mut self.on_slicer;
        let on_fft = &mut self.on_fft;
        let on_power = &mut self.on_power;
        let band_of = &self.band_of;
        let band_e = &mut self.band_e;
        let prev_log = &mut self.prev_log;
        let on_frames = &mut self.on_frames;
        let flux = &mut self.flux;

        let p_slicer = &mut self.p_slicer;
        let p_fft = &mut self.p_fft;
        let p_power = &mut self.p_power;
        let mag = &mut self.mag;
        let prefix = &mut self.prefix;
        let bin_hz = self.bin_hz;
        let lo_bin = self.lo_bin;
        let hi_bin = self.hi_bin;
        let peak_freq = &mut self.peak_freq;
        let peak_amp = &mut self.peak_amp;
        let frame_first = &mut self.frame_first;
        let frame_energy = &mut self.frame_energy;
        let cand_f = &mut self.cand_f;
        let cand_a = &mut self.cand_a;
        let tun_cos = &mut self.tun_cos;
        let tun_sin = &mut self.tun_sin;

        dec1.push(mono, |a| {
            on_slicer.push(a, |frame| {
                on_fft.power(frame, on_power);
                band_e.fill(0.0);
                for (k, &p) in on_power.iter().enumerate() {
                    let b = band_of[k];
                    if b >= 0 {
                        band_e[b as usize] += p;
                    }
                }
                let mut sum = 0.0_f32;
                for b in 0..40 {
                    let l = (1.0_f32 + band_e[b]).ln();
                    if *on_frames > 0 {
                        let d = l - prev_log[b];
                        if d > 0.0 {
                            sum += d;
                        }
                    }
                    prev_log[b] = l;
                }
                flux.push(sum);
                *on_frames += 1;
            });

            dec2.push(a, |b| {
                p_slicer.push(b, |frame| {
                    p_fft.power(frame, p_power);
                    let mut energy = 0.0_f64;
                    let mut max_m = 0.0_f32;
                    prefix[0] = 0.0;
                    for k in 0..p_power.len() {
                        let m = p_power[k].sqrt();
                        mag[k] = m;
                        prefix[k + 1] = prefix[k] + m as f64;
                        energy += p_power[k] as f64;
                        if k >= lo_bin && k <= hi_bin && m > max_m {
                            max_m = m;
                        }
                    }
                    frame_first.push(peak_freq.len());
                    frame_energy.push(energy as f32);
                    if max_m <= 0.0 {
                        return;
                    }
                    let floor_abs = max_m * 1e-3_f32;
                    let mut count = 0usize;
                    let mag_len = mag.len();
                    for k in lo_bin..=hi_bin {
                        let m = mag[k];
                        if m <= floor_abs || m <= mag[k - 1] || m < mag[k + 1] {
                            continue;
                        }
                        let a_idx = k.saturating_sub(10);
                        let b_idx = (k + 11).min(mag_len);
                        let local = ((prefix[b_idx] - prefix[a_idx]) / ((b_idx - a_idx) as f64)) as f32;
                        if m < 2.0 * local {
                            continue;
                        }
                        let la = (mag[k - 1] + 1e-12_f32).ln();
                        let lb = (m + 1e-12_f32).ln();
                        let lc = (mag[k + 1] + 1e-12_f32).ln();
                        let den = la - 2.0 * lb + lc;
                        let delta = if den < 0.0 {
                            (0.5_f32 * (la - lc) / den).clamp(-0.5_f32, 0.5_f32)
                        } else {
                            0.0_f32
                        };
                        let f = ((k as f64 + delta as f64) * bin_hz) as f32;
                        let amp = (lb - 0.25_f32 * (la - lc) * delta).exp();
                        if count < cand_f.len() {
                            cand_f[count] = f;
                            cand_a[count] = amp;
                            count += 1;
                        }
                    }

                    let mut limit = 0.0_f32;
                    if count > MAX_PEAKS {
                        let mut sorted = cand_a[..count].to_vec();
                        sorted.sort_by(|x, y| x.total_cmp(y));
                        limit = sorted[count - MAX_PEAKS];
                    }
                    let ln2 = 2.0_f64.ln();
                    let mut kept = 0usize;
                    for i in 0..count {
                        if cand_a[i] < limit || kept >= MAX_PEAKS {
                            continue;
                        }
                        let f = cand_f[i];
                        let a_val = cand_a[i];
                        peak_freq.push(f);
                        peak_amp.push(a_val);
                        kept += 1;
                        if (80.0..=1600.0).contains(&f) {
                            let semis = 12.0 * ((f as f64) / 440.0).ln() / ln2;
                            let dev = semis - java_round_f64(semis) as f64;
                            let w = a_val as f64;
                            *tun_cos += w * (2.0 * PI * dev).cos();
                            *tun_sin += w * (2.0 * PI * dev).sin();
                        }
                    }
                });
            });
        });
    }

    pub fn finish(self) -> ChordFeaturesOutput {
        let tuning = if self.tun_cos == 0.0 && self.tun_sin == 0.0 {
            0.0
        } else {
            self.tun_sin.atan2(self.tun_cos) / (2.0 * PI)
        };
        let frames = self.frame_energy.len();
        let mut treble = vec![0.0_f32; frames * 12];
        let mut bass = vec![0.0_f32; frames * 12];
        let ln2 = 2.0_f64.ln();

        for fr in 0..frames {
            let a = self.frame_first[fr];
            let b = if fr + 1 < frames {
                self.frame_first[fr + 1]
            } else {
                self.peak_freq.len()
            };
            for i in a..b {
                let midi = 69.0 + 12.0 * ((self.peak_freq[i] as f64) / 440.0).ln() / ln2 - tuning;
                let n = java_round_f64(midi) as i32;
                let d = midi - (n as f64);
                let cos_d = (PI * d).cos();
                let w = cos_d * cos_d;
                let c = ((self.peak_amp[i] as f64).sqrt() * w) as f32;
                let pc = ((n % 12) + 12) % 12;
                let tw = taper(midi, 45.0, 52.0, 84.0, 96.0);
                if tw > 0.0 {
                    treble[fr * 12 + pc as usize] += ((c as f64) * tw) as f32;
                }
                let bw = taper(midi, 28.0, 31.0, 50.0, 56.0);
                if bw > 0.0 {
                    bass[fr * 12 + pc as usize] += ((c as f64) * bw) as f32;
                }
            }
        }

        ChordFeaturesOutput {
            onset: self.flux,
            onset_rate: self.rate1 / (self.on_hop as f64),
            onset_start: (self.on_n as f64) / 2.0 / self.rate1,
            treble,
            bass,
            energy: self.frame_energy,
            frame_rate: self.rate2 / (self.p_hop as f64),
            frame_start: (self.p_n as f64) / 2.0 / self.rate2,
            tuning,
            seconds: (self.input_samples as f64) / (self.input_rate as f64),
        }
    }
}

#[inline(always)]
fn taper(x: f64, a: f64, b: f64, c: f64, d: f64) -> f64 {
    if x <= a || x >= d {
        0.0
    } else if x < b {
        0.5 - 0.5 * (PI * (x - a) / (b - a)).cos()
    } else if x <= c {
        1.0
    } else {
        0.5 + 0.5 * (PI * (x - c) / (d - c)).cos()
    }
}
