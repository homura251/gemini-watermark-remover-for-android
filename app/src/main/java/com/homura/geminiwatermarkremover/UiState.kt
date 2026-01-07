package com.homura.geminiwatermarkremover

import android.graphics.Bitmap
import android.net.Uri

data class UiState(
    val inputUri: Uri? = null,
    val original: Bitmap? = null,
    val processed: Bitmap? = null,
    val isProcessing: Boolean = false,
    val lastSavedUri: Uri? = null,
    val errorMessage: String? = null,
)

