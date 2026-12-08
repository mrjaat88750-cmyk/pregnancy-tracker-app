package com.example.ui.viewmodel

import android.util.Log
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun <T> Flow<T>.asUiStateFlow(
    scope: CoroutineScope,
    tag: String,
    fallbackError: String
): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            if (root is CancellationException) throw root
            Log.w(tag, fallbackError, root)
            val lang = com.example.ui.i18n.ActiveLanguageHolder.code
            val localizedFallback = if (lang == "en") {
                fallbackError
            } else {
                com.example.ui.i18n.localizedExtrasForCode(lang).errFailedLoadData
            }
            emit(UiState.Error(friendlyFirestoreMessage(root, localizedFallback)))
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )
