use fortune_core::celestial::{CalendarDateTime, GeoCoordinate};
use fortune_core::{
    calculate_fortune, calculate_vedic_with_options, compute_western_for_input,
    resolve_fortune_context, EphemerisSnapshot, FortuneCalculationInput, FortuneCalculationOutput,
    Gender, TimezoneResolution, WesternHouseSystem,
};

use crate::markdown::{
    format_horary_western_chart_markdown, format_prashna_vedic_chart_markdown, MarkdownTimeMeta,
};
use crate::models::{parse_core_gender, HoraryDetailBundle, HoraryQuestion};
use crate::repository::{HoraryRepositoryTrait, ProfileRepositoryTrait};
use super::calculation::calculate_direct_chart;
use super::{FortuneBackendError, FortuneBackendService};

impl<P, H: HoraryRepositoryTrait, B> FortuneBackendService<P, H, B> {
    pub(crate) fn require_horary(&self, id: &str) -> Result<HoraryQuestion, FortuneBackendError> {
        self.get_horary(id)?
            .ok_or_else(|| FortuneBackendError::NotFoundError(format!("Horary {} not found", id)))
    }
}

impl<P, H, B> FortuneBackendService<P, H, B>
where
    P: ProfileRepositoryTrait,
    H: HoraryRepositoryTrait,
{
    fn build_horary_input(
        &self,
        item: &HoraryQuestion,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<FortuneCalculationInput, FortuneBackendError> {
        let gender = match item.querent_profile_id.as_deref() {
            Some(qid) => self
                .get_profile(qid)?
                .map_or(Gender::Male, |p| parse_core_gender(&p.gender)),
            None => Gender::Male,
        };

        let mut input = FortuneCalculationInput::new(
            CalendarDateTime::new(
                item.query_year,
                item.query_month,
                item.query_day,
                item.query_hour,
                item.query_minute,
                item.query_second,
            ),
            GeoCoordinate::new(item.latitude, item.longitude),
            gender,
        );
        input.western_house_system = Some(house_system.unwrap_or(WesternHouseSystem::Regiomontanus));
        input.timezone_id = Some(item.timezone_id.clone());
        input.is_horary = true;
        Ok(input)
    }

    fn resolve_horary_ephem(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<(HoraryQuestion, FortuneCalculationInput, TimezoneResolution, EphemerisSnapshot), FortuneBackendError> {
        let item = self.require_horary(id)?;
        let input = self.build_horary_input(&item, house_system)?;
        let (tz_res, ephem) = resolve_fortune_context(&input).map_err(FortuneBackendError::CalculationError)?;
        Ok((item, input, tz_res, ephem))
    }

    /// Compute Western Horary + Vedic Prashna charts and Markdown reports in a single ephemeris pass (no Saju overhead).
    pub fn calculate_horary_detail_bundle(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<HoraryDetailBundle, FortuneBackendError> {
        let (item, input, tz_res, ephem) = self.resolve_horary_ephem(id, house_system)?;
        let western = compute_western_for_input(&ephem, &input);
        let vedic = calculate_vedic_with_options(&ephem, input.latitude, input.vedic_options);
        let meta = MarkdownTimeMeta::from_tz_resolution(&tz_res);
        let western_markdown = format_horary_western_chart_markdown(&item, meta, &western);
        let prashna_markdown = format_prashna_vedic_chart_markdown(&item, meta, &vedic);

        Ok(HoraryDetailBundle {
            horary: item,
            timezone_id: tz_res.timezone_id,
            utc_offset_hours: tz_res.utc_offset_hours,
            ephemeris: ephem,
            western,
            vedic,
            western_markdown,
            prashna_markdown,
        })
    }

    pub fn calculate_horary_chart(&self, id: &str) -> Result<FortuneCalculationOutput, FortuneBackendError> {
        self.calculate_horary_chart_with_house(id, Some(WesternHouseSystem::Regiomontanus))
    }

    pub fn calculate_horary_chart_with_house(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<FortuneCalculationOutput, FortuneBackendError> {
        let item = self.require_horary(id)?;
        let input = self.build_horary_input(&item, house_system)?;
        calculate_fortune(input).map_err(FortuneBackendError::CalculationError)
    }

    pub fn export_horary_western_markdown(&self, id: &str) -> Result<String, FortuneBackendError> {
        self.export_horary_western_markdown_with_house(id, Some(WesternHouseSystem::Regiomontanus))
    }

    pub fn export_horary_western_markdown_with_house(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<String, FortuneBackendError> {
        let (item, input, tz_res, ephem) = self.resolve_horary_ephem(id, house_system)?;
        let western = compute_western_for_input(&ephem, &input);
        Ok(format_horary_western_chart_markdown(&item, MarkdownTimeMeta::from_tz_resolution(&tz_res), &western))
    }

    pub fn export_prashna_vedic_markdown(&self, id: &str) -> Result<String, FortuneBackendError> {
        let (item, input, tz_res, ephem) =
            self.resolve_horary_ephem(id, Some(WesternHouseSystem::Regiomontanus))?;
        let vedic = calculate_vedic_with_options(&ephem, input.latitude, input.vedic_options);
        Ok(format_prashna_vedic_chart_markdown(&item, MarkdownTimeMeta::from_tz_resolution(&tz_res), &vedic))
    }
}

impl<P, H, B> FortuneBackendService<P, H, B> {
    pub fn calculate_direct(
        &self,
        dt: CalendarDateTime,
        loc: GeoCoordinate,
        is_male: bool,
    ) -> Result<FortuneCalculationOutput, FortuneBackendError> {
        calculate_direct_chart(dt, loc, is_male)
    }
}
