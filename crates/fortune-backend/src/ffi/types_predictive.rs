//! Typed UniFFI Records for Western Predictive Astrology requests and outputs.

use fortune_core::western::determine_house;
use fortune_core::western::predictive::{
    AnnualProfectionResult, PlanetaryReturnResult, PredictiveAspect, PredictiveSuite,
    PrimaryDirectionContact, ProgressedBody, ReturnAspectContact, SecondaryProgressionResult,
    SolarArcBody, SolarArcResult, SolarReturnResult, TransitContact,
};

use super::types_western::FfiWesternHouseSystem;

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiPredictiveSuiteRequest {
    pub target_year: i32,
    pub target_month: i32,
    pub target_day: i32,
    pub target_hour: Option<i32>,
    pub target_minute: Option<i32>,
    pub house_system: Option<FfiWesternHouseSystem>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiDirectCalcRequest {
    pub year: i32,
    pub month: i32,
    pub day: i32,
    pub hour: i32,
    pub minute: i32,
    pub second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub is_male: bool,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiBodyPositionInput {
    pub name: String,
    pub longitude: f64,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiProfectionRequest {
    pub birth_date: super::types_crud_saju::FfiCalendarDate,
    pub target_date: super::types_crud_saju::FfiCalendarDate,
    pub natal_ascendant: f64,
    pub natal_planets: Vec<FfiBodyPositionInput>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiSolarArcRequest {
    pub birth_date: super::types_crud_saju::FfiCalendarDate,
    pub target_date: super::types_crud_saju::FfiCalendarDate,
    pub natal_planets: Vec<FfiBodyPositionInput>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiAnnualProfection {
    pub target_age: i32,
    pub target_year: i32,
    pub profected_house: i32,
    pub profected_sign_index: i32,
    pub profected_sign_name: String,
    pub lord_of_the_year: String,
    pub active_natal_planets: Vec<String>,
}

impl From<AnnualProfectionResult> for FfiAnnualProfection {
    fn from(p: AnnualProfectionResult) -> Self {
        Self {
            target_age: p.target_age as i32,
            target_year: p.target_year,
            profected_house: i32::from(p.profected_house),
            profected_sign_index: i32::from(p.profected_sign_index),
            profected_sign_name: p.profected_sign_name,
            lord_of_the_year: p.lord_of_the_year,
            active_natal_planets: p.active_natal_planets,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiSolarArcBody {
    pub name: String,
    pub natal_longitude: f64,
    pub directed_longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
}

impl From<SolarArcBody> for FfiSolarArcBody {
    fn from(b: SolarArcBody) -> Self {
        Self {
            name: b.name,
            natal_longitude: b.natal_longitude,
            directed_longitude: b.directed_longitude,
            sign_index: i32::from(b.sign_index),
            sign_degree: b.sign_degree,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiPredictiveAspect {
    pub moving_body: String,
    pub natal_body: String,
    pub aspect_type: String,
    pub orb: f64,
    pub is_applying: bool,
}

impl From<PredictiveAspect> for FfiPredictiveAspect {
    fn from(a: PredictiveAspect) -> Self {
        Self {
            moving_body: a.moving_body,
            natal_body: a.natal_body,
            aspect_type: a.aspect_type,
            orb: a.orb,
            is_applying: a.is_applying,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiSolarArcResult {
    pub arc_degrees: f64,
    pub directed_planets: Vec<FfiSolarArcBody>,
    pub contacts: Vec<FfiPredictiveAspect>,
}

impl From<SolarArcResult> for FfiSolarArcResult {
    fn from(r: SolarArcResult) -> Self {
        Self {
            arc_degrees: r.arc_degrees,
            directed_planets: r.directed_planets.into_iter().map(Into::into).collect(),
            contacts: r.contacts.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiProgressedBody {
    pub name: String,
    pub progressed_longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub is_retrograde: bool,
    pub house_number: i32,
}

impl FfiProgressedBody {
    fn from_body_and_cusps(b: ProgressedBody, cusps: Option<&[f64; 12]>) -> Self {
        let house_number = cusps.map_or(1, |c| i32::from(determine_house(b.progressed_longitude, c)));
        Self {
            name: b.name,
            progressed_longitude: b.progressed_longitude,
            sign_index: i32::from(b.sign_index),
            sign_degree: b.sign_degree,
            is_retrograde: b.is_retrograde,
            house_number,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiSecondaryProgression {
    pub progressed_date_utc: String,
    pub elapsed_tropical_years: f64,
    pub progressed_lunar_phase: String,
    pub planets: Vec<FfiProgressedBody>,
    pub contacts: Vec<FfiPredictiveAspect>,
}

impl From<SecondaryProgressionResult> for FfiSecondaryProgression {
    fn from(s: SecondaryProgressionResult) -> Self {
        Self {
            progressed_date_utc: s.progressed_date_utc,
            elapsed_tropical_years: s.elapsed_tropical_years,
            progressed_lunar_phase: s.progressed_lunar_phase,
            planets: s.planets.into_iter().map(|b| FfiProgressedBody::from_body_and_cusps(b, None)).collect(),
            contacts: s.contacts.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiReturnAspectContact {
    pub return_point: String,
    pub return_longitude: f64,
    pub natal_point: String,
    pub natal_longitude: f64,
    pub aspect_type: String,
    pub orb: f64,
    pub is_applying: bool,
}

impl From<ReturnAspectContact> for FfiReturnAspectContact {
    fn from(a: ReturnAspectContact) -> Self {
        Self {
            return_point: a.return_point,
            return_longitude: a.return_longitude,
            natal_point: a.natal_point,
            natal_longitude: a.natal_longitude,
            aspect_type: a.aspect_type,
            orb: a.orb,
            is_applying: a.is_applying,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiSolarReturn {
    pub return_year: i32,
    pub return_date_utc: String,
    pub exact_jd_ut1: f64,
    pub sun_longitude: f64,
    pub ascendant: f64,
    pub midheaven: f64,
    pub house_cusps: Vec<f64>,
    pub planets: Vec<FfiProgressedBody>,
    pub natal_aspects: Vec<FfiReturnAspectContact>,
}

impl From<SolarReturnResult> for FfiSolarReturn {
    fn from(r: SolarReturnResult) -> Self {
        let cusps = r.house_cusps;
        Self {
            return_year: r.return_year,
            return_date_utc: r.return_date_utc,
            exact_jd_ut1: r.exact_jd_ut1,
            sun_longitude: r.sun_longitude,
            ascendant: r.ascendant,
            midheaven: r.midheaven,
            house_cusps: cusps.to_vec(),
            planets: r.planets.into_iter().map(|b| FfiProgressedBody::from_body_and_cusps(b, Some(&cusps))).collect(),
            natal_aspects: r.natal_aspects.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiPlanetaryReturn {
    pub target_year: i32,
    pub return_body: String,
    pub return_date_utc: String,
    pub exact_jd_ut1: f64,
    pub body_longitude: f64,
    pub is_retrograde: bool,
    pub speed: f64,
    pub ascendant: f64,
    pub midheaven: f64,
    pub house_cusps: Vec<f64>,
    pub return_planets: Vec<FfiProgressedBody>,
    pub natal_aspects: Vec<FfiReturnAspectContact>,
    pub return_internal_aspects: Vec<FfiPredictiveAspect>,
}

impl From<PlanetaryReturnResult> for FfiPlanetaryReturn {
    fn from(r: PlanetaryReturnResult) -> Self {
        let cusps = r.house_cusps;
        Self {
            target_year: r.target_year,
            return_body: r.return_body,
            return_date_utc: r.return_date_utc,
            exact_jd_ut1: r.exact_jd_ut1,
            body_longitude: r.body_longitude,
            is_retrograde: r.is_retrograde,
            speed: r.speed,
            ascendant: r.ascendant,
            midheaven: r.midheaven,
            house_cusps: cusps.to_vec(),
            return_planets: r.return_planets.into_iter().map(|b| FfiProgressedBody::from_body_and_cusps(b, Some(&cusps))).collect(),
            natal_aspects: r.natal_aspects.into_iter().map(Into::into).collect(),
            return_internal_aspects: r.return_internal_aspects.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiTransitContact {
    pub transiting_planet: String,
    pub transiting_longitude: f64,
    pub natal_planet: String,
    pub natal_longitude: f64,
    pub aspect_type: String,
    pub orb: f64,
    pub is_applying: bool,
}

impl From<TransitContact> for FfiTransitContact {
    fn from(t: TransitContact) -> Self {
        Self {
            transiting_planet: t.transiting_planet,
            transiting_longitude: t.transiting_longitude,
            natal_planet: t.natal_planet,
            natal_longitude: t.natal_longitude,
            aspect_type: t.aspect_type,
            orb: t.orb,
            is_applying: t.is_applying,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiPrimaryDirectionContact {
    pub promittor: String,
    pub significator: String,
    pub aspect_type: String,
    pub is_converse: bool,
    pub direction_arc_deg: f64,
    pub realization_age: f64,
}

impl From<PrimaryDirectionContact> for FfiPrimaryDirectionContact {
    fn from(p: PrimaryDirectionContact) -> Self {
        Self {
            promittor: p.promittor,
            significator: p.significator,
            aspect_type: p.aspect_type,
            is_converse: p.is_converse,
            direction_arc_deg: p.direction_arc_deg,
            realization_age: p.realization_age,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiPredictiveSuite {
    pub target_year: i32,
    pub target_month: i32,
    pub target_day: i32,
    pub target_hour: i32,
    pub target_minute: i32,
    pub age: i32,
    pub profection: FfiAnnualProfection,
    pub solar_arc: FfiSolarArcResult,
    pub secondary_progression: Option<FfiSecondaryProgression>,
    pub solar_return: Option<FfiSolarReturn>,
    pub planetary_returns: Vec<FfiPlanetaryReturn>,
    pub transits: Vec<FfiTransitContact>,
    pub primary_directions: Vec<FfiPrimaryDirectionContact>,
}

impl From<PredictiveSuite> for FfiPredictiveSuite {
    fn from(s: PredictiveSuite) -> Self {
        Self {
            target_year: s.target_year,
            target_month: s.target_month as i32,
            target_day: s.target_day as i32,
            target_hour: s.target_hour as i32,
            target_minute: s.target_minute as i32,
            age: s.age as i32,
            profection: s.profection.into(),
            solar_arc: s.solar_arc.into(),
            secondary_progression: s.secondary_progression.map(Into::into),
            solar_return: s.solar_return.map(Into::into),
            planetary_returns: s.planetary_returns.into_iter().map(Into::into).collect(),
            transits: s.transits.into_iter().map(Into::into).collect(),
            primary_directions: s.primary_directions.into_iter().map(Into::into).collect(),
        }
    }
}
