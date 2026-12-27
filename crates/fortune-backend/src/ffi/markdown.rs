//! UniFFI Markdown report export entrypoints (full and section-selective with typed option records).

use super::{
    parse_calendar_date, FfiCalendarDate, FfiSajuMarkdownOptions, FfiVedicMarkdownOptions,
    FfiWesternHouseSystem, FfiWesternMarkdownOptions, FortuneBackendFfiError, FortuneClient,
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
        target_date: Option<FfiCalendarDate>,
        options: FfiWesternMarkdownOptions,
    ) -> Result<String, FortuneBackendFfiError> {
        let core_date = target_date
            .map(|d| parse_calendar_date(d.year, d.month, d.day))
            .transpose()?;
        Ok(self.service.export_profile_western_markdown_with_options(
            &id,
            house_system.map(Into::into),
            options.into(),
            core_date,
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
