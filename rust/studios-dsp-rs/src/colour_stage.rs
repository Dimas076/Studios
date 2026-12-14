use std::f64::consts::PI;

const COMB_TUNING: [usize; 8] = [1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617];
const ALLPASS_TUNING: [usize; 4] = [556, 441, 341, 225];
const FEEDBACK: f64 = 0.86;
const DAMP: f64 = 0.25;
const ALL_FEEDBACK: f64 = 0.5;

struct Freeverb {
    spread: usize,
    combs: [Vec<f64>; 8],
    comb_idx: [usize; 8],
    comb_store: [f64; 8],
    alls: [Vec<f64>; 4],
    all_idx: [usize; 4],
}

impl Freeverb {
    fn new(spread: usize) -> Self {
        Self {
            spread,
            combs: std::array::from_fn(|_| vec![0.0; 1]),
            comb_idx: [0; 8],
            comb_store: [0.0; 8],
            alls: std::array::from_fn(|_| vec![0.0; 1]),
            all_idx: [0; 4],
        }
    }

    fn configure(&mut self, rate: f64) {
        let scale = rate / 44_100.0;
        for k in 0..8 {
            let len = (((COMB_TUNING[k] + self.spread) as f64) * scale) as usize;
            self.combs[k] = vec![0.0; len.max(1)];
        }
        for k in 0..4 {
            let len = (((ALLPASS_TUNING[k] + self.spread) as f64) * scale) as usize;
            self.alls[k] = vec![0.0; len.max(1)];
        }
        self.clear();
    }

    fn clear(&mut self) {
        for c in &mut self.combs {
            c.fill(0.0);
        }
        for a in &mut self.alls {
            a.fill(0.0);
        }
        self.comb_idx.fill(0);
        self.all_idx.fill(0);
        self.comb_store.fill(0.0);
    }

    #[inline(always)]
    fn tick(&mut self, input: f64) -> f64 {
        let mut out = 0.0;
        for k in 0..8 {
            let buf = &mut self.combs[k];
            let idx = self.comb_idx[k];
            let y = buf[idx];
            let mut store = y * (1.0 - DAMP) + self.comb_store[k] * DAMP;
            if store.abs() < 1e-25 {
                store = 0.0;
            }
            self.comb_store[k] = store;
            buf[idx] = input + store * FEEDBACK;
            let next = idx + 1;
            self.comb_idx[k] = if next == buf.len() { 0 } else { next };
            out += y;
        }
        for k in 0..4 {
            let buf = &mut self.alls[k];
            let idx = self.all_idx[k];
            let b = buf[idx];
            let y = -out + b;
            let mut w = out + b * ALL_FEEDBACK;
            if w.abs() < 1e-25 {
                w = 0.0;
            }
            buf[idx] = w;
            let next = idx + 1;
            self.all_idx[k] = if next == buf.len() { 0 } else { next };
            out = y;
        }
        out
    }
}

pub struct ColourStage {
    rate: f64,
    channels: usize,
    lofi_target: f64,
    lofi_mix: f64,
    amount_target: f64,
    amount: f64,
    pan_target: f64,
    pan_depth: f64,
    ramp: f64,
    lp_coef: f64,
    lp_state: [f64; 2],
    pan_phase: f64,
    pan_step: f64,
    gain_l: f64,
    gain_r: f64,
    reverb_l: Freeverb,
    reverb_r: Freeverb,
    reverb_running: bool,
    tail_energy: f64,
}

impl ColourStage {
    pub fn new() -> Self {
        Self {
            rate: 48_000.0,
            channels: 2,
            lofi_target: 0.0,
            lofi_mix: 0.0,
            amount_target: 0.0,
            amount: 0.0,
            pan_target: 0.0,
            pan_depth: 0.0,
            ramp: 1.0 / 2400.0,
            lp_coef: 0.0,
            lp_state: [0.0; 2],
            pan_phase: 0.0,
            pan_step: 0.0,
            gain_l: 1.0,
            gain_r: 1.0,
            reverb_l: Freeverb::new(0),
            reverb_r: Freeverb::new(23),
            reverb_running: false,
            tail_energy: 0.0,
        }
    }

    pub fn configure(&mut self, sample_rate: i32, channel_count: i32) {
        self.rate = sample_rate as f64;
        self.channels = channel_count.max(1) as usize;
        self.ramp = 1.0 / (self.rate * 0.05);
        self.lp_coef = 1.0 - (-2.0 * PI * 4200.0 / self.rate).exp();
        self.pan_step = 2.0 * PI / (8.0 * self.rate);
        self.reverb_l.configure(self.rate);
        self.reverb_r.configure(self.rate);
        self.reset();
    }

