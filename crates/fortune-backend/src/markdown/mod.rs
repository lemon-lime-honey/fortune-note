//! LLM-friendly Markdown report formatters split by astrological domain,
//! supporting both full and section-selective exports from a single Rust source of truth.

mod options;
mod vedic;
mod western;
mod western_predictive;

use crate::models::{HoraryQuestion, Profile};
use fortune_core::celestial::ZODIAC_SIGNS;
use fortune_core::western::predictive::PredictiveSuite;
use fortune_core::{
    FortuneCalculationOutput, SajuChart, TimezoneResolution, VedicChart, WesternChart,
};

pub(super) fn zodiac_sign_name(idx: impl Into<usize>) -> &'static str {
    ZODIAC_SIGNS[idx.into() % 12]
}

pub(super) fn format_sign_deg_2dp(sign_index: impl Into<usize>, sign_degree: f64) -> String {
    format!(
        "{:.2}° ({})",
        fortune_core::clamp_sign_degree_2dp(sign_degree),
        zodiac_sign_name(sign_index)
    )
}

pub(super) fn format_lon_as_sign_deg(longitude_deg: f64) -> String {
    let (sign_idx, sign_deg) = fortune_core::longitude_to_sign_and_degree(longitude_deg);
    format_sign_deg_2dp(sign_idx, sign_deg)
}

pub(super) fn push_titled_section_if_nonempty(out: &mut String, heading: &str, body: &str) {
    let trimmed = body.trim_start_matches('\n');
    if trimmed.trim().is_empty() {
        return;
    }
    out.push_str(heading);
    if !heading.ends_with('\n') {
        out.push('\n');
    }
    out.push_str(trimmed);
    if !out.ends_with('\n') {
        out.push('\n');
    }
    out.push('\n');
}

pub use options::{SajuMarkdownOptions, VedicMarkdownOptions, WesternMarkdownOptions};
pub use western_predictive::{
    append_western_predictive_details, append_western_predictive_details_with_options,
};

#[derive(Debug, Clone, Copy)]
pub struct MarkdownTimeMeta<'a> {
    pub timezone_id: &'a str,
    pub utc_offset_hours: f64,
    pub utc_datetime: Option<(i32, u32, u32, u32, u32, f64)>,
}

impl<'a> MarkdownTimeMeta<'a> {
    pub const fn new(
        timezone_id: &'a str,
        utc_offset_hours: f64,
        utc_datetime: Option<(i32, u32, u32, u32, u32, f64)>,
    ) -> Self {
        Self { timezone_id, utc_offset_hours, utc_datetime }
    }

    pub const fn from_chart(chart: &'a FortuneCalculationOutput) -> Self {
        Self::new(
            chart.timezone_id.as_str(),
            chart.utc_offset_hours,
            Some((
                chart.utc_year,
                chart.utc_month,
                chart.utc_day,
                chart.utc_hour,
                chart.utc_minute,
                chart.utc_second,
            )),
        )
    }

    pub const fn from_tz_resolution(tz: &'a TimezoneResolution) -> Self {
        Self::new(
            tz.timezone_id.as_str(),
            tz.utc_offset_hours,
            Some((tz.utc_year, tz.utc_month, tz.utc_day, tz.utc_hour, tz.utc_minute, tz.utc_second)),
        )
    }
}

