const LOOKAHEAD_SECONDS: f64 = 0.005;
const HOLD_SECONDS: f64 = 0.025;
const RELEASE_SECONDS: f64 = 0.15;
const CEILING: f64 = 1.0;
const SETTLED: f64 = 1e-6;
const BOOST_ROOM_DB: f64 = 4.0;

pub struct PeakLimiter {
    pub latency_frames: usize,
    channels: usize,
    window: usize,
    hold_frames: usize,
    release_step: f64,
    delay: Vec<f64>,
    delay_pos: usize,
    min_gain: Vec<f64>,
    min_frame: Vec<i64>,
    min_head: usize,
    min_size: usize,
    held: Vec<f64>,
    held_pos: usize,
    held_sum: f64,
    held_ones: usize,
    envelope: f64,
    hold_left: usize,
    frame: i64,
}

impl PeakLimiter {
    pub fn new() -> Self {
        Self {
            latency_frames: 0,
            channels: 0,
            window: 0,
            hold_frames: 0,
            release_step: 0.0,
            delay: Vec::new(),
            delay_pos: 0,
            min_gain: Vec::new(),
            min_frame: Vec::new(),
            min_head: 0,
            min_size: 0,
            held: Vec::new(),
            held_pos: 0,
            held_sum: 0.0,
            held_ones: 0,
            envelope: 1.0,
            hold_left: 0,
            frame: 0,
        }
    }

    pub fn configure(&mut self, sample_rate: i32, channels: i32) {
        self.channels = channels.max(0) as usize;
        self.latency_frames = ((sample_rate as f64) * LOOKAHEAD_SECONDS).max(1.0) as usize;
        self.window = self.latency_frames + 1;
        self.hold_frames = ((sample_rate as f64) * HOLD_SECONDS).max(0.0) as usize;
        self.release_step = 1.0 - (-1.0 / (RELEASE_SECONDS * sample_rate as f64)).exp();
        self.delay = vec![0.0; self.latency_frames * self.channels];
        self.min_gain = vec![0.0; self.window];
        self.min_frame = vec![0; self.window];
        self.held = vec![1.0; self.window];
        self.reset();
    }

    pub fn reset(&mut self) {
        self.delay.fill(0.0);
        self.delay_pos = 0;
        self.min_head = 0;
        self.min_size = 0;
        self.held.fill(1.0);
        self.held_pos = 0;
        self.held_sum = self.window as f64;
        self.held_ones = self.window;
        self.envelope = 1.0;
        self.hold_left = 0;
        self.frame = 0;
    }

    #[inline]
    pub fn is_resting(&self) -> bool {
        self.envelope == 1.0 && self.held_ones == self.window
    }

    pub fn process(&mut self, buffer: &mut [f64], frames: usize) {
        if self.channels == 0 {
            return;
        }
        let max_frames = frames.min(buffer.len() / self.channels);
        if self.envelope == 1.0
            && self.held_ones == self.window
            && peak_of(buffer, max_frames * self.channels) <= CEILING
        {
            self.delay_only(buffer, max_frames);
            return;
        }

        let channels = self.channels;
        let delay_len = self.delay.len();
        let mut i = 0usize;
        for _ in 0..max_frames {
            let mut peak = 0.0_f64;
            for c in 0..channels {
                let a = buffer[i + c].abs();
                if a > peak {
                    peak = a;
                }
            }
            let needed = if peak > CEILING {
                CEILING / peak
            } else {
                1.0
            };
            if needed < 1.0 {
                self.hold_left = self.hold_frames;
            } else if self.hold_left > 0 {
                self.hold_left -= 1;
            }
            let recovered = self.envelope + (1.0 - self.envelope) * self.release_step;
            let resting = if self.hold_left > 0 {
                self.envelope
            } else if recovered > 1.0 - SETTLED {
                1.0
            } else {
                recovered
            };
            self.envelope = needed.min(resting);

            let lowest = self.lowest_in_window(self.envelope);
            let gain = self.smooth(lowest);
            for c in 0..channels {
                let d = self.delay_pos + c;
                let late = self.delay[d];
                self.delay[d] = buffer[i + c];
                buffer[i + c] = late * gain;
            }
            self.delay_pos += channels;
            if self.delay_pos == delay_len {
                self.delay_pos = 0;
            }
            i += channels;
            self.frame += 1;
        }
    }

    fn delay_only(&mut self, buffer: &mut [f64], frames: usize) {
        let channels = self.channels;
        let delay_len = self.delay.len();
        let mut i = 0usize;
        for _ in 0..frames {
            for c in 0..channels {
                let d = self.delay_pos + c;
                let late = self.delay[d];
                self.delay[d] = buffer[i];
                buffer[i] = late;
                i += 1;
            }
            self.delay_pos += channels;
            if self.delay_pos == delay_len {
                self.delay_pos = 0;
            }
        }
        self.frame += frames as i64;
        self.min_size = 0;
    }

    #[inline(always)]
    fn lowest_in_window(&mut self, value: f64) -> f64 {
        let window = self.window;
        let cutoff = self.frame - window as i64;
        while self.min_size > 0 && self.min_frame[self.min_head] <= cutoff {
            self.min_head += 1;
            if self.min_head == window {
                self.min_head = 0;
            }
            self.min_size -= 1;
        }
        while self.min_size > 0 {
            let mut back = self.min_head + self.min_size - 1;
            if back >= window {
                back -= window;
            }
            if self.min_gain[back] < value {
                break;
            }
            self.min_size -= 1;
        }
        let mut slot = self.min_head + self.min_size;
        if slot >= window {
            slot -= window;
        }
        self.min_gain[slot] = value;
        self.min_frame[slot] = self.frame;
        self.min_size += 1;
        self.min_gain[self.min_head]
    }

    #[inline(always)]
    fn smooth(&mut self, gain: f64) -> f64 {
        let oldest = self.held[self.held_pos];
        if oldest == 1.0 {
            self.held_ones -= 1;
        }
        if gain == 1.0 {
            self.held_ones += 1;
        }
        self.held_sum += gain - oldest;
        self.held[self.held_pos] = gain;
        self.held_pos += 1;
        if self.held_pos == self.window {
            self.held_pos = 0;
        }
        if self.held_ones == self.window {
            self.held_sum = self.window as f64;
            return 1.0;
        }
        self.held_sum / (self.window as f64)
    }

    pub fn boost_room_db(frequency: f64) -> f64 {
        BOOST_ROOM_DB + 3.0 * (frequency / 1000.0).log2().max(0.0)
    }
}

#[inline(always)]
fn peak_of(buffer: &[f64], count: usize) -> f64 {
    let mut peak = 0.0_f64;
    for &v in &buffer[..count] {
        let a = v.abs();
        if a > peak {
            peak = a;
        }
    }
    peak
}
