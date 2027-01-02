//! Condition of the Moon in Traditional Horary and Natal Astrology.
//!
//! Implements:
//! - Void of Course (VOC) detection (Lilly CA p. 112)
//! - Via Combusta (15° Libra to 15° Scorpio)
//! - Lunar phases (8 phases, waxing/waning)
//! - Next applying aspect before leaving the sign

use serde::{Deserialize, Serialize};
use crate::celestial::longitude_to_sign_and_degree;
use super::aspects::{is_valid_sign_aspect, MAJOR_PTOLEMAIC_ASPECT_SPECS};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MoonCondition {
    pub is_void_of_course: bool,
    pub is_via_combusta: bool,
    pub is_in_tincture_exception: bool, // Taurus, Cancer, Sag, Pisces where VOC rarely hurts
    pub lunar_phase_name: String,
    pub is_waxing: bool,
    pub elongation_deg: f64,
    pub next_applying_aspect: Option<String>,
}

pub const NATAL_LUNAR_PHASES: [&str; 8] = [
    "New Moon",
    "Waxing Crescent",
    "First Quarter",
    "Waxing Gibbous",
    "Full Moon",
    "Waning Gibbous",
    "Third Quarter",
    "Waning Crescent",
];

/// Compute Moon-Sun elongation in `[0, 360)` and its 8-phase octant index `0..8`
/// (each 45° sector centered on `0°, 45°, ..., 315°`).
pub fn lunar_elongation_and_octant(sun_longitude: f64, moon_longitude: f64) -> (f64, usize) {
    let elongation = (moon_longitude - sun_longitude).rem_euclid(360.0);
    let octant = (((elongation + 22.5).rem_euclid(360.0)) / 45.0).floor() as usize % 8;
    (elongation, octant)
}

/// Evaluates Moon's phase and elongation for Natal charts without Horary-only VOC or Via Combusta flags.
pub fn evaluate_natal_moon_condition(
    moon_longitude: f64,
    sun_longitude: f64,
) -> MoonCondition {
    let (elongation, octant) = lunar_elongation_and_octant(sun_longitude, moon_longitude);
    let is_waxing = elongation < 180.0;
    let lunar_phase_name = NATAL_LUNAR_PHASES[octant].to_string();

    MoonCondition {
        is_void_of_course: false,
        is_via_combusta: false,
        is_in_tincture_exception: false,
        lunar_phase_name,
        is_waxing,
        elongation_deg: elongation,
        next_applying_aspect: None,
    }
}

