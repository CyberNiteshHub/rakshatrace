@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalGetImage::class)

package com.rakshatrace.secure.features.scanner

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.rakshatrace.secure.domain.model.*
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaIntents
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URL

@Composable
fun QrScannerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var scanResult by remember { mutableStateOf<String?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasPermission by remember { mutableStateOf(
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    ) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            decodeQrFromGallery(context, uri) { result ->
                vibrate(context)
                scanResult = result
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Secure QR Scanner", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (!hasPermission) {
            PermissionRequiredView(padding) {
                RakshaIntents.openAppSettings(context)
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (scanResult == null) {
                    CameraPreview(torchEnabled) { result ->
                        vibrate(context)
                        scanResult = result
                    }
                    ScanningOverlay()
                    
                    // Floating Action Buttons
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 64.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), RoundedCornerShape(32.dp))
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(32.dp))
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            IconButton(
                                onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.size(50.dp).background(ElectricCyan.copy(alpha = 0.1f), CircleShape)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = ElectricCyan)
                            }
                            
                            IconButton(
                                onClick = { torchEnabled = !torchEnabled },
                                modifier = Modifier.size(50.dp).background(if (torchEnabled) ElectricCyan else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                    contentDescription = "Flashlight",
                                    tint = if (torchEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                } else {
                    QrResultDisplay(scanResult!!) { scanResult = null }
                }
            }
        }
    }
}

private fun vibrate(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(50)
    }
}

private fun decodeQrFromGallery(context: Context, uri: Uri, onResult: (String) -> Unit) {
    try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream)
        val image = InputImage.fromBitmap(bitmap!!, 0)
        val scanner = BarcodeScanning.getClient()
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                barcodes.firstOrNull()?.rawValue?.let { onResult(it) }
            }
    } catch (e: Exception) { }
}

@Composable
fun ScanningOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "Scanning")
    
    val laserY by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LaserPosition"
    )

    val cornerPulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "CornerPulse"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Holographic Dots
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 50) {
                drawCircle(
                    color = ElectricCyan.copy(alpha = 0.05f),
                    radius = 1.dp.toPx(),
                    center = Offset(size.width * (0.1f + (i * 0.17f) % 0.8f), size.height * (0.2f + (i * 0.23f) % 0.6f))
                )
            }
        }

        Box(modifier = Modifier.size(260.dp)) {
            // Animated Corners
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineLen = 40.dp.toPx()
                val strokeWidth = 3.dp.toPx()
                val color = ElectricCyan.copy(alpha = cornerPulse)
                
                // Top Left
                drawLine(color, Offset(0f, 0f), Offset(lineLen, 0f), strokeWidth)
                drawLine(color, Offset(0f, 0f), Offset(0f, lineLen), strokeWidth)
                
                // Top Right
                drawLine(color, Offset(size.width, 0f), Offset(size.width - lineLen, 0f), strokeWidth)
                drawLine(color, Offset(size.width, 0f), Offset(size.width, lineLen), strokeWidth)
                
                // Bottom Left
                drawLine(color, Offset(0f, size.height), Offset(lineLen, size.height), strokeWidth)
                drawLine(color, Offset(0f, size.height), Offset(0f, size.height - lineLen), strokeWidth)
                
                // Bottom Right
                drawLine(color, Offset(size.width, size.height), Offset(size.width - lineLen, size.height), strokeWidth)
                drawLine(color, Offset(size.width, size.height), Offset(size.width, size.height - lineLen), strokeWidth)
            }

            // Laser Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.005f)
                    .offset(y = 260.dp * laserY)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, ElectricCyan, Color.Transparent)
                        )
                    )
                    .graphicsLayer { alpha = 0.8f }
            )
            
            // Faint Laser Glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.05f)
                    .offset(y = 260.dp * laserY - 10.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.15f), Color.Transparent)
                        )
                    )
            )
        }

        Text(
            text = "SCANNING SECURE CODE",
            color = ElectricCyan.copy(alpha = 0.7f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(top = 340.dp),
            letterSpacing = 4.sp
        )
    }
}

@Composable
fun QrResultDisplay(content: String, onRescan: () -> Unit) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    
    val isUrl = content.startsWith("http") || content.contains(".") && !content.contains(" ")
    val domain = if (isUrl) {
        try {
            val sanitized = if (!content.contains("://")) "https://$content" else content
            URL(sanitized).host.lowercase()
        } catch (e: Exception) { "" }
    } else ""

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 8.dp else 0.dp),
            border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)) else null
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "SECURE DATA DECODED", 
                    style = MaterialTheme.typography.labelSmall, 
                    color = ElectricCyan, 
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                if (isUrl && domain.isNotEmpty()) {
                    // Mini Analysis UI for Links
                    Box(
                        modifier = Modifier.size(60.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = "https://www.google.com/s2/favicons?domain=$domain&sz=128",
                            contentDescription = "Web Icon",
                            modifier = Modifier.size(36.dp),
                            error = painterResource(id = android.R.drawable.ic_menu_report_image)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(domain, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp)
                    Text("Potential External Link", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp)
                } else {
                    Icon(Icons.Default.TextFields, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Plain Text Content", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Spacer(modifier = Modifier.height(24.dp))
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(20.dp)
                ) {
                    Text(
                        text = content, 
                        style = MaterialTheme.typography.bodyMedium, 
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { 
                            clipboardManager.setText(AnnotatedString(content))
                            Toast.makeText(context, "Copied to Clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text("COPY", color = MaterialTheme.colorScheme.onSurface)
                    }
                    
                    if (isUrl) {
                        Button(
                            onClick = { 
                                val url = if (!content.contains("://")) "https://$content" else content
                                RakshaIntents.openUrl(context, url) 
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("OPEN LINK", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                TextButton(onClick = onRescan) {
                    Text("DISMISS AND SCAN NEW", color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun PermissionRequiredView(padding: PaddingValues, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.NoPhotography, contentDescription = null, modifier = Modifier.size(80.dp), tint = RiskRed.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(24.dp))
        Text("Camera Restricted", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onBackground)
        Text(
            text = "RakshaTrace requires camera access to audit QR security. Please enable permission in device settings.", 
            textAlign = TextAlign.Center, 
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
            lineHeight = 22.sp
        )
        Button(
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text("RESOLVE IN SETTINGS", fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun CameraPreview(torchEnabled: Boolean, onResult: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var isResultFound by remember { mutableStateOf(false) }

    LaunchedEffect(torchEnabled) {
        camera?.cameraControl?.enableTorch(torchEnabled)
    }
    
    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val executor = ContextCompat.getMainExecutor(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val scanner = BarcodeScanning.getClient()
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(executor) { imageProxy ->
                    if (isResultFound) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    
                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        scanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                val rawValue = barcodes.firstOrNull()?.rawValue
                                if (rawValue != null) {
                                    isResultFound = true
                                    onResult(rawValue)
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        imageProxy.close()
                    }
                }

                try {
                    cameraProvider.unbindAll()
                    camera = cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis)
                    camera?.cameraControl?.enableTorch(torchEnabled)
                } catch (e: Exception) {}
            }, executor)
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}
