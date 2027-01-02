//! Typed UniFFI Records for William Lilly Medieval datasets.

use fortune_core::western::almuten::HouseCuspDignity;
use fortune_core::western::antiscia::AntiscionPoint;
use fortune_core::western::aspects::TraditionalAspect;
use fortune_core::western::dignity::PlanetDignityReport;
use fortune_core::western::fixed_stars::{FixedStarConjunction, FixedStarInfo};
use fortune_core::western::hours::PlanetaryHoursReport;
use fortune_core::western::moon::MoonCondition;
use fortune_core::western::parts::ArabicPart;
use fortune_core::western::reception::{MutualReception, PerfectionReport};
use fortune_core::western::syzygy::PrenatalSyzygy;
use fortune_core::western::WesternTraditionalData;

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiPlanetDignity {
    pub planet: String,
    pub longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub house_number: i32,
    pub is_in_domicile: bool,
    pub is_in_exaltation: bool,
    pub is_in_triplicity: bool,
    pub is_in_term: bool,
    pub is_in_face: bool,
    pub is_in_detriment: bool,
    pub is_in_fall: bool,
    pub is_peregrine: bool,
    pub essential_score: i32,
    pub accidental_score: i32,
    pub total_lilly_score: i32,
    pub accidental_factors: Vec<String>,
}

