// Path: core/presentation/src/main/kotlin/com/rogers/core/presentation/UiText.kt
package com.rogers.core.presentation

import android.content.Context
import androidx.annotation.StringRes

/**
 * Wraps strings that originate from — or could originate from — a string resource.
 * Use for error messages and any localizable string surfaced from the domain/data layer.
 * Use plain String for always-dynamic values (user names, formatted dates, etc.).
 */
sealed interface UiText {
    data class DynamicString(val value: String) : UiText

    class StringResource(
        @StringRes val id: Int,
        val args: Array<Any> = emptyArray()
    ) : UiText

    fun asString(context: Context): String = when (this) {
        is DynamicString -> value
        is StringResource -> context.getString(id, *args)
    }
}
