//! Orchestration service layer for profiles, horary questions, chart calculations, and backups.

mod backup;
mod calculation;
mod horary_calc;
mod markdown_export;

#[cfg(test)]
mod tests;

use chrono::{NaiveDate, Utc};
use fortune_core::{lookup_timezone_id, CalendarDateTime, GeoCoordinate};
use uuid::Uuid;

use crate::db::init_db;
use crate::models::{
    normalize_gender_str, CreateHoraryParams, CreateProfileParams, HoraryQuestion, Profile,
    UpdateHoraryParams, UpdateProfileParams, VALID_YEAR_MAX, VALID_YEAR_MIN,
};
use crate::repository::{
    HoraryRepository, HoraryRepositoryTrait, ProfileRepository, ProfileRepositoryTrait,
    SqliteBackupRepository,
};

pub use backup::validate_backup_json;
pub use calculation::{
    calculate_direct_chart, compute_annual_profection, compute_solar_arc_detailed,
    PredictiveSuiteRequest,
};

#[derive(Debug, thiserror::Error)]
pub enum FortuneBackendError {
    #[error("Database error: {0}")]
    DatabaseError(String),
    #[error("Resource not found: {0}")]
    NotFoundError(String),
    #[error("Calculation error: {0}")]
    CalculationError(String),
    #[error("Serialization error: {0}")]
    SerializationError(String),
    #[error("Validation error: {0}")]
    ValidationError(String),
}

pub struct FortuneBackendService<
    P = ProfileRepository,
    H = HoraryRepository,
    B = SqliteBackupRepository,
> {
    pub(crate) profile_repo: P,
    pub(crate) horary_repo: H,
    pub(crate) backup_repo: B,
}

impl FortuneBackendService<ProfileRepository, HoraryRepository, SqliteBackupRepository> {
    pub fn new(db_path: &str) -> Result<Self, FortuneBackendError> {
        let pool = init_db(db_path)
            .map_err(|e| FortuneBackendError::DatabaseError(format!("Failed to init DB: {}", e)))?;
        Ok(Self::with_repositories(
            ProfileRepository::new(pool.clone()),
            HoraryRepository::new(pool.clone()),
            SqliteBackupRepository::new(pool),
        ))
    }
}

pub(crate) fn db_err(err: impl ToString) -> FortuneBackendError {
    FortuneBackendError::DatabaseError(err.to_string())
}

pub(crate) fn validate_datetime_and_coords(
    dt: CalendarDateTime,
    loc: GeoCoordinate,
) -> Result<(), FortuneBackendError> {
    if !(VALID_YEAR_MIN..=VALID_YEAR_MAX).contains(&dt.year) {
        return Err(FortuneBackendError::ValidationError(format!(
            "Year must be between {VALID_YEAR_MIN} and {VALID_YEAR_MAX}"
        )));
    }
    if NaiveDate::from_ymd_opt(dt.year, dt.month, dt.day).is_none() {
        return Err(FortuneBackendError::ValidationError(format!(
            "Invalid calendar date: {:04}-{:02}-{:02}", dt.year, dt.month, dt.day
        )));
    }
    if dt.hour > 23 || dt.minute > 59 {
        return Err(FortuneBackendError::ValidationError("Hour must be 0..=23 and minute 0..=59".into()));
    }
    if !dt.second.is_finite() || !(0.0..60.0).contains(&dt.second) {
        return Err(FortuneBackendError::ValidationError("Second must be between 0.0 and 59.999".into()));
    }
    if !loc.latitude.is_finite() || !(-90.0..=90.0).contains(&loc.latitude) {
        return Err(FortuneBackendError::ValidationError("Latitude must be between -90 and 90".into()));
    }
    if !loc.longitude.is_finite() || !(-180.0..=180.0).contains(&loc.longitude) {
        return Err(FortuneBackendError::ValidationError("Longitude must be between -180 and 180".into()));
    }
    Ok(())
}

fn require_non_empty_trimmed(raw: &str, field_name: &str) -> Result<String, FortuneBackendError> {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return Err(FortuneBackendError::ValidationError(format!(
            "{field_name} cannot be empty"
        )));
    }
    Ok(trimmed.to_string())
}

