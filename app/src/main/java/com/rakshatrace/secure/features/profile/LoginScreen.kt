package com.rakshatrace.secure.features.profile

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.rakshatrace.secure.ui.theme.*
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import com.rakshatrace.secure.ui.MainViewModel

import android.util.Log
import android.widget.Toast
import com.rakshatrace.secure.utils.RakshaLog

import com.rakshatrace.secure.R

@Composable
fun LoginScreen(viewModel: MainViewModel, onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = CredentialManager.create(context)
    var isLoading by remember { mutableStateOf(false) }
    val authError by viewModel.authError.collectAsState()

    LaunchedEffect(authError) {
        if (authError != null) {
            isLoading = false
            Toast.makeText(context, authError, Toast.LENGTH_LONG).show()
            viewModel.clearAuthError()
        }
    }

    // Dhyan dein: Yeh wahi WEB Client ID honi chahiye jo Supabase me hai
    val WEB_CLIENT_ID = "869211542027-4u95jjjb782mslvs0mln346bd3fct2cd.apps.googleusercontent.com"
    var bypassCode by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.rakshatraceheaderlogo),
                contentDescription = "RakshaTrace",
                modifier = Modifier.height(220.dp) // Reverted to professional hero size
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "Secure Your Digital Identity",
                style = MaterialTheme.typography.bodyMedium,
                color = ElectricCyan,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(64.dp))

            if (isLoading) {
                CircularProgressIndicator(color = ElectricCyan)
            } else {
                Button(
                    onClick = {
                        isLoading = true
                        coroutineScope.launch {
                            val googleIdOption = GetGoogleIdOption.Builder()
                                .setFilterByAuthorizedAccounts(false)
                                .setServerClientId(WEB_CLIENT_ID)
                                .setAutoSelectEnabled(false) // Disable auto-select for better reliability
                                .build()

                            val request = GetCredentialRequest.Builder()
                                .addCredentialOption(googleIdOption)
                                .build()

                            try {
                                val result = credentialManager.getCredential(context, request)
                                val credential = result.credential
                                
                                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                    RakshaLog.i("LoginAuth", "Parsed Google ID Token successfully.")
                                    
                                    viewModel.signInWithSupabase(
                                        idTokenString = googleIdTokenCredential.idToken,
                                        name = googleIdTokenCredential.displayName ?: "User",
                                        photoUrl = googleIdTokenCredential.profilePictureUri?.toString()
                                    )
                                } else {
                                    RakshaLog.e("LoginAuth", "Unexpected credential type.")
                                    isLoading = false
                                    Toast.makeText(context, "Unexpected login type. Please try again.", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: androidx.credentials.exceptions.GetCredentialException) {
                                isLoading = false
                                if (e is androidx.credentials.exceptions.GetCredentialCancellationException) {
                                    RakshaLog.i("LoginAuth", "User cancelled sign-in.")
                                } else {
                                    RakshaLog.e("LoginAuth", "Credential Manager Error")
                                    Toast.makeText(context, "Sign-in Error. Please try again.", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                RakshaLog.e("LoginAuth", "General Auth Error")
                                Toast.makeText(context, "Auth Error. Please try again.", Toast.LENGTH_LONG).show()
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Assuming you have a google logo or just text for now
                        Text(
                            "CONTINUE WITH GOOGLE",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Developer Bypass Option
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Text(
                        "OR",
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = bypassCode,
                    onValueChange = { bypassCode = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Developer Access Code", color = MaterialTheme.colorScheme.outline) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        TextButton(
                            onClick = {
                                keyboardController?.hide()
                                if (bypassCode == "2556") {
                                    viewModel.devBypassLogin()
                                } else {
                                    Toast.makeText(context, "Invalid Code", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("ENTER", color = ElectricCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "By continuing, you agree to our Privacy Policy and Terms of Service.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
