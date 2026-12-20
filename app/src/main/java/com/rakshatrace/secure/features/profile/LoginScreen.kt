package com.rakshatrace.secure.features.profile

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.rakshatrace.secure.R
import com.rakshatrace.secure.ui.MainViewModel
import com.rakshatrace.secure.ui.theme.*
import com.rakshatrace.secure.utils.RakshaLog
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.UUID

@Composable
fun LoginScreen(viewModel: MainViewModel, onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    val authError by viewModel.authError.collectAsState()

    LaunchedEffect(authError) {
        if (authError != null) {
            isLoading = false
            Toast.makeText(context, authError, Toast.LENGTH_LONG).show()
            viewModel.clearAuthError()
        }
    }

    // Google OAuth 2.0 Web Client ID registered in Google Cloud Console & Supabase
    val WEB_CLIENT_ID = "869211542027-4u95jjjb782mslvs0mln346bd3fct2cd.apps.googleusercontent.com"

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
                modifier = Modifier.height(220.dp)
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
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = ElectricCyan)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Connecting to Google Account...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Button(
                    onClick = {
                        isLoading = true
                        coroutineScope.launch {
                            try {
                                // Generate SHA-256 Hashed Nonce for Cryptographic IDToken Verification
                                val rawNonce = UUID.randomUUID().toString()
                                val bytes = MessageDigest.getInstance("SHA-256").digest(rawNonce.toByteArray())
                                val hashedNonce = bytes.joinToString("") { "%02x".format(it) }

                                val googleIdOption = GetGoogleIdOption.Builder()
                                    .setFilterByAuthorizedAccounts(false)
                                    .setServerClientId(WEB_CLIENT_ID)
                                    .setNonce(hashedNonce)
                                    .setAutoSelectEnabled(false)
                                    .build()

                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(googleIdOption)
                                    .build()

                                val result = credentialManager.getCredential(context, request)
                                val credential = result.credential
                                
                                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                    RakshaLog.i("LoginAuth", "Google ID Token retrieved successfully.")
                                    
                                    viewModel.signInWithSupabase(
                                        idTokenString = googleIdTokenCredential.idToken,
                                        name = googleIdTokenCredential.displayName ?: "User",
                                        photoUrl = googleIdTokenCredential.profilePictureUri?.toString(),
                                        rawNonce = rawNonce
                                    )
                                } else {
                                    RakshaLog.e("LoginAuth", "Unexpected credential type: ${credential.type}")
                                    isLoading = false
                                    Toast.makeText(context, "Unexpected sign-in response. Please try again.", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: NoCredentialException) {
                                isLoading = false
                                RakshaLog.e("LoginAuth", "No Google Account found on device.")
                                Toast.makeText(context, "No Google Account found. Please add a Google account in Android Settings.", Toast.LENGTH_LONG).show()
                            } catch (e: GetCredentialCancellationException) {
                                isLoading = false
                                RakshaLog.i("LoginAuth", "Sign-in cancelled by user.")
                                Toast.makeText(context, "Sign-in cancelled.", Toast.LENGTH_SHORT).show()
                            } catch (e: GetCredentialProviderConfigurationException) {
                                isLoading = false
                                RakshaLog.e("LoginAuth", "Google Play Services configuration issue.")
                                Toast.makeText(context, "Google Play Services required. Please update Google Play Services.", Toast.LENGTH_LONG).show()
                            } catch (e: GetCredentialException) {
                                isLoading = false
                                RakshaLog.e("LoginAuth", "GetCredentialException: ${e.type} - ${e.message}")
                                Toast.makeText(context, "Sign-in failed. Please verify internet & Google Account.", Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                isLoading = false
                                RakshaLog.e("LoginAuth", "Auth Exception: ${e.javaClass.simpleName} - ${e.message}")
                                Toast.makeText(context, "Sign-in Error. Please try again.", Toast.LENGTH_LONG).show()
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
                        Text(
                            "CONTINUE WITH GOOGLE",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            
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
