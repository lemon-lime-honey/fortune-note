//! 6 Western Predictive Astrology Techniques.
//!
//! 1. Annual Profections (1 year = 1 sign) — `profection`
//! 2. Solar Arc Directions (Arc of progressed Sun added to all natal bodies) — `progressions`
//! 3. Secondary Progressions (1 day = 1 year) — `progressions`
//! 4. Solar & Planetary Returns (Exact return moment solver) — `returns`
//! 5. Transits & Bounded Event Search — `transits`
//! 6. Primary Directions (Classical diurnal motion & Naibod key) — `primary_directions`

pub mod primary_directions;
pub mod profection;
pub mod progressions;
pub mod returns;
pub mod transits;

pub use crate::celestial::normalize_western_body_name;
pub use primary_directions::{
    ascensional_difference, calculate_primary_directions, ecliptic_to_equatorial,
    oblique_ascension, PrimaryDirectionContact, PRIMARY_DIRECTION_AGE_WINDOW_YEARS,
};
pub use profection::{
    calculate_annual_profection, calculate_zodiacal_releasing, zr_sign_minor_years,
    AnnualProfectionResult, ZodiacalReleasingResult, ZrPeriod,
};
pub use progressions::{
    calculate_secondary_progressions, calculate_solar_arc, calculate_solar_arc_detailed,
    PredictiveAspect, ProgressedBody, SecondaryProgressionResult, SolarArcBody, SolarArcResult,
    PREDICTIVE_CONTACT_ORB_DEG,
};
pub use returns::{
    calculate_planetary_return, calculate_solar_return, compute_return_natal_aspects,
    PlanetaryReturnRequest, PlanetaryReturnResult, ReturnAspectContact, SolarReturnResult,
};
pub use transits::{
    calculate_transits_with_options, calculate_transits_with_tz, find_in_orb_transit_days,
    find_in_orb_transit_days_with_options, find_transit_events, find_transit_events_with_options,
    matches_natal_target, InOrbTransitDay, TransitContact, TransitEventHit,
    TransitPlanetSnapshot, TransitSearchQuery, NATAL_CUSP_NAMES,
};

use serde::{Deserialize, Serialize};
use vedaksha::astro::houses::HouseSystem;

use crate::celestial::{
    completed_age, CalendarDate, CalendarDateTime, GeoCoordinate, MEAN_OBLIQUITY_J2000_DEG,
};
use crate::ephemeris::{EphemerisOptions, NodeMode};
use crate::timezone::resolve_local_to_utc_with_tz;
use crate::western::aspects::{is_aspect_applying, MAJOR_PTOLEMAIC_ASPECT_SPECS};
use returns::{calculate_planetary_return_from_natal, NatalReturnContext};

pub(crate) use crate::celestial::ZODIAC_SIGNS;

/// Maximum orb (degrees) for active transit-to-natal contacts.
pub const TRANSIT_MAX_ORB_DEG: f64 = 2.0;

/// Maximum orb (degrees) for planetary/solar return-to-natal contacts.
pub const RETURN_ASPECT_MAX_ORB_DEG: f64 = 2.0;

/// Default maximum arc window (degrees) for Primary Directions.
pub const PRIMARY_DIRECTION_MAX_ARC_DEG: f64 = 100.0;

pub(crate) fn find_aspect_with_target(
    lon1: f64,
    lon2: f64,
    max_orb: f64,
) -> Option<(&'static str, f64, f64)> {
    let diff = (lon1 - lon2).abs().rem_euclid(360.0);
    let shortest = if diff > 180.0 { 360.0 - diff } else { diff };
    for &(name, angle, _) in &MAJOR_PTOLEMAIC_ASPECT_SPECS {
        let orb = (shortest - angle).abs();
        if orb <= max_orb {
            return Some((name, angle, orb));
        }
    }
    None
}

pub(crate) struct RawPredictiveContact {
    pub moving_body: String,
    pub moving_longitude: f64,
    pub natal_body: String,
    pub natal_longitude: f64,
    pub aspect_type: &'static str,
    pub orb: f64,
    pub is_applying: bool,
}

