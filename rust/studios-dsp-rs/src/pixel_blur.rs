//! Unit 18: 3-pass sliding-window ARGB box blur for BackdropBlurTransformation & Gfx.blurInPlace.
//! Exact 32-bit integer arithmetic matching Kotlin bit-for-bit (0 pixel diff).

fn box_h_inplace(pixels: &mut [i32], width: usize, height: usize, radius: usize, row: &mut [i32]) {
    if radius == 0 || width == 0 || height == 0 {
        return;
    }
    let win = (radius * 2 + 1) as i32;
    let last = width - 1;
    let rad_i = radius as isize;
    for y in 0..height {
        let row_start = y * width;
        row[..width].copy_from_slice(&pixels[row_start..row_start + width]);
        let first = row[0] as u32;
        let mult = (radius + 1) as i32;
        let mut a = ((first >> 24) & 0xFF) as i32 * mult;
        let mut r = ((first >> 16) & 0xFF) as i32 * mult;
        let mut g = ((first >> 8) & 0xFF) as i32 * mult;
        let mut b = (first & 0xFF) as i32 * mult;
        for i in 1..=radius {
            let p = row[i.min(last)] as u32;
            a += ((p >> 24) & 0xFF) as i32;
            r += ((p >> 16) & 0xFF) as i32;
            g += ((p >> 8) & 0xFF) as i32;
            b += (p & 0xFF) as i32;
        }
        for x in 0..width {
            pixels[row_start + x] =
                ((a / win) << 24) | ((r / win) << 16) | ((g / win) << 8) | (b / win);
            let add_idx = (x + radius + 1).min(last);
            let sub_idx = ((x as isize) - rad_i).max(0) as usize;
            let add = row[add_idx] as u32;
            let sub = row[sub_idx] as u32;
            a += ((add >> 24) & 0xFF) as i32 - ((sub >> 24) & 0xFF) as i32;
            r += ((add >> 16) & 0xFF) as i32 - ((sub >> 16) & 0xFF) as i32;
            g += ((add >> 8) & 0xFF) as i32 - ((sub >> 8) & 0xFF) as i32;
            b += (add & 0xFF) as i32 - (sub & 0xFF) as i32;
        }
    }
}

fn box_v_inplace(pixels: &mut [i32], width: usize, height: usize, radius: usize, col: &mut [i32]) {
    if radius == 0 || width == 0 || height == 0 {
        return;
    }
    let win = (radius * 2 + 1) as i32;
    let last = height - 1;
    let rad_i = radius as isize;
    for x in 0..width {
        for y in 0..height {
            col[y] = pixels[y * width + x];
        }
        let first = col[0] as u32;
        let mult = (radius + 1) as i32;
        let mut a = ((first >> 24) & 0xFF) as i32 * mult;
        let mut r = ((first >> 16) & 0xFF) as i32 * mult;
        let mut g = ((first >> 8) & 0xFF) as i32 * mult;
        let mut b = (first & 0xFF) as i32 * mult;
        for i in 1..=radius {
            let p = col[i.min(last)] as u32;
            a += ((p >> 24) & 0xFF) as i32;
            r += ((p >> 16) & 0xFF) as i32;
            g += ((p >> 8) & 0xFF) as i32;
            b += (p & 0xFF) as i32;
        }
        for y in 0..height {
            pixels[y * width + x] =
                ((a / win) << 24) | ((r / win) << 16) | ((g / win) << 8) | (b / win);
            let add_idx = (y + radius + 1).min(last);
            let sub_idx = ((y as isize) - rad_i).max(0) as usize;
            let add = col[add_idx] as u32;
            let sub = col[sub_idx] as u32;
            a += ((add >> 24) & 0xFF) as i32 - ((sub >> 24) & 0xFF) as i32;
            r += ((add >> 16) & 0xFF) as i32 - ((sub >> 16) & 0xFF) as i32;
            g += ((add >> 8) & 0xFF) as i32 - ((sub >> 8) & 0xFF) as i32;
            b += (add & 0xFF) as i32 - (sub & 0xFF) as i32;
        }
    }
}

/// 3-pass sliding-window box blur.
/// `clamp_radius = true` matches `BackdropBlurTransformation.boxBlurPixels`.
/// `clamp_radius = false` matches `Gfx.blurInPlace`.
pub fn box_blur_pixels(
    pixels: &mut [i32],
    width: usize,
    height: usize,
    radius: usize,
    clamp_radius: bool,
) {
    if radius == 0 || width == 0 || height == 0 || pixels.len() < width * height {
        return;
    }
    if clamp_radius && (width <= 1 || height <= 1) {
        return;
    }
    let max_dim = width.max(height);
    let mut scratch = vec![0i32; max_dim];
    let r_base = if clamp_radius {
        radius.min(max_dim - 1)
    } else {
        radius
    };
    let rx = if clamp_radius { r_base.min(width - 1) } else { r_base };
    let ry = if clamp_radius { r_base.min(height - 1) } else { r_base };
    for _ in 0..3 {
        if width > 1 || !clamp_radius {
            box_h_inplace(pixels, width, height, rx, &mut scratch);
        }
        if height > 1 || !clamp_radius {
            box_v_inplace(pixels, width, height, ry, &mut scratch);
        }
    }
}
