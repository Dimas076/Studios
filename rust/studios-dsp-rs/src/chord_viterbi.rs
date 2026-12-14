//! Exact Rust port of `com.auvalys.engine.chord.ChordRecognizer` Viterbi DP decoder.

/// Runs Viterbi DP over `n` beats and `states` chord states.
/// - `em_flat`: length `n * states` (row-major: beat `i`, state `s` -> `em_flat[i * states + s]`)
/// - `priors_flat`: either length `states` (when `prior_indices` is empty) or `K * states` indexed by `prior_indices[i] * states + s`
/// - `prior_indices`: empty for constant prior, or length `n`
/// - `stays`: empty to use constant `default_stay`, or length `n`
pub fn viterbi_decode(
    n: usize,
    states: usize,
    no_state: i32,
    beta: f64,
    default_stay: f64,
    em_flat: &[f64],
    priors_flat: &[f64],
    prior_indices: &[i32],
    stays: &[f64],
) -> Vec<i32> {
    if n == 0 || states == 0 || em_flat.len() < n * states {
        return Vec::new();
    }
    let has_idx = prior_indices.len() >= n;
    let has_stays = stays.len() >= n;

    let prior_offset = |i: usize| -> usize {
        if has_idx {
            (prior_indices[i] as usize) * states
        } else {
            0
        }
    };

    let p0 = prior_offset(0);
    let mut prev = vec![0.0_f64; states];
    for s in 0..states {
        prev[s] = beta * em_flat[s] + priors_flat[p0 + s];
    }

    let mut back = vec![0_i32; n * states];
    let mut cur = vec![0.0_f64; states];

    for i in 1..n {
        let po = prior_offset(i);
        let keep = if has_stays { stays[i] } else { default_stay };
        let stay_l = keep.ln();
        let change_l = (1.0 - keep).ln();

        // Best and second-best previous state in O(states)
        let mut b1: isize = -1;
        let mut b2: isize = -1;
        for s in 0..states {
            let ps = prev[s];
            if b1 < 0 || ps > prev[b1 as usize] {
                b2 = b1;
                b1 = s as isize;
            } else if b2 < 0 || ps > prev[b2 as usize] {
                b2 = s as isize;
            }
        }
        let b1_u = b1 as usize;
        let b2_u = b2.max(0) as usize;
        let em_row = i * states;
        let back_row = i * states;

        for s in 0..states {
            let other = if b1_u != s { b1_u } else { b2_u };
            let stay_v = prev[s] + stay_l;
            let move_v = prev[other] + change_l + priors_flat[po + s];
            if stay_v >= move_v {
                cur[s] = stay_v + beta * em_flat[em_row + s];
                back[back_row + s] = s as i32;
            } else {
                cur[s] = move_v + beta * em_flat[em_row + s];
                back[back_row + s] = other as i32;
            }
        }
        std::mem::swap(&mut prev, &mut cur);
    }

    let mut path = vec![0_i32; n];
    let mut best_s = no_state;
    let mut best_v = f64::NEG_INFINITY;
    for (s, &v) in prev.iter().enumerate() {
        if v > best_v {
            best_v = v;
            best_s = s as i32;
        }
    }
    let mut s = best_s;
    for i in (0..n).rev() {
        path[i] = s;
        if s >= 0 && (s as usize) < states {
            s = back[i * states + (s as usize)];
        }
    }
    path
}
