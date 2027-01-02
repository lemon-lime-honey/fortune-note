package com.fortunenote.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

internal inline fun <reified VM : ViewModel> singleViewModelFactory(
    crossinline creator: () -> VM
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(VM::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return creator() as T
    }
}

data class AsyncResourceState<out T, out K>(
    val data: T? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val loadedKey: K? = null
)

enum class ProfileDomainTab(val tabTitle: String) {
    SAJU("FOUR PILLARS"),
    WESTERN("WESTERN"),
    VEDIC("VEDIC")
}

sealed interface DomainCopySelection {
    val includeMeta: Boolean
    fun withIncludeMeta(include: Boolean): DomainCopySelection

    data class Saju(
        override val includeMeta: Boolean = true,
        val includePillars: Boolean = true,
        val includeDaeun: Boolean = true
    ) : DomainCopySelection {
        override fun withIncludeMeta(include: Boolean): DomainCopySelection = copy(includeMeta = include)

        companion object {
            fun basicOnly() = Saju(includeMeta = true, includePillars = true, includeDaeun = false)
        }
    }

    data class Western(
        override val includeMeta: Boolean = true,
        val includePlanets: Boolean = true,
        val includeAspects: Boolean = true,
        val includeDignities: Boolean = true,
        val includeMoon: Boolean = true,
        val includeHours: Boolean = true,
        val includeDynamicAspects: Boolean = true,
        val includeReceptions: Boolean = true,
        val includeStars: Boolean = true,
        val includeParts: Boolean = true,
        val includeProfection: Boolean = true,
        val includeReturns: Boolean = true,
        val includeProgressions: Boolean = true,
        val includeTransitsDirections: Boolean = true
    ) : DomainCopySelection {
        override fun withIncludeMeta(include: Boolean): DomainCopySelection = copy(includeMeta = include)

        companion object {
            fun basicOnly() = Western(
                includeMeta = true,
                includePlanets = true,
                includeAspects = true,
                includeDignities = false,
                includeMoon = false,
                includeHours = false,
                includeDynamicAspects = false,
                includeReceptions = false,
                includeStars = false,
                includeParts = false,
                includeProfection = false,
                includeReturns = false,
                includeProgressions = false,
                includeTransitsDirections = false
            )
        }
    }

    data class Vedic(
        override val includeMeta: Boolean = true,
        val includeRasi: Boolean = true,
        val includeIndicators: Boolean = true,
        val includeVargas: Boolean = true,
        val includeDasha: Boolean = true
    ) : DomainCopySelection {
        override fun withIncludeMeta(include: Boolean): DomainCopySelection = copy(includeMeta = include)

        companion object {
            fun basicOnly() = Vedic(
                includeMeta = true,
                includeRasi = true,
                includeIndicators = false,
                includeVargas = false,
                includeDasha = false
            )
        }
    }

    companion object {
        fun allSelected(domain: ProfileDomainTab): DomainCopySelection = when (domain) {
            ProfileDomainTab.SAJU -> Saju()
            ProfileDomainTab.WESTERN -> Western()
            ProfileDomainTab.VEDIC -> Vedic()
        }

        fun basicOnly(domain: ProfileDomainTab): DomainCopySelection = when (domain) {
            ProfileDomainTab.SAJU -> Saju.basicOnly()
            ProfileDomainTab.WESTERN -> Western.basicOnly()
            ProfileDomainTab.VEDIC -> Vedic.basicOnly()
        }
    }
}
