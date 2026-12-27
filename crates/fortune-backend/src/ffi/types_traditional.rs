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

impl From<PlanetDignityReport> for FfiPlanetDignity {
    fn from(d: PlanetDignityReport) -> Self {
        Self {
            planet: d.planet.name().to_string(),
            longitude: d.longitude,
            sign_index: i32::from(d.sign_index),
            sign_degree: d.sign_degree,
            house_number: i32::from(d.house_number),
            is_in_domicile: d.is_in_domicile,
            is_in_exaltation: d.is_in_exaltation,
            is_in_triplicity: d.is_in_triplicity,
            is_in_term: d.is_in_term,
            is_in_face: d.is_in_face,
            is_in_detriment: d.is_in_detriment,
            is_in_fall: d.is_in_fall,
            is_peregrine: d.is_peregrine,
            essential_score: d.essential_score,
            accidental_score: d.accidental_score,
            total_lilly_score: d.total_lilly_score,
            accidental_factors: d.accidental_factors,
        }
    }
}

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

impl From<MoonCondition> for FfiMoonCondition {
    fn from(m: MoonCondition) -> Self {
        Self {
            is_void_of_course: m.is_void_of_course,
            is_via_combusta: m.is_via_combusta,
            is_in_tincture_exception: m.is_in_tincture_exception,
            lunar_phase_name: m.lunar_phase_name,
            is_waxing: m.is_waxing,
            elongation_deg: m.elongation_deg,
            next_applying_aspect: m.next_applying_aspect,
        }
    }
}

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

impl From<PlanetaryHoursReport> for FfiPlanetaryHours {
    fn from(p: PlanetaryHoursReport) -> Self {
        Self {
            day_ruler: p.day_ruler,
            hour_ruler: p.hour_ruler,
            hour_number: i32::from(p.hour_number),
            is_day_hour: p.is_day_hour,
            is_radical: p.is_radical,
            radicality_reason: p.radicality_reason,
            considerations: p.considerations,
        }
    }
}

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

