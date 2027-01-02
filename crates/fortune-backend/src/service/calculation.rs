use chrono::NaiveDate;
use fortune_core::celestial::{
    normalize_western_body_name, CalendarDate, CalendarDateTime, GeoCoordinate,
};
use fortune_core::western::predictive::{
    calculate_annual_profection, calculate_predictive_suite_with_options, calculate_solar_arc,
    calculate_solar_arc_detailed, AnnualProfectionResult, NatalPredictiveContext, PredictiveSuite,
    PredictiveTarget, SolarArcBody, SolarArcResult,
};
use fortune_core::{
    calculate_fortune, calculate_fortune_saju, calculate_fortune_vedic, calculate_fortune_western,
    lookup_timezone_id, resolve_fortune_context, EphemerisSnapshot, FortuneCalculationInput,
    FortuneCalculationOutput, Gender, SajuCalculationOutput, TimezoneResolution,
    VedicCalculationOutput, WesternCalculationOutput, WesternHouseSystem,
};

use crate::models::{
    parse_core_gender, CalculationOptions, Profile, VALID_YEAR_MAX, VALID_YEAR_MIN,
};
use crate::repository::ProfileRepositoryTrait;
use super::{validate_datetime_and_coords, FortuneBackendError, FortuneBackendService};

/// Request payload for computing a profile's unified predictive suite.
#[derive(Debug, Clone, Copy)]
pub struct PredictiveSuiteRequest<'a> {
    pub profile_id: &'a str,
    pub target_year: i32,
    pub target_month: u32,
    pub target_day: u32,
    pub target_hour: Option<u32>,
    pub target_minute: Option<u32>,
    pub house_system: Option<WesternHouseSystem>,
}

pub(crate) fn profile_to_input(
    profile: &Profile,
    options: CalculationOptions,
) -> FortuneCalculationInput {
    let mut input = FortuneCalculationInput::new(
        fortune_core::CalendarDateTime::new(
            profile.birth_year,
            profile.birth_month,
            profile.birth_day,
            profile.birth_hour,
            profile.birth_minute,
            profile.birth_second,
        ),
        fortune_core::GeoCoordinate::new(profile.latitude, profile.longitude),
        parse_core_gender(&profile.gender),
    );
    input.timezone_id = Some(profile.timezone_id.clone());
    options.apply_to(&mut input);
    input
}

pub(crate) fn compute_predictive_from_ephem(
    profile: &Profile,
    input: &FortuneCalculationInput,
    ephem: &EphemerisSnapshot,
    req: &PredictiveSuiteRequest<'_>,
) -> PredictiveSuite {
    let house_sys = input.western_house_system.unwrap_or_default().to_vedaksha_system();
    let house_result = fortune_core::western::compute_houses(
        ephem.ramc,
        profile.latitude,
        ephem.true_obliquity_deg,
        house_sys,
    );
    let normalized: Vec<(String, f64)> = ephem
        .bodies
        .iter()
        .map(|b| (normalize_western_body_name(&b.name), b.tropical_longitude))
        .collect();
    let natal_planets: Vec<(&str, f64)> = normalized.iter().map(|(n, l)| (n.as_str(), *l)).collect();

    let natal = NatalPredictiveContext {
        birth_dt: input.local_datetime(),
        location: input.location(),
        timezone_id: Some(&profile.timezone_id),
        ascendant: house_result.asc,
        midheaven: house_result.mc,
        planets: &natal_planets,
        true_obliquity_deg: Some(ephem.true_obliquity_deg),
    };
    let target = PredictiveTarget {
        date: CalendarDate::new(req.target_year, req.target_month, req.target_day),
        hour: req.target_hour,
        minute: req.target_minute,
        house_system: Some(house_sys),
    };
    calculate_predictive_suite_with_options(&natal, target, input.ephemeris_options)
}

pub(crate) fn validate_predictive_request(
    req: &PredictiveSuiteRequest<'_>,
) -> Result<(), FortuneBackendError> {
    if !(VALID_YEAR_MIN..=VALID_YEAR_MAX).contains(&req.target_year) {
        return Err(FortuneBackendError::ValidationError(format!(
            "Target year must be between {VALID_YEAR_MIN} and {VALID_YEAR_MAX}"
        )));
    }
    if NaiveDate::from_ymd_opt(req.target_year, req.target_month, req.target_day).is_none() {
        return Err(FortuneBackendError::ValidationError(format!(
            "Invalid target date: {:04}-{:02}-{:02}",
            req.target_year, req.target_month, req.target_day
        )));
    }
    if req.target_hour.is_some_and(|h| h > 23) || req.target_minute.is_some_and(|m| m > 59) {
        return Err(FortuneBackendError::ValidationError(
            "Target hour must be 0..=23 and minute 0..=59".into(),
        ));
    }
    Ok(())
}

/// Stateless direct full-domain chart calculation (no database connection required).
pub fn calculate_direct_chart(
    dt: CalendarDateTime,
    loc: GeoCoordinate,
    is_male: bool,
) -> Result<FortuneCalculationOutput, FortuneBackendError> {
    validate_datetime_and_coords(dt, loc)?;
    let mut input = FortuneCalculationInput::new(
        dt,
        loc,
        if is_male { Gender::Male } else { Gender::Female },
    );
    input.timezone_id = Some(
        lookup_timezone_id(loc.latitude, loc.longitude).unwrap_or_else(|_| "UTC".to_string()),
    );
    calculate_fortune(input).map_err(FortuneBackendError::CalculationError)
}

