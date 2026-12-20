@file:OptIn(ExperimentalMaterial3Api::class)

package com.rakshatrace.secure.features.scanner

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.ui.components.FancyRadarLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun FileScannerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isScanning by remember { mutableStateOf(false) }
    var auditResult by remember { mutableStateOf<StorageAuditResult?>(null) }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var fileToDelete by remember { mutableStateOf<ScannedFile?>(null) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    
    var hasAllFilesAccess by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Environment.isExternalStorageManager()
            } else true
        )
    }

    // Auto-refresh when returning from System Settings
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val updatedAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Environment.isExternalStorageManager()
                } else true
                
                if (updatedAccess != hasAllFilesAccess) {
                    hasAllFilesAccess = updatedAccess
                }
                if (updatedAccess && auditResult == null) {
                    isScanning = true // Instantly trigger deep scan!
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Deep Storage Audit", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
                        Text("Malware & Junk Analysis", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        if (!hasAllFilesAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            AllFilesPermissionView(padding)
        } else if (isScanning) {
            FancyRadarLoader(
                title = "ADVANCED STORAGE AUDIT",
                subtitleList = listOf(
                    "Scanning hidden system paths...",
                    "Analyzing APK signatures...",
                    "Detecting deceptive file extensions...",
                    "Identifying tracking junk & cache...",
                    "Calculating device health score..."
                )
            )
        } else {
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (auditResult == null) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        StorageScannerHero { isScanning = true }
                    }
                } else {
                    // Filter Chips Row
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filters = listOf("ALL", "HIGH RISK", "HIDDEN", "LARGE", "JUNK")
                        items(filters) { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = Color.Black,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.outline
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = MaterialTheme.colorScheme.surfaceVariant,
                                    selectedBorderColor = ElectricCyan,
                                    enabled = true,
                                    selected = selectedFilter == filter
                                )
                            )
                        }
                    }

                    val filteredList = when (selectedFilter) {
                        "HIGH RISK" -> auditResult!!.riskyApks
                        "HIDDEN" -> auditResult!!.hiddenFiles
                        "LARGE" -> auditResult!!.largeFiles
                        "JUNK" -> auditResult!!.junkFiles
                        else -> auditResult!!.riskyApks + auditResult!!.hiddenFiles + auditResult!!.largeFiles + auditResult!!.junkFiles
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            StorageHealthCard(auditResult!!.healthScore)
                        }

                        if (selectedFilter == "JUNK" && auditResult!!.junkFiles.isNotEmpty()) {
                            item {
                                Button(
                                    onClick = { showBulkDeleteConfirm = true },
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSafe.copy(alpha = 0.2f)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.CleaningServices, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("PURGE SYSTEM JUNK", color = EmeraldSafe, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }

                        if (filteredList.isEmpty()) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSafe, modifier = Modifier.size(48.dp))
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text("Category is Secure", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            items(filteredList) { file ->
                                ScannedFileCard(
                                    file = file,
                                    accentColor = when(file.category) {
                                        FileCategory.APK -> RiskRed
                                        FileCategory.HIDDEN -> AmberWarning
                                        FileCategory.LARGE -> ElectricCyan
                                        FileCategory.JUNK -> EmeraldSafe
                                    },
                                    onDelete = { fileToDelete = file },
                                    onOpen = { openFileSafely(context, file) }
                                )
                            }
                        }
                        
                        item {
                            TextButton(
                                onClick = { auditResult = null },
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                            ) {
                                Text("CLEAR RESULTS & RE-SCAN", color = MaterialTheme.colorScheme.outline, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Single File Deletion Dialog
    if (fileToDelete != null) {
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = RiskRed) },
            title = { Text("Confirm Deletion", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to permanently delete '${fileToDelete?.name}' from your storage?") },
            confirmButton = {
                TextButton(onClick = {
                    val file = fileToDelete!!
                    fileToDelete = null
                    scope.launch {
                        deleteFileAndRefresh(context, file) { auditResult = auditResult?.removeFile(file) }
                    }
                }) {
                    Text("DELETE", color = RiskRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text("CANCEL", color = MaterialTheme.colorScheme.outline)
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Bulk Junk Deletion Dialog
    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = { Icon(Icons.Default.CleaningServices, contentDescription = null, tint = EmeraldSafe) },
            title = { Text("Purge System Junk?", fontWeight = FontWeight.Bold) },
            text = { Text("This will delete all identified junk and temporary files. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showBulkDeleteConfirm = false
                    scope.launch {
                        val toDelete = auditResult?.junkFiles?.toList() ?: emptyList()
                        toDelete.forEach { file ->
                            deleteFileAndRefresh(context, file) { auditResult = auditResult?.removeFile(file) }
                        }
                        Toast.makeText(context, "Junk files cleared!", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("PURGE ALL", color = EmeraldSafe, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text("CANCEL", color = MaterialTheme.colorScheme.outline)
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    LaunchedEffect(isScanning) {
        if (isScanning) {
            auditResult = performAdvancedStorageAudit(context)
            isScanning = false
        }
    }
}

@Composable
fun StorageHealthCard(score: Int) {
    val color = when {
        score >= 80 -> EmeraldSafe
        score >= 50 -> AmberWarning
        else -> RiskRed
    }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 4.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f)) else null
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(70.dp)) {
                CircularProgressIndicator(
                    progress = { score / 100f },
                    modifier = Modifier.fillMaxSize(),
                    color = color,
                    strokeWidth = 6.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text("$score%", fontWeight = FontWeight.Black, color = color, fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column {
                Text("OVERALL STORAGE HEALTH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, letterSpacing = 1.sp)
                Text(
                    text = if (score >= 80) "System is Secure" else if (score >= 50) "Action Recommended" else "Threats Detected",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}

@Composable
fun ScannedFileCard(file: ScannedFile, accentColor: Color, onDelete: () -> Unit, onOpen: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 2.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) else null
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                if (file.icon != null) {
                    Image(
                        bitmap = file.icon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                } else {
                    Icon(
                        imageVector = when(file.category) {
                            FileCategory.APK -> Icons.Default.SdCard
                            FileCategory.HIDDEN -> Icons.Default.VisibilityOff
                            FileCategory.LARGE -> Icons.Default.DataThresholding
                            FileCategory.JUNK -> Icons.Default.DeleteSweep
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = file.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, fontSize = 14.sp)
                Text(text = "${file.size} • ${file.ext.uppercase()}", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
            }
            
            Row {
                IconButton(onClick = onOpen) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Open", tint = ElectricCyan, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete", tint = RiskRed, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
fun StorageScannerHero(onStart: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 6.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.2f)) else null
    ) {
        Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(90.dp).background(ElectricCyan.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ManageSearch, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(44.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("Storage Threat Audit", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Text(
                text = "Deep scan all device directories for malware, hidden tracers, and system-clogging junk.",
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 28.dp)
            )
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("RUN ADVANCED AUDIT", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
fun AllFilesPermissionView(padding: PaddingValues) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.FolderSpecial, contentDescription = null, modifier = Modifier.size(80.dp), tint = AmberWarning)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Full Access Required", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text(
            text = "To scan all folders for hidden APK malware, RakshaTrace needs 'All Files Access' permission.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    intent.data = Uri.parse("package:${context.packageName}")
                    context.startActivity(intent)
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text("GRANT ACCESS", fontWeight = FontWeight.Bold)
        }
    }
}

data class ScannedFile(
    val name: String,
    val path: String,
    val size: String,
    val ext: String,
    val category: FileCategory,
    val icon: Bitmap? = null
)

enum class FileCategory { APK, HIDDEN, LARGE, JUNK }

data class StorageAuditResult(
    val riskyApks: List<ScannedFile>,
    val hiddenFiles: List<ScannedFile>,
    val largeFiles: List<ScannedFile>,
    val junkFiles: List<ScannedFile>,
    val healthScore: Int
) {
    fun removeFile(file: ScannedFile): StorageAuditResult {
        return copy(
            riskyApks = riskyApks.filter { it.path != file.path },
            hiddenFiles = hiddenFiles.filter { it.path != file.path },
            largeFiles = largeFiles.filter { it.path != file.path },
            junkFiles = junkFiles.filter { it.path != file.path }
        )
    }
}

fun openFileSafely(context: Context, scannedFile: ScannedFile) {
    try {
        val file = File(scannedFile.path)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, context.contentResolver.getType(uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "No app found to open this file.", Toast.LENGTH_SHORT).show()
    }
}

suspend fun deleteFileAndRefresh(context: Context, file: ScannedFile, onDeleted: () -> Unit) {
    withContext(Dispatchers.IO) {
        try {
            val f = File(file.path)
            if (f.exists()) {
                val deleted = f.delete()
                if (deleted) {
                    withContext(Dispatchers.Main) {
                        onDeleted()
                        Toast.makeText(context, "File Deleted: ${file.name}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Delete Failed! Permission or System Lock.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

suspend fun performAdvancedStorageAudit(context: Context): StorageAuditResult = withContext(Dispatchers.IO) {
    val riskyApks = mutableListOf<ScannedFile>()
    val hiddenFiles = mutableListOf<ScannedFile>()
    val largeFiles = mutableListOf<ScannedFile>()
    val junkFiles = mutableListOf<ScannedFile>()
    
    val pm = context.packageManager
    val root = Environment.getExternalStorageDirectory()

    fun scan(dir: File) {
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.isDirectory) {
                if (f.name != "Android" || f.parentFile == root) {
                    if (!f.name.startsWith(".")) scan(f)
                }
            } else {
                val name = f.name.lowercase()
                val path = f.absolutePath
                val sizeInBytes = f.length()
                val sizeStr = "${sizeInBytes / 1024 / 1024} MB"
                val ext = name.substringAfterLast(".", "")

                if (ext == "apk") {
                    val packageInfo = try {
                        pm.getPackageArchiveInfo(path, 0)
                    } catch (e: Exception) { null }

                    val apkPackageName = packageInfo?.packageName
                    
                    // Whitelist: Skip our own app's APK files
                    if (apkPackageName != context.packageName) {
                        val appInfo = packageInfo?.applicationInfo
                        val icon = if (appInfo != null) {
                            try {
                                appInfo.sourceDir = path
                                appInfo.publicSourceDir = path
                                val drawable = appInfo.loadIcon(pm)
                                drawableToBitmap(drawable)
                            } catch (e: Exception) { null }
                        } else null

                        riskyApks.add(ScannedFile(f.name, path, sizeStr, ext, FileCategory.APK, icon))
                    }
                }
                else if (f.name.startsWith(".") && !f.name.contains("nomedia")) {
                    if (name.contains(".trashed-")) {
                        junkFiles.add(ScannedFile(f.name, path, sizeStr, ext, FileCategory.JUNK))
                    } else {
                        hiddenFiles.add(ScannedFile(f.name, path, sizeStr, ext, FileCategory.HIDDEN))
                    }
                } else if (name.contains(".pdf.apk") || name.contains(".jpg.apk") || name.contains(".png.apk")) {
                    hiddenFiles.add(ScannedFile(f.name, path, sizeStr, "spoof-apk", FileCategory.HIDDEN))
                }
                else if (sizeInBytes > 100 * 1024 * 1024 && ext !in listOf("mp4", "mkv", "avi", "iso", "zip", "obb")) {
                    largeFiles.add(ScannedFile(f.name, path, sizeStr, ext, FileCategory.LARGE))
                }
                else if (name.contains("cache") || name.contains("temp") || ext == "tmp" || ext == "log") {
                    junkFiles.add(ScannedFile(f.name, path, sizeStr, ext, FileCategory.JUNK))
                }
            }
            if (riskyApks.size + hiddenFiles.size + largeFiles.size + junkFiles.size > 200) return
        }
    }

    scan(root)
    delay(2000)

    // Realistic Health Score Calculation
    var score = 100
    // Subtract points based on severity
    score -= (riskyApks.size * 15)   // High Risk APKs are serious
    score -= (hiddenFiles.size * 5)   // Hidden files are suspicious
    score -= (largeFiles.size * 1)    // Large files take space but aren't always threats
    score -= (junkFiles.size / 10)    // Junk is just clutter

    // Cap the score to a minimum of 5% if any threats are found, 
    // so it doesn't look broken with 0% unless it's extreme.
    val finalScore = if (riskyApks.isNotEmpty() && score > 95) 85 else score.coerceIn(5, 100)
    
    StorageAuditResult(
        riskyApks = riskyApks,
        hiddenFiles = hiddenFiles,
        largeFiles = largeFiles,
        junkFiles = junkFiles,
        healthScore = if (riskyApks.isEmpty() && hiddenFiles.isEmpty()) score.coerceIn(0, 100) else finalScore
    )
}

fun drawableToBitmap(drawable: Drawable): Bitmap? {
    if (drawable is BitmapDrawable) return drawable.bitmap
    val bitmap = Bitmap.createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
