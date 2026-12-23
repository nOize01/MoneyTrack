package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.auth.EmailAuthResult
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.getAppSigningFingerprint
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.registerWithEmail
import com.example.ui.auth.sendPasswordReset
import com.example.ui.auth.signInWithEmail
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlue
import kotlinx.coroutines.launch

private enum class AuthMode {
    LOGIN,
    REGISTER,
    FORGOT_PASSWORD,
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val appSha1 = remember(context) { getAppSigningFingerprint(context, "SHA-1") }

    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    var isCheckingSession by remember { mutableStateOf(true) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSha1Diagnostic by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val isBusy = isCheckingSession || isEmailLoading || isGoogleLoading

    fun switchMode(newMode: AuthMode) {
        mode = newMode
        errorMessage = null
        infoMessage = null
        showSha1Diagnostic = false
        focusManager.clearFocus()
    }

    BackHandler(enabled = mode != AuthMode.LOGIN) {
        switchMode(AuthMode.LOGIN)
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSession = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSession = false
            },
            scope = scope,
        )
    }

    fun submitLogin() {
        focusManager.clearFocus()
        errorMessage = null
        infoMessage = null
        showSha1Diagnostic = false
        isEmailLoading = true
        scope.launch {
            when (val result = signInWithEmail(email, password)) {
                is EmailAuthResult.Success -> {
                    isEmailLoading = false
                    onAuthSuccess()
                }
                is EmailAuthResult.Error -> {
                    isEmailLoading = false
                    errorMessage = result.message
                }
            }
        }
    }

    fun submitRegister() {
        focusManager.clearFocus()
        errorMessage = null
        infoMessage = null
        showSha1Diagnostic = false
        isEmailLoading = true
        scope.launch {
            when (val result = registerWithEmail(fullName, email, password, confirmPassword)) {
                is EmailAuthResult.Success -> {
                    isEmailLoading = false
                    onAuthSuccess()
                }
                is EmailAuthResult.Error -> {
                    isEmailLoading = false
                    errorMessage = result.message
                }
            }
        }
    }

    fun submitForgotPassword() {
        focusManager.clearFocus()
        errorMessage = null
        infoMessage = null
        showSha1Diagnostic = false
        isEmailLoading = true
        scope.launch {
            when (val result = sendPasswordReset(email)) {
                is EmailAuthResult.Success -> {
                    isEmailLoading = false
                    infoMessage = "Tautan atur ulang kata sandi telah dikirim ke ${email.trim()}. Periksa kotak masuk atau folder Spam."
                }
                is EmailAuthResult.Error -> {
                    isEmailLoading = false
                    errorMessage = result.message
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1926),
                        Color(0xFF102A40),
                        Color(0xFF0A1926),
                    ),
                ),
            )
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Brand header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_profile_avatar),
                        contentDescription = "Logo Alurna",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape),
                    )
                }
                Column {
                    Text(
                        text = "Alurna",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "Catatan keuangan pribadi & sinkronisasi cloud",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
            }

            // Main authentication card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 6.dp,
            ) {
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_mode_switch",
                ) { currentMode ->
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF0A1926),
                        unfocusedBorderColor = Color(0xFFD6DCE2),
                        focusedLabelColor = Color(0xFF0A1926),
                        unfocusedLabelColor = Color(0xFF5D6A74),
                        cursorColor = Color(0xFF0A1926),
                        focusedTextColor = Color(0xFF0F172A),
                        unfocusedTextColor = Color(0xFF0F172A),
                        focusedLeadingIconColor = Color(0xFF0A1926),
                        unfocusedLeadingIconColor = Color(0xFF6B7785),
                        focusedTrailingIconColor = Color(0xFF0A1926),
                        unfocusedTrailingIconColor = Color(0xFF6B7785),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Mode header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (currentMode != AuthMode.LOGIN) {
                                IconButton(
                                    onClick = { switchMode(AuthMode.LOGIN) },
                                    modifier = Modifier.testTag("auth_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Kembali ke Masuk",
                                        tint = Color(0xFF0F172A),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (currentMode) {
                                        AuthMode.LOGIN -> "Masuk ke Akun"
                                        AuthMode.REGISTER -> "Daftar Akun Baru"
                                        AuthMode.FORGOT_PASSWORD -> "Lupa Password"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                )
                                Text(
                                    text = when (currentMode) {
                                        AuthMode.LOGIN -> "Masuk dengan email atau akun Google kamu."
                                        AuthMode.REGISTER -> "Buat akun untuk mencadangkan semua catatan ke cloud."
                                        AuthMode.FORGOT_PASSWORD -> "Kami akan mengirim tautan reset kata sandi ke emailmu."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5D6A74),
                                )
                            }
                        }

                        // Error banner
                        if (errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ExpenseCoral.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, ExpenseCoral.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = ExpenseCoral,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(18.dp),
                                        )
                                        Text(
                                            text = errorMessage!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF9F1239),
                                        )
                                    }
                                    if (showSha1Diagnostic && !appSha1.isNullOrBlank()) {
                                        HorizontalDivider(color = ExpenseCoral.copy(alpha = 0.25f))
                                        Text(
                                            text = "SHA-1 APK (${context.packageName}):\n$appSha1",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF334155),
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                clipboard?.setPrimaryClip(ClipData.newPlainText("Alurna SHA-1", appSha1))
                                                Toast.makeText(context, "SHA-1 disalin", Toast.LENGTH_SHORT).show()
                                            },
                                            border = BorderStroke(1.dp, ExpenseCoral.copy(alpha = 0.45f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseCoral),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("auth_copy_sha1_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Salin SHA-1", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        // Success banner (forgot password)
                        if (infoMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = IncomeEmerald.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, IncomeEmerald.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = IncomeEmerald,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp),
                                    )
                                    Text(
                                        text = infoMessage!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF065F46),
                                    )
                                }
                            }
                        }

                        // Register: Full name field
                        if (currentMode == AuthMode.REGISTER) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Nama Lengkap") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                singleLine = true,
                                enabled = !isBusy,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_name_input"),
                            )
                        }

                        // Email field (all modes)
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Alamat Email") },
                            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                            singleLine = true,
                            enabled = !isBusy,
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = if (currentMode == AuthMode.FORGOT_PASSWORD) ImeAction.Done else ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                onDone = {
                                    if (currentMode == AuthMode.FORGOT_PASSWORD) submitForgotPassword()
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_email_input"),
                        )

                        // Password field (login & register)
                        if (currentMode != AuthMode.FORGOT_PASSWORD) {
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Kata Sandi") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showPassword) "Sembunyikan kata sandi" else "Tampilkan kata sandi",
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                enabled = !isBusy,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = if (currentMode == AuthMode.REGISTER) ImeAction.Next else ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                    onDone = {
                                        if (currentMode == AuthMode.LOGIN) submitLogin()
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input"),
                            )
                        }

                        // Confirm password field (register)
                        if (currentMode == AuthMode.REGISTER) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = { Text("Konfirmasi Kata Sandi") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                        Icon(
                                            imageVector = if (showConfirmPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showConfirmPassword) "Sembunyikan konfirmasi kata sandi" else "Tampilkan konfirmasi kata sandi",
                                        )
                                    }
                                },
                                visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                enabled = !isBusy,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitRegister() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_confirm_password_input"),
                            )
                        }

                        // Forgot password link (login)
                        if (currentMode == AuthMode.LOGIN) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                TextButton(
                                    onClick = { switchMode(AuthMode.FORGOT_PASSWORD) },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("auth_forgot_password_button"),
                                ) {
                                    Text(
                                        text = "Lupa password?",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MoneyTrackBlue,
                                    )
                                }
                            }
                        }

                        // Primary submit button
                        Button(
                            onClick = {
                                when (currentMode) {
                                    AuthMode.LOGIN -> submitLogin()
                                    AuthMode.REGISTER -> submitRegister()
                                    AuthMode.FORGOT_PASSWORD -> submitForgotPassword()
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD6F32A),
                                contentColor = Color(0xFF0A1926),
                                disabledContainerColor = Color(0xFFE2E8F0),
                                disabledContentColor = Color(0xFF64748B),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auth_primary_submit_button"),
                        ) {
                            if (isEmailLoading || isCheckingSession) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF0A1926),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isCheckingSession) "Memeriksa sesi..." else "Memproses...",
                                    fontWeight = FontWeight.SemiBold,
                                )
                            } else {
                                Text(
                                    text = when (currentMode) {
                                        AuthMode.LOGIN -> "Masuk"
                                        AuthMode.REGISTER -> "Daftar Akun"
                                        AuthMode.FORGOT_PASSWORD -> "Kirim Tautan Reset"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        // Google Sign-In option (login & register)
                        if (currentMode != AuthMode.FORGOT_PASSWORD) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
                                Text(
                                    text = "atau",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF64748B),
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
                            }

                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    errorMessage = null
                                    infoMessage = null
                                    showSha1Diagnostic = false
                                    isGoogleLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isGoogleLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isGoogleLoading = false
                                            errorMessage = msg
                                            showSha1Diagnostic = true
                                        },
                                        scope = scope,
                                        onAuthCancelled = { reason ->
                                            isGoogleLoading = false
                                            showSha1Diagnostic = true
                                            errorMessage = when {
                                                reason?.contains("activity is cancelled", ignoreCase = true) == true ->
                                                    "Google Play Services menutup jendela login secara otomatis. Pastikan SHA-1 APK di bawah terdaftar di Firebase Console, atau gunakan login Email & Password di atas."
                                                !reason.isNullOrBlank() ->
                                                    "Login Google dibatalkan: $reason"
                                                else ->
                                                    "Login Google dibatalkan. Cocokkan SHA-1 di bawah dengan Firebase Console atau gunakan login Email & Password."
                                            }
                                        },
                                    )
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFD6DCE2)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0F172A)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("google_sign_in_button"),
                            ) {
                                if (isGoogleLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF0F172A),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Menghubungkan Google...", fontWeight = FontWeight.Medium)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = MoneyTrackBlue,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Masuk dengan Akun Google",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        // Switch mode footer link
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            when (currentMode) {
                                AuthMode.LOGIN -> {
                                    Text(
                                        text = "Belum punya akun?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF5D6A74),
                                    )
                                    TextButton(
                                        onClick = { switchMode(AuthMode.REGISTER) },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("auth_switch_register_button"),
                                    ) {
                                        Text(
                                            text = "Daftar akun",
                                            fontWeight = FontWeight.Bold,
                                            color = MoneyTrackBlue,
                                        )
                                    }
                                }
                                AuthMode.REGISTER -> {
                                    Text(
                                        text = "Sudah punya akun?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF5D6A74),
                                    )
                                    TextButton(
                                        onClick = { switchMode(AuthMode.LOGIN) },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("auth_switch_login_button"),
                                    ) {
                                        Text(
                                            text = "Masuk",
                                            fontWeight = FontWeight.Bold,
                                            color = MoneyTrackBlue,
                                        )
                                    }
                                }
                                AuthMode.FORGOT_PASSWORD -> {
                                    TextButton(
                                        onClick = { switchMode(AuthMode.LOGIN) },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("auth_return_login_button"),
                                    ) {
                                        Text(
                                            text = "Kembali ke halaman Masuk",
                                            fontWeight = FontWeight.Bold,
                                            color = MoneyTrackBlue,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional guest continuation button
            OutlinedButton(
                onClick = onContinueAsGuest,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("continue_guest_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Lanjutkan sebagai Tamu Lokal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                )
            }

            Text(
                text = "Catatan mode tamu otomatis digabungkan saat kamu masuk ke akun nanti.",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.60f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}
