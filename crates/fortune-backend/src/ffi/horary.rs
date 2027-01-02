use crate::models::{CreateHoraryParams, UpdateHoraryParams};
use super::{
    validation_err, FfiCreateHoraryParams, FfiFortuneCalculationOutput, FfiHoraryDetailBundle,
    FfiHoraryQuestion, FfiWesternHouseSystem, FortuneBackendFfiError, FortuneClient,
};

#[uniffi::export]
impl FortuneClient {
    pub fn create_horary(
        &self,
        params: FfiCreateHoraryParams,
    ) -> Result<FfiHoraryQuestion, FortuneBackendFfiError> {
        let core_params = CreateHoraryParams::try_from(params).map_err(validation_err)?;
        Ok(self.service.create_horary(core_params)?.into())
    }

    pub fn get_horary(&self, id: String) -> Result<Option<FfiHoraryQuestion>, FortuneBackendFfiError> {
        Ok(self.service.get_horary(&id)?.map(Into::into))
    }

    pub fn list_horary(
        &self,
        category: Option<String>,
        querent_id: Option<String>,
    ) -> Result<Vec<FfiHoraryQuestion>, FortuneBackendFfiError> {
        Ok(self
            .service
            .list_horary(category.as_deref(), querent_id.as_deref())?
            .into_iter()
            .map(Into::into)
            .collect())
    }

    pub fn update_horary(
        &self,
        id: String,
        params: FfiCreateHoraryParams,
    ) -> Result<FfiHoraryQuestion, FortuneBackendFfiError> {
        let core_params = UpdateHoraryParams::try_from(params).map_err(validation_err)?;
        Ok(self.service.update_horary(&id, core_params)?.into())
    }

    pub fn delete_horary(&self, id: String) -> Result<bool, FortuneBackendFfiError> {
        Ok(self.service.delete_horary(&id)?)
    }

    pub fn calculate_horary_chart(
        &self,
        id: String,
    ) -> Result<FfiFortuneCalculationOutput, FortuneBackendFfiError> {
        Ok(self.service.calculate_horary_chart(&id)?.into())
    }

    pub fn calculate_horary_chart_with_house(
        &self,
        id: String,
        house_system: Option<FfiWesternHouseSystem>,
    ) -> Result<FfiFortuneCalculationOutput, FortuneBackendFfiError> {
        Ok(self
            .service
            .calculate_horary_chart_with_house(&id, house_system.map(Into::into))?
            .into())
    }

    pub fn calculate_horary_detail_bundle(
        &self,
        id: String,
        house_system: Option<FfiWesternHouseSystem>,
    ) -> Result<FfiHoraryDetailBundle, FortuneBackendFfiError> {
        Ok(self
            .service
            .calculate_horary_detail_bundle(&id, house_system.map(Into::into))?
            .into())
    }

    pub fn export_horary_western_markdown(&self, id: String) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_horary_western_markdown(&id)?)
    }

    pub fn export_horary_western_markdown_with_house(
        &self,
        id: String,
        house_system: Option<FfiWesternHouseSystem>,
    ) -> Result<String, FortuneBackendFfiError> {
        Ok(self
            .service
            .export_horary_western_markdown_with_house(&id, house_system.map(Into::into))?)
    }

    pub fn export_prashna_vedic_markdown(&self, id: String) -> Result<String, FortuneBackendFfiError> {
        Ok(self.service.export_prashna_vedic_markdown(&id)?)
    }
}
