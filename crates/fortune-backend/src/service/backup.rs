use chrono::Utc;
use fortune_core::{CalendarDateTime, GeoCoordinate};

use crate::models::{
    BackupData, HoraryQuestion, ImportSummary, Profile, BACKUP_APP_IDENTIFIER,
    CURRENT_BACKUP_VERSION,
};
use crate::repository::{BackupRepositoryTrait, HoraryRepositoryTrait, ProfileRepositoryTrait};
use super::{db_err, validate_datetime_and_coords, FortuneBackendError, FortuneBackendService};

fn normalize_and_validate_backup_profile(mut p: Profile) -> Result<Profile, FortuneBackendError> {
    if p.id.trim().is_empty() || p.name.trim().is_empty() {
        return Err(FortuneBackendError::ValidationError("Backup profile id/name cannot be empty".into()));
    }
    if p.gender.eq_ignore_ascii_case("male") {
        p.gender = "male".to_string();
    } else if p.gender.eq_ignore_ascii_case("female") {
        p.gender = "female".to_string();
    } else {
        return Err(FortuneBackendError::ValidationError(format!("Invalid backup gender: {}", p.gender)));
    }
    validate_datetime_and_coords(
        CalendarDateTime::new(p.birth_year, p.birth_month, p.birth_day, p.birth_hour, p.birth_minute, p.birth_second),
        GeoCoordinate::new(p.latitude, p.longitude),
    )?;
    Ok(p)
}

fn validate_backup_horary(h: &HoraryQuestion) -> Result<(), FortuneBackendError> {
    if h.id.trim().is_empty() || h.title.trim().is_empty() {
        return Err(FortuneBackendError::ValidationError("Backup horary id/title cannot be empty".into()));
    }
    validate_datetime_and_coords(
        CalendarDateTime::new(h.query_year, h.query_month, h.query_day, h.query_hour, h.query_minute, h.query_second),
        GeoCoordinate::new(h.latitude, h.longitude),
    )
}

impl<P, H, B> FortuneBackendService<P, H, B>
where
    P: ProfileRepositoryTrait,
    H: HoraryRepositoryTrait,
    B: BackupRepositoryTrait,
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

    pub fn import_backup_json(
        &self,
        json_str: &str,
        replace_existing: bool,
    ) -> Result<ImportSummary, FortuneBackendError> {
        let backup: BackupData = serde_json::from_str(json_str).map_err(|e| {
            FortuneBackendError::ValidationError(format!("유효하지 않은 백업 JSON 형식입니다: {}", e))
        })?;
        if backup.app != BACKUP_APP_IDENTIFIER {
            return Err(FortuneBackendError::ValidationError("fortune-note 앱의 백업 데이터가 아닙니다".to_string()));
        }
        if backup.version == 0 || backup.version > CURRENT_BACKUP_VERSION {
            return Err(FortuneBackendError::ValidationError(format!(
                "지원되지 않는 백업 버전입니다: v{} (현재 지원: v1..=v{})",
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

        self.backup_repo
            .import_backup_atomic(&normalized_profiles, &backup.horary_questions, replace_existing)
            .map_err(db_err)?;

        let imported_profiles = normalized_profiles.len() as u32;
        let imported_horary = backup.horary_questions.len() as u32;
        Ok(ImportSummary {
            imported_profiles,
            imported_horary,
            message: format!("프로필 {}건, 질문 {}건이 성공적으로 복원되었습니다", imported_profiles, imported_horary),
        })
    }
}