fn validate_profile_params(params: &CreateProfileParams) -> Result<(String, &'static str), FortuneBackendError> {
    let name = require_non_empty_trimmed(&params.name, "Name")?;
    let gender = normalize_gender_str(&params.gender).ok_or_else(|| {
        FortuneBackendError::ValidationError("Gender must be 'male' or 'female'".to_string())
    })?;
    Ok((name, gender))
}

pub(crate) fn validate_iana_timezone(raw: &str) -> Result<String, FortuneBackendError> {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return Err(FortuneBackendError::ValidationError(
            "Timezone identifier cannot be empty".to_string(),
        ));
    }
    fortune_core::resolve_with_timezone(CalendarDateTime::new(2000, 1, 1, 0, 0, 0.0), trimmed)
        .map_err(|_| {
            FortuneBackendError::ValidationError(format!(
                "Unknown IANA timezone identifier: {trimmed}"
            ))
        })?;
    Ok(trimmed.to_string())
}

fn validate_and_resolve_timezone(
    dt: CalendarDateTime,
    coords: GeoCoordinate,
    explicit: Option<String>,
    fallback: &str,
) -> Result<String, FortuneBackendError> {
    validate_datetime_and_coords(dt, coords)?;
    if let Some(raw) = explicit.map(|s| s.trim().to_string()).filter(|s| !s.is_empty()) {
        return validate_iana_timezone(&raw);
    }
    Ok(lookup_timezone_id(coords.latitude, coords.longitude).unwrap_or_else(|_| fallback.to_string()))
}

fn fallback_tz_for_coords(old: (f64, f64), new: (f64, f64), old_tz: &str) -> &str {
    if (old.0 - new.0).abs() < 1e-6 && (old.1 - new.1).abs() < 1e-6 {
        old_tz
    } else {
        "UTC"
    }
}

struct ExistingRecordMeta {
    id: String,
    coords: GeoCoordinate,
    timezone_id: String,
    created_at: String,
    notes: String,
}

impl From<Profile> for ExistingRecordMeta {
    fn from(p: Profile) -> Self {
        let coords = p.geo_coords();
        Self {
            id: p.id,
            coords,
            timezone_id: p.timezone_id,
            created_at: p.created_at,
            notes: p.notes,
        }
    }
}

impl From<HoraryQuestion> for ExistingRecordMeta {
    fn from(h: HoraryQuestion) -> Self {
        let coords = h.geo_coords();
        Self {
            id: h.id,
            coords,
            timezone_id: h.timezone_id,
            created_at: h.created_at,
            notes: h.result_notes,
        }
    }
}

struct RecordSeed {
    id: String,
    created_at: String,
    fallback_tz: String,
    fallback_notes: String,
}

impl RecordSeed {
    fn create() -> Self {
        Self {
            id: Uuid::new_v4().to_string(),
            created_at: Utc::now().to_rfc3339(),
            fallback_tz: "UTC".to_string(),
            fallback_notes: String::new(),
        }
    }

    fn update(existing: ExistingRecordMeta, new_coords: GeoCoordinate) -> Self {
        let old_pair = (existing.coords.latitude, existing.coords.longitude);
        let new_pair = (new_coords.latitude, new_coords.longitude);
        Self {
            id: existing.id,
            created_at: existing.created_at,
            fallback_tz: fallback_tz_for_coords(old_pair, new_pair, &existing.timezone_id).to_string(),
            fallback_notes: existing.notes,
        }
    }
}

fn build_profile(
    seed: RecordSeed,
    params: CreateProfileParams,
) -> Result<Profile, FortuneBackendError> {
    let (name, gender) = validate_profile_params(&params)?;
    let dt = params.event_datetime();
    let coords = params.geo_coords();
    let timezone_id = validate_and_resolve_timezone(dt, coords, params.timezone_id, &seed.fallback_tz)?;
    Ok(Profile {
        id: seed.id,
        name,
        gender: gender.to_string(),
        birth_year: params.birth_year,
        birth_month: params.birth_month,
        birth_day: params.birth_day,
        birth_hour: params.birth_hour,
        birth_minute: params.birth_minute,
        birth_second: params.birth_second,
        latitude: params.latitude,
        longitude: params.longitude,
        timezone_id,
        notes: params.notes.unwrap_or(seed.fallback_notes),
        created_at: seed.created_at,
        updated_at: Utc::now().to_rfc3339(),
    })
}

