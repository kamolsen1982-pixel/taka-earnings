package com.example.ui.screens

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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AdminConfig
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.TakaCard
import com.example.ui.viewmodel.AuthMode

@Composable
fun AuthScreen(
    mode: AuthMode,
    hasAnyAdmin: Boolean,
    busy: Boolean,
    errorMessage: String?,
    pendingReferralCode: String?,
    onModeChange: (AuthMode) -> Unit,
    onLogin: (mobile: String, password: String, requireAdmin: Boolean) -> Unit,
    onRegister: (fullName: String, mobile: String, password: String, confirm: String, refCode: String) -> Unit,
    onClaimFirstAdmin: (fullName: String, email: String, mobile: String, password: String, confirm: String) -> Unit
) {
    if (mode == AuthMode.ADMIN_LOGIN || mode == AuthMode.ADMIN_SETUP) {
        BackHandler { onModeChange(AuthMode.LOGIN) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Vibrant pink hero banner with generated fintech wallet art
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_auth_hero_1797647504296),
                    contentDescription = "TAKA Earnings pink reward banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x66880E4F),
                                    Color(0xCCAD1457)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 24.dp, vertical = 22.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Mobile Number & Password Only",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "TAKA Earnings",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Daily tasks, bonus rewards & Nagad payouts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (mode == AuthMode.LOGIN || mode == AuthMode.REGISTER) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = mode == AuthMode.LOGIN,
                            onClick = { onModeChange(AuthMode.LOGIN) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("tab_login")
                        ) {
                            Text("Login")
                        }
                        SegmentedButton(
                            selected = mode == AuthMode.REGISTER,
                            onClick = { onModeChange(AuthMode.REGISTER) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("tab_register")
                        ) {
                            Text("Register")
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_mode_transition"
                ) { activeMode ->
                    TakaCard(modifier = Modifier.fillMaxWidth()) {
                        when (activeMode) {
                            AuthMode.LOGIN -> LoginForm(
                                busy = busy,
                                errorMessage = errorMessage,
                                onSubmit = { m, p -> onLogin(m, p, false) },
                                onGoRegister = { onModeChange(AuthMode.REGISTER) }
                            )
                            AuthMode.REGISTER -> RegisterForm(
                                busy = busy,
                                errorMessage = errorMessage,
                                pendingReferralCode = pendingReferralCode,
                                onSubmit = onRegister,
                                onGoLogin = { onModeChange(AuthMode.LOGIN) }
                            )
                            AuthMode.ADMIN_SETUP -> AdminSetupForm(
                                busy = busy,
                                errorMessage = errorMessage,
                                onSubmit = onClaimFirstAdmin,
                                onCancel = { onModeChange(AuthMode.LOGIN) }
                            )
                            AuthMode.ADMIN_LOGIN -> AdminLoginForm(
                                busy = busy,
                                errorMessage = errorMessage,
                                onSubmit = { m, p -> onLogin(m, p, true) },
                                onCancel = { onModeChange(AuthMode.LOGIN) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Clear, honest Admin Access entry (no hardcoded credentials!)
                if (mode == AuthMode.LOGIN || mode == AuthMode.REGISTER) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasAnyAdmin) "Admin Control Panel" else "Admin Setup (${AdminConfig.AUTHORIZED_ADMIN_EMAIL.take(14)}...)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (hasAnyAdmin) "Sign in with ${AdminConfig.AUTHORIZED_ADMIN_EMAIL}" else "Activate admin panel for ${AdminConfig.AUTHORIZED_ADMIN_EMAIL}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    onModeChange(if (hasAnyAdmin) AuthMode.ADMIN_LOGIN else AuthMode.ADMIN_SETUP)
                                },
                                modifier = Modifier.testTag("admin_portal_button")
                            ) {
                                Text(if (hasAnyAdmin) "Open" else "Setup")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ColumnScope.LoginForm(
    busy: Boolean,
    errorMessage: String?,
    onSubmit: (mobile: String, password: String) -> Unit,
    onGoRegister: () -> Unit
) {
    var mobile by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Text(
        text = "Welcome Back",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
    Text(
        text = "Log in with your mobile number and password.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(16.dp))

    AuthTextField(
        value = mobile,
        onValueChange = { mobile = it },
        label = "Mobile Number",
        placeholder = "01XXXXXXXXX",
        icon = Icons.Rounded.PhoneAndroid,
        keyboardType = KeyboardType.Phone,
        imeAction = ImeAction.Next,
        testTag = "login_mobile_input"
    )
    Spacer(Modifier.height(12.dp))
    AuthPasswordField(
        value = password,
        onValueChange = { password = it },
        label = "Password",
        visible = showPassword,
        onToggleVisible = { showPassword = !showPassword },
        imeAction = ImeAction.Done,
        testTag = "login_password_input"
    )

    if (!errorMessage.isNullOrBlank()) {
        Spacer(Modifier.height(12.dp))
        ErrorBanner(errorMessage)
    }

    Spacer(Modifier.height(18.dp))
    GradientPrimaryButton(
        text = if (busy) "Logging in..." else "Login",
        enabled = !busy,
        onClick = { onSubmit(mobile, password) },
        modifier = Modifier.fillMaxWidth(),
        testTag = "login_button"
    )
    if (busy) {
        Spacer(Modifier.height(8.dp))
        CircularProgressIndicator(
            modifier = Modifier
                .size(22.dp)
                .align(Alignment.CenterHorizontally),
            strokeWidth = 2.dp
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "New to TAKA Earnings?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onGoRegister) {
            Text("Create Account")
        }
    }
}

@Composable
private fun RegisterForm(
    busy: Boolean,
    errorMessage: String?,
    pendingReferralCode: String?,
    onSubmit: (fullName: String, mobile: String, password: String, confirm: String, refCode: String) -> Unit,
    onGoLogin: () -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var mobile by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var referralCode by rememberSaveable { mutableStateOf(pendingReferralCode.orEmpty()) }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(pendingReferralCode) {
        if (!pendingReferralCode.isNullOrBlank()) {
            referralCode = pendingReferralCode.uppercase()
        }
    }

    Text(
        text = "Create Account",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
    Text(
        text = "Register with your active mobile number. No email required.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (!pendingReferralCode.isNullOrBlank()) {
        Spacer(Modifier.height(10.dp))
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pending_referral_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Referral code applied: ${pendingReferralCode.uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
    Spacer(Modifier.height(16.dp))

    AuthTextField(
        value = fullName,
        onValueChange = { fullName = it },
        label = "Full Name",
        placeholder = "Enter your full name",
        icon = Icons.Rounded.Person,
        keyboardType = KeyboardType.Text,
        imeAction = ImeAction.Next,
        testTag = "register_name_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthTextField(
        value = mobile,
        onValueChange = { mobile = it },
        label = "Active Mobile Number",
        placeholder = "01XXXXXXXXX",
        icon = Icons.Rounded.PhoneAndroid,
        keyboardType = KeyboardType.Phone,
        imeAction = ImeAction.Next,
        testTag = "register_mobile_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthPasswordField(
        value = password,
        onValueChange = { password = it },
        label = "Create Your Own Password",
        visible = showPassword,
        onToggleVisible = { showPassword = !showPassword },
        imeAction = ImeAction.Next,
        testTag = "register_password_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthPasswordField(
        value = confirmPassword,
        onValueChange = { confirmPassword = it },
        label = "Confirm Password",
        visible = showPassword,
        onToggleVisible = { showPassword = !showPassword },
        imeAction = ImeAction.Next,
        testTag = "register_confirm_password_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthTextField(
        value = referralCode,
        onValueChange = { referralCode = it.uppercase() },
        label = "Referral Code (Optional)",
        placeholder = "e.g. TAKA7K3P9Q",
        icon = Icons.Rounded.CardGiftcard,
        keyboardType = KeyboardType.Text,
        imeAction = ImeAction.Done,
        testTag = "register_referral_input"
    )

    if (!errorMessage.isNullOrBlank()) {
        Spacer(Modifier.height(12.dp))
        ErrorBanner(errorMessage)
    }

    Spacer(Modifier.height(18.dp))
    GradientPrimaryButton(
        text = if (busy) "Creating Account..." else "Register",
        enabled = !busy,
        onClick = { onSubmit(fullName, mobile, password, confirmPassword, referralCode) },
        modifier = Modifier.fillMaxWidth(),
        testTag = "register_button"
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Already registered?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onGoLogin) {
            Text("Login")
        }
    }
}

@Composable
private fun ColumnScope.AdminSetupForm(
    busy: Boolean,
    errorMessage: String?,
    onSubmit: (fullName: String, email: String, mobile: String, password: String, confirm: String) -> Unit,
    onCancel: () -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf("Admin") }
    var email by rememberSaveable { mutableStateOf(AdminConfig.AUTHORIZED_ADMIN_EMAIL) }
    var mobile by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showPass by rememberSaveable { mutableStateOf(false) }

    Text(
        text = "Admin Account Setup",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary
    )
    Text(
        text = "Authorized Admin Gmail is locked to ${AdminConfig.AUTHORIZED_ADMIN_EMAIL}. Set your personal password to activate the Admin Panel.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(14.dp))

    AuthTextField(
        value = email,
        onValueChange = { email = it },
        label = "Authorized Admin Gmail",
        placeholder = AdminConfig.AUTHORIZED_ADMIN_EMAIL,
        icon = Icons.Rounded.Email,
        keyboardType = KeyboardType.Email,
        imeAction = ImeAction.Next,
        testTag = "admin_setup_email_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthTextField(
        value = fullName,
        onValueChange = { fullName = it },
        label = "Admin Full Name",
        placeholder = "Owner name",
        icon = Icons.Rounded.Person,
        keyboardType = KeyboardType.Text,
        imeAction = ImeAction.Next,
        testTag = "admin_setup_name_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthTextField(
        value = mobile,
        onValueChange = { mobile = it },
        label = "Admin Mobile Number",
        placeholder = "01XXXXXXXXX",
        icon = Icons.Rounded.PhoneAndroid,
        keyboardType = KeyboardType.Phone,
        imeAction = ImeAction.Next,
        testTag = "admin_setup_mobile_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthPasswordField(
        value = password,
        onValueChange = { password = it },
        label = "Admin Password",
        visible = showPass,
        onToggleVisible = { showPass = !showPass },
        imeAction = ImeAction.Next,
        testTag = "admin_setup_password_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthPasswordField(
        value = confirm,
        onValueChange = { confirm = it },
        label = "Confirm Admin Password",
        visible = showPass,
        onToggleVisible = { showPass = !showPass },
        imeAction = ImeAction.Done,
        testTag = "admin_setup_confirm_input"
    )

    if (!errorMessage.isNullOrBlank()) {
        Spacer(Modifier.height(12.dp))
        ErrorBanner(errorMessage)
    }

    Spacer(Modifier.height(16.dp))
    GradientPrimaryButton(
        text = if (busy) "Activating Admin..." else "Activate Admin Panel",
        enabled = !busy,
        icon = Icons.Rounded.AdminPanelSettings,
        onClick = { onSubmit(fullName, email, mobile, password, confirm) },
        modifier = Modifier.fillMaxWidth(),
        testTag = "admin_setup_submit_button"
    )
    Spacer(Modifier.height(4.dp))
    TextButton(
        onClick = onCancel,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    ) {
        Text("Back to User Login")
    }
}

@Composable
private fun ColumnScope.AdminLoginForm(
    busy: Boolean,
    errorMessage: String?,
    onSubmit: (identifier: String, password: String) -> Unit,
    onCancel: () -> Unit
) {
    var identifier by rememberSaveable { mutableStateOf(AdminConfig.AUTHORIZED_ADMIN_EMAIL) }
    var password by rememberSaveable { mutableStateOf("") }
    var showPass by rememberSaveable { mutableStateOf(false) }

    Text(
        text = "Admin Login",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary
    )
    Text(
        text = "Sign in with your Admin Gmail (${AdminConfig.AUTHORIZED_ADMIN_EMAIL}) or Admin mobile number and password.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(14.dp))

    AuthTextField(
        value = identifier,
        onValueChange = { identifier = it },
        label = "Admin Gmail or Mobile Number",
        placeholder = AdminConfig.AUTHORIZED_ADMIN_EMAIL,
        icon = Icons.Rounded.Email,
        keyboardType = KeyboardType.Email,
        imeAction = ImeAction.Next,
        testTag = "admin_login_mobile_input"
    )
    Spacer(Modifier.height(10.dp))
    AuthPasswordField(
        value = password,
        onValueChange = { password = it },
        label = "Admin Password",
        visible = showPass,
        onToggleVisible = { showPass = !showPass },
        imeAction = ImeAction.Done,
        testTag = "admin_login_password_input"
    )

    if (!errorMessage.isNullOrBlank()) {
        Spacer(Modifier.height(12.dp))
        ErrorBanner(errorMessage)
    }

    Spacer(Modifier.height(16.dp))
    GradientPrimaryButton(
        text = if (busy) "Verifying..." else "Unlock Admin Panel",
        enabled = !busy,
        icon = Icons.Rounded.AdminPanelSettings,
        onClick = { onSubmit(identifier, password) },
        modifier = Modifier.fillMaxWidth(),
        testTag = "admin_login_button"
    )
    Spacer(Modifier.height(4.dp))
    TextButton(
        onClick = onCancel,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    ) {
        Text("Back to User Login")
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    imeAction: ImeAction,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = "Toggle password visibility"
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
