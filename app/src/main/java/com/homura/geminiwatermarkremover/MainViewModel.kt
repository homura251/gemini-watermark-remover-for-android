package com.homura.geminiwatermarkremover

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ImageRepository()

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState

    fun loadFromUri(uri: Uri) {
        _uiState.update { it.copy(isProcessing = true, errorMessage = null, lastSavedUri = null) }
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    repo.loadBitmap(getApplication(), uri)
                }
                _uiState.update {
                    it.copy(
                        inputUri = uri,
                        original = bitmap,
                        processed = null,
                        isProcessing = false
                    )
                }
            } catch (t: Throwable) {
                _uiState.update { it.copy(isProcessing = false, errorMessage = t.message ?: "加载失败") }
            }
        }
    }

    fun removeWatermark() {
        val original = _uiState.value.original ?: return
        _uiState.update { it.copy(isProcessing = true, errorMessage = null, lastSavedUri = null) }
        viewModelScope.launch {
            try {
                val processed = withContext(Dispatchers.Default) {
                    val mutable = original.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
                    NativeLib.removeWatermark(mutable)
                    mutable
                }
                _uiState.update { it.copy(processed = processed, isProcessing = false) }
            } catch (t: Throwable) {
                _uiState.update { it.copy(isProcessing = false, errorMessage = t.message ?: "处理失败") }
            }
        }
    }

    fun saveProcessed() {
        val processed = _uiState.value.processed ?: return
        val baseName = "gemini_${System.currentTimeMillis().toString(16).lowercase(Locale.ROOT)}"
        _uiState.update { it.copy(isProcessing = true, errorMessage = null, lastSavedUri = null) }
        viewModelScope.launch {
            try {
                val uri = withContext(Dispatchers.IO) {
                    repo.saveToGallery(getApplication(), processed, baseName)
                }
                _uiState.update { it.copy(isProcessing = false, lastSavedUri = uri) }
            } catch (t: Throwable) {
                _uiState.update { it.copy(isProcessing = false, errorMessage = t.message ?: "保存失败") }
            }
        }
    }
}