fn append_profile_meta_if(
    out: &mut String,
    include_meta: bool,
    profile: &Profile,
    meta: MarkdownTimeMeta<'_>,
    header: &str,
) {
    if !include_meta {
        return;
    }
    out.push_str(&format!("# {}: {}\n\n", header, profile.name));
    out.push_str("## 1. 인물 기본 정보\n");
    out.push_str(&format!("- 성별: {}\n", if profile.gender.eq_ignore_ascii_case("male") { "남성" } else { "여성" }));
    out.push_str(&format!(
        "- 출생 일시: {:04}-{:02}-{:02} {:02}:{:02}:{:02} (현지 기준)\n",
        profile.birth_year,
        profile.birth_month,
        profile.birth_day,
        profile.birth_hour,
        profile.birth_minute,
        profile.birth_second as u32
    ));
    out.push_str(&format!("- 관측 위치: 위도 {:.4}°, 경도 {:.4}°\n", profile.latitude, profile.longitude));
    out.push_str(&format!(
        "- 시간대 보정: {} (UTC {:+0.1}시간)\n",
        meta.timezone_id, meta.utc_offset_hours
    ));
    if let Some((uy, um, ud, uh, umin, usec)) = meta.utc_datetime {
        out.push_str(&format!(
            "- UTC 변환 일시: {:04}-{:02}-{:02} {:02}:{:02}:{:02}\n",
            uy, um, ud, uh, umin, usec as u32
        ));
    }
    if !profile.notes.is_empty() {
        out.push_str(&format!("- 비고: {}\n", profile.notes));
    }
    out.push('\n');
}

fn append_horary_meta(out: &mut String, horary: &HoraryQuestion, meta: MarkdownTimeMeta<'_>, header: &str) {
    out.push_str(&format!("# {}: {}\n\n", header, horary.title));
    out.push_str("## 1. 질문 메타 정보\n");
    out.push_str(&format!("- 분류: {}\n", horary.category));
    out.push_str(&format!("- 질문 본문: {}\n", horary.question_text));
    out.push_str(&format!(
        "- 질문 발생 일시: {:04}-{:02}-{:02} {:02}:{:02}:{:02} (현지 기준)\n",
        horary.query_year, horary.query_month, horary.query_day, horary.query_hour, horary.query_minute, horary.query_second as u32
    ));
    out.push_str(&format!("- 질문 장소 좌표: 위도 {:.4}°, 경도 {:.4}°\n", horary.latitude, horary.longitude));
    out.push_str(&format!("- 시간대: {} (UTC {:+0.1}시간)\n", meta.timezone_id, meta.utc_offset_hours));
    if !horary.result_notes.is_empty() {
        out.push_str(&format!("- 사후 실현 결과 판정: {}\n", horary.result_notes));
    }
    out.push('\n');
}

/// Format Saju Markdown report from domain `SajuChart` with section-selective options.
pub fn format_saju_chart_markdown(
    profile: &Profile,
    meta: MarkdownTimeMeta<'_>,
    saju: &SajuChart,
    opts: SajuMarkdownOptions,
) -> String {
    let mut out = String::new();
    append_profile_meta_if(&mut out, opts.include_meta, profile, meta, "사주명리 분석 데이터");
    if opts.include_pillars || opts.include_daeun {
        out.push_str("## 2. 사주팔자 명식 (Four Pillars of Destiny)\n");
    }
    if opts.include_pillars {
        out.push_str(&format!(
            "- 명식: 연주 [{} ({})], 월주 [{} ({})], 일주 [{} ({})], 시주 [{} ({})]\n",
            saju.year_pillar.korean(), saju.year_pillar.hanja(),
            saju.month_pillar.korean(), saju.month_pillar.hanja(),
            saju.day_pillar.korean(), saju.day_pillar.hanja(),
            saju.hour_pillar.korean(), saju.hour_pillar.hanja()
        ));
        out.push_str(&format!(
            "- 대운 방향: {} (대운수: {})\n",
            if saju.is_forward_daeun { "순행" } else { "역행" },
            saju.daeun_number
        ));
    }
    if opts.include_daeun {
        out.push_str("- 10년 주기 대운 흐름:\n");
        for d in &saju.daeun_periods {
            out.push_str(&format!(
                "  * {}세 ~ {}세: [{} ({})]\n",
                d.start_age, d.start_age + 9, d.pillar.korean(), d.pillar.hanja()
            ));
        }
    }
    if opts.include_pillars || opts.include_daeun {
        out.push('\n');
    }
    out
}