impl_ffi_record_from!(PlanetDignityReport => FfiPlanetDignity, |d| {
    copy: [
        longitude, sign_degree, is_in_domicile, is_in_exaltation, is_in_triplicity, is_in_term,
        is_in_face, is_in_detriment, is_in_fall, is_peregrine, essential_score, accidental_score,
        total_lilly_score, accidental_factors,
    ],
    i32_from: [sign_index, house_number],
    map: { planet: d.planet.name().to_string() },
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiMoonCondition {
    pub is_void_of_course: bool,
    pub is_via_combusta: bool,
    pub is_in_tincture_exception: bool,
    pub lunar_phase_name: String,
    pub is_waxing: bool,
    pub elongation_deg: f64,
    pub next_applying_aspect: Option<String>,
}

impl_ffi_record_from!(MoonCondition => FfiMoonCondition, |m| {
    copy: [
        is_void_of_course, is_via_combusta, is_in_tincture_exception, lunar_phase_name,
        is_waxing, elongation_deg, next_applying_aspect,
    ],
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiPlanetaryHours {
    pub day_ruler: String,
    pub hour_ruler: String,
    pub hour_number: i32,
    pub is_day_hour: bool,
    pub is_radical: bool,
    pub radicality_reason: String,
    pub considerations: Vec<String>,
}

impl_ffi_record_from!(PlanetaryHoursReport => FfiPlanetaryHours, |p| {
    copy: [day_ruler, hour_ruler, is_day_hour, is_radical, radicality_reason, considerations],
    i32_from: [hour_number],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiTraditionalAspect {
    pub planet1: String,
    pub planet2: String,
    pub aspect_type: String,
    pub exact_angle: f64,
    pub actual_angle: f64,
    pub orb: f64,
    pub max_allowed_orb: f64,
    pub is_applying: bool,
    pub is_partile: bool,
    pub degrees_to_perfection: f64,
}

impl_ffi_record_from!(TraditionalAspect => FfiTraditionalAspect, |a| {
    copy: [
        planet1, planet2, aspect_type, exact_angle, actual_angle, orb, max_allowed_orb,
        is_applying, is_partile, degrees_to_perfection,
    ],
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiMutualReception {
    pub planet1: String,
    pub planet2: String,
    pub reception_type: String,
    pub description: String,
}

impl_ffi_record_from!(MutualReception => FfiMutualReception, |r| {
    copy: [planet1, planet2, reception_type, description],
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiPerfectionReport {
    pub translation_of_light: Vec<String>,
    pub collection_of_light: Vec<String>,
    pub besiegement: Vec<String>,
}

impl_ffi_record_from!(PerfectionReport => FfiPerfectionReport, |p| {
    copy: [translation_of_light, collection_of_light, besiegement],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiAntisciaPoint {
    pub body_name: String,
    pub true_longitude: f64,
    pub antiscion_longitude: f64,
    pub antiscion_sign_index: i32,
    pub antiscion_degree: f64,
    pub contra_antiscion_longitude: f64,
}

impl_ffi_record_from!(AntiscionPoint => FfiAntisciaPoint, |a| {
    copy: [body_name, true_longitude, antiscion_longitude, antiscion_degree, contra_antiscion_longitude],
    i32_from: [antiscion_sign_index],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiHouseCuspDignity {
    pub house_number: i32,
    pub cusp_degree: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub domicile: String,
    pub exaltation: Option<String>,
    pub triplicity: String,
    pub term: String,
    pub face: String,
    pub almuten: String,
    pub almuten_score: i32,
}

impl_ffi_record_from!(HouseCuspDignity => FfiHouseCuspDignity, |c| {
    copy: [cusp_degree, sign_degree, domicile, exaltation, triplicity, term, face, almuten, almuten_score],
    i32_from: [house_number, sign_index],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiArabicPart {
    pub name: String,
    pub longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub house_number: i32,
    pub ruler: String,
    pub formula: String,
}

impl_ffi_record_from!(ArabicPart => FfiArabicPart, |p| {
    copy: [name, longitude, sign_degree, ruler, formula],
    i32_from: [sign_index, house_number],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiFixedStarConjunction {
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
    pub qualification_reason: String,
    pub nature: String,
    pub meaning: String,
}

impl_ffi_record_from!(FixedStarConjunction => FfiFixedStarConjunction, |s| {
    copy: [
        star_name, korean_name, body_name, star_longitude, star_latitude, star_magnitude,
        body_longitude, orb, is_visible, max_altitude, is_qualified, qualification_reason,
        nature, meaning,
    ],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiFixedStarInfo {
    pub name: String,
    pub korean_name: String,
    pub longitude: f64,
    pub latitude: f64,
    pub magnitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub declination: f64,
    pub is_visible: bool,
    pub max_altitude: f64,
    pub nature: String,
    pub meaning: String,
}

impl_ffi_record_from!(FixedStarInfo => FfiFixedStarInfo, |s| {
    copy: [name, korean_name, longitude, latitude, magnitude, sign_degree, declination, is_visible, max_altitude, nature, meaning],
    i32_from: [sign_index],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiPrenatalSyzygy {
    pub syzygy_type: String,
    pub exact_datetime_utc: String,
    pub exact_jd_ut1: f64,
    pub longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub sun_longitude: f64,
    pub moon_longitude: f64,
}

impl_ffi_record_from!(PrenatalSyzygy => FfiPrenatalSyzygy, |s| {
    copy: [syzygy_type, exact_datetime_utc, exact_jd_ut1, longitude, sign_degree, sun_longitude, moon_longitude],
    i32_from: [sign_index],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiWesternTraditionalData {
    pub planet_dignities: Vec<FfiPlanetDignity>,
    pub moon_condition: FfiMoonCondition,
    pub planetary_hours: FfiPlanetaryHours,
    pub traditional_aspects: Vec<FfiTraditionalAspect>,
    pub antiscia: Vec<FfiAntisciaPoint>,
    pub mutual_receptions: Vec<FfiMutualReception>,
    pub perfection: FfiPerfectionReport,
    pub cusp_dignities: Vec<FfiHouseCuspDignity>,
    pub arabic_parts: Vec<FfiArabicPart>,
    pub fixed_stars: Vec<FfiFixedStarInfo>,
    pub fixed_star_conjunctions: Vec<FfiFixedStarConjunction>,
    pub prenatal_syzygy: Option<FfiPrenatalSyzygy>,
}

impl_ffi_record_from!(WesternTraditionalData => FfiWesternTraditionalData, |t| {
    into: [moon_condition, planetary_hours, perfection],
    opt_into: [prenatal_syzygy],
    vec_into: [
        planet_dignities, traditional_aspects, antiscia, mutual_receptions,
        cusp_dignities, arabic_parts, fixed_stars, fixed_star_conjunctions,
    ],
});
