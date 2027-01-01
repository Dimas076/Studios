mod beat_tracker;
mod chord_dsp;
mod chord_viterbi;
mod colour_stage;
mod dsd_crc;
mod eight_d;
mod loudness_dsp;
mod main_loudness;
mod main_spatial;
mod mix_waveform;
mod mochy_eq;
mod peak_limiter;
mod reverb_dsp;
mod spatial_dsp;
mod svf_eq;
mod audio_aligner;
mod enhance_filter;
mod pixel_blur;
mod poster_grade;
mod embedded_lyrics;
mod mp4_sidx;
mod sha256_hash;
mod transition_filter;
mod webm_tagger;
mod live_spectrum;
mod karaoke_dsp;

use beat_tracker::track_beats;
use karaoke_dsp::{KaraokeCut, sep_prepare_input, sep_shares_from_output, vocal_mask_to_stems};
use chord_dsp::{FeatureExtractor, FloatFft};
use colour_stage::ColourStage;
use eight_d::process_eight_d;
use chord_viterbi::viterbi_decode;
use dsd_crc::dst_frame_crc;
use jni::objects::{JByteArray, JByteBuffer, JClass, JDoubleArray, JFloatArray, JIntArray, JObject, JShortArray, JString};
use live_spectrum::LiveSpectrumAnalyzer;
use jni::sys::{
    jboolean, jbyteArray, jdouble, jdoubleArray, jfloat, jfloatArray, jint, jintArray, jlong, jobjectArray, jstring, JNI_FALSE,
    JNI_TRUE,
};
use main_loudness::process_main_loudness;
use main_spatial::process_main_spatial;
use mix_waveform::accumulate_mix_waveform;
use svf_eq::process_svf_eq_block;
use transition_filter::{process_transition_echo, process_transition_filter_block};
use jni::JNIEnv;
use loudness_dsp::process_loudness;
use mochy_eq::process_parametric_eq;
use peak_limiter::PeakLimiter;
use reverb_dsp::ReverbRoom;
use audio_aligner::{compute_energy_envelope, cross_correlate};
use enhance_filter::{denoise_lee, upscale_cubic};
use pixel_blur::box_blur_pixels;
use poster_grade::apply_grade_map_rows;
use embedded_lyrics::extract_embedded_lyrics;
use mp4_sidx::ensure_sidx;
use sha256_hash::sha256_hex;
use spatial_dsp::SpatialEngine;
use webm_tagger::tag_webm;

