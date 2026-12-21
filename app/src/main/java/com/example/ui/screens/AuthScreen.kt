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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.GoogleLogoIcon
import com.example.ui.components.SnowCapOverlay
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.AuthTextDark
import com.example.ui.theme.ChristmasCrimson
import com.example.ui.theme.ChristmasGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.FrostDeepBlue
import com.example.ui.theme.FrostGlassBorder
import com.example.ui.theme.FrostGlassElevated
import com.example.ui.theme.FrostGlassSurface
import com.example.ui.theme.FrostIce
import com.example.ui.theme.FrostInputFill
import com.example.ui.theme.FrostNightBg
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SnowPure

@Composable
fun AuthScreen(
    onAuthSuccess: (pendingUsername: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSignUpMode by remember { mutableStateOf(false) }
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
            .background(FrostNightBg),
    ) {
        // Full-bleed Winterland mountain aurora artwork background
        Image(
            painter = painterResource(id = R.drawable.img_winterland_auth_bg),
            contentDescription = "Winterland snowy mountains with aurora",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        // Cinematic dark frost vignette so glass card & text stay sharp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to FrostNightBg.copy(alpha = 0.42f),
                        0.40f to FrostNightBg.copy(alpha = 0.56f),
                        1f to FrostNightBg.copy(alpha = 0.88f),
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(6.dp))

            // Festive Winterland Season Pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = FrostGlassElevated,
                border = BorderStroke(1.dp, ChristmasGold.copy(alpha = 0.65f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = FrostCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "WINTERLAND v1.1 • MERRY CHRISTMAS",
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.1.sp,
                        color = ChristmasGold,
                    )
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = FrostCyan,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Brand Crest with icy halo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(FrostCyan, AuroraMint, ChristmasGold)
                            )
                        )
                        .padding(2.5.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = FrostNightBg,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_dropzone_fg),
                            contentDescription = "Team ZG Play logo",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }

                Text(
                    text = "TEAM ZG PLAY",
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    letterSpacing = 2.sp,
                    color = SnowPure,
                )
                Text(
                    text = "Happy Merry Christmas! Tap anywhere for Winterland Frost",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = FrostIce.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )
            }

            // Frosted Glass Auth Card topped with sculpted snowdrifts & icicles
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = FrostGlassSurface,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        listOf(SnowPure.copy(alpha = 0.85f), FrostGlassBorder, FrostCyan.copy(alpha = 0.25f))
                    ),
                ),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Sculpted snow cap & icicles hugging the top edge of the card
                    SnowCapOverlay(
                        height = 24.dp,
                        icicleAlpha = 0.9f,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        // Header + Mode Toggle Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AnimatedContent(targetState = isSignUpMode, label = "auth_title") { signUp ->
                                Column {
                                    Text(
                                        text = if (signUp) "Create Squad Account" else "Welcome Back",
                                        fontFamily = RajdhaniFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 26.sp,
                                        color = SnowPure,
                                    )
                                    Text(
                                        text = if (signUp) "Join snowy tournaments today" else "Sign in with Google for instant access",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        color = FrostIce.copy(alpha = 0.85f),
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = ChristmasCrimson.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, ChristmasCrimson.copy(alpha = 0.55f)),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = "Holiday Edition",
                                        tint = ChristmasGold,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        // Primary Featured Google Sign-In CTA (bright frost pill with 4-color Google logo)
                        Surface(
                            onClick = { if (!isLoading) launchGoogleAuth() },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(30.dp),
                            color = SnowPure,
                            border = BorderStroke(1.5.dp, FrostIce),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = FrostDeepBlue,
                                        strokeWidth = 2.5.dp,
                                    )
                                } else {
                                    GoogleLogoIcon(modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.sign_in_google),
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = AuthTextDark,
                                    )
                                }
                            }
                        }

                        // Frost Divider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = FrostGlassBorder.copy(alpha = 0.45f))
                            Text(
                                text = "OR",
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                                color = FrostIce.copy(alpha = 0.8f),
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = FrostGlassBorder.copy(alpha = 0.45f))
                        }

                        val frostFieldColors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = FrostInputFill,
                            unfocusedContainerColor = FrostInputFill,
                            focusedBorderColor = FrostCyan,
                            unfocusedBorderColor = FrostGlassBorder.copy(alpha = 0.45f),
                            focusedTextColor = SnowPure,
                            unfocusedTextColor = SnowPure,
                            focusedPlaceholderColor = FrostIce.copy(alpha = 0.55f),
                            unfocusedPlaceholderColor = FrostIce.copy(alpha = 0.55f),
                            focusedLeadingIconColor = FrostCyan,
                            unfocusedLeadingIconColor = FrostIce.copy(alpha = 0.7f),
                            cursorColor = FrostCyan,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AnimatedVisibility(visible = isSignUpMode) {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it.take(32); errorMessage = null },
                                    placeholder = { Text("Username (IGN)", fontFamily = InterFontFamily) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(28.dp),
                                    colors = frostFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_username_input"),
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it.take(120); errorMessage = null },
                                placeholder = { Text("Email address", fontFamily = InterFontFamily) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(28.dp),
                                colors = frostFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_email_input"),
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it.take(64); errorMessage = null },
                                placeholder = { Text("Password", fontFamily = InterFontFamily) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    TextButton(
                                        onClick = { showPassword = !showPassword },
                                        modifier = Modifier.padding(end = 4.dp),
                                    ) {
                                        Text(
                                            text = if (showPassword) "Hide" else "Show",
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FrostCyan,
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(28.dp),
                                colors = frostFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input"),
                            )

                            AnimatedVisibility(visible = isSignUpMode) {
                                OutlinedTextField(
                                    value = promoCode,
                                    onValueChange = { promoCode = it.uppercase().take(20) },
                                    placeholder = { Text("Promo Code (Optional)", fontFamily = InterFontFamily) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(20.dp))
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(28.dp),
                                    colors = frostFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_promo_input"),
                                )
                            }
                        }

                        errorMessage?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DangerCrimson.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = msg,
                                    color = SnowPure,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        infoMessage?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = FrostCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, FrostCyan.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = msg,
                                    color = SnowPure,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        // Frost Gradient Primary Submit Button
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
                                        infoMessage = "Direct Email/Password login isn't wired into this preview build. Use the Sign in with Google button above to enter Team ZG Play."
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = SnowPure,
                            ),
                            contentPadding = PaddingValues(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(30.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(FrostDeepBlue, FrostCyan, AuroraMint)
                                    )
                                )
                                .testTag("auth_primary_submit_button"),
                        ) {
                            Text(
                                text = if (isSignUpMode) "SIGN UP" else "LOGIN",
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 1.4.sp,
                                color = FrostNightBg,
                            )
                        }

                        // Switch between Login / Sign Up
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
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
                                text = if (isSignUpMode) "Already have an account? " else "New to Team ZG Play? ",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = FrostIce.copy(alpha = 0.8f),
                            )
                            Text(
                                text = if (isSignUpMode) "LOGIN" else "SIGN UP",
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                letterSpacing = 0.8.sp,
                                color = ChristmasGold,
                            )
                        }

                        // Terms & Privacy link
                        val termsAnnotated = buildAnnotatedString {
                            append("By continuing, I agree to ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = SnowPure)) {
                                append("Terms & Conditions")
                            }
                            append(" and ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = SnowPure)) {
                                append("Privacy Policy")
                            }
                        }
                        Text(
                            text = termsAnnotated,
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostIce.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTermsDialog = true }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.disclaimer_non_affiliated),
                style = MaterialTheme.typography.bodySmall,
                color = FrostIce.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = FrostGlassElevated,
            title = {
                Text("Terms & Privacy Policy", color = SnowPure, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "Team ZG Play is an independent esports tournament hub. Players must be 18+ for paid skill contests and follow fair-play rules (no emulators, hacks, or teaming). Your account email and UPI handle remain private to you and verified admins. " +
                        stringResource(R.string.disclaimer_non_affiliated),
                    color = FrostIce,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Close", color = ChristmasGold, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
