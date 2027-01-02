//! 31 Elite Traditional Fixed Stars with Astrometry, Precession, and Geographic Visibility.
//!
//! Propagated dynamically via Hipparcos astrometry (`I/311/hip2`) and filtered by horizon
//! visibility, ecliptic latitude, and stellar magnitude.

mod catalog;

use serde::{Deserialize, Serialize};
use vedaksha::ephem::stars::mean_ecliptic_of_date;

use crate::celestial::longitude_to_sign_and_degree;
use catalog::TRADITIONAL_STARS;

/// Language-neutral astrological qualification outcome for a fixed-star conjunction.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Default, Serialize, Deserialize)]
pub enum StarQualificationStatus {
    #[default]
    QualifiedZodiacal,
    QualifiedMidLatitudeFirstMagOrKey,
    QualifiedMidLatitudeSecondMag,
    QualifiedHighLatitudeFirstMag,
    BelowHorizon,
    OrbExceededZodiacal,
    OrbExceededMidLatitudeFirstMag,
    OrbExceededMidLatitudeSecondMag,
    OrbExceededHighLatitudeFirstMag,
    ExcludedHighLatitudeFaint,
}

impl StarQualificationStatus {
    pub const fn is_qualified(self) -> bool {
        matches!(
            self,
            Self::QualifiedZodiacal
                | Self::QualifiedMidLatitudeFirstMagOrKey
                | Self::QualifiedMidLatitudeSecondMag
                | Self::QualifiedHighLatitudeFirstMag
        )
    }

