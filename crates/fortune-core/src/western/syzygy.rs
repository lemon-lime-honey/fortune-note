//! Prenatal Syzygy (Syzygy Ante Nativitatem - SAN) calculation engine.
//!
//! Calculates the exact moment, zodiac longitude, and phase type (New Moon or Full Moon)
//! of the last syzygy occurring immediately prior to the moment of birth.
//!
//! Essential for:
//! - Hyleg determination (Ptolemy, Dorotheus, Lilly)
//! - Almuten Figuris (Chart Almuten)
//! - Hermetic Lot calculation baselines

use serde::{Deserialize, Serialize};
use vedaksha::ephem::bodies::Body;

use crate::celestial::{format_jd_utc_seconds, longitude_to_sign_and_degree};
use crate::ephemeris::body_tropical_longitude_and_speed;

/// Prenatal Syzygy report.
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PrenatalSyzygy {
    pub syzygy_type: String, // "New Moon" or "Full Moon"
    pub exact_datetime_utc: String,
    pub exact_jd_ut1: f64,
    pub longitude: f64,
    pub sign_index: u8,
    pub sign_degree: f64,
    pub sun_longitude: f64,
    pub moon_longitude: f64,
}

/// Calculate the exact prenatal syzygy when birth Sun and Moon longitudes are already known.
pub fn calculate_prenatal_syzygy_with_coords(
    birth_jd: f64,
    birth_sun_lon: f64,
    birth_moon_lon: f64,
) -> Result<PrenatalSyzygy, String> {
    let elongation = (birth_moon_lon - birth_sun_lon).rem_euclid(360.0);

    // If elongation is in [0°, 180°), the immediate prior syzygy was a New Moon (0°);
    // otherwise in [180°, 360°), it was a Full Moon (180°).
    let (is_new_moon, target_angle, days_prior_approx) = if elongation < 180.0 {
        (true, 0.0, elongation / 12.190_749)
    } else {
        (false, 180.0, (elongation - 180.0) / 12.190_749)
    };

    let mut cur_jd = birth_jd - days_prior_approx;

    for _ in 0..15 {
        let (s_lon, s_speed) = body_tropical_longitude_and_speed(Body::Sun, cur_jd)
            .map_err(|e| format!("Sun calculation failed during syzygy iteration: {e}"))?;
        let (m_lon, m_speed) = body_tropical_longitude_and_speed(Body::Moon, cur_jd)
            .map_err(|e| format!("Moon calculation failed during syzygy iteration: {e}"))?;

        let mut diff = (m_lon - s_lon).rem_euclid(360.0) - target_angle;
        if diff > 180.0 {
            diff -= 360.0;
        } else if diff < -180.0 {
            diff += 360.0;
        }

        if diff.abs() < 1e-6 {
            let (sign_index, sign_degree) = longitude_to_sign_and_degree(m_lon);
            return Ok(PrenatalSyzygy {
                syzygy_type: if is_new_moon { "New Moon".to_string() } else { "Full Moon".to_string() },
                exact_datetime_utc: format_jd_utc_seconds(cur_jd),
                exact_jd_ut1: cur_jd,
                longitude: m_lon,
                sign_index,
                sign_degree,
                sun_longitude: s_lon,
                moon_longitude: m_lon,
            });
        }

        let rel_speed = (m_speed - s_speed).abs().max(10.0);
        cur_jd -= diff / rel_speed;
    }

    Err("Prenatal syzygy solver failed to converge within 15 iterations".to_string())
}

/// Calculate the exact prenatal syzygy immediately prior to the given birth JD.
pub fn calculate_prenatal_syzygy(birth_jd: f64) -> Result<PrenatalSyzygy, String> {
    let (birth_sun_lon, _) = body_tropical_longitude_and_speed(Body::Sun, birth_jd)
        .map_err(|e| format!("Sun position calculation failed at birth JD: {e}"))?;
    let (birth_moon_lon, _) = body_tropical_longitude_and_speed(Body::Moon, birth_jd)
        .map_err(|e| format!("Moon position calculation failed at birth JD: {e}"))?;

    calculate_prenatal_syzygy_with_coords(birth_jd, birth_sun_lon, birth_moon_lon)
}

#[cfg(test)]
mod tests {
    use super::*;
    use vedaksha::ephem::julian::calendar_to_jd;

    #[test]
    fn test_prenatal_syzygy_calculation() {
        // May 15, 1990, 12:00 UTC
        let birth_jd = calendar_to_jd(1990, 5, 15.5);
        let syzygy = calculate_prenatal_syzygy(birth_jd).expect("Syzygy calculation should succeed");

        assert!(syzygy.syzygy_type == "New Moon" || syzygy.syzygy_type == "Full Moon");
        assert!(syzygy.exact_jd_ut1 < birth_jd, "Prenatal syzygy must occur before birth");
        assert!(syzygy.exact_datetime_utc.ends_with("UTC"));
    }
}
