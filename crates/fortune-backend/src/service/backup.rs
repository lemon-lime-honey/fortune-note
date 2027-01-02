use chrono::Utc;
use fortune_core::{CalendarDateTime, GeoCoordinate};

use crate::models::{
    normalize_gender_str, BackupData, BackupPreviewInfo, HoraryQuestion, ImportSummary, Profile,
    BACKUP_APP_IDENTIFIER, CURRENT_BACKUP_VERSION,
};
use crate::repository::{BackupRepositoryTrait, HoraryRepositoryTrait, ProfileRepositoryTrait};
use super::{db_err, validate_datetime_and_coords, FortuneBackendError, FortuneBackendService};

fn normalize_and_validate_backup_profile(mut p: Profile) -> Result<Profile, FortuneBackendError> {
    if p.id.trim().is_empty() || p.name.trim().is_empty() {
        return Err(FortuneBackendError::ValidationError(
            "Backup profile id/name cannot be empty".into(),
        ));
    }
    let normalized = normalize_gender_str(&p.gender).ok_or_else(|| {
        FortuneBackendError::ValidationError(format!("Invalid backup gender: {}", p.gender))
    })?;
    p.gender = normalized.to_string();
    validate_datetime_and_coords(
        CalendarDateTime::new(
            p.birth_year,
            p.birth_month,
            p.birth_day,
            p.birth_hour,
            p.birth_minute,
            p.birth_second,
        ),
        GeoCoordinate::new(p.latitude, p.longitude),
    )?;
    Ok(p)
}

fn validate_backup_horary(h: &HoraryQuestion) -> Result<(), FortuneBackendError> {
    if h.id.trim().is_empty() || h.title.trim().is_empty() {
        return Err(FortuneBackendError::ValidationError(
            "Backup horary id/title cannot be empty".into(),
        ));
    }
    validate_datetime_and_coords(
        CalendarDateTime::new(
            h.query_year,
            h.query_month,
            h.query_day,
            h.query_hour,
            h.query_minute,
            h.query_second,
        ),
        GeoCoordinate::new(h.latitude, h.longitude),
    )
}

fn parse_and_validate_backup_payload(mut backup: BackupData) -> Result<BackupData, FortuneBackendError> {
    if backup.app != BACKUP_APP_IDENTIFIER {
        return Err(FortuneBackendError::ValidationError(
            "Not a fortune-note backup payload".to_string(),
        ));
    }
    if backup.version == 0 || backup.version > CURRENT_BACKUP_VERSION {
        return Err(FortuneBackendError::ValidationError(format!(
            "Unsupported backup schema version: v{} (supported: v1..=v{})",
            backup.version, CURRENT_BACKUP_VERSION
        )));
    }

    let mut normalized_profiles = Vec::with_capacity(backup.profiles.len());
    for p in backup.profiles {
        normalized_profiles.push(normalize_and_validate_backup_profile(p)?);
    }
    for h in &backup.horary_questions {
        validate_backup_horary(h)?;
    }
    backup.profiles = normalized_profiles;
    Ok(backup)
}

fn decode_and_validate_backup_json(json_str: &str) -> Result<BackupData, FortuneBackendError> {
    let raw: BackupData = serde_json::from_str(json_str).map_err(|e| {
        FortuneBackendError::ValidationError(format!("Invalid backup JSON format: {e}"))
    })?;
    parse_and_validate_backup_payload(raw)
}

/// Validate a backup JSON payload (schema identifier, supported version `1..=CURRENT_BACKUP_VERSION`,
/// and every contained profile/horary record) without mutating database state.
pub fn validate_backup_json(json_str: &str) -> Result<BackupPreviewInfo, FortuneBackendError> {
    let backup = decode_and_validate_backup_json(json_str)?;
    Ok(BackupPreviewInfo {
        app: backup.app,
        version: backup.version,
        exported_at: backup.exported_at,
        profile_count: backup.profiles.len() as u32,
        horary_count: backup.horary_questions.len() as u32,
    })
}

impl<P, H, B> FortuneBackendService<P, H, B>
where
    P: ProfileRepositoryTrait,
    H: HoraryRepositoryTrait,
{
    pub fn export_backup_json(&self) -> Result<String, FortuneBackendError> {
        let profiles = self.list_profiles(None)?;
        let horary_questions = self.list_horary(None, None)?;
        let backup = BackupData {
            app: BACKUP_APP_IDENTIFIER.to_string(),
            version: CURRENT_BACKUP_VERSION,
            exported_at: Utc::now().to_rfc3339(),
            profiles,
            horary_questions,
        };
        serde_json::to_string_pretty(&backup)
            .map_err(|e| FortuneBackendError::SerializationError(e.to_string()))
    }
}

impl<P, H, B: BackupRepositoryTrait> FortuneBackendService<P, H, B> {
    pub fn import_backup_json(
        &self,
        json_str: &str,
        replace_existing: bool,
    ) -> Result<ImportSummary, FortuneBackendError> {
        let backup = decode_and_validate_backup_json(json_str)?;

        self.backup_repo
            .import_backup_atomic(&backup.profiles, &backup.horary_questions, replace_existing)
            .map_err(db_err)?;

        let imported_profiles = backup.profiles.len() as u32;
        let imported_horary = backup.horary_questions.len() as u32;
        Ok(ImportSummary {
            imported_profiles,
            imported_horary,
            message: format!(
                "Restored {imported_profiles} profiles and {imported_horary} horary questions."
            ),
        })
    }
}
