//! Profile Markdown report export orchestration (single-domain calculation + selective options).

use chrono::{Datelike, Utc};
use fortune_core::{
    calculate_saju_with_options, calculate_vedic_with_options, compute_western_for_input,
    CalendarDate, WesternHouseSystem,
};

use crate::markdown::{
    format_saju_chart_markdown, format_vedic_chart_markdown, format_western_chart_markdown,
    MarkdownTimeMeta, SajuMarkdownOptions, VedicMarkdownOptions, WesternMarkdownOptions,
};
use crate::models::CalculationOptions;
use crate::repository::ProfileRepositoryTrait;
use super::calculation::{
    compute_predictive_from_ephem, validate_predictive_request, PredictiveSuiteRequest,
};
use super::{FortuneBackendError, FortuneBackendService};

impl<P: ProfileRepositoryTrait, H, B> FortuneBackendService<P, H, B> {
    pub fn export_profile_saju_markdown(&self, id: &str) -> Result<String, FortuneBackendError> {
        self.export_profile_saju_markdown_with_options(id, SajuMarkdownOptions::default())
    }

    pub fn export_profile_saju_markdown_with_options(
        &self,
        id: &str,
        opts: SajuMarkdownOptions,
    ) -> Result<String, FortuneBackendError> {
        let (profile, input, tz_res, ephem) =
            self.resolve_profile_ephem(id, CalculationOptions::default())?;
        let saju = calculate_saju_with_options(
            &ephem,
            input.year,
            input.longitude,
            input.gender,
            input.saju_options,
        )
        .map_err(|e| FortuneBackendError::CalculationError(format!("Saju error: {}", e)))?;
        Ok(format_saju_chart_markdown(&profile, MarkdownTimeMeta::from_tz_resolution(&tz_res), &saju, opts))
    }

    pub fn export_profile_western_markdown(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<String, FortuneBackendError> {
        self.export_profile_western_markdown_with_options(
            id,
            house_system,
            WesternMarkdownOptions::default(),
            None,
        )
    }

    pub fn export_profile_western_markdown_with_options(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
        opts: WesternMarkdownOptions,
        target_date: Option<CalendarDate>,
    ) -> Result<String, FortuneBackendError> {
        self.export_profile_western_markdown_with_predictive(
            id,
            house_system,
            opts,
            target_date.map(|d| (d, None, None)),
        )
    }

    pub fn export_profile_western_markdown_with_predictive(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
        opts: WesternMarkdownOptions,
        target: Option<(CalendarDate, Option<u32>, Option<u32>)>,
    ) -> Result<String, FortuneBackendError> {
        let calc_opts = CalculationOptions::with_house_system(house_system);
        let (profile, input, tz_res, ephem) = self.resolve_profile_ephem(id, calc_opts)?;
        let western = compute_western_for_input(&ephem, &input);
        let need_predictive = opts.include_profection
            || opts.include_returns
            || opts.include_progressions
            || opts.include_transits_directions;
        let suite = if need_predictive {
            let (date, target_hour, target_minute) = target.unwrap_or_else(|| {
                let offset_secs = (tz_res.utc_offset_hours * 3600.0).round() as i64;
                let local_now = Utc::now() + chrono::Duration::seconds(offset_secs);
                (CalendarDate::new(local_now.year(), local_now.month(), local_now.day()), None, None)
            });
            let req = PredictiveSuiteRequest {
                profile_id: id,
                target_year: date.year,
                target_month: date.month,
                target_day: date.day,
                target_hour,
                target_minute,
                house_system,
            };
            validate_predictive_request(&req)?;
            Some(compute_predictive_from_ephem(&profile, &input, &ephem, &req))
        } else {
            None
        };
        Ok(format_western_chart_markdown(
            &profile,
            MarkdownTimeMeta::from_tz_resolution(&tz_res),
            &western,
            suite.as_ref(),
            opts,
        ))
    }

    pub fn export_profile_vedic_markdown(&self, id: &str) -> Result<String, FortuneBackendError> {
        self.export_profile_vedic_markdown_with_options(id, VedicMarkdownOptions::default())
    }

    pub fn export_profile_vedic_markdown_with_options(
        &self,
        id: &str,
        opts: VedicMarkdownOptions,
    ) -> Result<String, FortuneBackendError> {
        let (profile, input, tz_res, ephem) =
            self.resolve_profile_ephem(id, CalculationOptions::default())?;
        let vedic = calculate_vedic_with_options(&ephem, input.latitude, input.vedic_options);
        Ok(format_vedic_chart_markdown(&profile, MarkdownTimeMeta::from_tz_resolution(&tz_res), &vedic, opts))
    }
}