    /// Canonical English summary suitable for core / markdown diagnostics.
    pub const fn english_label(self) -> &'static str {
        match self {
            Self::QualifiedZodiacal => "Qualified (Zodiacal band <= 1.5°)",
            Self::QualifiedMidLatitudeFirstMagOrKey => "Qualified (Mid-latitude 1st-mag / Algol <= 1.2°)",
            Self::QualifiedMidLatitudeSecondMag => "Qualified (Mid-latitude 2nd-mag <= 1.0°)",
            Self::QualifiedHighLatitudeFirstMag => "Qualified (High-latitude 1st-mag <= 1.0°)",
            Self::BelowHorizon => "Below horizon (never rises at latitude)",
            Self::OrbExceededZodiacal => "Orb exceeded (zodiacal limit 1.5°)",
            Self::OrbExceededMidLatitudeFirstMag => "Orb exceeded (mid-latitude limit 1.2°)",
            Self::OrbExceededMidLatitudeSecondMag => "Orb exceeded (mid-latitude 2nd-mag limit 1.0°)",
            Self::OrbExceededHighLatitudeFirstMag => "Orb exceeded (high-latitude 1st-mag limit 1.0°)",
            Self::ExcludedHighLatitudeFaint => "Excluded ecliptic projection (high-latitude 2nd-mag+)",
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct FixedStarInfo {
    pub name: String,
    pub korean_name: String,
    pub longitude: f64,
    pub latitude: f64,
    pub magnitude: f64,
    pub sign_index: u8,
    pub sign_degree: f64,
    pub declination: f64,
    pub is_visible: bool,
    pub max_altitude: f64,
    pub nature: String,
    pub meaning: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct FixedStarConjunction {
    pub star_name: String,
    pub korean_name: String,
    pub body_name: String,
    pub star_longitude: f64,
    pub star_latitude: f64,
    pub star_magnitude: f64,
    pub body_longitude: f64,
    pub orb: f64,
    pub is_visible: bool,
    pub max_altitude: f64,
    pub is_qualified: bool,
    #[serde(default)]
    pub qualification_status: StarQualificationStatus,
    pub qualification_reason: String,
    pub nature: String,
    pub meaning: String,
}

/// Compute the 31 elite traditional fixed star positions and horizon visibility at a given JD (TT).
pub fn calculate_traditional_fixed_stars(
    jd_tt: f64,
    observer_lat: f64,
    obliquity_deg: f64,
) -> Vec<FixedStarInfo> {
    let eps_rad = obliquity_deg.to_radians();

    TRADITIONAL_STARS
        .iter()
        .map(|def| {
            let (raw_lon, lat) = mean_ecliptic_of_date(&def.star, jd_tt);
            let lon = raw_lon.rem_euclid(360.0);
            let (sign_index, sign_degree) = longitude_to_sign_and_degree(lon);

            let sin_dec = lat.to_radians().sin() * eps_rad.cos()
                + lat.to_radians().cos() * eps_rad.sin() * lon.to_radians().sin();
            let dec = sin_dec.clamp(-1.0, 1.0).asin().to_degrees();
            let max_altitude = 90.0 - (observer_lat - dec).abs();

            FixedStarInfo {
                name: def.name.to_string(),
                korean_name: def.korean_name.to_string(),
                longitude: lon,
                latitude: lat,
                magnitude: def.magnitude,
                sign_index,
                sign_degree,
                declination: dec,
                is_visible: max_altitude > 0.0,
                max_altitude,
                nature: def.nature.to_string(),
                meaning: def.meaning.to_string(),
            }
        })
        .collect()
}

fn evaluate_star_qualification(star: &FixedStarInfo, orb: f64) -> StarQualificationStatus {
    if !star.is_visible {
        return StarQualificationStatus::BelowHorizon;
    }
    let abs_lat = star.latitude.abs();
    let is_first_mag = star.magnitude <= 1.5;
    let is_algol = star.name == "Algol";

    if abs_lat <= 10.0 {
        if orb <= 1.5 {
            StarQualificationStatus::QualifiedZodiacal
        } else {
            StarQualificationStatus::OrbExceededZodiacal
        }
    } else if abs_lat <= 30.0 {
        if is_first_mag || is_algol {
            if orb <= 1.2 {
                StarQualificationStatus::QualifiedMidLatitudeFirstMagOrKey
            } else {
                StarQualificationStatus::OrbExceededMidLatitudeFirstMag
            }
        } else if orb <= 1.0 {
            StarQualificationStatus::QualifiedMidLatitudeSecondMag
        } else {
            StarQualificationStatus::OrbExceededMidLatitudeSecondMag
        }
    } else if is_first_mag {
        if orb <= 1.0 {
            StarQualificationStatus::QualifiedHighLatitudeFirstMag
        } else {
            StarQualificationStatus::OrbExceededHighLatitudeFirstMag
        }
    } else {
        StarQualificationStatus::ExcludedHighLatitudeFaint
    }
}

/// Detect conjunctions between chart bodies and fixed stars within `max_orb`.
pub fn detect_fixed_star_conjunctions(
    stars: &[FixedStarInfo],
    bodies: &[(&str, f64)],
    max_orb: f64,
) -> Vec<FixedStarConjunction> {
    let mut conjunctions = Vec::new();

    for star in stars {
        for &(body_name, body_lon) in bodies {
            let diff = (star.longitude - body_lon.rem_euclid(360.0)).abs();
            let orb = if diff > 180.0 { 360.0 - diff } else { diff };

            if orb <= max_orb {
                let status = evaluate_star_qualification(star, orb);
                conjunctions.push(FixedStarConjunction {
                    star_name: star.name.clone(),
                    korean_name: star.korean_name.clone(),
                    body_name: body_name.to_string(),
                    star_longitude: star.longitude,
                    star_latitude: star.latitude,
                    star_magnitude: star.magnitude,
                    body_longitude: body_lon,
                    orb,
                    is_visible: star.is_visible,
                    max_altitude: star.max_altitude,
                    is_qualified: status.is_qualified(),
                    qualification_status: status,
                    qualification_reason: status.english_label().to_string(),
                    nature: star.nature.clone(),
                    meaning: star.meaning.clone(),
                });
            }
        }
    }

    conjunctions
}

/// Bundled astronomical and angle parameters for fixed-star catalog and conjunction evaluation.
#[derive(Debug, Clone, Copy)]
pub struct FixedStarChartInput<'a> {
    pub jd_tt: f64,
    pub observer_lat: f64,
    pub obliquity_deg: f64,
    pub planet_pos_tuples: &'a [(&'a str, f64)],
    pub ascendant: f64,
    pub midheaven: f64,
    pub max_orb: f64,
}

