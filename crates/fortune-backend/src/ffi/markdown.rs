//! UniFFI Markdown report export entrypoints (full and section-selective).

use fortune_core::CalendarDate;
use serde::Deserialize;

use crate::markdown::{SajuMarkdownOptions, VedicMarkdownOptions, WesternMarkdownOptions};
use super::{from_json, FortuneBackendFfiError, FortuneClient};

#[derive(Deserialize)]
struct WesternSelectiveMarkdownJsonRequest {
    #[serde(default)]
    house_system: Option<String>,
    #[serde(default)]
    target_year: Option<i32>,
    #[serde(default)]
    target_month: Option<u32>,
    #[serde(default)]
    target_day: Option<u32>,
    #[serde(default)]
    options: WesternMarkdownOptions,
}

#[uniffi::export]
impl FortuneClient {
    pub fn export_profile_saju_markdown(&self, id: String) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_profile_saju_markdown(&id)?)
    }

    pub fn export_profile_saju_markdown_selective(
        &self,
        id: String,
        options_json: String,
    ) -> Result<String, FortuneBackendFfiError> {
        let opts: SajuMarkdownOptions = from_json(&options_json, "saju markdown options")?;
        Ok(self.service.export_profile_saju_markdown_with_options(&id, opts)?)
    }

    pub fn export_profile_western_markdown(
        &self,
        id: String,
        house_system: Option<String>,
    ) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_profile_western_markdown(&id, house_system.as_deref())?)
    }

    pub fn export_profile_western_markdown_selective(
        &self,
        id: String,
        request_json: String,
    ) -> Result<String, FortuneBackendFfiError> {
        let req: WesternSelectiveMarkdownJsonRequest = from_json(&request_json, "western markdown options")?;
        let target_date = match (req.target_year, req.target_month, req.target_day) {
            (Some(y), Some(m), Some(d)) => Some(CalendarDate::new(y, m, d)),
            _ => None,
        };
        Ok(self.service.export_profile_western_markdown_with_options(
            &id,
            req.house_system.as_deref(),
            req.options,
            target_date,
        )?)
    }

    pub fn export_profile_vedic_markdown(&self, id: String) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_profile_vedic_markdown(&id)?)
    }

    pub fn export_profile_vedic_markdown_selective(
        &self,
        id: String,
        options_json: String,
    ) -> Result<String, FortuneBackendFfiError> {
        let opts: VedicMarkdownOptions = from_json(&options_json, "vedic markdown options")?;
        Ok(self.service.export_profile_vedic_markdown_with_options(&id, opts)?)
    }
}
