//! Typed UniFFI Records for Profile/Horary CRUD, Saju Four Pillars, and Markdown options.

use fortune_core::saju::{
    DaeUnPeriod, Pillar, SajuChart, EARTHLY_BRANCHES, EARTHLY_BRANCHES_HANJA, HEAVENLY_STEMS,
    HEAVENLY_STEMS_HANJA,
};
use fortune_core::SajuCalculationOutput;

use crate::markdown::{SajuMarkdownOptions, VedicMarkdownOptions, WesternMarkdownOptions};
use crate::models::{
    BackupPreviewInfo, CreateHoraryParams, CreateProfileParams, HoraryQuestion, ImportSummary,
    Profile,
};
use super::check_positive_date_time;

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiProfile {
    pub id: String,
    pub name: String,
    pub gender: String,
    pub birth_year: i32,
    pub birth_month: i32,
    pub birth_day: i32,
    pub birth_hour: i32,
    pub birth_minute: i32,
    pub birth_second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: String,
    pub notes: String,
    pub created_at: String,
    pub updated_at: String,
}

impl_ffi_record_from!(Profile => FfiProfile, |p| {
    copy: [id, name, gender, birth_year, birth_second, latitude, longitude, timezone_id, notes, created_at, updated_at],
    as_i32: [birth_month, birth_day, birth_hour, birth_minute],
});

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiCreateProfileParams {
    pub name: String,
    pub gender: String,
    pub birth_year: i32,
    pub birth_month: i32,
    pub birth_day: i32,
    pub birth_hour: i32,
    pub birth_minute: i32,
    pub birth_second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: Option<String>,
    pub notes: Option<String>,
}

impl TryFrom<FfiCreateProfileParams> for CreateProfileParams {
    type Error = String;