impl From<TraditionalAspect> for FfiTraditionalAspect {
    fn from(a: TraditionalAspect) -> Self {
        Self {
            planet1: a.planet1,
            planet2: a.planet2,
            aspect_type: a.aspect_type,
            exact_angle: a.exact_angle,
            actual_angle: a.actual_angle,
            orb: a.orb,
            max_allowed_orb: a.max_allowed_orb,
            is_applying: a.is_applying,
            is_partile: a.is_partile,
            degrees_to_perfection: a.degrees_to_perfection,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiMutualReception {
    pub planet1: String,
    pub planet2: String,
    pub reception_type: String,
    pub description: String,
}

impl From<MutualReception> for FfiMutualReception {
    fn from(r: MutualReception) -> Self {
        Self {
            planet1: r.planet1,
            planet2: r.planet2,
            reception_type: r.reception_type,
            description: r.description,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiPerfectionReport {
    pub translation_of_light: Vec<String>,
    pub collection_of_light: Vec<String>,
    pub besiegement: Vec<String>,
}

impl From<PerfectionReport> for FfiPerfectionReport {
    fn from(p: PerfectionReport) -> Self {
        Self {
            translation_of_light: p.translation_of_light,
            collection_of_light: p.collection_of_light,
            besiegement: p.besiegement,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiAntisciaPoint {
    pub body_name: String,
    pub true_longitude: f64,
    pub antiscion_longitude: f64,
    pub antiscion_sign_index: i32,
    pub antiscion_degree: f64,
    pub contra_antiscion_longitude: f64,
}

impl From<AntiscionPoint> for FfiAntisciaPoint {
    fn from(a: AntiscionPoint) -> Self {
        Self {
            body_name: a.body_name,
            true_longitude: a.true_longitude,
            antiscion_longitude: a.antiscion_longitude,
            antiscion_sign_index: i32::from(a.antiscion_sign_index),
            antiscion_degree: a.antiscion_degree,
            contra_antiscion_longitude: a.contra_antiscion_longitude,
        }
    }
}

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

impl From<HouseCuspDignity> for FfiHouseCuspDignity {
    fn from(c: HouseCuspDignity) -> Self {
        Self {
            house_number: i32::from(c.house_number),
            cusp_degree: c.cusp_degree,
            sign_index: i32::from(c.sign_index),
            sign_degree: c.sign_degree,
            domicile: c.domicile,
            exaltation: c.exaltation,
            triplicity: c.triplicity,
            term: c.term,
            face: c.face,
            almuten: c.almuten,
            almuten_score: c.almuten_score,
        }
    }
}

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

impl From<ArabicPart> for FfiArabicPart {
    fn from(p: ArabicPart) -> Self {
        Self {
            name: p.name,
            longitude: p.longitude,
            sign_index: i32::from(p.sign_index),
            sign_degree: p.sign_degree,
            house_number: i32::from(p.house_number),
            ruler: p.ruler,
            formula: p.formula,
        }
    }
}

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

impl From<FixedStarConjunction> for FfiFixedStarConjunction {
    fn from(s: FixedStarConjunction) -> Self {
        Self {
            star_name: s.star_name,
            korean_name: s.korean_name,
            body_name: s.body_name,
            star_longitude: s.star_longitude,
            star_latitude: s.star_latitude,
            star_magnitude: s.star_magnitude,
            body_longitude: s.body_longitude,
            orb: s.orb,
            is_visible: s.is_visible,
            max_altitude: s.max_altitude,
            is_qualified: s.is_qualified,
            qualification_reason: s.qualification_reason,
            nature: s.nature,
            meaning: s.meaning,
        }
    }
}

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

impl From<FixedStarInfo> for FfiFixedStarInfo {
    fn from(s: FixedStarInfo) -> Self {
        Self {
            name: s.name,
            korean_name: s.korean_name,
            longitude: s.longitude,
            latitude: s.latitude,
            magnitude: s.magnitude,
            sign_index: i32::from(s.sign_index),
            sign_degree: s.sign_degree,
            declination: s.declination,
            is_visible: s.is_visible,
            max_altitude: s.max_altitude,
            nature: s.nature,
            meaning: s.meaning,
        }
    }
}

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

impl From<PrenatalSyzygy> for FfiPrenatalSyzygy {
    fn from(s: PrenatalSyzygy) -> Self {
        Self {
            syzygy_type: s.syzygy_type,
            exact_datetime_utc: s.exact_datetime_utc,
            exact_jd_ut1: s.exact_jd_ut1,
            longitude: s.longitude,
            sign_index: i32::from(s.sign_index),
            sign_degree: s.sign_degree,
            sun_longitude: s.sun_longitude,
            moon_longitude: s.moon_longitude,
        }
    }
}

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

impl From<WesternTraditionalData> for FfiWesternTraditionalData {
    fn from(t: WesternTraditionalData) -> Self {
        Self {
            planet_dignities: t.planet_dignities.into_iter().map(Into::into).collect(),
            moon_condition: t.moon_condition.into(),
            planetary_hours: t.planetary_hours.into(),
            traditional_aspects: t.traditional_aspects.into_iter().map(Into::into).collect(),
            antiscia: t.antiscia.into_iter().map(Into::into).collect(),
            mutual_receptions: t.mutual_receptions.into_iter().map(Into::into).collect(),
            perfection: t.perfection.into(),
            cusp_dignities: t.cusp_dignities.into_iter().map(Into::into).collect(),
            arabic_parts: t.arabic_parts.into_iter().map(Into::into).collect(),
            fixed_stars: t.fixed_stars.into_iter().map(Into::into).collect(),
            fixed_star_conjunctions: t.fixed_star_conjunctions.into_iter().map(Into::into).collect(),
            prenatal_syzygy: t.prenatal_syzygy.map(Into::into),
        }
    }
}
