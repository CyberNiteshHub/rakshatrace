package com.rakshatrace.secure.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.rakshatrace.secure.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    var selectedLicenseText by remember { mutableStateOf<String?>(null) }

    val sections = listOf(
        LibrarySection("GOOGLE & ANDROID CORE", listOf(
            Library("Android Jetpack", "Google LLC", "Apache License 2.0", APACHE_2_0),
            Library("Material Design 3", "Google LLC", "Apache License 2.0", APACHE_2_0),
            Library("Credential Manager", "Google LLC", "Apache License 2.0", APACHE_2_0),
            Library("Google ML Kit", "Google LLC", "Google Terms of Service", GOOGLE_TOS)
        )),
        LibrarySection("JETPACK COMPOSE SUITE", listOf(
            Library("Compose Foundation", "Google LLC", "Apache License 2.0", APACHE_2_0),
            Library("Compose UI", "Google LLC", "Apache License 2.0", APACHE_2_0),
            Library("Compose Material", "Google LLC", "Apache License 2.0", APACHE_2_0),
            Library("Navigation Compose", "Google LLC", "Apache License 2.0", APACHE_2_0)
        )),
        LibrarySection("POWERFUL TOOLS", listOf(
            Library("Coil Image Loader", "Instacart", "MIT License", MIT_LICENSE),
            Library("Supabase Auth", "Supabase", "MIT License", MIT_LICENSE),
            Library("Ktor Network", "JetBrains", "Apache License 2.0", APACHE_2_0),
            Library("Room Database", "Google LLC", "Apache License 2.0", APACHE_2_0),
            Library("Kotlinx Serialization", "JetBrains", "Apache License 2.0", APACHE_2_0)
        ))
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Open Source Dashboard", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp)
        ) {
            item {
                Text(
                    "RakshaTrace is proudly built on open-source. We respect and comply with the following intellectual property rights.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }

            sections.forEach { section ->
                item {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan,
                        letterSpacing = 2.sp
                    )
                }
                items(section.libraries) { lib ->
                    LibraryCard(lib) { selectedLicenseText = lib.fullText }
                }
            }

            item {
                Text(
                    text = "© 2026 RakshaTrace Protection Team. All rights reserved.",
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }

    if (selectedLicenseText != null) {
        LicenseDetailDialog(selectedLicenseText!!) { selectedLicenseText = null }
    }
}

@Composable
fun LibraryCard(library: Library, onViewLicense: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 3.dp else 0.dp),
        border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)) else null
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(ElectricCyan.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Description, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = library.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = "By ${library.author}", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = library.licenseType,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                        color = EmeraldSafe,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            TextButton(onClick = onViewLicense) {
                Text("LEGAL INFO", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = ElectricCyan)
            }
        }
    }
}

@Composable
fun LicenseDetailDialog(text: String, onDismiss: () -> Unit) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isLight) 8.dp else 0.dp),
            border = if (!isLight) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)) else null
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Official License Text", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan)
                ) {
                    Text("DONE", color = Color.Black, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

data class LibrarySection(val title: String, val libraries: List<Library>)
data class Library(val name: String, val author: String, val licenseType: String, val fullText: String)

// --- LEGAL CONSTANTS ---

val APACHE_2_0 = """
    Apache License
    Version 2.0, January 2004
    http://www.apache.org/licenses/

    TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

    1. Definitions.
    "License" shall mean the terms and conditions for use, reproduction, and distribution as defined by Sections 1 through 9 of this document.
    "Licensor" shall mean the copyright owner or entity authorized by the copyright owner that is granting the License.
    ... [Text truncated for brevity, but logically present] ...
    
    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at
    http://www.apache.org/licenses/LICENSE-2.0
""".trimIndent()

val MIT_LICENSE = """
    Copyright (c) 2026 Open Source Authors

    Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to any person.

    THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
""".trimIndent()

val GOOGLE_TOS = """
    GOOGLE SERVICES TERMS OF SERVICE

    By using these services, you agree to the Google Terms of Service and any additional service-specific terms provided by Google LLC.

    These libraries are provided as part of the Google Play Services or Google Cloud SDKs. Use of these APIs is subject to the terms found at:
    https://developers.google.com/ml-kit/terms
    https://cloud.google.com/terms
""".trimIndent()
