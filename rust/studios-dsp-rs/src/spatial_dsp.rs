//! Exact Rust port of `com.music.bitchord.playback.mochy.MochySpatialAudioProcessor`
//! (BS2B Crossfeed + Brown & Duda Spherical Head HRTF renderer for Speakers & 3..8ch Surround).

use std::f64::consts::PI;

const TOGGLE_SECONDS: f32 = 0.15;
const SPEAKER_GAIN: f32 = 0.6;
const KNEE: f32 = 0.9;
const DELAY_SIZE: usize = 256;
const HEAD_RADIUS: f64 = 0.0875;
const SPEED_OF_SOUND: f64 = 343.0;
const ALPHA_MIN: f64 = 0.1;
const THETA_MIN: f64 = 150.0 * PI / 180.0;

#[inline(always)]
fn java_round_f32(x: f32) -> i32 {
    if x.is_nan() {
        0
    } else {
        (x + 0.5).floor() as i32
    }
}

#[inline(always)]
fn glide(value: f32, target: f32, step: f32) -> f32 {
    if target > value {
        target.min(value + step)
    } else {
        target.max(value - step)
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

fn surround_gain(channels: usize) -> f32 {
    if channels <= 4 {
        0.70
    } else if channels <= 6 {
        0.55
    } else {
        0.48
    }
}

fn surround_azimuths(channels: usize) -> Vec<f32> {
    match channels {
        3 => vec![-30.0, 30.0, 0.0],
        4 => vec![-30.0, 30.0, -110.0, 110.0],
        5 => vec![-30.0, 30.0, 0.0, -110.0, 110.0],
        6 => vec![-30.0, 30.0, 0.0, f32::NAN, -110.0, 110.0],
        7 => vec![-30.0, 30.0, 0.0, f32::NAN, 180.0, -90.0, 90.0],
        _ => vec![-30.0, 30.0, 0.0, f32::NAN, -150.0, 150.0, -90.0, 90.0],
    }
}

struct Crossfeed {
    cutoff: f32,
    feed: f32,
    a0_lo: f32,
    b1_lo: f32,
    a0_hi: f32,
    a1_hi: f32,
    b1_hi: f32,
    gain: f32,
    lo_l: f32,
    lo_r: f32,
    hi_l: f32,
    hi_r: f32,
    asis_l: f32,
    asis_r: f32,
    left: f32,
    right: f32,
}

impl Crossfeed {
    fn new(sample_rate: i32, cutoff: f32, feed: f32, prev: Option<&Crossfeed>) -> Self {
        let fc = cutoff.clamp(300.0, 2000.0) as f64;
        let fd = feed.clamp(1.0, 15.0) as f64;
        let gb_lo = fd * -5.0 / 6.0 - 3.0;
        let gb_hi = fd / 6.0 - 3.0;
        let g_lo = 10.0_f64.powf(gb_lo / 20.0);
        let g_hi = 1.0 - 10.0_f64.powf(gb_hi / 20.0);
        let fc_hi = fc * 2.0_f64.powf((gb_lo - 20.0 * g_hi.log10()) / 12.0);
        let x_lo = (-2.0 * PI * fc / (sample_rate as f64)).exp();
        let b1_lo = x_lo as f32;
        let a0_lo = (g_lo * (1.0 - x_lo)) as f32;
        let x_hi = (-2.0 * PI * fc_hi / (sample_rate as f64)).exp();
        let b1_hi = x_hi as f32;
        let a0_hi = (1.0 - g_hi * (1.0 - x_hi)) as f32;
        let a1_hi = (-x_hi) as f32;
        let gain = (1.0 / (1.0 - g_hi + g_lo)) as f32;

        Self {
            cutoff,
            feed,
            a0_lo,
            b1_lo,
            a0_hi,
            a1_hi,
            b1_hi,
            gain,
            lo_l: prev.map_or(0.0, |p| p.lo_l),
            lo_r: prev.map_or(0.0, |p| p.lo_r),
            hi_l: prev.map_or(0.0, |p| p.hi_l),
            hi_r: prev.map_or(0.0, |p| p.hi_r),
            asis_l: prev.map_or(0.0, |p| p.asis_l),
            asis_r: prev.map_or(0.0, |p| p.asis_r),
            left: 0.0,
            right: 0.0,
        }
    }

    #[inline(always)]
    fn matches(&self, cutoff: f32, feed: f32) -> bool {
        self.cutoff == cutoff && self.feed == feed
    }

    #[inline(always)]
    fn process(&mut self, l: f32, r: f32) {
        self.lo_l = self.a0_lo * l + self.b1_lo * self.lo_l;
        self.lo_r = self.a0_lo * r + self.b1_lo * self.lo_r;
        self.hi_l = self.a0_hi * l + self.a1_hi * self.asis_l + self.b1_hi * self.hi_l;
        self.hi_r = self.a0_hi * r + self.a1_hi * self.asis_r + self.b1_hi * self.hi_r;
        self.asis_l = l;
        self.asis_r = r;
        self.left = (self.hi_l + self.lo_r) * self.gain;
        self.right = (self.hi_r + self.lo_l) * self.gain;
    }

    fn clear(&mut self) {
        self.lo_l = 0.0;
        self.lo_r = 0.0;
        self.hi_l = 0.0;
        self.hi_r = 0.0;
        self.asis_l = 0.0;
        self.asis_r = 0.0;
    }
}

struct HeadRenderer {
    n: usize,
    line: Vec<[f32; DELAY_SIZE]>,
    write: usize,
    delay: Vec<f32>,
    b0: Vec<f32>,
    b1: Vec<f32>,
    a1: Vec<f32>,
    x1: Vec<f32>,
    y1: Vec<f32>,
    weight: Vec<f32>,
    left: f32,
    right: f32,
}

impl HeadRenderer {
    fn wrap(deg: f64) -> f64 {
        let mut d = deg % 360.0;
        if d > 180.0 {
            d -= 360.0;
        }
        if d < -180.0 {
            d += 360.0;
        }
        d
    }

    fn new(sample_rate: i32, azimuths: &[f32]) -> Self {
        let n = azimuths.len();
        let mut delay = vec![0.0_f32; n * 2];
        let mut b0 = vec![0.0_f32; n * 2];
        let mut b1 = vec![0.0_f32; n * 2];
        let mut a1 = vec![0.0_f32; n * 2];
        let mut weight = vec![0.0_f32; n];
        let mut raw = vec![0.0_f64; n * 2];

        let w0 = SPEED_OF_SOUND / HEAD_RADIUS;
        let k = 2.0 * (sample_rate as f64);
        for s in 0..n {
            let az = azimuths[s];
            weight[s] = if az.is_nan() {
                0.5
            } else if az.abs() < 1.0 {
                0.71
            } else {
                1.0
            };
            for ear in 0..2 {
                let i = s * 2 + ear;
                if az.is_nan() {
                    let wc = 2.0 * PI * 120.0;
                    let norm_lfe = wc + k;
                    b0[i] = (wc / norm_lfe) as f32;
                    b1[i] = (wc / norm_lfe) as f32;
                    a1[i] = ((wc - k) / norm_lfe) as f32;
                    continue;
                }
                let ear_az = if ear == 0 { -90.0 } else { 90.0 };
                let theta = Self::wrap((az as f64) - ear_az).abs().to_radians();
                let alpha =
                    (1.0 + ALPHA_MIN / 2.0) + (1.0 - ALPHA_MIN / 2.0) * (theta / THETA_MIN * PI).cos();
                let norm = 2.0 * w0 + k;
                b0[i] = ((2.0 * w0 + alpha * k) / norm) as f32;
                b1[i] = ((2.0 * w0 - alpha * k) / norm) as f32;
                a1[i] = ((2.0 * w0 - k) / norm) as f32;
                raw[i] = if theta < PI / 2.0 {
                    -HEAD_RADIUS / SPEED_OF_SOUND * theta.cos()
                } else {
                    HEAD_RADIUS / SPEED_OF_SOUND * (theta - PI / 2.0)
                };
            }
        }
        let earliest = raw
            .iter()
            .copied()
            .fold(f64::INFINITY, f64::min);
        let earliest = if earliest.is_finite() { earliest } else { 0.0 };
        for i in 0..(n * 2) {
            let target = if azimuths[i / 2].is_nan() { 0.0 } else { raw[i] };
            delay[i] = (((target - earliest) * (sample_rate as f64)) as f32)
                .clamp(0.0, (DELAY_SIZE - 2) as f32);
        }

        Self {
            n,
            line: vec![[0.0; DELAY_SIZE]; n],
            write: 0,
            delay,
            b0,
            b1,
            a1,
            x1: vec![0.0; n * 2],
            y1: vec![0.0; n * 2],
            weight,
            left: 0.0,
            right: 0.0,
        }
    }

    #[inline(always)]
    fn render(&mut self, frame: &[f32]) {
        let mut l = 0.0_f32;
        let mut r = 0.0_f32;
        let w = self.write;
        for s in 0..self.n {
            self.line[s][w] = frame[s];
            for ear in 0..2 {
                let i = s * 2 + ear;
                let d = self.delay[i];
                let whole = d as usize;
                let frac = d - (whole as f32);
                let p0 = if w >= whole {
                    w - whole
                } else {
                    w + DELAY_SIZE - whole
                };
                let p1 = if p0 == 0 { DELAY_SIZE - 1 } else { p0 - 1 };
                let x = self.line[s][p0] + (self.line[s][p1] - self.line[s][p0]) * frac;
                let y = self.b0[i] * x + self.b1[i] * self.x1[i] - self.a1[i] * self.y1[i];
                self.x1[i] = x;
                self.y1[i] = y;
                if ear == 0 {
                    l += y * self.weight[s];
                } else {
                    r += y * self.weight[s];
                }
            }
        }
        self.write = if w + 1 == DELAY_SIZE { 0 } else { w + 1 };
        self.left = l;
        self.right = r;
    }

    fn clear(&mut self) {
        for l in &mut self.line {
            l.fill(0.0);
        }
        self.x1.fill(0.0);
        self.y1.fill(0.0);
    }
}

pub struct SpatialEngine {
    sample_rate: i32,
    in_channels: usize,
    surround: bool,
    crossfeed: Option<Crossfeed>,
    head: Option<HeadRenderer>,
    head_angle: f32,
    frame: Vec<f32>,
}

impl SpatialEngine {
    pub fn new() -> Self {
        Self {
            sample_rate: 0,
            in_channels: 0,
            surround: false,
            crossfeed: None,
            head: None,
            head_angle: f32::NAN,
            frame: Vec::new(),
        }
    }

    pub fn configure(&mut self, sample_rate: i32, in_channels: usize, surround: bool) {
        if sample_rate != self.sample_rate
            || in_channels != self.in_channels
            || surround != self.surround
        {
            self.sample_rate = sample_rate;
            self.in_channels = in_channels;
            self.surround = surround;
            self.frame = vec![0.0; in_channels];
            self.crossfeed = None;
            self.head = None;
            self.head_angle = f32::NAN;
        }
        self.clear();
    }

    pub fn clear(&mut self) {
        if let Some(cf) = &mut self.crossfeed {
            cf.clear();
        }
        if let Some(h) = &mut self.head {
            h.clear();
        }
    }

    pub fn process_surround(
        &mut self,
        in_pcm: &[i16],
        out_pcm: &mut [i16],
        frames: usize,
        mono: bool,
    ) {
        let ch = self.in_channels;
        if frames == 0 || ch < 3 || self.sample_rate <= 0 {
            return;
        }
        if in_pcm.len() < frames * ch || out_pcm.len() < frames * 2 {
            return;
        }
        if self.head.is_none() {
            let az = surround_azimuths(ch);
            self.head = Some(HeadRenderer::new(self.sample_rate, &az));
        }
        let renderer = self.head.as_mut().unwrap();
        let gain = surround_gain(ch);
        let scale = 1.0_f32 / 32768.0_f32;
        let mut in_idx = 0usize;
        let mut out_idx = 0usize;
        for _ in 0..frames {
            for c in 0..ch {
                self.frame[c] = (in_pcm[in_idx] as f32) * scale;
                in_idx += 1;
            }
            renderer.render(&self.frame);
            let mut l = renderer.left * gain;
            let mut r = renderer.right * gain;
            if mono {
                let m = (l + r) * 0.5;
                l = m;
                r = m;
            }
            out_pcm[out_idx] = to_pcm(l);
            out_pcm[out_idx + 1] = to_pcm(r);
            out_idx += 2;
        }
    }

    /// `mode`: 0 = Crossfeed, 1 = Speakers.
    /// `state`: `[amount, mono_amount]`.
    #[allow(clippy::too_many_arguments)]
    pub fn process_stereo(
        &mut self,
        pcm: &mut [i16],
        frames: usize,
        mode: i32,
        cutoff_hz: f32,
        feed_db: f32,
        speaker_angle: f32,
        target: f32,
        mono_target: f32,
        state: &mut [f32; 2],
    ) {
        if frames == 0 || self.sample_rate <= 0 || pcm.len() < frames * 2 {
            return;
        }
        let scale = 1.0_f32 / 32768.0_f32;
        let step = 1.0_f32 / ((self.sample_rate as f32) * TOGGLE_SECONDS);
        let mut amount = state[0];
        let mut mono_amount = state[1];
        let mut idx = 0usize;

        if mode == 0 {
            let needs_new = match &self.crossfeed {
                Some(cf) => !cf.matches(cutoff_hz, feed_db),
                None => true,
            };
            if needs_new {
                let next = Crossfeed::new(self.sample_rate, cutoff_hz, feed_db, self.crossfeed.as_ref());
                self.crossfeed = Some(next);
            }
            let cf = self.crossfeed.as_mut().unwrap();
            for _ in 0..frames {
                let mut l = (pcm[idx] as f32) * scale;
                let mut r = (pcm[idx + 1] as f32) * scale;
                mono_amount = glide(mono_amount, mono_target, step);
                if mono_amount > 0.0 {
                    let m = (l + r) * 0.5;
                    l += (m - l) * mono_amount;
                    r += (m - r) * mono_amount;
                }
                amount = glide(amount, target, step);
                cf.process(l, r);
                pcm[idx] = to_pcm(l + (cf.left - l) * amount);
                pcm[idx + 1] = to_pcm(r + (cf.right - r) * amount);
                idx += 2;
            }
        } else {
            let angle = speaker_angle.clamp(5.0, 90.0);
            if self.head.is_none() || self.head_angle != angle {
                self.head = Some(HeadRenderer::new(self.sample_rate, &[-angle, angle]));
                self.head_angle = angle;
            }
            if self.frame.len() < 2 {
                self.frame.resize(2, 0.0);
            }
            let renderer = self.head.as_mut().unwrap();
            for _ in 0..frames {
                let mut l = (pcm[idx] as f32) * scale;
                let mut r = (pcm[idx + 1] as f32) * scale;
                mono_amount = glide(mono_amount, mono_target, step);
                if mono_amount > 0.0 {
                    let m = (l + r) * 0.5;
                    l += (m - l) * mono_amount;
                    r += (m - r) * mono_amount;
                }
                amount = glide(amount, target, step);
                self.frame[0] = l;
                self.frame[1] = r;
                renderer.render(&self.frame);
                pcm[idx] = to_pcm(l + (renderer.left * SPEAKER_GAIN - l) * amount);
                pcm[idx + 1] = to_pcm(r + (renderer.right * SPEAKER_GAIN - r) * amount);
                idx += 2;
            }
        }

        state[0] = amount;
        state[1] = mono_amount;
    }
}
