package com.fortunenote.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.fortune_backend.FortuneClient

interface ProfileDataSource {
    suspend fun createProfile(request: CreateProfileRequest): Result<ProfileDto>
    suspend fun updateProfile(id: String, request: UpdateProfileRequest): Result<ProfileDto>
    suspend fun listProfiles(search: String? = null): Result<List<ProfileDto>>
    suspend fun deleteProfile(id: String): Result<Boolean>
    suspend fun calculateSaju(id: String): Result<SajuCalculationOutputDto>
    suspend fun calculateWestern(id: String, houseSystem: WesternHouseSystemDto?): Result<WesternCalculationOutputDto>
    suspend fun calculateVedic(id: String): Result<VedicCalculationOutputDto>
    suspend fun calculatePredictiveSuite(
        id: String,
        request: PredictiveSuiteRequestDto
    ): Result<PredictiveSuiteData>
    suspend fun exportSajuMarkdownSelective(
        id: String,
        options: SajuMarkdownOptionsDto
    ): Result<String>
    suspend fun exportWesternMarkdownSelective(
        id: String,
        houseSystem: WesternHouseSystemDto?,
        targetDate: CalendarDateDto?,
        options: WesternMarkdownOptionsDto
    ): Result<String>
    suspend fun exportVedicMarkdownSelective(
        id: String,
        options: VedicMarkdownOptionsDto
    ): Result<String>
}

interface HoraryDataSource {
    suspend fun createHorary(request: CreateHoraryRequest): Result<HoraryDto>
    suspend fun updateHorary(id: String, request: UpdateHoraryRequest): Result<HoraryDto>
    suspend fun listHorary(category: String? = null, querentId: String? = null): Result<List<HoraryDto>>
    suspend fun deleteHorary(id: String): Result<Boolean>
    suspend fun calculateDetailBundle(id: String, houseSystem: WesternHouseSystemDto? = null): Result<HoraryDetailBundleDto>
}

interface BackupDataSource {
    suspend fun exportBackupJson(): Result<String>
    suspend fun importBackupJson(jsonStr: String, replaceExisting: Boolean): Result<ImportSummaryDto>
}

private class RustProfileDataSource(
    private val client: FortuneClient
) : ProfileDataSource {
    override suspend fun createProfile(request: CreateProfileRequest): Result<ProfileDto> =
        withContext(Dispatchers.IO) { runCatching { client.createProfile(request) } }

    override suspend fun updateProfile(id: String, request: UpdateProfileRequest): Result<ProfileDto> =
        withContext(Dispatchers.IO) { runCatching { client.updateProfile(id, request) } }

    override suspend fun listProfiles(search: String?): Result<List<ProfileDto>> =
        withContext(Dispatchers.IO) { runCatching { client.listProfiles(search) } }

    override suspend fun deleteProfile(id: String): Result<Boolean> =
        withContext(Dispatchers.IO) { runCatching { client.deleteProfile(id) } }

    override suspend fun calculateSaju(id: String): Result<SajuCalculationOutputDto> =
        withContext(Dispatchers.IO) { runCatching { client.calculateProfileSaju(id) } }

    override suspend fun calculateWestern(
        id: String,
        houseSystem: WesternHouseSystemDto?
    ): Result<WesternCalculationOutputDto> =
        withContext(Dispatchers.IO) { runCatching { client.calculateProfileWestern(id, houseSystem) } }

    override suspend fun calculateVedic(id: String): Result<VedicCalculationOutputDto> =
        withContext(Dispatchers.IO) { runCatching { client.calculateProfileVedic(id) } }

    override suspend fun calculatePredictiveSuite(
        id: String,
        request: PredictiveSuiteRequestDto
    ): Result<PredictiveSuiteData> =
        withContext(Dispatchers.IO) { runCatching { client.calculateProfilePredictiveSuite(id, request) } }

    override suspend fun exportSajuMarkdownSelective(
        id: String,
        options: SajuMarkdownOptionsDto
    ): Result<String> =
        withContext(Dispatchers.IO) { runCatching { client.exportProfileSajuMarkdownSelective(id, options) } }

    override suspend fun exportWesternMarkdownSelective(
        id: String,
        houseSystem: WesternHouseSystemDto?,
        targetDate: CalendarDateDto?,
        options: WesternMarkdownOptionsDto
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching { client.exportProfileWesternMarkdownSelective(id, houseSystem, targetDate, options) }
    }

    override suspend fun exportVedicMarkdownSelective(
        id: String,
        options: VedicMarkdownOptionsDto
    ): Result<String> =
        withContext(Dispatchers.IO) { runCatching { client.exportProfileVedicMarkdownSelective(id, options) } }
}

private class RustHoraryDataSource(
    private val client: FortuneClient
) : HoraryDataSource {
    override suspend fun createHorary(request: CreateHoraryRequest): Result<HoraryDto> =
        withContext(Dispatchers.IO) { runCatching { client.createHorary(request) } }

    override suspend fun updateHorary(id: String, request: UpdateHoraryRequest): Result<HoraryDto> =
        withContext(Dispatchers.IO) { runCatching { client.updateHorary(id, request) } }

    override suspend fun listHorary(category: String?, querentId: String?): Result<List<HoraryDto>> =
        withContext(Dispatchers.IO) { runCatching { client.listHorary(category, querentId) } }

    override suspend fun deleteHorary(id: String): Result<Boolean> =
        withContext(Dispatchers.IO) { runCatching { client.deleteHorary(id) } }

    override suspend fun calculateDetailBundle(
        id: String,
        houseSystem: WesternHouseSystemDto?
    ): Result<HoraryDetailBundleDto> =
        withContext(Dispatchers.IO) { runCatching { client.calculateHoraryDetailBundle(id, houseSystem) } }
}

private class RustBackupDataSource(
    private val client: FortuneClient
) : BackupDataSource {
    override suspend fun exportBackupJson(): Result<String> =
        withContext(Dispatchers.IO) { runCatching { client.exportBackupJson() } }

    override suspend fun importBackupJson(
        jsonStr: String,
        replaceExisting: Boolean
    ): Result<ImportSummaryDto> =
        withContext(Dispatchers.IO) { runCatching { client.importBackupJson(jsonStr, replaceExisting) } }
}

class FortuneRepository(
    client: FortuneClient
) {
    val profiles: ProfileDataSource = RustProfileDataSource(client)
    val horary: HoraryDataSource = RustHoraryDataSource(client)
    val backup: BackupDataSource = RustBackupDataSource(client)
}
