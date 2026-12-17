package com.atlassky.core

import java.net.URI

enum class AiAction { OPEN_APP, NONE }

data class AiPlan(val action: AiAction, val appName: String, val reason: String)

/**
 * AI output is data only, never a command with permission to execute actions.
 * The existing launcher catalog and explicit final user confirmation remain mandatory.
 */
object AiPlanPolicy {
    fun validate(action: String, appName: String, reason: String): AiPlan? {
        if (reason.length > 160 || reason.any { it.isISOControl() }) return null
        return when (action) {
            "open_app" -> {
                val name = appName.trim()
                if (name.length !in 1..80 || name.any { it.isISOControl() }) null
                else AiPlan(AiAction.OPEN_APP, name, reason)
            }
            "none" -> {
                if (appName.isNotEmpty()) null
                else AiPlan(AiAction.NONE, "", reason)
            }
            else -> null
        }
    }

    /** Require TLS and an HTTPS origin; path, query, fragments and userinfo are forbidden. */
    fun isValidGatewayOrigin(input: String): Boolean {
        return try {
            val url = URI(input.trim())
            url.scheme?.lowercase() == "https" &&
                !url.host.isNullOrBlank() &&
                url.userInfo == null &&
                url.fragment == null &&
                url.query == null &&
                (url.rawPath.isNullOrEmpty() || url.rawPath == "/") &&
                url.port in -1..65535 &&
                url.port != 0
        } catch (_: Exception) {
            false
        }
    }
}