/// Shared moving-to-natal Ptolemaic aspect contact scanner used across Transits, Returns,
/// Solar Arc Directions, and Secondary Progressions.
pub(crate) fn collect_moving_to_natal_contacts(
    moving_bodies: &[(&str, f64, f64)],
    natal_targets: &[(&str, f64)],
    max_orb: f64,
    skip_same_body: bool,
) -> Vec<RawPredictiveContact> {
    let mut contacts = Vec::new();
    for &(moving_raw, moving_lon, moving_speed) in moving_bodies {
        let moving_name = normalize_western_body_name(moving_raw);
        for &(natal_raw, natal_lon) in natal_targets {
            let natal_name = normalize_western_body_name(natal_raw);
            if skip_same_body && moving_name == natal_name {
                continue;
            }
            if let Some((asp, target_angle, orb)) =
                find_aspect_with_target(moving_lon, natal_lon, max_orb)
            {
                contacts.push(RawPredictiveContact {
                    moving_body: moving_name.clone(),
                    moving_longitude: moving_lon,
                    natal_body: natal_name,
                    natal_longitude: natal_lon,
                    aspect_type: asp,
                    orb,
                    is_applying: is_aspect_applying(
                        moving_lon,
                        moving_speed,
                        natal_lon,
                        0.0,
                        target_angle,
                    ),
                });
            }
        }
    }
    contacts
}

pub(crate) fn get_body_tropical_lon_and_speed(
    body: vedaksha::ephem::bodies::Body,
    jd: f64,
) -> Result<(f64, f64), String> {
    crate::ephemeris::body_tropical_longitude_and_speed(body, jd)
        .map_err(|e| format!("Body position failed: {e}"))
}

pub(crate) fn body_from_name_with_mode(
    name: &str,
    node_mode: NodeMode,
) -> Option<vedaksha::ephem::bodies::Body> {
    match name {
        "Sun" => Some(vedaksha::ephem::bodies::Body::Sun),
        "Moon" => Some(vedaksha::ephem::bodies::Body::Moon),
        "Mercury" => Some(vedaksha::ephem::bodies::Body::Mercury),
        "Venus" => Some(vedaksha::ephem::bodies::Body::Venus),
        "Mars" => Some(vedaksha::ephem::bodies::Body::Mars),
        "Jupiter" => Some(vedaksha::ephem::bodies::Body::Jupiter),
        "Saturn" => Some(vedaksha::ephem::bodies::Body::Saturn),
        "North Node" | "Rahu" => Some(node_mode.north_body()),
        "South Node" | "Ketu" => Some(node_mode.south_body()),
        _ => None,
    }
}

pub(crate) fn body_from_name(name: &str) -> Option<vedaksha::ephem::bodies::Body> {
    body_from_name_with_mode(name, NodeMode::True)
}

pub(crate) fn get_body_tropical_lon(body: vedaksha::ephem::bodies::Body, jd: f64) -> Result<f64, String> {
    get_body_tropical_lon_and_speed(body, jd).map(|(lon, _)| lon)
}

pub(crate) fn separation_error(lon_tr: f64, lon_nat: f64, target_sep: f64) -> f64 {
    let sep = (lon_tr - lon_nat).rem_euclid(360.0);
    (sep - target_sep + 540.0).rem_euclid(360.0) - 180.0
}

#[derive(Debug, Clone, Copy)]
pub(crate) struct SeparationBracket {
    pub left_t: f64,
    pub right_t: f64,
    pub left_e: f64,
}

#[derive(Debug, Clone, Copy)]
pub(crate) struct SeparationStepSample {
    pub left_t: f64,
    pub left_lon: f64,
    pub right_t: f64,
    pub right_lon: f64,
}

/// Detect whether `step` brackets a genuine zero-crossing of `separation_error`
/// (guarding against `±180°` branch wraparound) and solve the exact Julian Day via bisection.
pub(crate) fn detect_separation_crossing_jd(
    vbody: vedaksha::ephem::bodies::Body,
    step: SeparationStepSample,
    ref_lon: f64,
    target_sep: f64,
    max_iters: usize,
    tol_deg: f64,
) -> Option<f64> {
    let e0 = separation_error(step.left_lon, ref_lon, target_sep);
    let e1 = separation_error(step.right_lon, ref_lon, target_sep);
    if e0.abs() < 12.0 && e1.abs() < 12.0 && (e0 * e1 <= 0.0) && (e0 != e1) {
        let bracket = SeparationBracket {
            left_t: step.left_t,
            right_t: step.right_t,
            left_e: e0,
        };
        Some(bisect_body_separation_jd(vbody, bracket, ref_lon, target_sep, max_iters, tol_deg))
    } else {
        None
    }
}

