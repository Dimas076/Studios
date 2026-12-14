//! Exact Rust port of `com.music.bitchord.playback.mochy.ReverbAudioProcessor`
//! (Jezar's Freeverb: 8 damped combs + 4 allpasses per channel, pre-delay, 1-pole low-cut).

use std::f64::consts::PI;

const COMB_TUNING: [i32; 8] = [1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617];
const ALLPASS_TUNING: [i32; 4] = [556, 441, 341, 225];
const STEREO_SPREAD: i32 = 23;
const FIXED_GAIN: f32 = 0.015;
const SCALE_WET: f32 = 3.0;
const SCALE_DAMP: f32 = 0.4;
const SCALE_ROOM: f32 = 0.28;
const OFFSET_ROOM: f32 = 0.7;
const MAX_PRE_DELAY_MS: f32 = 150.0;
const TOGGLE_SECONDS: f32 = 0.15;
const ANTI_DENORMAL: f32 = 1e-18;
const KNEE: f32 = 0.89;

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
        let over = (a - KNEE) / (1.0 - KNEE);
        let sign = if sample < 0.0 { -1.0_f32 } else { 1.0_f32 };
        (KNEE + (1.0 - KNEE) * over.tanh()) * sign
    };
    java_round_f32(shaped * 32767.0).clamp(-32768, 32767) as i16
}

struct Comb {
    line: Vec<f32>,
    index: usize,
    store: f32,
    feedback: f32,
    damp1: f32,
    damp2: f32,
}

impl Comb {
    fn new(size: usize) -> Self {
        Self {
            line: vec![0.0; size.max(1)],
            index: 0,
            store: 0.0,
            feedback: 0.84,
            damp1: 0.2,
            damp2: 0.8,
        }
    }

    #[inline(always)]
    fn set(&mut self, feedback: f32, damp: f32) {
        self.feedback = feedback;
        self.damp1 = damp;
        self.damp2 = 1.0 - damp;
    }

    #[inline(always)]
    fn process(&mut self, input: f32) -> f32 {
        let output = self.line[self.index];
        self.store = output * self.damp2 + self.store * self.damp1;
        self.line[self.index] = input + self.store * self.feedback;
        self.index += 1;
        if self.index == self.line.len() {
            self.index = 0;
        }
        output
    }

    fn clear(&mut self) {
        self.line.fill(0.0);
        self.store = 0.0;
    }
}

struct Allpass {
    line: Vec<f32>,
    index: usize,
}

impl Allpass {
    fn new(size: usize) -> Self {
        Self {
            line: vec![0.0; size.max(1)],
            index: 0,
        }
    }

    #[inline(always)]
    fn process(&mut self, input: f32) -> f32 {
        let buffered = self.line[self.index];
        self.line[self.index] = input + buffered * 0.5;
        self.index += 1;
        if self.index == self.line.len() {
            self.index = 0;
        }
        buffered - input
    }

    fn clear(&mut self) {
        self.line.fill(0.0);
    }
}

pub struct ReverbRoom {
    sample_rate: i32,
    channels: usize,
    combs_l: Vec<Comb>,
    combs_r: Vec<Comb>,
    allpass_l: Vec<Allpass>,
    allpass_r: Vec<Allpass>,
    pre_delay: Vec<f32>,
    pre_delay_index: usize,
    low_cut_state: f32,
    low_cut_input: f32,
}

impl ReverbRoom {
    pub fn new() -> Self {
        Self {
            sample_rate: 0,
            channels: 0,
            combs_l: Vec::new(),
            combs_r: Vec::new(),
            allpass_l: Vec::new(),
            allpass_r: Vec::new(),
            pre_delay: vec![0.0; 1],
            pre_delay_index: 0,
            low_cut_state: 0.0,
            low_cut_input: 0.0,
        }
    }

    pub fn configure(&mut self, rate: i32, channels: usize) {
        if rate <= 0 || channels == 0 {
            return;
        }
        self.sample_rate = rate;
        self.channels = channels;
        let k = (rate as f32) / 44_100.0;
        self.combs_l = COMB_TUNING
            .iter()
            .map(|&t| Comb::new(java_round_f32((t as f32) * k).max(1) as usize))
            .collect();
        self.combs_r = COMB_TUNING
            .iter()
            .map(|&t| Comb::new(java_round_f32(((t + STEREO_SPREAD) as f32) * k).max(1) as usize))
            .collect();
        self.allpass_l = ALLPASS_TUNING
            .iter()
            .map(|&t| Allpass::new(java_round_f32((t as f32) * k).max(1) as usize))
            .collect();
        self.allpass_r = ALLPASS_TUNING
            .iter()
            .map(|&t| {
                Allpass::new(java_round_f32(((t + STEREO_SPREAD) as f32) * k).max(1) as usize)
            })
            .collect();
        let pre_len = (java_round_f32((rate as f32) * MAX_PRE_DELAY_MS / 1000.0) + 2).max(1) as usize;
        self.pre_delay = vec![0.0; pre_len];
        self.pre_delay_index = 0;
        self.clear();
    }

    pub fn clear(&mut self) {
        for c in &mut self.combs_l {
            c.clear();
        }
        for c in &mut self.combs_r {
            c.clear();
        }
        for a in &mut self.allpass_l {
            a.clear();
        }
        for a in &mut self.allpass_r {
            a.clear();
        }
        self.pre_delay.fill(0.0);
        self.low_cut_state = 0.0;
        self.low_cut_input = 0.0;
    }

