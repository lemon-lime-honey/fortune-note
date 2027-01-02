#[macro_use]
mod macros;
mod horary;
mod markdown;
mod predictive;
pub mod types_crud_saju;
pub mod types_hellenistic;
pub mod types_predictive;
pub mod types_traditional;
pub mod types_vedic;
pub mod types_western;

#[cfg(test)]
mod tests;

use std::sync::Arc;
use fortune_core::celestial::{completed_age, CalendarDate, CalendarDateTime, GeoCoordinate, ZODIAC_SIGNS};
use fortune_core::vedic::RASHI_NAMES;
use fortune_core::VargaDivision;

use crate::models::{CreateProfileParams, UpdateProfileParams, VALID_YEAR_MAX, VALID_YEAR_MIN};
use crate::service::{
    validate_backup_json, validate_datetime_and_coords, FortuneBackendError, FortuneBackendService,
};
pub use predictive::{
    fortune_calculate_annual_profection, fortune_calculate_direct, fortune_calculate_solar_arc,
};
pub use types_crud_saju::*;
pub use types_hellenistic::*;
pub use types_predictive::*;
pub use types_traditional::*;
pub use types_vedic::*;
pub use types_western::*;

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum FortuneBackendFfiError {
    #[error("Database error: {detail}")]
    DatabaseError { detail: String },
    #[error("Not found: {detail}")]
    NotFoundError { detail: String },
    #[error("Calculation error: {detail}")]
    CalculationError { detail: String },
    #[error("Serialization error: {detail}")]
    SerializationError { detail: String },
    #[error("Validation error: {detail}")]
    ValidationError { detail: String },
}

impl From<FortuneBackendError> for FortuneBackendFfiError {
    fn from(err: FortuneBackendError) -> Self {
        match err {
            FortuneBackendError::DatabaseError(m) => FortuneBackendFfiError::DatabaseError { detail: m },
            FortuneBackendError::NotFoundError(m) => FortuneBackendFfiError::NotFoundError { detail: m },
            FortuneBackendError::CalculationError(m) => FortuneBackendFfiError::CalculationError { detail: m },
            FortuneBackendError::SerializationError(m) => FortuneBackendFfiError::SerializationError { detail: m },
            FortuneBackendError::ValidationError(m) => FortuneBackendFfiError::ValidationError { detail: m },
        }
    }
}

pub(crate) fn validation_err(detail: impl Into<String>) -> FortuneBackendFfiError {
    FortuneBackendFfiError::ValidationError { detail: detail.into() }
}

pub(crate) fn check_positive_date_time(
    month: i32,
    day: i32,
    hour: i32,
    minute: i32,
) -> Result<(u32, u32, u32, u32), String> {
    if month < 1 || day < 1 || hour < 0 || minute < 0 {
        return Err("Date/time components out of range".to_string());
    }
    Ok((month as u32, day as u32, hour as u32, minute as u32))
}

pub(crate) fn parse_calendar_datetime(
    year: i32,
    month: i32,
    day: i32,
    hour: i32,
    minute: i32,
    second: f64,
) -> Result<CalendarDateTime, FortuneBackendFfiError> {
    let (m, d, h, min) = check_positive_date_time(month, day, hour, minute).map_err(validation_err)?;
    Ok(CalendarDateTime::new(year, m, d, h, min, second))
}

pub(crate) fn parse_calendar_date(y: i32, m: i32, d: i32) -> Result<CalendarDate, FortuneBackendFfiError> {
    if !(VALID_YEAR_MIN..=VALID_YEAR_MAX).contains(&y) {
        return Err(validation_err(format!(
            "Year must be between {VALID_YEAR_MIN} and {VALID_YEAR_MAX}"
        )));
    }
    let (Ok(mu), Ok(du)) = (u32::try_from(m), u32::try_from(d)) else {
        return Err(validation_err(format!("Invalid calendar date: {y:04}-{m:02}-{d:02}")));
    };
    if chrono::NaiveDate::from_ymd_opt(y, mu, du).is_none() {
        return Err(validation_err(format!("Invalid calendar date: {y:04}-{m:02}-{d:02}")));
    }
    Ok(CalendarDate::new(y, mu, du))
}

#[derive(uniffi::Object)]
pub struct FortuneClient {
    pub(crate) service: FortuneBackendService,
}

#[uniffi::export]
impl FortuneClient {
    #[uniffi::constructor]
    pub fn new(db_path: String) -> Result<Arc<Self>, FortuneBackendFfiError> {
        let service = FortuneBackendService::new(&db_path)?;
        Ok(Arc::new(Self { service }))
    }

    pub fn create_profile(&self, params: FfiCreateProfileParams) -> Result<FfiProfile, FortuneBackendFfiError> {
        let core_params = CreateProfileParams::try_from(params).map_err(validation_err)?;
        Ok(self.service.create_profile(core_params)?.into())
    }

    pub fn get_profile(&self, id: String) -> Result<Option<FfiProfile>, FortuneBackendFfiError> {
        Ok(self.service.get_profile(&id)?.map(Into::into))
    }

