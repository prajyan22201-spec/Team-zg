package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.ui.theme.AuthCanvasBg
import com.example.ui.theme.AuthCanvasTop
import com.example.ui.theme.AuthFieldBorder
import com.example.ui.theme.AuthFieldSurface
import com.example.ui.theme.AuthRoyalBlue
import com.example.ui.theme.AuthTextDark
import com.example.ui.theme.AuthTextSubtle
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.RajdhaniFontFamily

@Composable
fun AuthScreen(
    onAuthSuccess: (pendingUsername: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSignUpMode by remember { mutableStateOf(true) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var promoCode by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showTermsDialog by remember { mutableStateOf(false) }

    fun launchGoogleAuth() {
        errorMessage = null
        infoMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess(username.trim())
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { isLoading = false },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to AuthCanvasTop,
                    0.35f to AuthCanvasBg,
                    1f to AuthCanvasBg,
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(20.dp))

            // Brand Row (Logo + Name) matching reference screenshot
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AuthTextDark,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(54.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_dropzone_fg),
                        contentDescription = "Team ZG Play logo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
                Text(
                    text = "TEAM ZG PLAY",
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    letterSpacing = 0.8.sp,
                    color = AuthTextDark,
                )
            }

            Spacer(Modifier.height(4.dp))

            // Display Header in bold electric royal blue
            AnimatedContent(targetState = isSignUpMode, label = "auth_title") { signUp ->
                Text(
                    text = if (signUp) "Welcome to,\nSign Up" else "Welcome back,\nLogin",
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 38.sp,
                    lineHeight = 40.sp,
                    color = AuthRoyalBlue,
                )
            }

            Spacer(Modifier.height(4.dp))

            val pillColors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AuthFieldSurface,
                unfocusedContainerColor = AuthFieldSurface,
                focusedBorderColor = AuthRoyalBlue,
                unfocusedBorderColor = AuthFieldBorder,
                focusedTextColor = AuthTextDark,
                unfocusedTextColor = AuthTextDark,
                focusedPlaceholderColor = AuthTextSubtle,
                unfocusedPlaceholderColor = AuthTextSubtle,
                cursorColor = AuthRoyalBlue,
            )

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AnimatedVisibility(visible = isSignUpMode) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.take(32); errorMessage = null },
                        placeholder = { Text("Username", fontFamily = InterFontFamily) },
                        singleLine = true,
                        shape = RoundedCornerShape(30.dp),
                        colors = pillColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_username_input"),
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(120); errorMessage = null },
                    placeholder = { Text("Email", fontFamily = InterFontFamily) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(30.dp),
                    colors = pillColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(64); errorMessage = null },
                    placeholder = { Text("Password", fontFamily = InterFontFamily) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(
                            onClick = { showPassword = !showPassword },
                            modifier = Modifier.padding(end = 6.dp),
                        ) {
                            Text(
                                text = if (showPassword) "Hide" else "Show",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = AuthRoyalBlue,
                            )
                        }
                    },
                    shape = RoundedCornerShape(30.dp),
                    colors = pillColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input"),
                )

                AnimatedVisibility(visible = isSignUpMode) {
                    OutlinedTextField(
                        value = promoCode,
                        onValueChange = { promoCode = it.uppercase().take(20) },
                        placeholder = { Text("Promo Code (Optional)", fontFamily = InterFontFamily) },
                        singleLine = true,
                        shape = RoundedCornerShape(30.dp),
                        colors = pillColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_promo_input"),
                    )
                }
            }

            // Terms and Conditions agreement
            val termsAnnotated = buildAnnotatedString {
                append(if (isSignUpMode) "By Registering, I agree to Team ZG Play's " else "By continuing, I agree to Team ZG Play's ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = AuthTextDark)) {
                    append("Terms and Conditions")
                }
                append(" and ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = AuthTextDark)) {
                    append("Privacy Policy")
                }
            }
            Text(
                text = termsAnnotated,
                style = MaterialTheme.typography.bodySmall,
                color = AuthTextSubtle,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTermsDialog = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )

            errorMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DangerCrimson.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        color = DangerCrimson,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            infoMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AuthRoyalBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, AuthRoyalBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        color = AuthTextDark,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Primary electric royal blue pill CTA — strictly manual form validation (never opens Google popup)
            Button(
                onClick = {
                    errorMessage = null
                    infoMessage = null
                    when {
                        isSignUpMode && username.trim().isEmpty() -> {
                            errorMessage = "Please enter your Username (IGN)."
                        }
                        email.trim().isEmpty() || !email.contains("@") || !email.contains(".") -> {
                            errorMessage = "Please enter a valid email address."
                        }
                        password.length < 6 -> {
                            errorMessage = "Password must be at least 6 characters."
                        }
                        else -> {
                            infoMessage = "Direct Email/Password login isn't wired into this preview build. Use the Sign in with Google button below to enter Team ZG Play, or export the project to connect Email/Password in Android Studio."
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuthRoyalBlue,
                    contentColor = AuthFieldSurface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("auth_primary_submit_button"),
            ) {
                Text(
                    text = if (isSignUpMode) "SIGN UP" else "LOGIN",
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 1.sp,
                )
            }

            // Clear divider separating manual Email/Password form from Google Sign-In
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = AuthFieldBorder)
                Text(
                    text = "OR",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = AuthTextSubtle,
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = AuthFieldBorder)
            }

            // Dedicated Google Sign-In button (ONLY this triggers the Google account picker)
            OutlinedButton(
                onClick = { launchGoogleAuth() },
                enabled = !isLoading,
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(1.dp, AuthFieldBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AuthFieldSurface,
                    contentColor = AuthTextDark,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = AuthRoyalBlue,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.sign_in_google),
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
            }

            // Account switcher matching reference screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        isSignUpMode = !isSignUpMode
                        errorMessage = null
                        infoMessage = null
                    }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isSignUpMode) "Already have an account? " else "Don't have an account? ",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = AuthTextSubtle,
                )
                Text(
                    text = if (isSignUpMode) "LOGIN" else "SIGN UP",
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 0.6.sp,
                    color = AuthRoyalBlue,
                )
            }

            Text(
                text = "Google Sign-In is active and connected to Team ZG Play's database. To wire direct Email/Password login using your enabled Firebase provider, export the project to Android Studio.",
                style = MaterialTheme.typography.bodySmall,
                color = AuthTextSubtle,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Text(
                text = stringResource(R.string.disclaimer_non_affiliated),
                style = MaterialTheme.typography.bodySmall,
                color = AuthTextSubtle.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = AuthFieldSurface,
            title = {
                Text("Terms & Privacy Policy", color = AuthTextDark, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "Team ZG Play is an independent esports tournament hub. Players must be 18+ for paid skill contests and follow fair-play rules (no emulators, hacks, or teaming). Your account email and UPI handle remain private to you and verified admins. " +
                        stringResource(R.string.disclaimer_non_affiliated),
                    color = AuthTextSubtle,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Close", color = AuthRoyalBlue, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