/// Compute all 31 elite fixed stars and conjunctions against `planet_pos_tuples` plus the 4 angles (`ASC, MC, DSC, IC`).
pub fn compute_chart_fixed_star_bundle(
    input: &FixedStarChartInput<'_>,
) -> (Vec<FixedStarInfo>, Vec<FixedStarConjunction>) {
    let stars = calculate_traditional_fixed_stars(input.jd_tt, input.observer_lat, input.obliquity_deg);
    let dsc = (input.ascendant + 180.0).rem_euclid(360.0);
    let ic = (input.midheaven + 180.0).rem_euclid(360.0);
    let mut check_bodies = Vec::with_capacity(input.planet_pos_tuples.len() + 4);
    check_bodies.extend_from_slice(input.planet_pos_tuples);
    check_bodies.push(("Ascendant", input.ascendant));
    check_bodies.push(("Midheaven", input.midheaven));
    check_bodies.push(("Descendant", dsc));
    check_bodies.push(("Imum Coeli", ic));
    let conjunctions = detect_fixed_star_conjunctions(&stars, &check_bodies, input.max_orb);
    (stars, conjunctions)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_elite_fixed_stars_catalog() {
        let stars = calculate_traditional_fixed_stars(2_447_965.677_778, 37.5665, 23.4425);
        assert_eq!(stars.len(), 31);

        let behenian = [
            "Algol", "Alcyone (Pleiades)", "Aldebaran", "Capella", "Sirius",
            "Procyon", "Regulus", "Algorab", "Spica", "Alkaid",
            "Arcturus", "Alphecca", "Antares", "Vega", "Deneb Algedi",
        ];
        for b in behenian {
            assert!(stars.iter().any(|s| s.name == b), "Missing Behenian star: {}", b);
        }

        let sirius = stars.iter().find(|s| s.name == "Sirius").unwrap();
        assert!(sirius.is_visible && sirius.max_altitude > 30.0);
        let canopus = stars.iter().find(|s| s.name == "Canopus").unwrap();
        assert!(!canopus.is_visible && canopus.max_altitude < 0.0);
        let achernar = stars.iter().find(|s| s.name == "Achernar").unwrap();
        assert!(!achernar.is_visible && achernar.max_altitude < 0.0);
    }

    #[test]
    fn test_fixed_star_qualification_filters_and_zodiacal_orb_limit() {
        let stars = calculate_traditional_fixed_stars(2_447_965.677_778, 37.5665, 23.4425);

        let alkaid = stars.iter().find(|s| s.name == "Alkaid").unwrap();
        let conj = detect_fixed_star_conjunctions(&stars, &[("Imum Coeli", alkaid.longitude + 0.3)], 1.5);
        let alkaid_c = conj.iter().find(|c| c.star_name == "Alkaid").unwrap();
        assert!(!alkaid_c.is_qualified);
        assert_eq!(alkaid_c.qualification_status, StarQualificationStatus::ExcludedHighLatitudeFaint);

        let canopus = stars.iter().find(|s| s.name == "Canopus").unwrap();
        let canopus_c = detect_fixed_star_conjunctions(&stars, &[("Ascendant", canopus.longitude + 0.2)], 1.5)
            .into_iter().find(|c| c.star_name == "Canopus").unwrap();
        assert!(!canopus_c.is_qualified);
        assert_eq!(canopus_c.qualification_status, StarQualificationStatus::BelowHorizon);

        let regulus = stars.iter().find(|s| s.name == "Regulus").unwrap();
        let reg_ok = detect_fixed_star_conjunctions(&stars, &[("Midheaven", regulus.longitude + 0.8)], 2.0)
            .into_iter().find(|c| c.star_name == "Regulus").unwrap();
        assert!(reg_ok.is_qualified);
        assert_eq!(reg_ok.qualification_status, StarQualificationStatus::QualifiedZodiacal);

        // Regression: zodiacal stars with 1.5° < orb <= 2.0° must be disqualified, not qualified.
        let reg_wide = detect_fixed_star_conjunctions(&stars, &[("Midheaven", regulus.longitude + 1.8)], 2.0)
            .into_iter().find(|c| c.star_name == "Regulus").unwrap();
        assert!(!reg_wide.is_qualified);
        assert_eq!(reg_wide.qualification_status, StarQualificationStatus::OrbExceededZodiacal);

        let sirius = stars.iter().find(|s| s.name == "Sirius").unwrap();
        let sirius_c = detect_fixed_star_conjunctions(&stars, &[("Ascendant", sirius.longitude + 0.5)], 1.5)
            .into_iter().find(|c| c.star_name == "Sirius").unwrap();
        assert!(sirius_c.is_qualified);
        assert_eq!(sirius_c.qualification_status, StarQualificationStatus::QualifiedHighLatitudeFirstMag);
    }
}
