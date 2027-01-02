use fortune_core::{
    DashaYearType, FortuneCalculationInput, Gender, NodeMode, SiderealAyanamsha,
    VedicKarakaScheme, WesternHouseSystem, WesternTradition, ZiHourMode,
};
use serde::{Deserialize, Serialize};

/// Supported astronomical year validation lower bound.
pub const VALID_YEAR_MIN: i32 = -4000;

/// Supported astronomical year validation upper bound.
pub const VALID_YEAR_MAX: i32 = 3000;

/// Normalize a raw gender string (`"male"` / `"female"`, case-insensitive) into its canonical v1 JSON token.
pub fn normalize_gender_str(raw: &str) -> Option<&'static str> {
    if raw.trim().eq_ignore_ascii_case("male") {
        Some("male")
    } else if raw.trim().eq_ignore_ascii_case("female") {
        Some("female")
    } else {
        None
    }
}

/// Map a stored or normalized gender string into [`fortune_core::Gender`].
pub fn parse_core_gender(raw: &str) -> Gender {
    if raw.trim().eq_ignore_ascii_case("female") {
        Gender::Female
    } else {
        Gender::Male
    }
}

/// Open domain calculation options propagated from API/FFI callers down to `fortune-core`.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Default, Serialize, Deserialize)]
pub struct CalculationOptions {
    pub western_house_system: Option<WesternHouseSystem>,
    pub western_tradition: Option<WesternTradition>,
    pub node_mode: Option<NodeMode>,
    pub ayanamsha: Option<SiderealAyanamsha>,
    pub dasha_year_type: Option<DashaYearType>,
    pub karaka_scheme: Option<VedicKarakaScheme>,
    pub zi_hour_mode: Option<ZiHourMode>,
    pub apply_equation_of_time: Option<bool>,
}

impl CalculationOptions {
    pub const fn with_house_system(western_house_system: Option<WesternHouseSystem>) -> Self {
        Self {
            western_house_system,
            western_tradition: None,
            node_mode: None,
            ayanamsha: None,
            dasha_year_type: None,
            karaka_scheme: None,
            zi_hour_mode: None,
            apply_equation_of_time: None,
        }
    }

    pub fn apply_to(self, input: &mut FortuneCalculationInput) {
        if let Some(sys) = self.western_house_system {
            input.western_house_system = Some(sys);
        }
        if let Some(trad) = self.western_tradition {
            input.western_tradition = Some(trad);
        }
        if let Some(nm) = self.node_mode {
            input.ephemeris_options.node_mode = nm;
        }
        if let Some(ay) = self.ayanamsha {
            input.ephemeris_options.ayanamsha = ay;
        }
        if let Some(dyt) = self.dasha_year_type {
            input.vedic_options.dasha_year_type = dyt;
        }
        if let Some(ks) = self.karaka_scheme {
            input.vedic_options.karaka_scheme = ks;
        }
        if let Some(zm) = self.zi_hour_mode {
            input.saju_options.zi_hour_mode = zm;
        }
        if let Some(eot) = self.apply_equation_of_time {
            input.saju_options.apply_equation_of_time = eot;
        }
    }
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Profile {
    pub id: String,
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

macro_rules! impl_event_geo_accessors {
    ($ty:ty, $y:ident, $m:ident, $d:ident, $h:ident, $min:ident, $sec:ident) => {
        impl $ty {
            pub const fn event_datetime(&self) -> fortune_core::CalendarDateTime {
                fortune_core::CalendarDateTime::new(
                    self.$y, self.$m, self.$d, self.$h, self.$min, self.$sec,
                )
            }

            pub const fn geo_coords(&self) -> fortune_core::GeoCoordinate {
                fortune_core::GeoCoordinate::new(self.latitude, self.longitude)
            }
        }
    };
}

impl_event_geo_accessors!(Profile, birth_year, birth_month, birth_day, birth_hour, birth_minute, birth_second);
impl_event_geo_accessors!(CreateProfileParams, birth_year, birth_month, birth_day, birth_hour, birth_minute, birth_second);
impl_event_geo_accessors!(HoraryQuestion, query_year, query_month, query_day, query_hour, query_minute, query_second);
impl_event_geo_accessors!(CreateHoraryParams, query_year, query_month, query_day, query_hour, query_minute, query_second);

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

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct BackupPreviewInfo {
    pub app: String,
    pub version: u32,
    pub exported_at: String,
    pub profile_count: u32,
    pub horary_count: u32,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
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
