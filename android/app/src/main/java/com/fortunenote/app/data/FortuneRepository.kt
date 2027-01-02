package com.fortunenote.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.fortune_backend.FortuneClient
import uniffi.fortune_backend.fortuneValidateBackupJson

interface ProfileCrudDataSource {
    suspend fun createProfile(request: CreateProfileRequest): Result<ProfileDto>
    suspend fun updateProfile(id: String, request: UpdateProfileRequest): Result<ProfileDto>
    suspend fun listProfiles(search: String? = null): Result<List<ProfileDto>>
    suspend fun deleteProfile(id: String): Result<Boolean>
}

interface ProfileCalculationDataSource {
    suspend fun calculateSaju(id: String): Result<SajuCalculationOutputDto>
    suspend fun calculateWestern(
        id: String,
        houseSystem: WesternHouseSystemDto?
    ): Result<WesternCalculationOutputDto>
    suspend fun calculateVedic(id: String): Result<VedicCalculationOutputDto>
    suspend fun calculatePredictiveSuite(
        id: String,
        request: PredictiveSuiteRequestDto
    ): Result<PredictiveSuiteData>
}

interface ProfileMarkdownExportDataSource {
    suspend fun exportSajuMarkdownSelective(
        id: String,
        options: SajuMarkdownOptionsDto
    ): Result<String>
    suspend fun exportWesternMarkdownSelective(
        id: String,
        houseSystem: WesternHouseSystemDto?,
        predictiveTarget: PredictiveSuiteRequestDto?,
        options: WesternMarkdownOptionsDto
    ): Result<String>
    suspend fun exportVedicMarkdownSelective(
        id: String,
        options: VedicMarkdownOptionsDto
    ): Result<String>
}

interface ProfileDataSource :
    ProfileCrudDataSource,
    ProfileCalculationDataSource,
    ProfileMarkdownExportDataSource

interface HoraryCrudDataSource {
    suspend fun createHorary(request: CreateHoraryRequest): Result<HoraryDto>
    suspend fun updateHorary(id: String, request: UpdateHoraryRequest): Result<HoraryDto>
    suspend fun listHorary(category: String? = null, querentId: String? = null): Result<List<HoraryDto>>
    suspend fun deleteHorary(id: String): Result<Boolean>
}

interface HoraryCalculationDataSource {
    suspend fun calculateDetailBundle(
        id: String,
        houseSystem: WesternHouseSystemDto? = null
    ): Result<HoraryDetailBundleDto>
}

interface HoraryDataSource : HoraryCrudDataSource, HoraryCalculationDataSource

interface BackupDataSource {
    suspend fun exportBackupJson(): Result<String>
    suspend fun validateBackupPreview(jsonStr: String): Result<BackupPreview>
    suspend fun importBackupJson(jsonStr: String, replaceExisting: Boolean): Result<ImportSummaryDto>
}

internal suspend inline fun <T> ioCatching(crossinline block: () -> T): Result<T> =
    withContext(Dispatchers.IO) { runCatching { block() } }

private class RustProfileDataSource(
    private val client: FortuneClient
) : ProfileDataSource {
    override suspend fun createProfile(request: CreateProfileRequest): Result<ProfileDto> =
        ioCatching { client.createProfile(request) }

    override suspend fun updateProfile(id: String, request: UpdateProfileRequest): Result<ProfileDto> =
        ioCatching { client.updateProfile(id, request) }

    override suspend fun listProfiles(search: String?): Result<List<ProfileDto>> =
        ioCatching { client.listProfiles(search) }

    override suspend fun deleteProfile(id: String): Result<Boolean> =
        ioCatching { client.deleteProfile(id) }

    override suspend fun calculateSaju(id: String): Result<SajuCalculationOutputDto> =
        ioCatching { client.calculateProfileSaju(id) }

    override suspend fun calculateWestern(
        id: String,
        houseSystem: WesternHouseSystemDto?
    ): Result<WesternCalculationOutputDto> =
        ioCatching { client.calculateProfileWestern(id, houseSystem) }

    override suspend fun calculateVedic(id: String): Result<VedicCalculationOutputDto> =
        ioCatching { client.calculateProfileVedic(id) }

    override suspend fun calculatePredictiveSuite(
        id: String,
        request: PredictiveSuiteRequestDto
    ): Result<PredictiveSuiteData> =
        ioCatching { client.calculateProfilePredictiveSuite(id, request) }

    override suspend fun exportSajuMarkdownSelective(
        id: String,
        options: SajuMarkdownOptionsDto
    ): Result<String> =
        ioCatching { client.exportProfileSajuMarkdownSelective(id, options) }

    override suspend fun exportWesternMarkdownSelective(
        id: String,
        houseSystem: WesternHouseSystemDto?,
        predictiveTarget: PredictiveSuiteRequestDto?,
        options: WesternMarkdownOptionsDto
    ): Result<String> =
        ioCatching {
            client.exportProfileWesternMarkdownSelective(id, houseSystem, predictiveTarget, options)
        }

    override suspend fun exportVedicMarkdownSelective(
        id: String,
        options: VedicMarkdownOptionsDto
    ): Result<String> =
        ioCatching { client.exportProfileVedicMarkdownSelective(id, options) }
}

private class RustHoraryDataSource(
    private val client: FortuneClient
) : HoraryDataSource {
    override suspend fun createHorary(request: CreateHoraryRequest): Result<HoraryDto> =
        ioCatching { client.createHorary(request) }

    override suspend fun updateHorary(id: String, request: UpdateHoraryRequest): Result<HoraryDto> =
        ioCatching { client.updateHorary(id, request) }

    override suspend fun listHorary(category: String?, querentId: String?): Result<List<HoraryDto>> =
        ioCatching { client.listHorary(category, querentId) }

    override suspend fun deleteHorary(id: String): Result<Boolean> =
        ioCatching { client.deleteHorary(id) }

    override suspend fun calculateDetailBundle(
        id: String,
        houseSystem: WesternHouseSystemDto?
    ): Result<HoraryDetailBundleDto> =
        ioCatching { client.calculateHoraryDetailBundle(id, houseSystem) }
}

private class RustBackupDataSource(
    private val client: FortuneClient
) : BackupDataSource {
    override suspend fun exportBackupJson(): Result<String> =
        ioCatching { client.exportBackupJson() }

    override suspend fun validateBackupPreview(jsonStr: String): Result<BackupPreview> =
        ioCatching {
            val preview = fortuneValidateBackupJson(jsonStr)
            BackupPreview(
                app = preview.app,
                version = preview.version,
                exportedAt = preview.exportedAt,
                profileCount = preview.profileCount,
                horaryCount = preview.horaryCount,
                rawJson = jsonStr
            )
        }

    override suspend fun importBackupJson(
        jsonStr: String,
        replaceExisting: Boolean
    ): Result<ImportSummaryDto> =
        ioCatching { client.importBackupJson(jsonStr, replaceExisting) }
}

class FortuneRepository(
    client: FortuneClient
) {
    val profiles: ProfileDataSource = RustProfileDataSource(client)
    val horary: HoraryDataSource = RustHoraryDataSource(client)
    val backup: BackupDataSource = RustBackupDataSource(client)
}