/// Format Western Natal Markdown report from domain `WesternChart` with optional predictive suite and selective options.
pub fn format_western_chart_markdown(
    profile: &Profile,
    meta: MarkdownTimeMeta<'_>,
    western: &WesternChart,
    suite: Option<&PredictiveSuite>,
    opts: WesternMarkdownOptions,
) -> String {
    let mut out = String::new();
    append_profile_meta_if(&mut out, opts.include_meta, profile, meta, "서양 점성술 (Western Tropical Natal Chart)");
    western::append_western_details_with_options(&mut out, western, false, opts);
    if let Some(s) = suite {
        western_predictive::append_western_predictive_details_with_options(&mut out, s, opts);
    }
    out
}

/// Format Vedic Natal Markdown report from domain `VedicChart` with section-selective options.
pub fn format_vedic_chart_markdown(
    profile: &Profile,
    meta: MarkdownTimeMeta<'_>,
    vedic: &VedicChart,
    opts: VedicMarkdownOptions,
) -> String {
    let mut out = String::new();
    append_profile_meta_if(&mut out, opts.include_meta, profile, meta, "베다 점성술 분석 데이터");
    vedic::append_vedic_details_with_options(&mut out, vedic, false, opts);
    out
}

/// Format Western Horary Markdown report from domain `WesternChart`.
pub fn format_horary_western_chart_markdown(
    horary: &HoraryQuestion,
    meta: MarkdownTimeMeta<'_>,
    western: &WesternChart,
) -> String {
    let mut out = String::new();
    append_horary_meta(&mut out, horary, meta, "호라리 질의 분석 데이터 (Western Tropical)");
    western::append_western_details_with_options(&mut out, western, true, WesternMarkdownOptions::default());
    out
}

/// Format Vedic Prashna Markdown report from domain `VedicChart`.
pub fn format_prashna_vedic_chart_markdown(
    horary: &HoraryQuestion,
    meta: MarkdownTimeMeta<'_>,
    vedic: &VedicChart,
) -> String {
    let mut out = String::new();
    append_horary_meta(&mut out, horary, meta, "프라슈나 질의 분석 데이터 (Vedic Sidereal)");
    vedic::append_vedic_details_with_options(&mut out, vedic, true, VedicMarkdownOptions::default());
    out
}

pub fn format_profile_saju_markdown(profile: &Profile, chart: &FortuneCalculationOutput) -> String {
    format_saju_chart_markdown(profile, MarkdownTimeMeta::from_chart(chart), &chart.saju, SajuMarkdownOptions::default())
}

pub fn format_profile_western_markdown(profile: &Profile, chart: &FortuneCalculationOutput) -> String {
    format_profile_western_markdown_with_predictive(profile, chart, None)
}

pub fn format_profile_western_markdown_with_predictive(
    profile: &Profile,
    chart: &FortuneCalculationOutput,
    suite: Option<&PredictiveSuite>,
) -> String {
    format_western_chart_markdown(
        profile,
        MarkdownTimeMeta::from_chart(chart),
        &chart.western,
        suite,
        WesternMarkdownOptions::default(),
    )
}

pub fn format_profile_vedic_markdown(profile: &Profile, chart: &FortuneCalculationOutput) -> String {
    format_vedic_chart_markdown(profile, MarkdownTimeMeta::from_chart(chart), &chart.vedic, VedicMarkdownOptions::default())
}

pub fn format_horary_western_markdown(horary: &HoraryQuestion, chart: &FortuneCalculationOutput) -> String {
    format_horary_western_chart_markdown(horary, MarkdownTimeMeta::from_chart(chart), &chart.western)
}

pub fn format_prashna_vedic_markdown(horary: &HoraryQuestion, chart: &FortuneCalculationOutput) -> String {
    format_prashna_vedic_chart_markdown(horary, MarkdownTimeMeta::from_chart(chart), &chart.vedic)
}
