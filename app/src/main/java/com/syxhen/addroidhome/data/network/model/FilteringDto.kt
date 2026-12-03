package com.syxhen.addroidhome.data.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response model for `GET /control/filtering/status`.
 */
@Serializable
data class FilterStatusDto(
    @SerialName("enabled")
    val enabled: Boolean = false,
    @SerialName("interval")
    val intervalHours: Int = 24,
    @SerialName("filters")
    val filters: List<FilterListDto> = emptyList(),
    @SerialName("whitelist_filters")
    val whitelistFilters: List<FilterListDto> = emptyList(),
    @SerialName("user_rules")
    val userRules: List<String> = emptyList(),
) {
    val enabledBlocklistsCount: Int
        get() = filters.count { it.enabled }

    val enabledAllowlistsCount: Int
        get() = whitelistFilters.count { it.enabled }

    val activeBlocklistRulesCount: Long
        get() = filters.filter { it.enabled }.sumOf { it.rulesCount }

    val activeAllowlistRulesCount: Long
        get() = whitelistFilters.filter { it.enabled }.sumOf { it.rulesCount }
}

@Serializable
data class FilterListDto(
    @SerialName("id")
    val id: Long = 0L,
    @SerialName("enabled")
    val enabled: Boolean = false,
    @SerialName("url")
    val url: String = "",
    @SerialName("name")
    val name: String = "",
    @SerialName("rules_count")
    val rulesCount: Long = 0L,
    @SerialName("last_updated")
    val lastUpdated: String = "",
)

/**
 * Request body for `POST /control/filtering/set_rules`.
 */
@Serializable
data class SetFilteringRulesRequest(
    @SerialName("rules")
    val rules: List<String>,
)

/**
 * Nested payload for `POST /control/filtering/set_url`.
 */
@Serializable
data class FilterUrlDataDto(
    @SerialName("name")
    val name: String,
    @SerialName("url")
    val url: String,
    @SerialName("enabled")
    val enabled: Boolean,
)

/**
 * Request body for `POST /control/filtering/set_url`.
 */
@Serializable
data class SetFilterUrlRequest(
    @SerialName("url")
    val url: String,
    @SerialName("whitelist")
    val whitelist: Boolean,
    @SerialName("data")
    val data: FilterUrlDataDto,
)

/**
 * Request body for `POST /control/filtering/add_url`.
 */
@Serializable
data class AddFilterUrlRequest(
    @SerialName("name")
    val name: String,
    @SerialName("url")
    val url: String,
    @SerialName("whitelist")
    val whitelist: Boolean,
)

/**
 * Request body for `POST /control/filtering/remove_url`.
 */
@Serializable
data class RemoveFilterUrlRequest(
    @SerialName("url")
    val url: String,
    @SerialName("whitelist")
    val whitelist: Boolean,
)

/**
 * Request body for `POST /control/filtering/refresh`.
 */
@Serializable
data class RefreshFiltersRequest(
    @SerialName("whitelist")
    val whitelist: Boolean,
)

/**
 * Response model for `POST /control/filtering/refresh`.
 */
@Serializable
data class RefreshFiltersResponse(
    @SerialName("updated")
    val updated: Int = 0,
)

/**
 * Request body for `POST /control/filtering/config`.
 */
@Serializable
data class SetFilteringConfigRequest(
    @SerialName("enabled")
    val enabled: Boolean,
    @SerialName("interval")
    val intervalHours: Int,
)

/**
 * Response model for `GET /control/filtering/check_host`.
 */
@Serializable
data class CheckHostResponseDto(
    @SerialName("reason")
    val reason: String = "",
    @SerialName("filter_id")
    val legacyFilterId: Long? = null,
    @SerialName("rule")
    val legacyRule: String? = null,
    @SerialName("rules")
    val rules: List<ResultRuleDto> = emptyList(),
    @SerialName("service_name")
    val serviceName: String = "",
    @SerialName("cname")
    val cname: String = "",
    @SerialName("ip_addrs")
    val ipAddrs: List<String> = emptyList(),
) {
    val effectiveRules: List<ResultRuleDto>
        get() = when {
            rules.isNotEmpty() -> rules
            !legacyRule.isNullOrBlank() -> listOf(
                ResultRuleDto(
                    filterListId = legacyFilterId ?: QueryLogItemDto.FILTER_ID_CUSTOM_RULES,
                    text = legacyRule,
                ),
            )
            else -> emptyList()
        }

    val isBlocked: Boolean
        get() = reason in QueryLogItemDto.BLOCKED_REASONS

    val isWhitelisted: Boolean
        get() = reason == QueryLogItemDto.REASON_WHITELIST

    val isRewritten: Boolean
        get() = reason in QueryLogItemDto.REWRITTEN_REASONS

    val verdictLabel: String
        get() = when (reason) {
            "NotFilteredNotFound" -> "Allowed"
            QueryLogItemDto.REASON_WHITELIST -> "Allowed by rule"
            "NotFilteredError" -> "Filtering error"
            "FilteredBlackList" -> "Blocked"
            "FilteredSafeBrowsing" -> "Blocked (Safe Browsing)"
            "FilteredParental" -> "Blocked (Parental Control)"
            "FilteredInvalid" -> "Blocked (Invalid)"
            "FilteredSafeSearch" -> "Rewritten (Safe Search)"
            "FilteredBlockedService" -> if (serviceName.isNotBlank()) {
                "Blocked service ($serviceName)"
            } else {
                "Blocked service"
            }
            "Rewrite" -> "Rewritten (DNS Rewrite)"
            "RewriteEtcHosts" -> "Rewritten (/etc/hosts)"
            "RewriteRule" -> "Rewritten by rule"
            else -> reason.ifBlank { "Allowed" }
        }

    companion object {
        /**
         * Normalizes raw domain or pasted URL input into a clean hostname for `check_host`.
         */
        fun normalizeHostInput(rawInput: String): String {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return ""

            val withoutScheme = trimmed
                .substringAfter("://", missingDelimiterValue = trimmed)
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore('#')
                .substringAfterLast('@')

            val hostOnly = if (withoutScheme.startsWith("[")) {
                withoutScheme.substringAfter('[').substringBefore(']')
            } else if (withoutScheme.count { it == ':' } == 1) {
                withoutScheme.substringBefore(':')
            } else {
                withoutScheme
            }

            return hostOnly.trim().trimEnd('.')
        }
    }
}