    pub fn reset(&mut self) {
        self.lp_state = [0.0; 2];
        self.reverb_l.clear();
        self.reverb_r.clear();
        self.reverb_running = false;
        self.tail_energy = 0.0;
        self.lofi_mix = self.lofi_target;
        self.amount = self.amount_target;
        self.pan_depth = self.pan_target;
    }

    pub fn set_targets(&mut self, reverb_amount: f32, lofi: bool, pan8d: bool) {
        self.amount_target = (reverb_amount as f64).clamp(0.0, 1.5);
        self.lofi_target = if lofi { 1.0 } else { 0.0 };
        self.pan_target = if pan8d && self.channels == 2 { 1.0 } else { 0.0 };
    }

    #[inline]
    pub fn is_idle(&self) -> bool {
        self.lofi_mix == 0.0
            && self.lofi_target == 0.0
            && self.amount == 0.0
            && self.amount_target == 0.0
            && self.pan_depth == 0.0
            && self.pan_target == 0.0
            && !self.reverb_running
    }

    pub fn process(&mut self, buf: &mut [f32], frames: usize) {
        if self.is_idle() {
            return;
        }
        let stereo = self.channels == 2;
        let max_frames = frames.min(buf.len() / self.channels);
        let mut i = 0usize;
        for f in 0..max_frames {
            self.lofi_mix = approach(self.lofi_mix, self.lofi_target, self.ramp);
            self.amount = approach(self.amount, self.amount_target, self.ramp);
            self.pan_depth = approach(self.pan_depth, self.pan_target, self.ramp);
            if (f & 31) == 0 {
                self.update_pan();
            }
            if self.amount > 0.0 {
                self.reverb_running = true;
            }

            let mut l = buf[i] as f64;
            let mut r = if stereo { buf[i + 1] as f64 } else { l };

            if self.lofi_mix > 0.0 {
                self.lp_state[0] += self.lp_coef * (l - self.lp_state[0]);
                self.lp_state[1] += self.lp_coef * (r - self.lp_state[1]);
                l += (self.lp_state[0] * 1.1 - l) * self.lofi_mix;
                r += (self.lp_state[1] * 1.1 - r) * self.lofi_mix;
            }

            if self.reverb_running {
                let input = (l + r) * 0.5 * 0.015;
                let wet_l = self.reverb_l.tick(input);
                let wet_r = if stereo {
                    self.reverb_r.tick(input)
                } else {
                    wet_l
                };
                let wet = 3.5 * self.amount;
                let dry = 1.0 - 0.12 * self.amount;
                l = l * dry + wet_l * wet;
                r = r * dry + wet_r * wet;
                if self.amount == 0.0 {
                    self.tail_energy = self.tail_energy * 0.999 + wet_l.abs() + wet_r.abs();
                    if self.tail_energy < 1e-7 {
                        self.reverb_running = false;
                        self.reverb_l.clear();
                        self.reverb_r.clear();
                    }
                } else {
                    self.tail_energy = 1.0;
                }
            }

            if stereo && self.pan_depth > 0.0 {
                l *= self.gain_l;
                r *= self.gain_r;
            }

            buf[i] = soft(l);
            if stereo {
                buf[i + 1] = soft(r);
            }
            i += self.channels;
        }
    }

    #[inline(always)]
    fn update_pan(&mut self) {
        self.pan_phase += self.pan_step * 32.0;
        if self.pan_phase > 2.0 * PI {
            self.pan_phase -= 2.0 * PI;
        }
        let angle = PI / 4.0 + self.pan_depth * (PI / 4.0) * self.pan_phase.sin();
        let sqrt2 = std::f64::consts::SQRT_2;
        self.gain_l = angle.cos() * sqrt2;
        self.gain_r = angle.sin() * sqrt2;
    }
}

#[inline(always)]
fn approach(v: f64, target: f64, ramp: f64) -> f64 {
    if v < target {
        (v + ramp).min(target)
    } else if v > target {
        (v - ramp).max(target)
    } else {
        v
    }
}

#[inline(always)]
fn soft(x: f64) -> f32 {
    let a = x.abs();
    if a <= 0.8 {
        return x as f32;
    }
    let y = 0.8 + 0.18 * ((a - 0.8) / 0.18).tanh();
    (if x < 0.0 { -y } else { y }) as f32
}