/// Stateless annual profection calculation (no database connection required).
pub fn compute_annual_profection(
    birth_date: CalendarDate,
    target_date: CalendarDate,
    natal_ascendant: f64,
    natal_planets: &[(&str, f64)],
) -> AnnualProfectionResult {
    calculate_annual_profection(birth_date, target_date, natal_ascendant, natal_planets)
}

/// Stateless Solar Arc calculation (no database connection required).
pub fn compute_solar_arc(
    birth_date: CalendarDate,
    target_date: CalendarDate,
    natal_planets: &[(&str, f64)],
) -> (f64, Vec<SolarArcBody>) {
    calculate_solar_arc(
        birth_date.year,
        birth_date.month,
        birth_date.day,
        target_date.year,
        target_date.month,
        target_date.day,
        natal_planets,
    )
}

/// Stateless Solar Arc calculation with aspect contacts (no database connection required).
pub fn compute_solar_arc_detailed(
    birth_date: CalendarDate,
    target_date: CalendarDate,
    natal_planets: &[(&str, f64)],
) -> SolarArcResult {
    calculate_solar_arc_detailed(
        birth_date.year,
        birth_date.month,
        birth_date.day,
        target_date.year,
        target_date.month,
        target_date.day,
        natal_planets,
    )
}

impl<P: ProfileRepositoryTrait, H, B> FortuneBackendService<P, H, B> {
    pub(crate) fn require_profile(&self, id: &str) -> Result<Profile, FortuneBackendError> {
        self.get_profile(id)?
            .ok_or_else(|| FortuneBackendError::NotFoundError(format!("Profile {} not found", id)))
    }

    pub(crate) fn resolve_profile_ephem(
        &self,
        id: &str,
        options: CalculationOptions,
    ) -> Result<(Profile, FortuneCalculationInput, TimezoneResolution, EphemerisSnapshot), FortuneBackendError> {
        let profile = self.require_profile(id)?;
        let input = profile_to_input(&profile, options);
        let (tz_res, ephem) = resolve_fortune_context(&input).map_err(FortuneBackendError::CalculationError)?;
        Ok((profile, input, tz_res, ephem))
    }

    pub fn calculate_profile_chart(&self, id: &str) -> Result<FortuneCalculationOutput, FortuneBackendError> {
        self.calculate_profile_with_options(id, CalculationOptions::default())
    }

    pub fn calculate_profile_chart_with_house(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<FortuneCalculationOutput, FortuneBackendError> {
        self.calculate_profile_with_options(id, CalculationOptions::with_house_system(house_system))
    }

    pub fn calculate_profile_with_options(
        &self,
        id: &str,
        options: CalculationOptions,
    ) -> Result<FortuneCalculationOutput, FortuneBackendError> {
        let profile = self.require_profile(id)?;
        calculate_fortune(profile_to_input(&profile, options))
            .map_err(FortuneBackendError::CalculationError)
    }

    pub fn calculate_profile_saju(&self, id: &str) -> Result<SajuCalculationOutput, FortuneBackendError> {
        let profile = self.require_profile(id)?;
        calculate_fortune_saju(profile_to_input(&profile, CalculationOptions::default()))
            .map_err(FortuneBackendError::CalculationError)
    }

    pub fn calculate_profile_western(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<WesternCalculationOutput, FortuneBackendError> {
        let profile = self.require_profile(id)?;
        calculate_fortune_western(profile_to_input(&profile, CalculationOptions::with_house_system(house_system)))
            .map_err(FortuneBackendError::CalculationError)
    }

    pub fn calculate_profile_vedic(&self, id: &str) -> Result<VedicCalculationOutput, FortuneBackendError> {
        let profile = self.require_profile(id)?;
        calculate_fortune_vedic(profile_to_input(&profile, CalculationOptions::default()))
            .map_err(FortuneBackendError::CalculationError)
    }

    pub fn calculate_profile_predictive_suite(
        &self,
        req: &PredictiveSuiteRequest<'_>,
    ) -> Result<PredictiveSuite, FortuneBackendError> {
        validate_predictive_request(req)?;
        let opts = CalculationOptions::with_house_system(req.house_system);
        let (profile, input, _, ephem) = self.resolve_profile_ephem(req.profile_id, opts)?;
        Ok(compute_predictive_from_ephem(&profile, &input, &ephem, req))
    }
}

impl<P, H, B> FortuneBackendService<P, H, B> {
    pub fn calculate_annual_profection(
        &self,
        birth_date: CalendarDate,
        target_date: CalendarDate,
        natal_ascendant: f64,
        natal_planets: &[(&str, f64)],
    ) -> AnnualProfectionResult {
        compute_annual_profection(birth_date, target_date, natal_ascendant, natal_planets)
    }

    pub fn calculate_solar_arc(
        &self,
        birth_date: CalendarDate,
        target_date: CalendarDate,
        natal_planets: &[(&str, f64)],
    ) -> (f64, Vec<SolarArcBody>) {
        compute_solar_arc(birth_date, target_date, natal_planets)
    }
}
