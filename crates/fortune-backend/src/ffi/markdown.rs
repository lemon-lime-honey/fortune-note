//! UniFFI Markdown report export entrypoints (full and section-selective with typed option records).

use super::{
    parse_calendar_date, FfiPredictiveSuiteRequest, FfiSajuMarkdownOptions,
    FfiVedicMarkdownOptions, FfiWesternHouseSystem, FfiWesternMarkdownOptions,
    FortuneBackendFfiError, FortuneClient,
};

#[uniffi::export]
impl FortuneClient {
    pub fn export_profile_saju_markdown(&self, id: String) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_profile_saju_markdown(&id)?)
    }

    pub fn export_profile_saju_markdown_selective(
        &self,
        id: String,
        options: FfiSajuMarkdownOptions,
    ) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_profile_saju_markdown_with_options(&id, options.into())?)
    }

    pub fn export_profile_western_markdown(
        &self,
        id: String,
        house_system: Option<FfiWesternHouseSystem>,
    ) -> Result<String, FortuneBackendFfiError> {
        Ok(self
            .service
            .export_profile_western_markdown(&id, house_system.map(Into::into))?)
    }

    pub fn export_profile_western_markdown_selective(
        &self,
        id: String,
        house_system: Option<FfiWesternHouseSystem>,
        predictive_target: Option<FfiPredictiveSuiteRequest>,
        options: FfiWesternMarkdownOptions,
    ) -> Result<String, FortuneBackendFfiError> {
        let parsed_target = match predictive_target {
            Some(req) => {
                let d = parse_calendar_date(req.target_year, req.target_month, req.target_day)?;
                let (h, m) =
                    super::predictive::parse_predictive_clock(req.target_hour, req.target_minute)?;
                Some((d, h, m))
            }
            None => None,
        };
        Ok(self.service.export_profile_western_markdown_with_predictive(
            &id,
            house_system.map(Into::into),
            options.into(),
            parsed_target,
        )?)
    }

    pub fn export_profile_vedic_markdown(&self, id: String) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_profile_vedic_markdown(&id)?)
    }

    pub fn export_profile_vedic_markdown_selective(
        &self,
        id: String,
        options: FfiVedicMarkdownOptions,
    ) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_profile_vedic_markdown_with_options(&id, options.into())?)
    }
}
