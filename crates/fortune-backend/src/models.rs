use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Profile {
    pub id: String,
    pub name: String,
    pub gender: String, // "male" or "female"
    pub birth_year: i32,
    pub birth_month: u32,
    pub birth_day: u32,
    pub birth_hour: u32,
    pub birth_minute: u32,
    #[serde(default)]
    pub birth_second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: String,
    pub notes: String,
    pub created_at: String,
    pub updated_at: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CreateProfileParams {
    pub name: String,
    pub gender: String,
    pub birth_year: i32,
    pub birth_month: u32,
    pub birth_day: u32,
    pub birth_hour: u32,
    pub birth_minute: u32,
    #[serde(default)]
    pub birth_second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: Option<String>,
    pub notes: Option<String>,
}

/// Update payload shares the exact schema of `CreateProfileParams`.
pub type UpdateProfileParams = CreateProfileParams;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct HoraryQuestion {
    pub id: String,
    pub title: String,
    pub category: String,
    pub question_text: String,
    pub query_year: i32,
    pub query_month: u32,
    pub query_day: u32,
    pub query_hour: u32,
    pub query_minute: u32,
    pub query_second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: String,
    pub querent_profile_id: Option<String>,
    pub result_notes: String,
    pub created_at: String,
    pub updated_at: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CreateHoraryParams {
    pub title: String,
    pub category: String,
    pub question_text: String,
    pub query_year: i32,
    pub query_month: u32,
    pub query_day: u32,
    pub query_hour: u32,
    pub query_minute: u32,
    pub query_second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: Option<String>,
    pub querent_profile_id: Option<String>,
    pub result_notes: Option<String>,
}

/// Update payload shares the exact schema of `CreateHoraryParams`.
pub type UpdateHoraryParams = CreateHoraryParams;

/// Current supported backup JSON schema version.
pub const CURRENT_BACKUP_VERSION: u32 = 1;

/// Canonical `"app"` identifier in backup JSON files.
pub const BACKUP_APP_IDENTIFIER: &str = "fortune-note";

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct BackupData {
    pub app: String,
    pub version: u32,
    pub exported_at: String,
    pub profiles: Vec<Profile>,
    pub horary_questions: Vec<HoraryQuestion>,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct ImportSummary {
    pub imported_profiles: u32,
    pub imported_horary: u32,
    pub message: String,
}

/// Unified single-pass calculation & markdown bundle for Horary / Prashna detail views (skips Saju).
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct HoraryDetailBundle {
    pub horary: HoraryQuestion,
    pub timezone_id: String,
    pub utc_offset_hours: f64,
    pub ephemeris: fortune_core::EphemerisSnapshot,
    pub western: fortune_core::WesternChart,
    pub vedic: fortune_core::VedicChart,
    pub western_markdown: String,
    pub prashna_markdown: String,
}