/// Shared bisection root solver for the exact Julian Day when `body` crosses `target_sep` from `ref_lon`.
pub(crate) fn bisect_body_separation_jd(
    vbody: vedaksha::ephem::bodies::Body,
    mut bracket: SeparationBracket,
    ref_lon: f64,
    target_sep: f64,
    max_iters: usize,
    tol_deg: f64,
) -> f64 {
    for _ in 0..max_iters {
        let mid_t = (bracket.left_t + bracket.right_t) * 0.5;
        let Ok(mid_lon) = get_body_tropical_lon(vbody, mid_t) else {
            break;
        };
        let mid_e = separation_error(mid_lon, ref_lon, target_sep);
        if mid_e.abs() < tol_deg {
            return mid_t;
        }
        if bracket.left_e * mid_e <= 0.0 {
            bracket.right_t = mid_t;
        } else {
            bracket.left_t = mid_t;
            bracket.left_e = mid_e;
        }
    }
    (bracket.left_t + bracket.right_t) * 0.5
}

/// Natal chart context for unified predictive calculations.
pub struct NatalPredictiveContext<'a> {
    pub birth_dt: CalendarDateTime,
    pub location: GeoCoordinate,
    pub timezone_id: Option<&'a str>,
    pub ascendant: f64,
    pub midheaven: f64,
    pub planets: &'a [(&'a str, f64)],
    pub true_obliquity_deg: Option<f64>,
}

/// Target date/time and house configuration for predictive calculations.
#[derive(Debug, Clone, Copy)]
pub struct PredictiveTarget {
    pub date: CalendarDate,
    pub hour: Option<u32>,
    pub minute: Option<u32>,
    pub house_system: Option<HouseSystem>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PredictiveSuite {
    pub target_year: i32,
    pub target_month: u32,
    pub target_day: u32,
    pub target_hour: u32,
    pub target_minute: u32,
    pub age: u32,
    pub profection: AnnualProfectionResult,
    pub solar_arc: SolarArcResult,
    pub secondary_progression: Option<SecondaryProgressionResult>,
    pub solar_return: Option<SolarReturnResult>,
    #[serde(default)]
    pub planetary_returns: Vec<PlanetaryReturnResult>,
    pub transits: Vec<TransitContact>,
    pub primary_directions: Vec<PrimaryDirectionContact>,
}

const CLASSICAL_RETURN_BODIES: [&str; 7] = [
    "Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn",
];

fn compute_all_returns(
    natal: &NatalPredictiveContext<'_>,
    birth_utc_jd: f64,
    target_year: i32,
    all_natal_points: &[(&str, f64)],
    house_system: HouseSystem,
) -> (Option<SolarReturnResult>, Vec<PlanetaryReturnResult>) {
    let ctx = NatalReturnContext {
        birth_year: natal.birth_dt.year,
        birth_utc_jd,
        location: natal.location,
        target_year,
        all_natal_points,
        house_system,
        orb_limit: RETURN_ASPECT_MAX_ORB_DEG,
    };

    let mut planetary_returns = Vec::new();
    for body_name in CLASSICAL_RETURN_BODIES {
        let Some(&(_, natal_lon)) = natal.planets.iter().find(|(n, _)| n.eq_ignore_ascii_case(body_name)) else {
            continue;
        };
        if let Ok(mut rets) = calculate_planetary_return_from_natal(&ctx, body_name, natal_lon) {
            planetary_returns.append(&mut rets);
        }
    }

    // Derive Solar Return directly from the already-computed Sun return to avoid duplicate solver runs.
    let solar_return = planetary_returns
        .iter()
        .find(|r| r.return_body.eq_ignore_ascii_case("Sun"))
        .map(PlanetaryReturnResult::to_solar_return)
        .or_else(|| {
            calculate_solar_return(&PlanetaryReturnRequest {
                birth_dt: natal.birth_dt,
                location: natal.location,
                timezone_id: natal.timezone_id,
                target_year,
                return_body_name: "Sun",
                house_system: Some(house_system),
                aspect_max_orb: Some(RETURN_ASPECT_MAX_ORB_DEG),
            })
            .ok()
        });

    (solar_return, planetary_returns)
}

fn build_all_natal_points<'a>(natal: &NatalPredictiveContext<'a>) -> Vec<(&'a str, f64)> {
    let mut pts = Vec::with_capacity(natal.planets.len() + 2);
    pts.push(("ASC", natal.ascendant));
    pts.push(("MC", natal.midheaven));
    for &(name, lon) in natal.planets {
        if !name.eq_ignore_ascii_case("ASC") && !name.eq_ignore_ascii_case("MC") {
            pts.push((name, lon));
        }
    }
    pts
}

