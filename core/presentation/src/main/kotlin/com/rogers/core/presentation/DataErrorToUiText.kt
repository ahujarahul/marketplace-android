// Path: core/presentation/src/main/kotlin/com/rogers/core/presentation/DataErrorToUiText.kt
package com.rogers.core.presentation

import com.rogers.core.domain.error.DataError

fun DataError.toUiText(): UiText {
    return when (this) {
        DataError.Network.NO_INTERNET ->
            UiText.DynamicString("No internet connection. Changes saved locally.")

        DataError.Network.SERVER_ERROR ->
            UiText.DynamicString("Server error. Please try again later.")

        DataError.Network.UNAUTHORIZED ->
            UiText.DynamicString("Session expired. Please sign in again.")

        DataError.Network.REQUEST_TIMEOUT ->
            UiText.DynamicString("Request timed out. Check your connection.")

        DataError.Network.TOO_MANY_REQUESTS ->
            UiText.DynamicString("Too many requests. Please slow down.")

        DataError.Network.PAYLOAD_TOO_LARGE ->
            UiText.DynamicString("File is too large to upload.")

        DataError.Network.SERIALIZATION ->
            UiText.DynamicString("Unexpected data format received.")

        DataError.Local.DISK_FULL ->
            UiText.DynamicString("Storage full. Free up space and try again.")

        DataError.Local.NOT_FOUND ->
            UiText.DynamicString("Item not found.")

        else ->
            UiText.DynamicString("Something went wrong. Please try again.")
    }
}