fn build_horary(
    seed: RecordSeed,
    params: CreateHoraryParams,
) -> Result<HoraryQuestion, FortuneBackendError> {
    let title = require_non_empty_trimmed(&params.title, "Title")?;
    let dt = params.event_datetime();
    let coords = params.geo_coords();
    let timezone_id = validate_and_resolve_timezone(dt, coords, params.timezone_id, &seed.fallback_tz)?;
    let querent_profile_id = params
        .querent_profile_id
        .map(|s| s.trim().to_string())
        .filter(|s| !s.is_empty());

    Ok(HoraryQuestion {
        id: seed.id,
        title,
        category: params.category.trim().to_string(),
        question_text: params.question_text,
        query_year: params.query_year,
        query_month: params.query_month,
        query_day: params.query_day,
        query_hour: params.query_hour,
        query_minute: params.query_minute,
        query_second: params.query_second,
        latitude: params.latitude,
        longitude: params.longitude,
        timezone_id,
        querent_profile_id,
        result_notes: params.result_notes.unwrap_or(seed.fallback_notes),
        created_at: seed.created_at,
        updated_at: Utc::now().to_rfc3339(),
    })
}

impl<P, H, B> FortuneBackendService<P, H, B> {
    pub fn with_repositories(profile_repo: P, horary_repo: H, backup_repo: B) -> Self {
        Self { profile_repo, horary_repo, backup_repo }
    }
}

impl<P: ProfileRepositoryTrait, H, B> FortuneBackendService<P, H, B> {
    pub fn create_profile(&self, params: CreateProfileParams) -> Result<Profile, FortuneBackendError> {
        let profile = build_profile(RecordSeed::create(), params)?;
        self.profile_repo.insert(&profile).map_err(db_err)?;
        Ok(profile)
    }

    pub fn get_profile(&self, id: &str) -> Result<Option<Profile>, FortuneBackendError> {
        self.profile_repo.find_by_id(id).map_err(db_err)
    }

    pub fn list_profiles(&self, search: Option<&str>) -> Result<Vec<Profile>, FortuneBackendError> {
        self.profile_repo.list_all(search).map_err(db_err)
    }

    pub fn update_profile(&self, id: &str, params: UpdateProfileParams) -> Result<Profile, FortuneBackendError> {
        let ex = self.require_profile(id)?;
        let updated = build_profile(RecordSeed::update(ex.into(), params.geo_coords()), params)?;
        self.profile_repo.update(&updated).map_err(db_err)?;
        Ok(updated)
    }

    pub fn delete_profile(&self, id: &str) -> Result<bool, FortuneBackendError> {
        self.profile_repo.delete(id).map_err(db_err)
    }
}

impl<P, H: HoraryRepositoryTrait, B> FortuneBackendService<P, H, B> {
    pub fn create_horary(&self, params: CreateHoraryParams) -> Result<HoraryQuestion, FortuneBackendError> {
        let item = build_horary(RecordSeed::create(), params)?;
        self.horary_repo.insert(&item).map_err(db_err)?;
        Ok(item)
    }

    pub fn get_horary(&self, id: &str) -> Result<Option<HoraryQuestion>, FortuneBackendError> {
        self.horary_repo.find_by_id(id).map_err(db_err)
    }

    pub fn list_horary(
        &self,
        category: Option<&str>,
        querent_id: Option<&str>,
    ) -> Result<Vec<HoraryQuestion>, FortuneBackendError> {
        self.horary_repo.list_all(category, querent_id).map_err(db_err)
    }

    pub fn update_horary(&self, id: &str, params: UpdateHoraryParams) -> Result<HoraryQuestion, FortuneBackendError> {
        let ex = self.require_horary(id)?;
        let updated = build_horary(RecordSeed::update(ex.into(), params.geo_coords()), params)?;
        self.horary_repo.update(&updated).map_err(db_err)?;
        Ok(updated)
    }

    pub fn delete_horary(&self, id: &str) -> Result<bool, FortuneBackendError> {
        self.horary_repo.delete(id).map_err(db_err)
    }
}