    fn try_from(p: FfiCreateProfileParams) -> Result<Self, Self::Error> {
        let (birth_month, birth_day, birth_hour, birth_minute) =
            check_positive_date_time(p.birth_month, p.birth_day, p.birth_hour, p.birth_minute)?;
        Ok(Self {
            name: p.name,
            gender: p.gender,
            birth_year: p.birth_year,
            birth_month,
            birth_day,
            birth_hour,
            birth_minute,
            birth_second: p.birth_second,
            latitude: p.latitude,
            longitude: p.longitude,
            timezone_id: p.timezone_id,
            notes: p.notes,
        })
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiHoraryQuestion {
    pub id: String,
    pub title: String,
    pub category: String,
    pub question_text: String,
    pub query_year: i32,
    pub query_month: i32,
    pub query_day: i32,
    pub query_hour: i32,
    pub query_minute: i32,
    pub query_second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: String,
    pub querent_profile_id: Option<String>,
    pub result_notes: String,
    pub created_at: String,
    pub updated_at: String,
}

impl_ffi_record_from!(HoraryQuestion => FfiHoraryQuestion, |h| {
    copy: [id, title, category, question_text, query_year, query_second, latitude, longitude, timezone_id, querent_profile_id, result_notes, created_at, updated_at],
    as_i32: [query_month, query_day, query_hour, query_minute],
});

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiCreateHoraryParams {
    pub title: String,
    pub category: String,
    pub question_text: String,
    pub query_year: i32,
    pub query_month: i32,
    pub query_day: i32,
    pub query_hour: i32,
    pub query_minute: i32,
    pub query_second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: Option<String>,
    pub querent_profile_id: Option<String>,
    pub result_notes: Option<String>,
}

impl TryFrom<FfiCreateHoraryParams> for CreateHoraryParams {
    type Error = String;

    fn try_from(p: FfiCreateHoraryParams) -> Result<Self, Self::Error> {
        let (query_month, query_day, query_hour, query_minute) =
            check_positive_date_time(p.query_month, p.query_day, p.query_hour, p.query_minute)?;
        Ok(Self {
            title: p.title,
            category: p.category,
            question_text: p.question_text,
            query_year: p.query_year,
            query_month,
            query_day,
            query_hour,
            query_minute,
            query_second: p.query_second,
            latitude: p.latitude,
            longitude: p.longitude,
            timezone_id: p.timezone_id,
            querent_profile_id: p.querent_profile_id,
            result_notes: p.result_notes,
        })
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiBackupPreview {
    pub app: String,
    pub version: i32,
    pub exported_at: String,
    pub profile_count: i32,
    pub horary_count: i32,
}

impl_ffi_record_from!(BackupPreviewInfo => FfiBackupPreview, |p| {
    copy: [app, exported_at],
    as_i32: [version, profile_count, horary_count],
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiImportSummary {
    pub imported_profiles: i32,
    pub imported_horary: i32,
    pub message: String,
}

impl_ffi_record_from!(ImportSummary => FfiImportSummary, |s| {
    copy: [message],
    as_i32: [imported_profiles, imported_horary],
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiPillar {
    pub stem_index: i32,
    pub branch_index: i32,
    pub stem_korean: String,
    pub stem_hanja: String,
    pub branch_korean: String,
    pub branch_hanja: String,
    pub korean: String,
    pub hanja: String,
}

impl From<Pillar> for FfiPillar {
    fn from(p: Pillar) -> Self {
        let s = (p.stem_index % 10) as usize;
        let b = (p.branch_index % 12) as usize;
        Self {
            stem_index: s as i32,
            branch_index: b as i32,
            stem_korean: HEAVENLY_STEMS[s].to_string(),
            stem_hanja: HEAVENLY_STEMS_HANJA[s].to_string(),
            branch_korean: EARTHLY_BRANCHES[b].to_string(),
            branch_hanja: EARTHLY_BRANCHES_HANJA[b].to_string(),
            korean: p.korean(),
            hanja: p.hanja(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiDaeUnPeriod {
    pub order: i32,
    pub start_age: i32,
    pub start_jd: f64,
    pub pillar: FfiPillar,
}

impl_ffi_record_from!(DaeUnPeriod => FfiDaeUnPeriod, |d| {
    copy: [start_jd],
    i32_from: [order],
    as_i32: [start_age],
    into: [pillar],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiSajuChart {
    pub year_pillar: FfiPillar,
    pub month_pillar: FfiPillar,
    pub day_pillar: FfiPillar,
    pub hour_pillar: FfiPillar,
    pub daeun_number: i32,
    pub is_forward_daeun: bool,
    pub daeun_periods: Vec<FfiDaeUnPeriod>,
}

impl_ffi_record_from!(SajuChart => FfiSajuChart, |c| {
    copy: [is_forward_daeun],
    as_i32: [daeun_number],
    into: [year_pillar, month_pillar, day_pillar, hour_pillar],
    vec_into: [daeun_periods],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiSajuCalculationOutput {
    pub timezone_id: String,
    pub utc_offset_hours: f64,
    pub saju: FfiSajuChart,
}

impl_ffi_record_from!(SajuCalculationOutput => FfiSajuCalculationOutput, |o| {
    copy: [timezone_id, utc_offset_hours],
    into: [saju],
});

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct FfiSajuMarkdownOptions {
    pub include_meta: bool,
    pub include_pillars: bool,
    pub include_daeun: bool,
}

impl_ffi_record_from!(FfiSajuMarkdownOptions => SajuMarkdownOptions, |o| {
    copy: [include_meta, include_pillars, include_daeun],
});

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct FfiVedicMarkdownOptions {
    pub include_meta: bool,
    pub include_rasi: bool,
    pub include_indicators: bool,
    pub include_vargas: bool,
    pub include_dasha: bool,
}

impl_ffi_record_from!(FfiVedicMarkdownOptions => VedicMarkdownOptions, |o| {
    copy: [include_meta, include_rasi, include_indicators, include_vargas, include_dasha],
});

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct FfiWesternMarkdownOptions {
    pub include_meta: bool,
    pub include_planets: bool,
    pub include_aspects: bool,
    pub include_dignities: bool,
    pub include_moon: bool,
    pub include_hours: bool,
    pub include_dynamic_aspects: bool,
    pub include_receptions: bool,
    pub include_stars: bool,
    pub include_parts: bool,
    pub include_profection: bool,
    pub include_returns: bool,
    pub include_progressions: bool,
    pub include_transits_directions: bool,
}

impl_ffi_record_from!(FfiWesternMarkdownOptions => WesternMarkdownOptions, |o| {
    copy: [
        include_meta, include_planets, include_aspects, include_dignities, include_moon,
        include_hours, include_dynamic_aspects, include_receptions, include_stars, include_parts,
        include_profection, include_returns, include_progressions, include_transits_directions,
    ],
});

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct FfiCalendarDate {
    pub year: i32,
    pub month: i32,
    pub day: i32,
}

#[derive(Debug, Clone, Copy, PartialEq, uniffi::Record)]
pub struct FfiDateTimeCoordsInput {
    pub year: i32,
    pub month: i32,
    pub day: i32,
    pub hour: i32,
    pub minute: i32,
    pub second: f64,
    pub latitude: f64,
    pub longitude: f64,
}