/// Evaluates Moon's condition according to William Lilly (Horary mode).
///
/// In Lilly: Moon is Void of Course when she has separated from a planet,
/// and doth not during her stay in that sign apply to any other planet by major aspect.
pub fn evaluate_moon_condition(
    moon_longitude: f64,
    moon_speed: f64,
    sun_longitude: f64,
    other_planets: &[(&str, f64, f64)], // (name, longitude, speed)
) -> MoonCondition {
    let (sign_idx, sign_degree) = longitude_to_sign_and_degree(moon_longitude);
    let norm_moon_lon = moon_longitude.rem_euclid(360.0);

    // Via Combusta: 15° Libra (195.0°) to 15° Scorpio (225.0°)
    let is_via_combusta = (195.0..=225.0).contains(&norm_moon_lon);

    // Lilly exception: In Taurus(1), Cancer(3), Sagittarius(8), or Pisces(11), VOC "rarely hurts"
    let is_in_tincture_exception = matches!(sign_idx, 1 | 3 | 8 | 11);

    let natal_base = evaluate_natal_moon_condition(norm_moon_lon, sun_longitude);
    let elongation = natal_base.elongation_deg;
    let is_waxing = natal_base.is_waxing;
    let lunar_phase_name = natal_base.lunar_phase_name;

    let mut next_aspect: Option<(f64, String)> = None; // (degrees_to_perfection, description)
    let dist_to_sign_end = 30.0 - sign_degree;

    for &(p_name, p_lon, p_speed) in other_planets {
        if p_name == "Moon" { continue; }

        let rel_speed = moon_speed - p_speed;
        if rel_speed <= 1e-6 {
            // Moon must be faster than the target planet to apply
            continue;
        }

        // Test each major aspect angle and its directed ray offsets
        for &(asp_name, target, offsets) in &MAJOR_PTOLEMAIC_ASPECT_SPECS {
            for &ray_offset in offsets {
                let current_ray_pos = (p_lon + ray_offset).rem_euclid(360.0);
                let diff = (current_ray_pos - norm_moon_lon).rem_euclid(360.0);
                if diff <= 1e-6 || diff > 45.0 {
                    continue;
                }

                let t = diff / rel_speed;
                let dist_moon_moves = moon_speed * t;

                if dist_moon_moves < dist_to_sign_end {
                    let future_moon_lon = (norm_moon_lon + dist_moon_moves).rem_euclid(360.0);
                    let (future_moon_sign, _) = longitude_to_sign_and_degree(future_moon_lon);
                    if future_moon_sign != sign_idx {
                        continue;
                    }

                    let future_p_lon = (p_lon + p_speed * t).rem_euclid(360.0);
                    let (future_p_sign, _) = longitude_to_sign_and_degree(future_p_lon);

                    if is_valid_sign_aspect(sign_idx, future_p_sign, target) {
                        let desc = format!("{} to {} in {:.2}°", asp_name, p_name, dist_moon_moves);
                        if next_aspect.as_ref().is_none_or(|(d, _)| dist_moon_moves < *d) {
                            next_aspect = Some((dist_moon_moves, desc));
                        }
                    }
                }
            }
        }
    }

    let is_void_of_course = next_aspect.is_none();
    let next_applying_aspect = next_aspect.map(|(_, desc)| desc);

    MoonCondition {
        is_void_of_course,
        is_via_combusta,
        is_in_tincture_exception,
        lunar_phase_name,
        is_waxing,
        elongation_deg: elongation,
        next_applying_aspect,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_moon_next_applying_aspect_dynamics() {
        // Moon in Aries 10° (speed 13°/d), Jupiter in Gemini 15° (speed 0.2°/d)
        // Aries and Gemini form a Sextile (diff 2 signs).
        // Target is Gemini 15° - 60° = Aries 15°.
        // Gap is 5°, rel_speed is 12.8°/d -> t = 5/12.8 = 0.390625 d -> Moon travels 13 * 0.390625 = 5.078125°
        let planets = [
            ("Jupiter", 75.0, 0.2),
        ];
        let cond = evaluate_moon_condition(10.0, 13.0, 280.0, &planets);
        assert!(!cond.is_void_of_course);
        assert!(cond.next_applying_aspect.is_some());
        let desc = cond.next_applying_aspect.unwrap();
        assert!(desc.starts_with("Sextile to Jupiter in 5.08°"));
    }

    #[test]
    fn test_moon_voc_when_no_aspect_before_sign_exit() {
        // Moon at Aries 28° (only 2° until sign exit).
        // Jupiter in Gemini 15° -> target is Aries 15° (already passed).
        // Sun in Leo 20° -> Trine target is Aries 20° (already passed).
        let planets = [
            ("Jupiter", 75.0, 0.2),
            ("Sun", 140.0, 1.0),
        ];
        let cond = evaluate_moon_condition(28.0, 13.0, 140.0, &planets);
        assert!(cond.is_void_of_course);
        assert!(cond.next_applying_aspect.is_none());
    }

    #[test]
    fn test_moon_aspect_with_retrograde_planet_entering_sign() {
        // Moon at Aries 28.0° (speed 13.0°/d, 2.0° left in Aries).
        // Retrograde Mercury at Taurus 0.05° (30.05°, speed -1.0°/d).
        // At t = 0, Mercury is in Taurus (sign 1), while Moon is in Aries (sign 0).
        // Relative speed = 13.0 - (-1.0) = 14.0°/d.
        // Initial gap = 30.05 - 28.0 = 2.05°.
        // Time to conjunction t = 2.05 / 14.0 = 0.1464286 d.
        // At perfection, Moon is at 28.0 + 13.0 * 0.1464286 = 29.9036° (Aries 29.90°),
        // and Mercury has backed into Aries at 30.05 - 0.1464286 = 29.9036° (Aries 29.90°)!
        let planets = [
            ("Mercury", 30.05, -1.0),
        ];
        let cond = evaluate_moon_condition(28.0, 13.0, 100.0, &planets);
        assert!(!cond.is_void_of_course, "Moon perfecting conjunction with retrograde planet entering Aries must not be VOC");
        assert!(cond.next_applying_aspect.as_ref().unwrap().starts_with("Conjunction to Mercury in 1.90°"));
    }
}

