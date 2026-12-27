use fortune_core::celestial::{CalendarDateTime, GeoCoordinate};
use fortune_core::{
    calculate_fortune, calculate_vedic_with_options, calculate_western_with_options,
    resolve_fortune_context, EphemerisSnapshot, FortuneCalculationInput, FortuneCalculationOutput,
    Gender, TimezoneResolution, WesternChart, WesternHouseSystem,
};

use crate::markdown::{
    format_horary_western_chart_markdown, format_prashna_vedic_chart_markdown, MarkdownTimeMeta,
};
use crate::models::{parse_core_gender, HoraryDetailBundle, HoraryQuestion};
use crate::repository::{BackupRepositoryTrait, HoraryRepositoryTrait, ProfileRepositoryTrait};
use super::{validate_datetime_and_coords, FortuneBackendError, FortuneBackendService};

impl<P, H, B> FortuneBackendService<P, H, B>
where
    P: ProfileRepositoryTrait,
    H: HoraryRepositoryTrait,
    B: BackupRepositoryTrait,
{
    fn build_horary_input(
        &self,
        item: &HoraryQuestion,
        house_system: Option<WesternHouseSystem>,
    ) -> FortuneCalculationInput {
        let gender = item
            .querent_profile_id
            .as_deref()
            .and_then(|qid| self.get_profile(qid).ok().flatten())
            .map_or(Gender::Male, |p| parse_core_gender(&p.gender));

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
        input
    }

    fn require_horary(&self, id: &str) -> Result<HoraryQuestion, FortuneBackendError> {
        self.get_horary(id)?
            .ok_or_else(|| FortuneBackendError::NotFoundError(format!("Horary {} not found", id)))
    }

    fn resolve_horary_ephem(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<(HoraryQuestion, FortuneCalculationInput, TimezoneResolution, EphemerisSnapshot), FortuneBackendError> {
        let item = self.require_horary(id)?;
        let input = self.build_horary_input(&item, house_system);
        let (tz_res, ephem) = resolve_fortune_context(&input).map_err(FortuneBackendError::CalculationError)?;
        Ok((item, input, tz_res, ephem))
    }

    fn compute_horary_western(
        input: &FortuneCalculationInput,
        ephem: &EphemerisSnapshot,
    ) -> WesternChart {
        let system = input.western_house_system.unwrap_or(WesternHouseSystem::Regiomontanus);
        let tradition = input.western_tradition.unwrap_or_else(|| system.default_tradition());
        calculate_western_with_options(
            ephem,
            input.latitude,
            system,
            tradition,
            input.gender == Gender::Male,
            true,
        )
    }

    /// Compute Western Horary + Vedic Prashna charts and Markdown reports in a single ephemeris pass (no Saju overhead).
    pub fn calculate_horary_detail_bundle(
        &self,
        id: &str,
        house_system: Option<WesternHouseSystem>,
    ) -> Result<HoraryDetailBundle, FortuneBackendError> {
        let (item, input, tz_res, ephem) = self.resolve_horary_ephem(id, house_system)?;
        let western = Self::compute_horary_western(&input, &ephem);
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
        let input = self.build_horary_input(&item, house_system);
        calculate_fortune(input).map_err(FortuneBackendError::CalculationError)
    }

    pub fn export_horary_western_markdown(&self, id: &str) -> Result<String, FortuneBackendError> {
        let (item, input, tz_res, ephem) =
            self.resolve_horary_ephem(id, Some(WesternHouseSystem::Regiomontanus))?;
        let western = Self::compute_horary_western(&input, &ephem);
        Ok(format_horary_western_chart_markdown(&item, MarkdownTimeMeta::from_tz_resolution(&tz_res), &western))
    }

    pub fn export_prashna_vedic_markdown(&self, id: &str) -> Result<String, FortuneBackendError> {
        let (item, input, tz_res, ephem) =
            self.resolve_horary_ephem(id, Some(WesternHouseSystem::Regiomontanus))?;
        let vedic = calculate_vedic_with_options(&ephem, input.latitude, input.vedic_options);
        Ok(format_prashna_vedic_chart_markdown(&item, MarkdownTimeMeta::from_tz_resolution(&tz_res), &vedic))
    }

    pub fn calculate_direct(
        &self,
        dt: CalendarDateTime,
        loc: GeoCoordinate,
        is_male: bool,
    ) -> Result<FortuneCalculationOutput, FortuneBackendError> {
        validate_datetime_and_coords(dt, loc)?;
        let input = FortuneCalculationInput::new(
            dt,
            loc,
            if is_male { Gender::Male } else { Gender::Female },
        );
        calculate_fortune(input).map_err(FortuneBackendError::CalculationError)
    }
}
