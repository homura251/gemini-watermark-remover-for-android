package com.homura.geminiwatermarkremover

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        initNativeAlphaMaps()
        handleIncomingIntent(intent)

        setContent {
            MaterialTheme {
                App(vm = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val uri = intent.getParcelableExtraCompat(Intent.EXTRA_STREAM, Uri::class.java)
            if (uri != null) vm.loadFromUri(uri)
        }
    }

    private fun initNativeAlphaMaps() {
        val alpha48 = assets.open("alpha48.bin").use { it.readBytes() }
        val alpha96 = assets.open("alpha96.bin").use { it.readBytes() }
        NativeLib.initAlphaMaps(alpha48, alpha96)
    }
}

@Composable
private fun App(vm: MainViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { msg ->
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri -> if (uri != null) vm.loadFromUri(uri) }
    )

    val requestWriteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> if (granted) vm.saveProcessed() else scope.launch { snackbarHostState.showSnackbar("需要存储权限以保存到相册") } }
    )

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Gemini 水印去除器",
                style = MaterialTheme.typography.headlineSmall
            )

            PreviewCard(
                original = state.original,
                processed = state.processed,
                isProcessing = state.isProcessing
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { pickImageLauncher.launch("image/*") },
                    enabled = !state.isProcessing
                ) {
                    Text("选择图片")
                }

                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { vm.removeWatermark() },
                    enabled = state.original != null && !state.isProcessing
                ) {
                    Text("去水印")
                }
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (Build.VERSION.SDK_INT < 29) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            requestWriteLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        } else {
                            vm.saveProcessed()
                        }
                    } else {
                        vm.saveProcessed()
                    }
                },
                enabled = state.processed != null && !state.isProcessing
            ) {
                Text("保存到相册 (DCIM/GeminiClean)")
            }

            state.lastSavedUri?.let {
                Text(
                    text = "已保存：$it",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                text = "提示：长按预览区可临时查看原图（Before/After）",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun PreviewCard(
    original: android.graphics.Bitmap?,
    processed: android.graphics.Bitmap?,
    isProcessing: Boolean,
) {
    var showOriginal by remember { mutableStateOf(false) }
    val display = if (showOriginal || processed == null) original else processed

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(360.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        showOriginal = true
                        tryAwaitRelease()
                        showOriginal = false
                    }
                )
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (display == null) {
            Text(
                text = "请选择一张图片\n（支持从相册/文件选择或从其它应用分享）",
                textAlign = TextAlign.Center
            )
        } else {
            Image(
                bitmap = display.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        if (isProcessing) {
            Spacer(modifier = Modifier.height(12.dp))
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
        }
    }
}

private fun <T> Intent.getParcelableExtraCompat(name: String, clazz: Class<T>): T? {
    return if (Build.VERSION.SDK_INT >= 33) {
        getParcelableExtra(name, clazz)
    } else {
        @Suppress("DEPRECATION")
        getParcelableExtra(name) as? T
    }
}