// ============================================================================
// Unit 1: ColourStage (com.auvalys.music.feature.sound.dsp.ColourStage)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_colourStageCreate(
    _env: JNIEnv,
    _class: JClass,
) -> jlong {
    Box::into_raw(Box::new(ColourStage::new())) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_colourStageDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        unsafe {
            drop(Box::from_raw(handle as *mut ColourStage));
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_colourStageConfigure(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    sample_rate: jint,
    channels: jint,
) {
    if handle != 0 {
        let stage = unsafe { &mut *(handle as *mut ColourStage) };
        stage.configure(sample_rate, channels);
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_colourStageReset(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        let stage = unsafe { &mut *(handle as *mut ColourStage) };
        stage.reset();
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_colourStageSetTargets(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    reverb_amount: jfloat,
    lofi: jboolean,
    pan8d: jboolean,
) {
    if handle != 0 {
        let stage = unsafe { &mut *(handle as *mut ColourStage) };
        stage.set_targets(reverb_amount, lofi != JNI_FALSE, pan8d != JNI_FALSE);
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_colourStageIsIdle(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jboolean {
    if handle == 0 {
        return JNI_TRUE;
    }
    let stage = unsafe { &*(handle as *const ColourStage) };
    if stage.is_idle() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_colourStageProcess(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    buf: JFloatArray,
    frames: jint,
) {
    if handle == 0 || frames <= 0 {
        return;
    }
    let stage = unsafe { &mut *(handle as *mut ColourStage) };
    if stage.is_idle() {
        return;
    }
    let Ok(len) = env.get_array_length(&buf) else {
        return;
    };
    let len = len as usize;
    if len == 0 {
        return;
    }
    let mut data = vec![0.0_f32; len];
    if env.get_float_array_region(&buf, 0, &mut data).is_err() {
        return;
    }
    stage.process(&mut data, frames as usize);
    let _ = env.set_float_array_region(&buf, 0, &data);
}

// ============================================================================
// Unit 2: PeakLimiter (com.music.bitchord.playback.mochy.PeakLimiter)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_peakLimiterCreate(
    _env: JNIEnv,
    _class: JClass,
) -> jlong {
    Box::into_raw(Box::new(PeakLimiter::new())) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_peakLimiterDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        unsafe {
            drop(Box::from_raw(handle as *mut PeakLimiter));
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_peakLimiterConfigure(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    sample_rate: jint,
    channels: jint,
) -> jint {
    if handle == 0 {
        return 0;
    }
    let limiter = unsafe { &mut *(handle as *mut PeakLimiter) };
    limiter.configure(sample_rate, channels);
    limiter.latency_frames as jint
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_peakLimiterReset(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        let limiter = unsafe { &mut *(handle as *mut PeakLimiter) };
        limiter.reset();
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_peakLimiterIsResting(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jboolean {
    if handle == 0 {
        return JNI_TRUE;
    }
    let limiter = unsafe { &*(handle as *const PeakLimiter) };
    if limiter.is_resting() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_peakLimiterProcess(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    buf: JDoubleArray,
    frames: jint,
) {
    if handle == 0 || frames <= 0 {
        return;
    }
    let limiter = unsafe { &mut *(handle as *mut PeakLimiter) };
    let Ok(len) = env.get_array_length(&buf) else {
        return;
    };
    let len = len as usize;
    if len == 0 {
        return;
    }
    let mut data = vec![0.0_f64; len];
    if env.get_double_array_region(&buf, 0, &mut data).is_err() {
        return;
    }
    limiter.process(&mut data, frames as usize);
    let _ = env.set_double_array_region(&buf, 0, &data);
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_peakLimiterBoostRoomDb(
    _env: JNIEnv,
    _class: JClass,
    frequency: jdouble,
) -> jdouble {
    PeakLimiter::boost_room_db(frequency)
}

// ============================================================================
// Unit 3: BeatTracker (com.auvalys.engine.chord.BeatTracker)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_beatTrackerTrack(
    env: JNIEnv,
    _class: JClass,
    onset: JFloatArray,
    rate: jdouble,
    start: jdouble,
    seconds: jdouble,
) -> jdoubleArray {
    let Ok(len) = env.get_array_length(&onset) else {
        return std::ptr::null_mut();
    };
    let mut onset_vec = vec![0.0_f32; len as usize];
    if len > 0 && env.get_float_array_region(&onset, 0, &mut onset_vec).is_err() {
        return std::ptr::null_mut();
    }
    let res = track_beats(&onset_vec, rate, start, seconds);
    let mut packed = Vec::with_capacity(2 + res.times.len());
    packed.push(res.bpm);
    packed.push(if res.confident { 1.0 } else { 0.0 });
    packed.extend_from_slice(&res.times);

    let Ok(out) = env.new_double_array(packed.len() as i32) else {
        return std::ptr::null_mut();
    };
    if env.set_double_array_region(&out, 0, &packed).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

// ============================================================================
// Unit 4: ChordDsp / FeatureExtractor (com.auvalys.engine.chord)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_fftPower(
    env: JNIEnv,
    _class: JClass,
    size: jint,
    frame: JFloatArray,
    power: JFloatArray,
) -> jboolean {
    let n = size as usize;
    if n < 8 || (n & (n - 1)) != 0 {
        return JNI_FALSE;
    }
    let mut frame_vec = vec![0.0_f32; n];
    if env.get_float_array_region(&frame, 0, &mut frame_vec).is_err() {
        return JNI_FALSE;
    }
    let mut fft = FloatFft::new(n);
    let mut power_vec = vec![0.0_f32; fft.bins];
    fft.power(&frame_vec, &mut power_vec);
    if env.set_float_array_region(&power, 0, &power_vec).is_err() {
        return JNI_FALSE;
    }
    JNI_TRUE
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_featureExtractorCreate(
    _env: JNIEnv,
    _class: JClass,
    input_rate: jint,
) -> jlong {
    if input_rate <= 0 {
        return 0;
    }
    Box::into_raw(Box::new(FeatureExtractor::new(input_rate))) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_featureExtractorDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        unsafe {
            drop(Box::from_raw(handle as *mut FeatureExtractor));
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_featureExtractorPush(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    mono: JFloatArray,
    count: jint,
) {
    if handle == 0 || count <= 0 {
        return;
    }
    let ext = unsafe { &mut *(handle as *mut FeatureExtractor) };
    let Ok(len) = env.get_array_length(&mono) else {
        return;
    };
    let take = (count as usize).min(len as usize);
    if take == 0 {
        return;
    }
    let mut buf = vec![0.0_f32; take];
    if env.get_float_array_region(&mono, 0, &mut buf).is_err() {
        return;
    }
    ext.push(&buf);
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_featureExtractorSeconds(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jdouble {
    if handle == 0 {
        return 0.0;
    }
    let ext = unsafe { &*(handle as *const FeatureExtractor) };
    ext.seconds()
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_featureExtractorFinish(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jobjectArray {
    if handle == 0 {
        return std::ptr::null_mut();
    }
    let ext = unsafe { Box::from_raw(handle as *mut FeatureExtractor) };
    let out = ext.finish();

    let Ok(obj_cls) = env.find_class("java/lang/Object") else {
        return std::ptr::null_mut();
    };
    let Ok(arr) = env.new_object_array(5, obj_cls, JObject::null()) else {
        return std::ptr::null_mut();
    };

    fn make_float<'a>(env: &JNIEnv<'a>, src: &[f32]) -> Option<JObject<'a>> {
        let ja = env.new_float_array(src.len() as i32).ok()?;
        if !src.is_empty() {
            env.set_float_array_region(&ja, 0, src).ok()?;
        }
        Some(JObject::from(ja))
    }

    let Some(j_onset) = make_float(&env, &out.onset) else {
        return std::ptr::null_mut();
    };
    let Some(j_treble) = make_float(&env, &out.treble) else {
        return std::ptr::null_mut();
    };
    let Some(j_bass) = make_float(&env, &out.bass) else {
        return std::ptr::null_mut();
    };
    let Some(j_energy) = make_float(&env, &out.energy) else {
        return std::ptr::null_mut();
    };

    let meta = [
        out.onset_rate,
        out.onset_start,
        out.frame_rate,
        out.frame_start,
        out.tuning,
        out.seconds,
    ];
    let Ok(j_meta) = env.new_double_array(meta.len() as i32) else {
        return std::ptr::null_mut();
    };
    if env.set_double_array_region(&j_meta, 0, &meta).is_err() {
        return std::ptr::null_mut();
    }

    let _ = env.set_object_array_element(&arr, 0, j_onset);
    let _ = env.set_object_array_element(&arr, 1, j_treble);
    let _ = env.set_object_array_element(&arr, 2, j_bass);
    let _ = env.set_object_array_element(&arr, 3, j_energy);
    let _ = env.set_object_array_element(&arr, 4, JObject::from(j_meta));

    arr.into_raw()
}

// ============================================================================
// Unit 5 (Wave 2): MochyParametricEqProcessor
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_mochyEqProcess(
    env: JNIEnv,
    _class: JClass,
    pcm: JShortArray,
    count: jint,
    channels: jint,
    band_count: jint,
    preamp_linear: jdouble,
    coeffs: JDoubleArray,
    z1: JDoubleArray,
    z2: JDoubleArray,
) -> jboolean {
    if count <= 0 || channels <= 0 || band_count <= 0 {
        return JNI_FALSE;
    }
    let cnt = count as usize;
    let ch = channels as usize;
    let bands = band_count as usize;
    let coeff_len = bands * 5;
    let state_len = bands * ch;

    let mut pcm_vec = vec![0_i16; cnt];
    let mut coeff_vec = vec![0.0_f64; coeff_len];
    let mut z1_vec = vec![0.0_f64; state_len];
    let mut z2_vec = vec![0.0_f64; state_len];

    if env.get_short_array_region(&pcm, 0, &mut pcm_vec).is_err()
        || env.get_double_array_region(&coeffs, 0, &mut coeff_vec).is_err()
        || env.get_double_array_region(&z1, 0, &mut z1_vec).is_err()
        || env.get_double_array_region(&z2, 0, &mut z2_vec).is_err()
    {
        return JNI_FALSE;
    }

    process_parametric_eq(
        &mut pcm_vec,
        cnt,
        ch,
        bands,
        preamp_linear,
        &coeff_vec,
        &mut z1_vec,
        &mut z2_vec,
    );

    if env.set_short_array_region(&pcm, 0, &pcm_vec).is_err()
        || env.set_double_array_region(&z1, 0, &z1_vec).is_err()
        || env.set_double_array_region(&z2, 0, &z2_vec).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 6 (Wave 2): EightDAudioProcessor
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_eightDProcess(
    env: JNIEnv,
    _class: JClass,
    pcm: JShortArray,
    frame_count: jint,
    sample_rate: jint,
    target_enabled: jfloat,
    target_depth: jfloat,
    speed_hz: jdouble,
    state: JDoubleArray,
) -> jboolean {
    if frame_count <= 0 || sample_rate <= 0 {
        return JNI_FALSE;
    }
    let frames = frame_count as usize;
    let mut pcm_vec = vec![0_i16; frames * 2];
    let mut st = [0.0_f64; 3];
    if env.get_short_array_region(&pcm, 0, &mut pcm_vec).is_err()
        || env.get_double_array_region(&state, 0, &mut st).is_err()
    {
        return JNI_FALSE;
    }

    process_eight_d(
        &mut pcm_vec,
        frames,
        sample_rate,
        target_enabled,
        target_depth,
        speed_hz,
        &mut st,
    );

    if env.set_short_array_region(&pcm, 0, &pcm_vec).is_err()
        || env.set_double_array_region(&state, 0, &st).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 7 (Wave 2): LoudnessAudioProcessor
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_loudnessProcess(
    env: JNIEnv,
    _class: JClass,
    pcm: JShortArray,
    frames: jint,
    channels: jint,
    sample_rate: jint,
    enabled: jboolean,
    boost_db: jfloat,
    compression: jfloat,
    target_norm_gain: jfloat,
    attack: jfloat,
    release: jfloat,
    limiter_release: jfloat,
    state: JFloatArray,
) -> jfloat {
    if frames <= 0 || channels <= 0 || sample_rate <= 0 {
        return 0.0;
    }
    let f = frames as usize;
    let ch = channels as usize;
    let mut pcm_vec = vec![0_i16; f * ch];
    let mut st = [0.0_f32; 5];
    if env.get_short_array_region(&pcm, 0, &mut pcm_vec).is_err()
        || env.get_float_array_region(&state, 0, &mut st).is_err()
    {
        return 0.0;
    }

    let reduction_db = process_loudness(
        &mut pcm_vec,
        f,
        ch,
        sample_rate,
        enabled != JNI_FALSE,
        boost_db,
        compression,
        target_norm_gain,
        attack,
        release,
        limiter_release,
        &mut st,
    );

    let _ = env.set_short_array_region(&pcm, 0, &pcm_vec);
    let _ = env.set_float_array_region(&state, 0, &st);
    reduction_db
}

// ============================================================================
// Unit 8 (Wave 2): ReverbAudioProcessor (Jezar's Freeverb)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_reverbCreate(
    _env: JNIEnv,
    _class: JClass,
) -> jlong {
    Box::into_raw(Box::new(ReverbRoom::new())) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_reverbDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        unsafe {
            drop(Box::from_raw(handle as *mut ReverbRoom));
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_reverbConfigure(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    sample_rate: jint,
    channels: jint,
) {
    if handle != 0 && sample_rate > 0 && channels > 0 {
        let room = unsafe { &mut *(handle as *mut ReverbRoom) };
        room.configure(sample_rate, channels as usize);
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_reverbClear(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        let room = unsafe { &mut *(handle as *mut ReverbRoom) };
        room.clear();
    }
}

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_reverbProcess(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    pcm: JShortArray,
    frames: jint,
    channels: jint,
    enabled: jboolean,
    mix: jfloat,
    room_size: jfloat,
    damping: jfloat,
    wet: jfloat,
    dry: jfloat,
    width: jfloat,
    pre_delay_ms: jfloat,
    low_cut_hz: jfloat,
    gains: JFloatArray,
) -> jboolean {
    if handle == 0 || frames <= 0 || channels <= 0 {
        return JNI_FALSE;
    }
    let room = unsafe { &mut *(handle as *mut ReverbRoom) };
    let cnt = (frames as usize) * (channels as usize);
    let mut pcm_vec = vec![0_i16; cnt];
    let mut g = [0.0_f32; 5];
    if env.get_short_array_region(&pcm, 0, &mut pcm_vec).is_err()
        || env.get_float_array_region(&gains, 0, &mut g).is_err()
    {
        return JNI_FALSE;
    }

    room.process(
        &mut pcm_vec,
        frames as usize,
        enabled != JNI_FALSE,
        mix,
        room_size,
        damping,
        wet,
        dry,
        width,
        pre_delay_ms,
        low_cut_hz,
        &mut g,
    );

    if env.set_short_array_region(&pcm, 0, &pcm_vec).is_err()
        || env.set_float_array_region(&gains, 0, &g).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 9 (Wave 2): MochySpatialAudioProcessor (BS2B Crossfeed + Spherical Head)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_spatialCreate(
    _env: JNIEnv,
    _class: JClass,
) -> jlong {
    Box::into_raw(Box::new(SpatialEngine::new())) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_spatialDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        unsafe {
            drop(Box::from_raw(handle as *mut SpatialEngine));
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_spatialConfigure(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    sample_rate: jint,
    in_channels: jint,
    surround: jboolean,
) {
    if handle != 0 && sample_rate > 0 && in_channels > 0 {
        let eng = unsafe { &mut *(handle as *mut SpatialEngine) };
        eng.configure(sample_rate, in_channels as usize, surround != JNI_FALSE);
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_spatialClear(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        let eng = unsafe { &mut *(handle as *mut SpatialEngine) };
        eng.clear();
    }
}

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_spatialProcessStereo(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    pcm: JShortArray,
    frames: jint,
    mode: jint,
    cutoff_hz: jfloat,
    feed_db: jfloat,
    speaker_angle: jfloat,
    target: jfloat,
    mono_target: jfloat,
    state: JFloatArray,
) -> jboolean {
    if handle == 0 || frames <= 0 {
        return JNI_FALSE;
    }
    let eng = unsafe { &mut *(handle as *mut SpatialEngine) };
    let cnt = (frames as usize) * 2;
    let mut pcm_vec = vec![0_i16; cnt];
    let mut st = [0.0_f32; 2];
    if env.get_short_array_region(&pcm, 0, &mut pcm_vec).is_err()
        || env.get_float_array_region(&state, 0, &mut st).is_err()
    {
        return JNI_FALSE;
    }

    eng.process_stereo(
        &mut pcm_vec,
        frames as usize,
        mode,
        cutoff_hz,
        feed_db,
        speaker_angle,
        target,
        mono_target,
        &mut st,
    );

    if env.set_short_array_region(&pcm, 0, &pcm_vec).is_err()
        || env.set_float_array_region(&state, 0, &st).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_spatialProcessSurround(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    in_pcm: JShortArray,
    out_pcm: JShortArray,
    frames: jint,
    in_channels: jint,
    mono: jboolean,
) -> jboolean {
    if handle == 0 || frames <= 0 || in_channels < 3 {
        return JNI_FALSE;
    }
    let eng = unsafe { &mut *(handle as *mut SpatialEngine) };
    let f = frames as usize;
    let ch = in_channels as usize;
    let mut in_vec = vec![0_i16; f * ch];
    let mut out_vec = vec![0_i16; f * 2];
    if env.get_short_array_region(&in_pcm, 0, &mut in_vec).is_err() {
        return JNI_FALSE;
    }
    eng.process_surround(&in_vec, &mut out_vec, f, mono != JNI_FALSE);
    if env.set_short_array_region(&out_pcm, 0, &out_vec).is_err() {
        return JNI_FALSE;
    }
    JNI_TRUE
}


// ============================================================================
// Unit 10 (Wave 3): Main EqualizerProcessor (10-band Trapezoidal SVF Float32)
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_svfEqProcessBlock(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
    frame_offset: jint,
    sub_block: jint,
    channels: jint,
    slots: jint,
    active_slots: JIntArray,
    active_count: jint,
    coeff_a1: JFloatArray,
    coeff_a2: JFloatArray,
    coeff_a3: JFloatArray,
    mix_input: JFloatArray,
    mix_band: JFloatArray,
    mix_low: JFloatArray,
    channel_gain: JFloatArray,
    state: JFloatArray,
) -> jboolean {
    if sub_block <= 0 || channels <= 0 || slots <= 0 || active_count < 0 || frame_offset < 0 {
        return JNI_FALSE;
    }
    let fo = frame_offset as usize;
    let sb = sub_block as usize;
    let ch = channels as usize;
    let sl = slots as usize;
    let ac = active_count as usize;
    let start_sample = (fo * ch) as i32;
    let slice_len = sb * ch;

    let mut smp = vec![0.0_f32; slice_len];
    let mut act = vec![0_i32; ac];
    let mut a1 = vec![0.0_f32; sl];
    let mut a2 = vec![0.0_f32; sl];
    let mut a3 = vec![0.0_f32; sl];
    let mut mi = vec![0.0_f32; sl];
    let mut mb = vec![0.0_f32; sl];
    let mut ml = vec![0.0_f32; sl];
    let mut cg = vec![0.0_f32; ch];
    let mut st = vec![0.0_f32; ch * sl * 2];

    if env.get_float_array_region(&samples, start_sample, &mut smp).is_err()
        || (ac > 0 && env.get_int_array_region(&active_slots, 0, &mut act).is_err())
        || env.get_float_array_region(&coeff_a1, 0, &mut a1).is_err()
        || env.get_float_array_region(&coeff_a2, 0, &mut a2).is_err()
        || env.get_float_array_region(&coeff_a3, 0, &mut a3).is_err()
        || env.get_float_array_region(&mix_input, 0, &mut mi).is_err()
        || env.get_float_array_region(&mix_band, 0, &mut mb).is_err()
        || env.get_float_array_region(&mix_low, 0, &mut ml).is_err()
        || env.get_float_array_region(&channel_gain, 0, &mut cg).is_err()
        || env.get_float_array_region(&state, 0, &mut st).is_err()
    {
        return JNI_FALSE;
    }

    process_svf_eq_block(
        &mut smp, 0, sb, ch, sl, &act, ac, &a1, &a2, &a3, &mi, &mb, &ml, &cg, &mut st,
    );

    if env.set_float_array_region(&samples, start_sample, &smp).is_err()
        || env.set_float_array_region(&state, 0, &st).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 11 (Wave 3): Main LoudnessProcessor (Float32 Norm + Trim + Limiter)
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_mainLoudnessProcess(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
    frames: jint,
    channels: jint,
    target_gain: jfloat,
    target_trim: jfloat,
    glide_coef: jfloat,
    release_coef: jfloat,
    state: JFloatArray,
) -> jboolean {
    if frames <= 0 || channels <= 0 {
        return JNI_FALSE;
    }
    let f = frames as usize;
    let ch = channels as usize;
    let mut smp = vec![0.0_f32; f * ch];
    let mut st = [0.0_f32; 3];
    if env.get_float_array_region(&samples, 0, &mut smp).is_err()
        || env.get_float_array_region(&state, 0, &mut st).is_err()
    {
        return JNI_FALSE;
    }
    process_main_loudness(
        &mut smp,
        f,
        ch,
        target_gain,
        target_trim,
        glide_coef,
        release_coef,
        &mut st,
    );
    if env.set_float_array_region(&samples, 0, &smp).is_err()
        || env.set_float_array_region(&state, 0, &st).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 12 (Wave 3): Main SpatialAudioProcessor (Float32 M/S + Crossfeed)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_mainSpatialProcess(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
    frames: jint,
    delay_left: JFloatArray,
    delay_right: JFloatArray,
    state: JFloatArray,
) -> jboolean {
    if frames <= 0 {
        return JNI_FALSE;
    }
    let f = frames as usize;
    let Ok(d_len) = env.get_array_length(&delay_left) else {
        return JNI_FALSE;
    };
    if d_len <= 0 {
        return JNI_FALSE;
    }
    let mut smp = vec![0.0_f32; f * 2];
    let mut dl = vec![0.0_f32; d_len as usize];
    let mut dr = vec![0.0_f32; d_len as usize];
    let mut st = [0.0_f32; 3];
    if env.get_float_array_region(&samples, 0, &mut smp).is_err()
        || env.get_float_array_region(&delay_left, 0, &mut dl).is_err()
        || env.get_float_array_region(&delay_right, 0, &mut dr).is_err()
        || env.get_float_array_region(&state, 0, &mut st).is_err()
    {
        return JNI_FALSE;
    }
    process_main_spatial(&mut smp, f, &mut dl, &mut dr, &mut st);
    if env.set_float_array_region(&samples, 0, &smp).is_err()
        || env.set_float_array_region(&delay_left, 0, &dl).is_err()
        || env.set_float_array_region(&delay_right, 0, &dr).is_err()
        || env.set_float_array_region(&state, 0, &st).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 13 (Wave 3): TransitionFilterProcessor (Automix Butterworth SVF + Echo)
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_transitionFilterBlock(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
    frame_offset: jint,
    sub_block: jint,
    channels: jint,
    low_on: jboolean,
    high_on: jboolean,
    low_a1: JFloatArray,
    low_a2: JFloatArray,
    low_a3: JFloatArray,
    high_a1: JFloatArray,
    high_a2: JFloatArray,
    high_a3: JFloatArray,
    high_k: JFloatArray,
    low_state: JFloatArray,
    high_state: JFloatArray,
) -> jboolean {
    if sub_block <= 0 || channels <= 0 || frame_offset < 0 {
        return JNI_FALSE;
    }
    let fo = frame_offset as usize;
    let sb = sub_block as usize;
    let ch = channels as usize;
    let start_sample = (fo * ch) as i32;
    let mut smp = vec![0.0_f32; sb * ch];
    let mut la1 = [0.0_f32; 2];
    let mut la2 = [0.0_f32; 2];
    let mut la3 = [0.0_f32; 2];
    let mut ha1 = [0.0_f32; 2];
    let mut ha2 = [0.0_f32; 2];
    let mut ha3 = [0.0_f32; 2];
    let mut hk = [0.0_f32; 2];
    let mut ls = vec![0.0_f32; ch * 4];
    let mut hs = vec![0.0_f32; ch * 4];

    if env.get_float_array_region(&samples, start_sample, &mut smp).is_err()
        || env.get_float_array_region(&low_a1, 0, &mut la1).is_err()
        || env.get_float_array_region(&low_a2, 0, &mut la2).is_err()
        || env.get_float_array_region(&low_a3, 0, &mut la3).is_err()
        || env.get_float_array_region(&high_a1, 0, &mut ha1).is_err()
        || env.get_float_array_region(&high_a2, 0, &mut ha2).is_err()
        || env.get_float_array_region(&high_a3, 0, &mut ha3).is_err()
        || env.get_float_array_region(&high_k, 0, &mut hk).is_err()
        || env.get_float_array_region(&low_state, 0, &mut ls).is_err()
        || env.get_float_array_region(&high_state, 0, &mut hs).is_err()
    {
        return JNI_FALSE;
    }

    process_transition_filter_block(
        &mut smp,
        0,
        sb,
        ch,
        low_on != JNI_FALSE,
        high_on != JNI_FALSE,
        &la1,
        &la2,
        &la3,
        &ha1,
        &ha2,
        &ha3,
        &hk,
        &mut ls,
        &mut hs,
    );

    if env.set_float_array_region(&samples, start_sample, &smp).is_err()
        || env.set_float_array_region(&low_state, 0, &ls).is_err()
        || env.set_float_array_region(&high_state, 0, &hs).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_transitionEchoProcess(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
    frame_count: jint,
    channels: jint,
    delay: jint,
    ring: JFloatArray,
    echo_low: JFloatArray,
    echo_high: JFloatArray,
    low_coeff: jfloat,
    high_coeff: jfloat,
    send: jfloat,
    target_send: jfloat,
    dry: jfloat,
    target_dry: jfloat,
    position: jint,
) -> jint {
    if frame_count <= 0 || channels <= 0 || delay <= 0 || position < 0 {
        return -1;
    }
    let fc = frame_count as usize;
    let ch = channels as usize;
    let dl = delay as usize;
    let mut smp = vec![0.0_f32; fc * ch];
    let mut rg = vec![0.0_f32; dl * ch];
    let mut el = vec![0.0_f32; ch];
    let mut eh = vec![0.0_f32; ch];
    if env.get_float_array_region(&samples, 0, &mut smp).is_err()
        || env.get_float_array_region(&ring, 0, &mut rg).is_err()
        || env.get_float_array_region(&echo_low, 0, &mut el).is_err()
        || env.get_float_array_region(&echo_high, 0, &mut eh).is_err()
    {
        return -1;
    }
    let next_pos = process_transition_echo(
        &mut smp,
        fc,
        ch,
        dl,
        &mut rg,
        &mut el,
        &mut eh,
        low_coeff,
        high_coeff,
        send,
        target_send,
        dry,
        target_dry,
        position as usize,
    );
    if env.set_float_array_region(&samples, 0, &smp).is_err()
        || env.set_float_array_region(&ring, 0, &rg).is_err()
        || env.set_float_array_region(&echo_low, 0, &el).is_err()
        || env.set_float_array_region(&echo_high, 0, &eh).is_err()
    {
        return -1;
    }
    next_pos as jint
}

// ============================================================================
// Unit 14 (Wave 3): MixWaveform (3-Band 12dB/oct Crossover Peak Envelope)
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_mixWaveformAccumulate(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
    low_a: jfloat,
    high_a: jfloat,
    first_bin: jdouble,
    bin_step: jdouble,
    low: JFloatArray,
    mid: JFloatArray,
    high: JFloatArray,
    filter_state: JFloatArray,
) -> jboolean {
    let Ok(s_len) = env.get_array_length(&samples) else {
        return JNI_FALSE;
    };
    let Ok(b_len) = env.get_array_length(&low) else {
        return JNI_FALSE;
    };
    if s_len <= 0 || b_len <= 0 {
        return JNI_FALSE;
    }
    let mut smp = vec![0.0_f32; s_len as usize];
    let mut lo = vec![0.0_f32; b_len as usize];
    let mut mi = vec![0.0_f32; b_len as usize];
    let mut hi = vec![0.0_f32; b_len as usize];
    let mut st = [0.0_f32; 4];
    if env.get_float_array_region(&samples, 0, &mut smp).is_err()
        || env.get_float_array_region(&low, 0, &mut lo).is_err()
        || env.get_float_array_region(&mid, 0, &mut mi).is_err()
        || env.get_float_array_region(&high, 0, &mut hi).is_err()
        || env.get_float_array_region(&filter_state, 0, &mut st).is_err()
    {
        return JNI_FALSE;
    }
    accumulate_mix_waveform(
        &smp, low_a, high_a, first_bin, bin_step, &mut lo, &mut mi, &mut hi, &mut st,
    );
    if env.set_float_array_region(&low, 0, &lo).is_err()
        || env.set_float_array_region(&mid, 0, &mi).is_err()
        || env.set_float_array_region(&high, 0, &hi).is_err()
        || env.set_float_array_region(&filter_state, 0, &st).is_err()
    {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 15 (Wave 3): ChordRecognizer Viterbi DP Decoder
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_chordViterbiDecode(
    env: JNIEnv,
    _class: JClass,
    n: jint,
    states: jint,
    no_state: jint,
    beta: jdouble,
    default_stay: jdouble,
    em_flat: JDoubleArray,
    priors_flat: JDoubleArray,
    prior_indices: JIntArray,
    stays: JDoubleArray,
) -> jintArray {
    if n <= 0 || states <= 0 {
        return std::ptr::null_mut();
    }
    let n_u = n as usize;
    let st_u = states as usize;
    let mut em = vec![0.0_f64; n_u * st_u];
    let Ok(pr_len) = env.get_array_length(&priors_flat) else {
        return std::ptr::null_mut();
    };
    let mut pr = vec![0.0_f64; pr_len as usize];
    let pi_len = env.get_array_length(&prior_indices).unwrap_or(0).max(0) as usize;
    let mut pi = vec![0_i32; pi_len];
    let sy_len = env.get_array_length(&stays).unwrap_or(0).max(0) as usize;
    let mut sy = vec![0.0_f64; sy_len];

    if env.get_double_array_region(&em_flat, 0, &mut em).is_err()
        || env.get_double_array_region(&priors_flat, 0, &mut pr).is_err()
        || (pi_len > 0 && env.get_int_array_region(&prior_indices, 0, &mut pi).is_err())
        || (sy_len > 0 && env.get_double_array_region(&stays, 0, &mut sy).is_err())
    {
        return std::ptr::null_mut();
    }

    let path = viterbi_decode(n_u, st_u, no_state, beta, default_stay, &em, &pr, &pi, &sy);
    let Ok(out) = env.new_int_array(path.len() as i32) else {
        return std::ptr::null_mut();
    };
    if env.set_int_array_region(&out, 0, &path).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

// ============================================================================
// Unit 16 (Wave 3): DstFrameCrc (SACD DST CRC-32 Lookup Table)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_dstFrameCrc(
    env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
) -> jint {
    let Ok(vec) = env.convert_byte_array(bytes) else {
        return 0;
    };
    dst_frame_crc(&vec)
}


// ============================================================================
// Unit 17 (Wave 4): VersionAudioAligner (RMS envelope + FFT cross-correlation)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_alignComputeEnergyEnvelope(
    env: JNIEnv,
    _class: JClass,
    samples: JFloatArray,
    sample_rate: jdouble,
    hop_ms: jdouble,
    win_ms: jdouble,
) -> jfloatArray {
    let Ok(len) = env.get_array_length(&samples) else {
        return std::ptr::null_mut();
    };
    let n = len as usize;
    let mut smp = vec![0.0_f32; n];
    if n > 0 && env.get_float_array_region(&samples, 0, &mut smp).is_err() {
        return std::ptr::null_mut();
    }
    let out_vec = compute_energy_envelope(&smp, sample_rate, hop_ms, win_ms);
    let Ok(out) = env.new_float_array(out_vec.len() as i32) else {
        return std::ptr::null_mut();
    };
    if !out_vec.is_empty() && env.set_float_array_region(&out, 0, &out_vec).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_alignCrossCorrelate(
    env: JNIEnv,
    _class: JClass,
    source_env: JFloatArray,
    target_env: JFloatArray,
    hop_ms: jdouble,
    max_lag_sec: jdouble,
) -> jdoubleArray {
    let Ok(src_len) = env.get_array_length(&source_env) else {
        return std::ptr::null_mut();
    };
    let Ok(tgt_len) = env.get_array_length(&target_env) else {
        return std::ptr::null_mut();
    };
    let mut src_vec = vec![0.0_f32; src_len as usize];
    let mut tgt_vec = vec![0.0_f32; tgt_len as usize];
    if src_len > 0 && env.get_float_array_region(&source_env, 0, &mut src_vec).is_err() {
        return std::ptr::null_mut();
    }
    if tgt_len > 0 && env.get_float_array_region(&target_env, 0, &mut tgt_vec).is_err() {
        return std::ptr::null_mut();
    }
    let res = cross_correlate(&src_vec, &tgt_vec, hop_ms, max_lag_sec);
    let Ok(out) = env.new_double_array(4) else {
        return std::ptr::null_mut();
    };
    if env.set_double_array_region(&out, 0, &res).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

// ============================================================================
// Unit 18 (Wave 4): BackdropBlurTransformation & Gfx.blurInPlace (3-pass box blur)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_boxBlurPixels(
    env: JNIEnv,
    _class: JClass,
    pixels: JIntArray,
    width: jint,
    height: jint,
    radius: jint,
    clamp_radius: jboolean,
) -> jboolean {
    if width <= 0 || height <= 0 || radius <= 0 {
        return JNI_FALSE;
    }
    let w = width as usize;
    let h = height as usize;
    let total = w.saturating_mul(h);
    let Ok(len) = env.get_array_length(&pixels) else {
        return JNI_FALSE;
    };
    if (len as usize) < total {
        return JNI_FALSE;
    }
    let mut buf = vec![0_i32; total];
    if env.get_int_array_region(&pixels, 0, &mut buf).is_err() {
        return JNI_FALSE;
    }
    box_blur_pixels(&mut buf, w, h, radius as usize, clamp_radius != JNI_FALSE);
    if env.set_int_array_region(&pixels, 0, &buf).is_err() {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 19 (Wave 4): Effects.GradeMap.apply (Q12 colour grading + grain + Bayer)
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_applyGradeMapRows(
    env: JNIEnv,
    _class: JClass,
    buf: JIntArray,
    w: jint,
    y0: jint,
    n: jint,
    gain: JIntArray,
    lr: JIntArray,
    lg: JIntArray,
    lb: JIntArray,
    sat: jint,
    curve: jboolean,
    amp: jint,
    gs: jint,
    frame: jint,
) -> jboolean {
    if w <= 0 || n <= 0 || y0 < 0 || gs < 0 {
        return JNI_FALSE;
    }
    let wu = w as usize;
    let nu = n as usize;
    let total = wu.saturating_mul(nu);
    let Ok(gain_len) = env.get_array_length(&gain) else {
        return JNI_FALSE;
    };
    let mut buf_vec = vec![0_i32; total];
    let mut gain_vec = vec![0_i32; gain_len as usize];
    let mut lr_vec = vec![0_i32; 256];
    let mut lg_vec = vec![0_i32; 256];
    let mut lb_vec = vec![0_i32; 256];

    if env.get_int_array_region(&buf, 0, &mut buf_vec).is_err()
        || env.get_int_array_region(&gain, 0, &mut gain_vec).is_err()
        || env.get_int_array_region(&lr, 0, &mut lr_vec).is_err()
        || env.get_int_array_region(&lg, 0, &mut lg_vec).is_err()
        || env.get_int_array_region(&lb, 0, &mut lb_vec).is_err()
    {
        return JNI_FALSE;
    }

    apply_grade_map_rows(
        &mut buf_vec,
        wu,
        y0 as usize,
        nu,
        &gain_vec,
        &lr_vec,
        &lg_vec,
        &lb_vec,
        sat,
        curve != JNI_FALSE,
        amp,
        gs as u32,
        frame,
    );

    if env.set_int_array_region(&buf, 0, &buf_vec).is_err() {
        return JNI_FALSE;
    }
    JNI_TRUE
}

// ============================================================================
// Unit 20 (Wave 4): EnhanceFilter (5x5 Lee denoise + Catmull-Rom 4-tap upscale)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_enhanceDenoiseLee(
    env: JNIEnv,
    _class: JClass,
    win: JIntArray,
    w: jint,
    h: jint,
    noise: jfloat,
) -> jboolean {
    if w <= 0 || h <= 0 || noise <= 0.0 {
        return JNI_FALSE;
    }
    let wu = w as usize;
    let hu = h as usize;
    let total = wu.saturating_mul(hu);
    let mut buf = vec![0_i32; total];
    if env.get_int_array_region(&win, 0, &mut buf).is_err() {
        return JNI_FALSE;
    }
    denoise_lee(&mut buf, wu, hu, noise);
    if env.set_int_array_region(&win, 0, &buf).is_err() {
        return JNI_FALSE;
    }
    JNI_TRUE
}

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_enhanceUpscaleCubic(
    env: JNIEnv,
    _class: JClass,
    win: JIntArray,
    ww: jint,
    wy0: jint,
    wx0: jint,
    sy0: jint,
    sy1: jint,
    ux0: jint,
    ux1: jint,
    uw: jint,
    uy0: jint,
    uy1: jint,
    h_idx: JIntArray,
    h_w: JIntArray,
    v_idx: JIntArray,
    v_w: JIntArray,
    up: JIntArray,
) -> jboolean {
    if ww <= 0 || uw <= 0 || sy1 <= sy0 || uy1 <= uy0 || ux1 <= ux0 {
        return JNI_FALSE;
    }
    let Ok(win_len) = env.get_array_length(&win) else { return JNI_FALSE; };
    let Ok(hi_len) = env.get_array_length(&h_idx) else { return JNI_FALSE; };
    let Ok(hw_len) = env.get_array_length(&h_w) else { return JNI_FALSE; };
    let Ok(vi_len) = env.get_array_length(&v_idx) else { return JNI_FALSE; };
    let Ok(vw_len) = env.get_array_length(&v_w) else { return JNI_FALSE; };
    let out_len = ((uy1 - uy0) as usize).saturating_mul(uw as usize);

    let mut win_vec = vec![0_i32; win_len as usize];
    let mut hi_vec = vec![0_i32; hi_len as usize];
    let mut hw_vec = vec![0_i32; hw_len as usize];
    let mut vi_vec = vec![0_i32; vi_len as usize];
    let mut vw_vec = vec![0_i32; vw_len as usize];
    let mut up_vec = vec![0_i32; out_len];

    if env.get_int_array_region(&win, 0, &mut win_vec).is_err()
        || env.get_int_array_region(&h_idx, 0, &mut hi_vec).is_err()
        || env.get_int_array_region(&h_w, 0, &mut hw_vec).is_err()
        || env.get_int_array_region(&v_idx, 0, &mut vi_vec).is_err()
        || env.get_int_array_region(&v_w, 0, &mut vw_vec).is_err()
    {
        return JNI_FALSE;
    }

    upscale_cubic(
        &win_vec,
        ww as usize,
        wy0 as usize,
        wx0 as usize,
        sy0 as usize,
        sy1 as usize,
        ux0 as usize,
        ux1 as usize,
        uw as usize,
        uy0 as usize,
        uy1 as usize,
        &hi_vec,
        &hw_vec,
        &vi_vec,
        &vw_vec,
        &mut up_vec,
    );

    if env.set_int_array_region(&up, 0, &up_vec).is_err() {
        return JNI_FALSE;
    }
    JNI_TRUE
}


// ============================================================================
// Unit 21 (Wave 5): Mp4Sidx (Fragmented MP4 sidx segment index builder)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_mp4SidxEnsure(
    env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
) -> jbyteArray {
    let Ok(raw) = env.convert_byte_array(&bytes) else {
        return std::ptr::null_mut();
    };
    let Some(out_vec) = ensure_sidx(&raw) else {
        return std::ptr::null_mut();
    };
    let Ok(out) = env.byte_array_from_slice(&out_vec) else {
        return std::ptr::null_mut();
    };
    out.into_raw()
}

// ============================================================================
// Unit 22 (Wave 5): EmbeddedLyrics (MP4/FLAC/Matroska/ID3v2 binary parser)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_embeddedLyricsFromBytes(
    env: JNIEnv,
    _class: JClass,
    head: JByteArray,
) -> jstring {
    let Ok(raw) = env.convert_byte_array(&head) else {
        return std::ptr::null_mut();
    };
    let Some(lyrics) = extract_embedded_lyrics(&raw) else {
        return std::ptr::null_mut();
    };
    let Ok(jstr) = env.new_string(lyrics) else {
        return std::ptr::null_mut();
    };
    jstr.into_raw()
}

// ============================================================================
// Unit 23 (Wave 5): WebmTagger (Matroska/WebM EBML binary tagger)
// ============================================================================

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_webmTag(
    mut env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
    title: JString,
    artist: JString,
    album: JString,
    lyrics: JString,
    cover: JByteArray,
    cover_mime: JString,
    word_lyrics: JString,
) -> jbyteArray {
    let Ok(raw) = env.convert_byte_array(&bytes) else {
        return std::ptr::null_mut();
    };
    let title_s: String = if title.is_null() {
        String::new()
    } else {
        env.get_string(&title).map(|s| s.into()).unwrap_or_default()
    };
    let artist_s: String = if artist.is_null() {
        String::new()
    } else {
        env.get_string(&artist).map(|s| s.into()).unwrap_or_default()
    };
    let album_s: Option<String> = if album.is_null() {
        None
    } else {
        env.get_string(&album).ok().map(|s| s.into())
    };
    let lyrics_s: Option<String> = if lyrics.is_null() {
        None
    } else {
        env.get_string(&lyrics).ok().map(|s| s.into())
    };
    let cover_vec: Option<Vec<u8>> = if cover.is_null() {
        None
    } else {
        env.convert_byte_array(&cover).ok()
    };
    let mime_s: String = if cover_mime.is_null() {
        String::new()
    } else {
        env.get_string(&cover_mime).map(|s| s.into()).unwrap_or_default()
    };
    let word_lyrics_s: Option<String> = if word_lyrics.is_null() {
        None
    } else {
        env.get_string(&word_lyrics).ok().map(|s| s.into())
    };

    let Some(out_vec) = tag_webm(
        &raw,
        &title_s,
        &artist_s,
        album_s.as_deref(),
        lyrics_s.as_deref(),
        cover_vec.as_deref(),
        &mime_s,
        word_lyrics_s.as_deref(),
    ) else {
        return std::ptr::null_mut();
    };
    let Ok(out) = env.byte_array_from_slice(&out_vec) else {
        return std::ptr::null_mut();
    };
    out.into_raw()
}

// ============================================================================
// Unit 24 (Wave 5): BucketMath.hash (Pure-Rust FIPS 180-4 SHA-256 hex)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_sha256Hex(
    env: JNIEnv,
    _class: JClass,
    bytes: JByteArray,
) -> jstring {
    let Ok(raw) = env.convert_byte_array(&bytes) else {
        return std::ptr::null_mut();
    };
    let hex = sha256_hex(&raw);
    let Ok(jstr) = env.new_string(hex) else {
        return std::ptr::null_mut();
    };
    jstr.into_raw()
}

// ============================================================================
// Unit 25: Zero-cache 1024-pt Real-Time Audio Spectrum Analyzer
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_liveSpectrumCreate(
    _env: JNIEnv,
    _class: JClass,
) -> jlong {
    Box::into_raw(Box::new(LiveSpectrumAnalyzer::new())) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_liveSpectrumDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        unsafe {
            let _ = Box::from_raw(handle as *mut LiveSpectrumAnalyzer);
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_liveSpectrumReset(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        let analyzer = unsafe { &*(handle as *const LiveSpectrumAnalyzer) };
        analyzer.request_reset();
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_liveSpectrumFeedDirect(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    buffer: JByteBuffer,
    offset: jint,
    length: jint,
    sample_rate: jint,
    channels: jint,
) {
    if handle == 0 || offset < 0 || length <= 0 || channels <= 0 {
        return;
    }
    let Ok(ptr) = env.get_direct_buffer_address(&buffer) else {
        return;
    };
    let Ok(cap) = env.get_direct_buffer_capacity(&buffer) else {
        return;
    };
    let off = offset as usize;
    let len = length as usize;
    if off.saturating_add(len) > cap {
        return;
    }
    let bytes = unsafe { std::slice::from_raw_parts(ptr.add(off), len) };
    let analyzer = unsafe { &*(handle as *const LiveSpectrumAnalyzer) };
    analyzer.feed_pcm16_bytes(bytes, sample_rate, channels);
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_liveSpectrumFeedBytes(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    bytes: JByteArray,
    length: jint,
    sample_rate: jint,
    channels: jint,
) {
    if handle == 0 || length <= 0 || channels <= 0 {
        return;
    }
    let Ok(arr_len) = env.get_array_length(&bytes) else {
        return;
    };
    let len = (length.min(arr_len)) as usize;
    if len < (channels as usize) * 2 {
        return;
    }
    // Copy into stack scratch for typical audio chunks; fall back to Vec only for huge buffers
    let mut stack = [0i8; 8192];
    if len <= stack.len() {
        if env.get_byte_array_region(&bytes, 0, &mut stack[..len]).is_err() {
            return;
        }
        let slice = unsafe { std::slice::from_raw_parts(stack.as_ptr() as *const u8, len) };
        let analyzer = unsafe { &*(handle as *const LiveSpectrumAnalyzer) };
        analyzer.feed_pcm16_bytes(slice, sample_rate, channels);
    } else {
        let mut heap = vec![0i8; len];
        if env.get_byte_array_region(&bytes, 0, &mut heap).is_err() {
            return;
        }
        let slice = unsafe { std::slice::from_raw_parts(heap.as_ptr() as *const u8, len) };
        let analyzer = unsafe { &*(handle as *const LiveSpectrumAnalyzer) };
        analyzer.feed_pcm16_bytes(slice, sample_rate, channels);
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_liveSpectrumFeedFloat(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    samples: JFloatArray,
    frames: jint,
    sample_rate: jint,
    channels: jint,
) {
    if handle == 0 || frames <= 0 || channels <= 0 {
        return;
    }
    let Ok(arr_len) = env.get_array_length(&samples) else {
        return;
    };
    let ch = channels as usize;
    let total_floats = ((frames as usize).saturating_mul(ch)).min(arr_len as usize);
    let total_frames = total_floats / ch;
    if total_frames == 0 {
        return;
    }
    let analyzer = unsafe { &*(handle as *const LiveSpectrumAnalyzer) };
    // Chunk through a stack buffer aligned to whole frames so audio thread never allocates on heap
    const MAX_CHUNK: usize = 2048;
    let frames_per_chunk = (MAX_CHUNK / ch).max(1);
    let mut stack = [0.0_f32; MAX_CHUNK];
    let mut frame_off = 0usize;
    while frame_off < total_frames {
        let take_frames = (total_frames - frame_off).min(frames_per_chunk);
        let take_floats = take_frames * ch;
        let start = (frame_off * ch) as i32;
        if env.get_float_array_region(&samples, start, &mut stack[..take_floats]).is_err() {
            return;
        }
        analyzer.feed_f32(&stack[..take_floats], take_frames, sample_rate, channels);
        frame_off += take_frames;
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_liveSpectrumTick(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    out_bands: JFloatArray,
    dt_sec: jfloat,
    playing: jboolean,
) -> jboolean {
    if handle == 0 {
        return JNI_FALSE;
    }
    let Ok(len) = env.get_array_length(&out_bands) else {
        return JNI_FALSE;
    };
    let n = (len as usize).min(live_spectrum::BAND_COUNT);
    if n == 0 {
        return JNI_FALSE;
    }
    let mut buf = [0.0_f32; live_spectrum::BAND_COUNT];
    if env.get_float_array_region(&out_bands, 0, &mut buf[..n]).is_err() {
        return JNI_FALSE;
    }
    let analyzer = unsafe { &*(handle as *const LiveSpectrumAnalyzer) };
    let active = analyzer.tick_smoothed(&mut buf[..n], dt_sec, playing == JNI_TRUE);
    let _ = env.set_float_array_region(&out_bands, 0, &buf[..n]);
    if active { JNI_TRUE } else { JNI_FALSE }
}

// ============================================================================
// Unit 26: Karaoke Rust DSP Engine (4096-pt FFT, StemCut, SCNet STFT/Shares, Vocal Mask)
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeCutCreate(
    _env: JNIEnv,
    _class: JClass,
    channels: jint,
) -> jlong {
    Box::into_raw(Box::new(KaraokeCut::new(channels.max(1) as usize))) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeCutDestroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        unsafe {
            drop(Box::from_raw(handle as *mut KaraokeCut));
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeCutReset(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    start_sample: jlong,
    levels: JFloatArray,
) {
    if handle == 0 {
        return;
    }
    let mut lv = [1.0f32; karaoke_dsp::STEMS];
    if !levels.is_null() {
        let len = env.get_array_length(&levels).unwrap_or(0).max(0) as usize;
        let copy = len.min(karaoke_dsp::STEMS);
        let _ = env.get_float_array_region(&levels, 0, &mut lv[..copy]);
    }
    let cut = unsafe { &mut *(handle as *mut KaraokeCut) };
    cut.reset(start_sample, &lv);
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeCutPushUntilHop(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    input: JFloatArray,
    output: JFloatArray,
    in_frame_offset: jint,
    max_frames: jint,
) -> jlong {
    if handle == 0 || input.is_null() || output.is_null() || in_frame_offset < 0 || max_frames <= 0 {
        return 0;
    }
    let in_len = env.get_array_length(&input).unwrap_or(0).max(0) as usize;
    let out_len = env.get_array_length(&output).unwrap_or(0).max(0) as usize;
    if in_len == 0 || out_len == 0 {
        return 0;
    }
    let start_sample = (in_frame_offset as usize).saturating_mul(karaoke_dsp::CHANNELS);
    if start_sample >= in_len || start_sample >= out_len {
        return 0;
    }
    let copy_elems = (max_frames as usize)
        .saturating_mul(karaoke_dsp::CHANNELS)
        .min(in_len - start_sample)
        .min(out_len - start_sample);
    if copy_elems == 0 {
        return 0;
    }
    let mut in_buf = vec![0.0f32; copy_elems];
    let mut out_buf = vec![0.0f32; copy_elems];
    if env.get_float_array_region(&input, start_sample as i32, &mut in_buf).is_err() {
        return 0;
    }
    let cut = unsafe { &mut *(handle as *mut KaraokeCut) };
    let frames = copy_elems / karaoke_dsp::CHANNELS;
    let packed = cut.push_until_hop(&in_buf, &mut out_buf, 0, frames);
    let consumed = (packed >> 1) as usize;
    let written = consumed.saturating_mul(karaoke_dsp::CHANNELS).min(copy_elems);
    if written > 0 {
        let _ = env.set_float_array_region(&output, start_sample as i32, &out_buf[..written]);
    }
    packed
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeCutCentreSample(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jlong {
    if handle == 0 {
        return 0;
    }
    let cut = unsafe { &*(handle as *const KaraokeCut) };
    cut.current_centre_sample()
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeCutProcessHop(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    levels: JFloatArray,
    left_shares: JFloatArray,
    right_shares: JFloatArray,
) {
    if handle == 0 {
        return;
    }
    let mut lv = [1.0f32; karaoke_dsp::STEMS];
    if !levels.is_null() {
        let len = env.get_array_length(&levels).unwrap_or(0).max(0) as usize;
        let _ = env.get_float_array_region(&levels, 0, &mut lv[..len.min(karaoke_dsp::STEMS)]);
    }
    let needed = karaoke_dsp::STEMS * karaoke_dsp::BINS;
    let l_vec = if !left_shares.is_null() && env.get_array_length(&left_shares).unwrap_or(0) as usize >= needed {
        let mut buf = vec![0.0f32; needed];
        if env.get_float_array_region(&left_shares, 0, &mut buf).is_ok() {
            Some(buf)
        } else {
            None
        }
    } else {
        None
    };
    let r_vec = if !right_shares.is_null() && env.get_array_length(&right_shares).unwrap_or(0) as usize >= needed {
        let mut buf = vec![0.0f32; needed];
        if env.get_float_array_region(&right_shares, 0, &mut buf).is_ok() {
            Some(buf)
        } else {
            None
        }
    } else {
        None
    };
    let cut = unsafe { &mut *(handle as *mut KaraokeCut) };
    cut.process_hop(&lv, l_vec.as_deref(), r_vec.as_deref());
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeSepPrepareInput(
    mut env: JNIEnv,
    _class: JClass,
    left: JFloatArray,
    right: JFloatArray,
    out_spectrum_buffer: JByteBuffer,
) -> jfloatArray {
    if left.is_null() || right.is_null() || out_spectrum_buffer.is_null() {
        return std::ptr::null_mut();
    }
    let l_len = env.get_array_length(&left).unwrap_or(0).max(0) as usize;
    let r_len = env.get_array_length(&right).unwrap_or(0).max(0) as usize;
    if l_len == 0 || l_len != r_len || l_len > karaoke_dsp::SEGMENT_SAMPLES {
        return std::ptr::null_mut();
    }
    let ptr = match env.get_direct_buffer_address(&out_spectrum_buffer) {
        Ok(p) if !p.is_null() && (p as usize) % std::mem::align_of::<f32>() == 0 => p,
        _ => return std::ptr::null_mut(),
    };
    let cap = match env.get_direct_buffer_capacity(&out_spectrum_buffer) {
        Ok(c) => c,
        Err(_) => return std::ptr::null_mut(),
    };
    let count = 4 * karaoke_dsp::BINS * karaoke_dsp::FRAMES;
    if cap < count * std::mem::size_of::<f32>() {
        return std::ptr::null_mut();
    }
    let mut l_buf = vec![0.0f32; l_len];
    let mut r_buf = vec![0.0f32; r_len];
    if env.get_float_array_region(&left, 0, &mut l_buf).is_err()
        || env.get_float_array_region(&right, 0, &mut r_buf).is_err()
    {
        return std::ptr::null_mut();
    }
    let out_slice = unsafe { std::slice::from_raw_parts_mut(ptr as *mut f32, count) };
    let (mean, std) = sep_prepare_input(&l_buf, &r_buf, out_slice);
    match env.new_float_array(2) {
        Ok(arr) => {
            let _ = env.set_float_array_region(&arr, 0, &[mean, std]);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeSepSharesFromOutput(
    env: JNIEnv,
    _class: JClass,
    out_spectrum_buffer: JByteBuffer,
    mean: jfloat,
    std: jfloat,
    frames: jint,
    out_bytes: JByteArray,
) -> jboolean {
    if out_spectrum_buffer.is_null() || out_bytes.is_null() || frames <= 0 {
        return JNI_FALSE;
    }
    let f = frames as usize;
    let ptr = match env.get_direct_buffer_address(&out_spectrum_buffer) {
        Ok(p) if !p.is_null() && (p as usize) % std::mem::align_of::<f32>() == 0 => p,
        _ => return JNI_FALSE,
    };
    let cap = match env.get_direct_buffer_capacity(&out_spectrum_buffer) {
        Ok(c) => c,
        Err(_) => return JNI_FALSE,
    };
    let needed_in = karaoke_dsp::STEMS * 4 * karaoke_dsp::BINS * karaoke_dsp::FRAMES;
    let needed_out = karaoke_dsp::STEMS * karaoke_dsp::CHANNELS * karaoke_dsp::BINS * f;
    let byte_len = env.get_array_length(&out_bytes).unwrap_or(0).max(0) as usize;
    if cap < needed_in * std::mem::size_of::<f32>() || byte_len < needed_out {
        return JNI_FALSE;
    }
    let spec_slice = unsafe { std::slice::from_raw_parts(ptr as *const f32, needed_in) };
    let mut tmp = vec![0u8; needed_out];
    if !sep_shares_from_output(spec_slice, mean, std, f, &mut tmp) {
        return JNI_FALSE;
    }
    let i8_slice = unsafe { std::slice::from_raw_parts(tmp.as_ptr() as *const i8, tmp.len()) };
    if env.set_byte_array_region(&out_bytes, 0, i8_slice).is_ok() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_music_bitchord_rust_StudiosRustBridge_karaokeVocalMaskToStems(
    env: JNIEnv,
    _class: JClass,
    mask: JByteArray,
    mask_frames: jint,
    frames: jint,
    out_bytes: JByteArray,
) -> jboolean {
    if mask.is_null() || out_bytes.is_null() || mask_frames <= 0 || frames <= 0 {
        return JNI_FALSE;
    }
    let mf = mask_frames as usize;
    let f = frames as usize;
    let needed_in = karaoke_dsp::CHANNELS * karaoke_dsp::BINS * mf;
    let needed_out = karaoke_dsp::STEMS * karaoke_dsp::CHANNELS * karaoke_dsp::BINS * f;
    let m_len = env.get_array_length(&mask).unwrap_or(0).max(0) as usize;
    let o_len = env.get_array_length(&out_bytes).unwrap_or(0).max(0) as usize;
    if m_len < needed_in || o_len < needed_out {
        return JNI_FALSE;
    }
    let mut m_buf = vec![0i8; needed_in];
    if env.get_byte_array_region(&mask, 0, &mut m_buf).is_err() {
        return JNI_FALSE;
    }
    let m_u8 = unsafe { std::slice::from_raw_parts(m_buf.as_ptr() as *const u8, needed_in) };
    let mut o_buf = vec![0u8; needed_out];
    if !vocal_mask_to_stems(m_u8, mf, f, &mut o_buf) {
        return JNI_FALSE;
    }
    let o_i8 = unsafe { std::slice::from_raw_parts(o_buf.as_ptr() as *const i8, needed_out) };
    if env.set_byte_array_region(&out_bytes, 0, o_i8).is_ok() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_colour_stage_idle_and_active() {
        let mut stage = ColourStage::new();
        stage.configure(48_000, 2);
        assert!(stage.is_idle());
        let mut buf = vec![0.25_f32; 512];
        let orig = buf.clone();
        stage.process(&mut buf, 256);
        assert_eq!(buf, orig);

        stage.set_targets(0.5, true, true);
        assert!(!stage.is_idle());
        stage.process(&mut buf, 256);
        assert_ne!(buf, orig);
        assert!(buf.iter().all(|v| v.is_finite() && v.abs() <= 1.0));
    }

    #[test]
    fn test_peak_limiter_clamps_overshoot() {
        let mut lim = PeakLimiter::new();
        lim.configure(48_000, 2);
        let mut buf = vec![0.0_f64; 2048];
        for i in 0..1024 {
            buf[2 * i] = 2.5 * ((i as f64) * 0.05).sin();
            buf[2 * i + 1] = -2.5 * ((i as f64) * 0.05).cos();
        }
        lim.process(&mut buf, 1024);
        assert!(buf.iter().all(|v| v.is_finite() && v.abs() <= 1.0001));
        assert!((PeakLimiter::boost_room_db(2000.0) - 7.0).abs() < 1e-12);
    }

    #[test]
    fn test_feature_extractor_and_beat_tracker() {
        let mut ext = FeatureExtractor::new(44_100);
        let samples: Vec<f32> = (0..44_100 * 6)
            .map(|i| {
                let t = i as f32 / 44_100.0;
                let env = if (t % 0.5) < 0.05 { 0.8 } else { 0.1 };
                env * (2.0 * std::f32::consts::PI * 440.0 * t).sin()
            })
            .collect();
        ext.push(&samples);
        let feat = ext.finish();
        assert!(!feat.onset.is_empty());
        assert!(!feat.energy.is_empty());
        assert_eq!(feat.treble.len(), feat.energy.len() * 12);
        let beats = track_beats(&feat.onset, feat.onset_rate, feat.onset_start, feat.seconds);
        assert!(beats.bpm > 50.0 && beats.bpm < 200.0);
        assert!(!beats.times.is_empty());
    }

    #[test]
    fn test_wave2_dsp_modules_smoke() {
        // 5. Mochy Parametric EQ
        let mut eq_pcm: Vec<i16> = (0..512).map(|i| ((i as f64 * 0.1).sin() * 12000.0) as i16).collect();
        let coeffs = [1.0, 0.0, 0.0, 0.0, 0.0];
        let mut z1 = [0.0; 2];
        let mut z2 = [0.0; 2];
        process_parametric_eq(&mut eq_pcm, 512, 2, 1, 1.0, &coeffs, &mut z1, &mut z2);
        assert!(eq_pcm.iter().any(|&s| s != 0));

        // 6. EightD
        let mut ed_pcm = vec![10000_i16; 512];
        let mut ed_state = [0.0, 0.0, 0.85];
        process_eight_d(&mut ed_pcm, 256, 48_000, 1.0, 0.85, 0.2, &mut ed_state);
        assert!(ed_state[0] > 0.0);

        // 7. Loudness
        let mut ld_pcm = vec![12000_i16; 512];
        let mut ld_state = [1.0_f32, 0.0, 1.5, 1.0, 1.0];
        let red = process_loudness(
            &mut ld_pcm,
            256,
            2,
            48_000,
            true,
            4.0,
            0.3,
            1.0,
            0.0026,
            0.00011,
            0.00026,
            &mut ld_state,
        );
        assert!(red.is_finite());

        // 8. Reverb
        let mut rev = ReverbRoom::new();
        rev.configure(48_000, 2);
        let mut rev_pcm = vec![8000_i16; 512];
        let mut rev_gains = [1.0_f32, 1.8, 0.0, 1.0, 0.5];
        rev.process(&mut rev_pcm, 256, true, 0.5, 0.55, 0.45, 0.6, 1.0, 1.0, 12.0, 180.0, &mut rev_gains);
        assert!(rev_pcm.iter().any(|&s| s != 0));

        // 9. Spatial (Crossfeed + Speakers + 5.1 Surround)
        let mut sp = SpatialEngine::new();
        sp.configure(48_000, 2, false);
        let mut sp_pcm = vec![9000_i16; 512];
        let mut sp_state = [1.0_f32, 0.0];
        sp.process_stereo(&mut sp_pcm, 256, 0, 700.0, 4.5, 30.0, 1.0, 0.0, &mut sp_state);
        sp.process_stereo(&mut sp_pcm, 256, 1, 700.0, 4.5, 30.0, 1.0, 0.0, &mut sp_state);
        sp.configure(48_000, 6, true);
        let in_51 = vec![6000_i16; 256 * 6];
        let mut out_st = vec![0_i16; 256 * 2];
        sp.process_surround(&in_51, &mut out_st, 256, false);
        assert!(out_st.iter().any(|&s| s != 0));
    }

    #[test]
    fn test_wave3_modules_smoke() {
        // 10. SVF EQ
        let mut eq_smp = vec![0.5_f32; 128];
        let mut eq_st = vec![0.0_f32; 2 * 10 * 2];
        process_svf_eq_block(
            &mut eq_smp, 0, 64, 2, 10, &[0], 1,
            &[0.9; 10], &[0.05; 10], &[0.0025; 10],
            &[1.0; 10], &[0.2; 10], &[0.1; 10],
            &[1.0, 1.0], &mut eq_st,
        );
        assert!(eq_smp.iter().all(|v| v.is_finite()));

        // 11. Main Loudness
        let mut ld_smp = vec![1.5_f32; 128];
        let mut ld_st = [1.0_f32, 1.0, 1.0];
        process_main_loudness(&mut ld_smp, 64, 2, 1.2, 0.9, 0.01, 0.005, &mut ld_st);
        assert!(ld_smp.iter().all(|v| v.abs() <= 1.0));

        // 12. Main Spatial
        let mut sp_smp = vec![0.4_f32; 128];
        let mut dl = vec![0.0_f32; 64];
        let mut dr = vec![0.0_f32; 64];
        let mut sp_st = [0.0_f32; 3];
        process_main_spatial(&mut sp_smp, 64, &mut dl, &mut dr, &mut sp_st);
        assert!(sp_smp.iter().all(|v| v.is_finite()));

        // 13. Transition Filter + Echo
        let mut tf_smp = vec![0.6_f32; 128];
        let mut ls = vec![0.0_f32; 8];
        let mut hs = vec![0.0_f32; 8];
        process_transition_filter_block(
            &mut tf_smp, 0, 64, 2, true, true,
            &[0.8, 0.8], &[0.1, 0.1], &[0.01, 0.01],
            &[0.8, 0.8], &[0.1, 0.1], &[0.01, 0.01], &[1.8, 0.76],
            &mut ls, &mut hs,
        );
        let mut ring = vec![0.0_f32; 32 * 2];
        let mut el = [0.0_f32; 2];
        let mut eh = [0.0_f32; 2];
        let pos = process_transition_echo(&mut tf_smp, 64, 2, 32, &mut ring, &mut el, &mut eh, 0.3, 0.05, 0.0, 0.8, 1.0, 0.5, 0);
        assert!(pos < 32);

        // 14. MixWaveform
        let wf_smp = vec![0.5_f32; 256];
        let mut lo = vec![0.0_f32; 16];
        let mut mi = vec![0.0_f32; 16];
        let mut hi = vec![0.0_f32; 16];
        let mut wf_st = [0.0_f32; 4];
        accumulate_mix_waveform(&wf_smp, 0.05, 0.3, 0.0, 16.0 / 256.0, &mut lo, &mut mi, &mut hi, &mut wf_st);
        assert!(lo.iter().any(|&v| v > 0.0));

        // 15. Chord Viterbi
        let em = vec![0.1, 0.9, 0.2, 0.8, 0.1, 0.2, 0.2, 0.9, 0.1];
        let pr = vec![-1.0, -1.0, -1.0];
        let path = viterbi_decode(3, 3, 2, 10.0, 0.8, &em, &pr, &[], &[]);
        assert_eq!(path.len(), 3);

        // 16. DSD CRC
        let data = b"StudiosDSDFrameTest";
        let mut ref_crc: i32 = 0;
        for &b in data {
            ref_crc ^= (b as i32) << 24;
            for _ in 0..8 {
                ref_crc = if ref_crc < 0 { (ref_crc << 1) ^ (0x8000_0011_u32 as i32) } else { ref_crc << 1 };
            }
        }
        assert_eq!(dst_frame_crc(data), ref_crc);
    }

    #[test]
    fn test_wave4_modules_smoke() {
        // 17. VersionAudioAligner
        let sr = 8000.0;
        let samples: Vec<f32> = (0..64000)
            .map(|i| {
                let t = i as f32 / sr as f32;
                let env = if (t % 1.0) < 0.25 { 0.9 } else { 0.1 };
                env * (2.0 * std::f32::consts::PI * 220.0 * t).sin()
            })
            .collect();
        let env1 = compute_energy_envelope(&samples, sr, 20.0, 40.0);
        let env2 = compute_energy_envelope(&samples[1600..], sr, 20.0, 40.0);
        let corr = cross_correlate(&env1, &env2, 20.0, 5.0);
        assert!(corr[1] > 0.95);
        assert_eq!(corr[0].round() as i32, -10);

        // 18. Box blur
        let mut px = vec![0xFF804020u32 as i32; 32 * 32];
        box_blur_pixels(&mut px, 32, 32, 4, true);
        assert_eq!(px[0], 0xFF804020u32 as i32);

        // 19. Poster GradeMap
        let mut gbuf = vec![0xFF6080A0u32 as i32; 16 * 8];
        let gain = vec![4096i32; 16 * 8];
        let lut: Vec<i32> = (0..256).map(|i| i << 4).collect();
        apply_grade_map_rows(&mut gbuf, 16, 0, 8, &gain, &lut, &lut, &lut, 256, true, 128, 1, 3);
        assert!(gbuf.iter().all(|&c| ((c >> 24) & 0xFF) == 0xFF));

        // 20. EnhanceFilter Lee denoise
        let mut ebuf = vec![0xFF707070u32 as i32; 16 * 16];
        ebuf[8 * 16 + 8] = 0xFF808080u32 as i32;
        denoise_lee(&mut ebuf, 16, 16, 12.0);
        assert_eq!((ebuf[8 * 16 + 8] >> 24) & 0xFF, 0xFF);
    }

    #[test]
    fn test_wave5_logic_and_containers_smoke() {
        // 24. SHA-256 standard FIPS test vectors
        assert_eq!(
            sha256_hex(b""),
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
        );
        assert_eq!(
            sha256_hex(b"abc"),
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        );

        // 23 + 22. WebmTagger round-trip with EmbeddedLyrics
        let ebml_hdr = [0x1A, 0x45, 0xDF, 0xA3, 0x84, 0x42, 0x86, 0x81, 0x01];
        let seg = [0x18, 0x53, 0x80, 0x67, 0x01, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0x00];
        let mut webm = Vec::new();
        webm.extend_from_slice(&ebml_hdr);
        webm.extend_from_slice(&seg);
        let tagged = tag_webm(
            &webm,
            "Test Song",
            "Test Artist",
            Some("Test Album"),
            Some("[00:01.00] Hello"),
            None,
            "image/jpeg",
            Some("[00:01.00] <00:01.00> Hello"),
        ).expect("tag_webm should succeed");
        let extracted = extract_embedded_lyrics(&tagged).expect("extract_embedded_lyrics should find word lyrics");
        assert_eq!(extracted, "[00:01.00] <00:01.00> Hello");

        // 21. Mp4Sidx non-MP4 safely returns None
        assert!(ensure_sidx(b"not an mp4").is_none());
    }
}
