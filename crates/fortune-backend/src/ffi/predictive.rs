//! UniFFI predictive calculation (typed Records) and v1 JSON backup export/import entrypoints.

use fortune_core::{CalendarDate, GeoCoordinate};

use crate::service::{
    calculate_direct_chart, compute_annual_profection, compute_solar_arc, PredictiveSuiteRequest,
};
use super::{
    parse_calendar_date, parse_calendar_datetime, validation_err, FfiAnnualProfection,
    FfiBodyPositionInput, FfiCalendarDate, FfiDirectCalcRequest, FfiFortuneCalculationOutput,
    FfiImportSummary, FfiPredictiveSuite, FfiPredictiveSuiteRequest, FfiProfectionRequest,
    FfiSolarArcRequest, FfiSolarArcResult, FortuneBackendFfiError, FortuneClient,
};

type ParsedDatesAndPlanets<'a> = (CalendarDate, CalendarDate, Vec<(&'a str, f64)>);

fn parse_dates_and_planets(
    birth: FfiCalendarDate,
    target: FfiCalendarDate,
    planets: &[FfiBodyPositionInput],
) -> Result<ParsedDatesAndPlanets<'_>, FortuneBackendFfiError> {
    let b = parse_calendar_date(birth.year, birth.month, birth.day)?;
    let t = parse_calendar_date(target.year, target.month, target.day)?;
    let tuples = planets.iter().map(|p| (p.name.as_str(), p.longitude)).collect();
    Ok((b, t, tuples))
}

/// Stateless annual profection calculation (no database connection required).
#[uniffi::export]
pub fn fortune_calculate_annual_profection(
    request: FfiProfectionRequest,
) -> Result<FfiAnnualProfection, FortuneBackendFfiError> {
    let (birth, target, tuples) =
        parse_dates_and_planets(request.birth_date, request.target_date, &request.natal_planets)?;
    Ok(compute_annual_profection(birth, target, request.natal_ascendant, &tuples).into())
}

/// Stateless Solar Arc calculation (no database connection required).
#[uniffi::export]
pub fn fortune_calculate_solar_arc(
    request: FfiSolarArcRequest,
) -> Result<FfiSolarArcResult, FortuneBackendFfiError> {
    let (birth, target, tuples) =
        parse_dates_and_planets(request.birth_date, request.target_date, &request.natal_planets)?;
    let (arc_degrees, directed) = compute_solar_arc(birth, target, &tuples);
    Ok(FfiSolarArcResult {
        arc_degrees,
        directed_planets: directed.into_iter().map(Into::into).collect(),
        contacts: Vec::new(),
    })
}

/// Stateless direct full-domain chart calculation (no database connection required).
#[uniffi::export]
pub fn fortune_calculate_direct(
    request: FfiDirectCalcRequest,
) -> Result<FfiFortuneCalculationOutput, FortuneBackendFfiError> {
    let dt = parse_calendar_datetime(
        request.year,
        request.month,
        request.day,
        request.hour,
        request.minute,
        request.second,
    )?;
    let chart = calculate_direct_chart(
        dt,
        GeoCoordinate::new(request.latitude, request.longitude),
        request.is_male,
    )?;
    Ok(chart.into())
}

#[uniffi::export]
impl FortuneClient {
    pub fn calculate_profile_predictive_suite(
        &self,
        id: String,
        request: FfiPredictiveSuiteRequest,
    ) -> Result<FfiPredictiveSuite, FortuneBackendFfiError> {
        let date = parse_calendar_date(request.target_year, request.target_month, request.target_day)?;
        let target_hour = request
            .target_hour
            .map(|h| u32::try_from(h).map_err(|_| validation_err("target_hour must be non-negative")))
            .transpose()?;
        let target_minute = request
            .target_minute
            .map(|m| u32::try_from(m).map_err(|_| validation_err("target_minute must be non-negative")))
            .transpose()?;
        let suite = self.service.calculate_profile_predictive_suite(&PredictiveSuiteRequest {
            profile_id: &id,
            target_year: date.year,
            target_month: date.month,
            target_day: date.day,
            target_hour,
            target_minute,
            house_system: request.house_system.map(Into::into),
        })?;
        Ok(suite.into())
    }

    pub fn calculate_annual_profection(
        &self,
        request: FfiProfectionRequest,
    ) -> Result<FfiAnnualProfection, FortuneBackendFfiError> {
        fortune_calculate_annual_profection(request)
    }

    pub fn calculate_solar_arc(
        &self,
        request: FfiSolarArcRequest,
    ) -> Result<FfiSolarArcResult, FortuneBackendFfiError> {
        fortune_calculate_solar_arc(request)
    }

    pub fn calculate_direct(
        &self,
        request: FfiDirectCalcRequest,
    ) -> Result<FfiFortuneCalculationOutput, FortuneBackendFfiError> {
        fortune_calculate_direct(request)
    }

    /// Export full user backup strictly in v1 JSON format (`"app": "fortune-note"`, `version: 1`) for `.json` file export.
    pub fn export_backup_json(&self) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_backup_json()?)
    }

    /// Import full user backup strictly from v1 JSON format, returning a typed [`FfiImportSummary`].
    pub fn import_backup_json(
        &self,
        json_str: String,
        replace_existing: bool,
    ) -> Result<FfiImportSummary, FortuneBackendFfiError> {
        Ok(self.service.import_backup_json(&json_str, replace_existing)?.into())
    }
}