    /// `gains` = `[amount, wet1, wet2, dry_gain, mix]`
    #[allow(clippy::too_many_arguments)]
    pub fn process(
        &mut self,
        pcm: &mut [i16],
        frames: usize,
        enabled: bool,
        p_mix: f32,
        p_room_size: f32,
        p_damping: f32,
        p_wet: f32,
        p_dry: f32,
        p_width: f32,
        p_pre_delay_ms: f32,
        p_low_cut_hz: f32,
        gains: &mut [f32; 5],
    ) {
        let ch = self.channels;
        if frames == 0 || ch == 0 || self.sample_rate <= 0 || pcm.len() < frames * ch {
            return;
        }
        let target = if enabled { 1.0_f32 } else { 0.0_f32 };

        let feedback = p_room_size.clamp(0.0, 1.0) * SCALE_ROOM + OFFSET_ROOM;
        let damp = p_damping.clamp(0.0, 1.0) * SCALE_DAMP;
        for c in &mut self.combs_l {
            c.set(feedback, damp);
        }
        for c in &mut self.combs_r {
            c.set(feedback, damp);
        }

        let pre_len = self.pre_delay.len();
        let delay_frames = java_round_f32(
            p_pre_delay_ms.clamp(0.0, MAX_PRE_DELAY_MS) / 1000.0 * (self.sample_rate as f32),
        )
        .clamp(0, (pre_len as i32) - 1) as usize;

        let low_cut = (-2.0 * PI * (p_low_cut_hz.clamp(10.0, 2000.0) as f64)
            / (self.sample_rate as f64))
            .exp() as f32;

        let width = p_width.clamp(0.0, 1.0);
        let wet_level = p_wet.clamp(0.0, 1.0) * SCALE_WET;
        let target_wet1 = wet_level * (width / 2.0 + 0.5);
        let target_wet2 = wet_level * ((1.0 - width) / 2.0);
        let target_dry = p_dry.clamp(0.0, 1.0);
        let target_mix = p_mix.clamp(0.0, 1.0);

        let mut amount = gains[0];
        let mut wet1 = gains[1];
        let mut wet2 = gains[2];
        let mut dry_gain = gains[3];
        let mut mix = gains[4];

        let step = 1.0_f32 / (frames as f32);
        let toggle_step = 1.0_f32 / ((self.sample_rate as f32) * TOGGLE_SECONDS);
        let d_wet1 = (target_wet1 - wet1) * step;
        let d_wet2 = (target_wet2 - wet2) * step;
        let d_dry = (target_dry - dry_gain) * step;
        let d_mix = (target_mix - mix) * step;

        let scale = 1.0_f32 / 32768.0_f32;
        let mut idx = 0usize;
        for _ in 0..frames {
            let in_l = (pcm[idx] as f32) * scale;
            let in_r = if ch == 2 {
                (pcm[idx + 1] as f32) * scale
            } else {
                in_l
            };

            amount = if target > amount {
                target.min(amount + toggle_step)
            } else {
                target.max(amount - toggle_step)
            };
            wet1 += d_wet1;
            wet2 += d_wet2;
            dry_gain += d_dry;
            mix += d_mix;

            let send = (in_l + in_r) * FIXED_GAIN;
            self.pre_delay[self.pre_delay_index] = send;
            let read = if self.pre_delay_index >= delay_frames {
                self.pre_delay_index - delay_frames
            } else {
                self.pre_delay_index + pre_len - delay_frames
            };
            self.pre_delay_index += 1;
            if self.pre_delay_index == pre_len {
                self.pre_delay_index = 0;
            }
            let delayed = self.pre_delay[read];
            self.low_cut_state = low_cut * (self.low_cut_state + delayed - self.low_cut_input);
            self.low_cut_input = delayed;
            let input = self.low_cut_state + ANTI_DENORMAL;

            let mut acc_l = 0.0_f32;
            let mut acc_r = 0.0_f32;
            for c in &mut self.combs_l {
                acc_l += c.process(input);
            }
            for a in &mut self.allpass_l {
                acc_l = a.process(acc_l);
            }
            if ch == 2 {
                for c in &mut self.combs_r {
                    acc_r += c.process(input);
                }
                for a in &mut self.allpass_r {
                    acc_r = a.process(acc_r);
                }
            }

            let g = amount * mix;
            if ch == 2 {
                let room_l = acc_l * wet1 + acc_r * wet2 + in_l * dry_gain;
                let room_r = acc_r * wet1 + acc_l * wet2 + in_r * dry_gain;
                pcm[idx] = to_pcm(in_l + (room_l - in_l) * g);
                pcm[idx + 1] = to_pcm(in_r + (room_r - in_r) * g);
                idx += 2;
            } else {
                let room = acc_l * (wet1 + wet2) + in_l * dry_gain;
                pcm[idx] = to_pcm(in_l + (room - in_l) * g);
                idx += 1;
            }
        }

        gains[0] = amount;
        gains[1] = target_wet1;
        gains[2] = target_wet2;
        gains[3] = target_dry;
        gains[4] = target_mix;
    }
}
