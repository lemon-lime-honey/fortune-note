//! Typed UniFFI Records for Profile/Horary CRUD, Saju Four Pillars, and Markdown options.

use fortune_core::saju::{
    DaeUnPeriod, Pillar, SajuChart, EARTHLY_BRANCHES, EARTHLY_BRANCHES_HANJA, HEAVENLY_STEMS,
    HEAVENLY_STEMS_HANJA,
};
use fortune_core::SajuCalculationOutput;

use crate::markdown::{SajuMarkdownOptions, VedicMarkdownOptions, WesternMarkdownOptions};
use crate::models::{
    CreateHoraryParams, CreateProfileParams, HoraryQuestion, ImportSummary, Profile,
};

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

impl From<Profile> for FfiProfile {
    fn from(p: Profile) -> Self {
        Self {
            id: p.id,
            name: p.name,
            gender: p.gender,
            birth_year: p.birth_year,
            birth_month: p.birth_month as i32,
            birth_day: p.birth_day as i32,
            birth_hour: p.birth_hour as i32,
            birth_minute: p.birth_minute as i32,
            birth_second: p.birth_second,
            latitude: p.latitude,
            longitude: p.longitude,
            timezone_id: p.timezone_id,
            notes: p.notes,
            created_at: p.created_at,
            updated_at: p.updated_at,
        }
    }
}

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

fn check_positive_date_time(month: i32, day: i32, hour: i32, minute: i32) -> Result<(u32, u32, u32, u32), String> {
    if month < 1 || day < 1 || hour < 0 || minute < 0 {
        return Err("Date/time components must be non-negative".to_string());
    }
    Ok((month as u32, day as u32, hour as u32, minute as u32))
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

impl From<HoraryQuestion> for FfiHoraryQuestion {
    fn from(h: HoraryQuestion) -> Self {
        Self {
            id: h.id,
            title: h.title,
            category: h.category,
            question_text: h.question_text,
            query_year: h.query_year,
            query_month: h.query_month as i32,
            query_day: h.query_day as i32,
            query_hour: h.query_hour as i32,
            query_minute: h.query_minute as i32,
            query_second: h.query_second,
            latitude: h.latitude,
            longitude: h.longitude,
            timezone_id: h.timezone_id,
            querent_profile_id: h.querent_profile_id,
            result_notes: h.result_notes,
            created_at: h.created_at,
            updated_at: h.updated_at,
        }
    }
}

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
pub struct FfiImportSummary {
    pub imported_profiles: i32,
    pub imported_horary: i32,
    pub message: String,
}

impl From<ImportSummary> for FfiImportSummary {
    fn from(s: ImportSummary) -> Self {
        Self {
            imported_profiles: s.imported_profiles as i32,
            imported_horary: s.imported_horary as i32,
            message: s.message,
        }
    }
}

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

impl From<DaeUnPeriod> for FfiDaeUnPeriod {
    fn from(d: DaeUnPeriod) -> Self {
        Self {
            order: i32::from(d.order),
            start_age: d.start_age as i32,
            start_jd: d.start_jd,
            pillar: d.pillar.into(),
        }
    }
}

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

impl From<SajuChart> for FfiSajuChart {
    fn from(c: SajuChart) -> Self {
        Self {
            year_pillar: c.year_pillar.into(),
            month_pillar: c.month_pillar.into(),
            day_pillar: c.day_pillar.into(),
            hour_pillar: c.hour_pillar.into(),
            daeun_number: c.daeun_number as i32,
            is_forward_daeun: c.is_forward_daeun,
            daeun_periods: c.daeun_periods.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiSajuCalculationOutput {
    pub timezone_id: String,
    pub utc_offset_hours: f64,
    pub saju: FfiSajuChart,
}

impl From<SajuCalculationOutput> for FfiSajuCalculationOutput {
    fn from(o: SajuCalculationOutput) -> Self {
        Self {
            timezone_id: o.timezone_id,
            utc_offset_hours: o.utc_offset_hours,
            saju: o.saju.into(),
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct FfiSajuMarkdownOptions {
    pub include_meta: bool,
    pub include_pillars: bool,
    pub include_daeun: bool,
}

impl From<FfiSajuMarkdownOptions> for SajuMarkdownOptions {
    fn from(o: FfiSajuMarkdownOptions) -> Self {
        Self {
            include_meta: o.include_meta,
            include_pillars: o.include_pillars,
            include_daeun: o.include_daeun,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct FfiVedicMarkdownOptions {
    pub include_meta: bool,
    pub include_rasi: bool,
    pub include_indicators: bool,
    pub include_vargas: bool,
    pub include_dasha: bool,
}

impl From<FfiVedicMarkdownOptions> for VedicMarkdownOptions {
    fn from(o: FfiVedicMarkdownOptions) -> Self {
        Self {
            include_meta: o.include_meta,
            include_rasi: o.include_rasi,
            include_indicators: o.include_indicators,
            include_vargas: o.include_vargas,
            include_dasha: o.include_dasha,
        }
    }
}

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

impl From<FfiWesternMarkdownOptions> for WesternMarkdownOptions {
    fn from(o: FfiWesternMarkdownOptions) -> Self {
        Self {
            include_meta: o.include_meta,
            include_planets: o.include_planets,
            include_aspects: o.include_aspects,
            include_dignities: o.include_dignities,
            include_moon: o.include_moon,
            include_hours: o.include_hours,
            include_dynamic_aspects: o.include_dynamic_aspects,
            include_receptions: o.include_receptions,
            include_stars: o.include_stars,
            include_parts: o.include_parts,
            include_profection: o.include_profection,
            include_returns: o.include_returns,
            include_progressions: o.include_progressions,
            include_transits_directions: o.include_transits_directions,
        }
    }
}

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