fn compute_natal_house_cusps(
    natal: &NatalPredictiveContext<'_>,
    h_sys: HouseSystem,
    eps: f64,
) -> [f64; 12] {
    if matches!(h_sys, HouseSystem::WholeSign) {
        let asc_sign = (natal.ascendant.rem_euclid(360.0) / 30.0).floor() as usize % 12;
        core::array::from_fn(|h| ((asc_sign + h) % 12) as f64 * 30.0)
    } else {
        let (ramc, _) = ecliptic_to_equatorial(natal.midheaven, eps);
        vedaksha::astro::houses::compute_houses(ramc, natal.location.latitude, eps, h_sys).cusps
    }
}

/// Compute all 6 predictive techniques using default ephemeris options (`NodeMode::True`, `TrueLahiri`).
pub fn calculate_predictive_suite(
    natal: &NatalPredictiveContext<'_>,
    target: PredictiveTarget,
) -> PredictiveSuite {
    calculate_predictive_suite_with_options(natal, target, EphemerisOptions::default())
}

/// Compute all 6 predictive techniques with explicit [`EphemerisOptions`] (propagating `NodeMode` to transits).
pub fn calculate_predictive_suite_with_options(
    natal: &NatalPredictiveContext<'_>,
    target: PredictiveTarget,
    ephemeris_options: EphemerisOptions,
) -> PredictiveSuite {
    let birth_utc_jd = resolve_local_to_utc_with_tz(natal.birth_dt, natal.location, natal.timezone_id)
        .map(|tz_res| tz_res.utc_datetime().to_julian_day())
        .unwrap_or_else(|_| natal.birth_dt.date().to_julian_day());
    let all_natal_points = build_all_natal_points(natal);
    let birth_date = natal.birth_dt.date();
    let h_sys = target.house_system.unwrap_or(HouseSystem::Regiomontanus);
    let eps = natal.true_obliquity_deg.unwrap_or(MEAN_OBLIQUITY_J2000_DEG);
    let natal_cusps = compute_natal_house_cusps(natal, h_sys, eps);

    let profection = calculate_annual_profection(birth_date, target.date, natal.ascendant, natal.planets);
    let solar_arc = progressions::calculate_solar_arc_detailed_from_birth_jd(
        birth_date, birth_utc_jd, target.date, natal.planets, &all_natal_points,
    );
    let secondary_progression = calculate_secondary_progressions(
        natal.birth_dt, natal.location, target.date, &all_natal_points, natal.timezone_id,
    )
    .ok()
    .map(|mut sp| {
        sp.house_cusps = Some(natal_cusps);
        sp
    });
    let (solar_return, planetary_returns) =
        compute_all_returns(natal, birth_utc_jd, target.date.year, &all_natal_points, h_sys);

    let target_hour = target.hour.unwrap_or(natal.birth_dt.hour);
    let target_minute = target.minute.unwrap_or(natal.birth_dt.minute);
    let transit_dt = CalendarDateTime::new(
        target.date.year, target.date.month, target.date.day, target_hour, target_minute, 0.0,
    );
    let transits = calculate_transits_with_options(
        transit_dt, natal.location, &all_natal_points, natal.timezone_id, ephemeris_options,
    )
    .unwrap_or_default();

    let (age, _) = completed_age(birth_date, target.date);
    let primary_directions = calculate_primary_directions(
        natal.planets, natal.ascendant, natal.midheaven, natal.location.latitude, eps, f64::from(age), PRIMARY_DIRECTION_MAX_ARC_DEG,
    );

    PredictiveSuite {
        target_year: target.date.year,
        target_month: target.date.month,
        target_day: target.date.day,
        target_hour,
        target_minute,
        age,
        profection,
        solar_arc,
        secondary_progression,
        solar_return,
        planetary_returns,
        transits,
        primary_directions,
    }
}

#[cfg(test)]
mod tests;