    pub fn list_profiles(&self, search: Option<String>) -> Result<Vec<FfiProfile>, FortuneBackendFfiError> {
        Ok(self.service.list_profiles(search.as_deref())?.into_iter().map(Into::into).collect())
    }

    pub fn update_profile(
        &self,
        id: String,
        params: FfiCreateProfileParams,
    ) -> Result<FfiProfile, FortuneBackendFfiError> {
        let core_params = UpdateProfileParams::try_from(params).map_err(validation_err)?;
        Ok(self.service.update_profile(&id, core_params)?.into())
    }

    pub fn delete_profile(&self, id: String) -> Result<bool, FortuneBackendFfiError> {
        Ok(self.service.delete_profile(&id)?)
    }

    pub fn calculate_profile_chart(&self, id: String) -> Result<FfiFortuneCalculationOutput, FortuneBackendFfiError> {
        Ok(self.service.calculate_profile_chart(&id)?.into())
    }

    pub fn calculate_profile_chart_with_house(
        &self,
        id: String,
        house_system: Option<FfiWesternHouseSystem>,
    ) -> Result<FfiFortuneCalculationOutput, FortuneBackendFfiError> {
        Ok(self
            .service
            .calculate_profile_chart_with_house(&id, house_system.map(Into::into))?
            .into())
    }

    pub fn calculate_profile_with_options(
        &self,
        id: String,
        options: FfiCalculationOptions,
    ) -> Result<FfiFortuneCalculationOutput, FortuneBackendFfiError> {
        Ok(self
            .service
            .calculate_profile_with_options(&id, options.into())?
            .into())
    }

    pub fn calculate_profile_saju(&self, id: String) -> Result<FfiSajuCalculationOutput, FortuneBackendFfiError> {
        Ok(self.service.calculate_profile_saju(&id)?.into())
    }

    pub fn calculate_profile_western(
        &self,
        id: String,
        house_system: Option<FfiWesternHouseSystem>,
    ) -> Result<FfiWesternCalculationOutput, FortuneBackendFfiError> {
        Ok(self
            .service
            .calculate_profile_western(&id, house_system.map(Into::into))?
            .into())
    }

    pub fn calculate_profile_vedic(&self, id: String) -> Result<FfiVedicCalculationOutput, FortuneBackendFfiError> {
        Ok(self.service.calculate_profile_vedic(&id)?.into())
    }
}

#[uniffi::export]
pub fn fortune_backend_version() -> String {
    env!("CARGO_PKG_VERSION").to_string()
}

/// Return canonical 19 divisional chart definitions (`D1..D60`) from Rust single source of truth.
#[uniffi::export]
pub fn fortune_varga_definitions() -> Vec<FfiVargaDefinition> {
    VargaDivision::ALL
        .into_iter()
        .map(|div| {
            let code = types_vedic::varga_code(div);
            let title = div.title().to_string();
            let name = title.split(" (").next().unwrap_or(&title).to_string();
            FfiVargaDefinition { code, name, title }
        })
        .collect()
}

/// Return canonical 12 tropical zodiac sign names (`Aries`..`Pisces`) from Rust single source of truth.
#[uniffi::export]
pub fn fortune_zodiac_sign_names() -> Vec<String> {
    ZODIAC_SIGNS.into_iter().map(str::to_string).collect()
}

/// Return canonical 12 sidereal Rashi short names (`Mesha`..`Meena`) from Rust single source of truth.
#[uniffi::export]
pub fn fortune_vedic_rashi_names() -> Vec<String> {
    RASHI_NAMES
        .into_iter()
        .map(|full| full.split(" (").next().unwrap_or(full).to_string())
        .collect()
}

/// Compute completed age between `birth` and `target` dates via `fortune-core`.
#[uniffi::export]
pub fn fortune_completed_age(birth: FfiCalendarDate, target: FfiCalendarDate) -> i32 {
    let (Ok(b), Ok(t)) = (
        parse_calendar_date(birth.year, birth.month, birth.day),
        parse_calendar_date(target.year, target.month, target.day),
    ) else {
        return 0;
    };
    completed_age(b, t).0 as i32
}

/// Validate a backup JSON file (schema, supported version range, and record integrity) and return preview metadata.
#[uniffi::export]
pub fn fortune_validate_backup_json(
    json_str: String,
) -> Result<FfiBackupPreview, FortuneBackendFfiError> {
    Ok(validate_backup_json(&json_str)?.into())
}

/// Validate calendar date/time and observer coordinates via `fortune-backend` rules.
#[uniffi::export]
pub fn fortune_validate_datetime_and_coords(
    input: FfiDateTimeCoordsInput,
) -> Result<(), FortuneBackendFfiError> {
    let dt = parse_calendar_datetime(
        input.year,
        input.month,
        input.day,
        input.hour,
        input.minute,
        input.second,
    )?;
    validate_datetime_and_coords(dt, GeoCoordinate::new(input.latitude, input.longitude))?;
    Ok(())
}
