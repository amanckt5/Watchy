package com.wachy.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Transgender
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.Gender
import com.wachy.data.model.UsernameAvailabilityStatus
import com.wachy.data.model.UsernameValidator
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileInformationScreen(
    name: String,
    username: String,
    usernameStatus: UsernameAvailabilityStatus,
    usernameFeedback: String?,
    birthDateFormatted: String,
    birthDateMillis: Long?,
    selectedGender: Gender?,
    isSaving: Boolean,
    errorMessage: String? = null,
    onNameChanged: (String) -> Unit,
    onUsernameChanged: (String) -> Unit,
    onBirthDateSelected: (Long?, String) -> Unit,
    onGenderSelected: (Gender) -> Unit,
    onContinue: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    var showDatePickerDialog by remember { mutableStateOf(false) }

    // Client-side validation (server enforces final username uniqueness via DB constraint)
    val isNameValid = name.trim().length >= 2
    val isUsernameValid = UsernameValidator.validateFormat(username) == null &&
            usernameStatus == UsernameAvailabilityStatus.AVAILABLE
    val isDobValid = birthDateMillis != null && birthDateMillis <= System.currentTimeMillis()
    val isGenderValid = selectedGender != null
    val isFormComplete = isNameValid && isUsernameValid && isDobValid && isGenderValid && !isSaving

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background
                )
            )
        },
        containerColor = colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(4.dp))

                // Screen Header
                Text(
                    text = "Profile Information",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Enter your basic details to set up your account and start watching together.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    ),
                    color = colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(28.dp))

                // ==========================================
                // FIELD 1: NAME INPUT
                // ==========================================
                Text(
                    text = "Name",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChanged,
                    placeholder = {
                        Text(
                            text = "Enter your name",
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = if (name.isNotBlank()) colorScheme.primary else colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface,
                        focusedBorderColor = colorScheme.primary,
                        unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.4f),
                        focusedTextColor = colorScheme.onSurface,
                        unfocusedTextColor = colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Name input field" }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // ==========================================
                // FIELD 2: USERNAME INPUT (MANDATORY)
                // ==========================================
                Text(
                    text = "Username",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                val isUsernameError = usernameStatus == UsernameAvailabilityStatus.INVALID ||
                        usernameStatus == UsernameAvailabilityStatus.TAKEN ||
                        usernameStatus == UsernameAvailabilityStatus.ERROR
                val isUsernameAvailable = usernameStatus == UsernameAvailabilityStatus.AVAILABLE

                OutlinedTextField(
                    value = username,
                    onValueChange = onUsernameChanged,
                    placeholder = {
                        Text(
                            text = "choose_a_username",
                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AlternateEmail,
                            contentDescription = null,
                            tint = when {
                                isUsernameError -> colorScheme.error
                                isUsernameAvailable -> androidx.compose.ui.graphics.Color(0xFF00B894)
                                username.isNotBlank() -> colorScheme.primary
                                else -> colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    trailingIcon = {
                        when (usernameStatus) {
                            UsernameAvailabilityStatus.CHECKING -> {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                    color = colorScheme.primary
                                )
                            }
                            UsernameAvailabilityStatus.AVAILABLE -> {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Available",
                                    tint = androidx.compose.ui.graphics.Color(0xFF00B894),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            UsernameAvailabilityStatus.INVALID,
                            UsernameAvailabilityStatus.TAKEN,
                            UsernameAvailabilityStatus.ERROR -> {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "Invalid or unavailable",
                                    tint = colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            UsernameAvailabilityStatus.IDLE -> {}
                        }
                    },
                    supportingText = {
                        Text(
                            text = usernameFeedback
                                ?: "3–20 chars: lowercase letters, numbers, dots (.) and underscores (_). Final uniqueness is enforced server-side.",
                            color = when {
                                isUsernameError -> colorScheme.error
                                isUsernameAvailable -> androidx.compose.ui.graphics.Color(0xFF00B894)
                                else -> colorScheme.onSurfaceVariant
                            },
                            fontSize = 11.sp
                        )
                    },
                    isError = isUsernameError,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface,
                        focusedBorderColor = colorScheme.primary,
                        unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.4f),
                        focusedTextColor = colorScheme.onSurface,
                        unfocusedTextColor = colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Username input field" }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // FIELD 3: DATE OF BIRTH SELECTOR
                // ==========================================
                Text(
                    text = "Date of birth",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    onClick = { showDatePickerDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (birthDateMillis != null) colorScheme.primary.copy(alpha = 0.8f) else colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .semantics { contentDescription = "Date of birth selector" }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = if (birthDateMillis != null) colorScheme.primary else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (birthDateFormatted.isNotBlank()) birthDateFormatted else "Select your birth date",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = if (birthDateFormatted.isNotBlank()) FontWeight.Medium else FontWeight.Normal
                                ),
                                color = if (birthDateFormatted.isNotBlank()) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }

                        if (birthDateMillis != null) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Valid date",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ==========================================
                // FIELD 3: GENDER (3 ICON-BASED VISUAL CARDS)
                // ==========================================
                Text(
                    text = "Gender",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GenderOptionCard(
                        gender = Gender.MALE,
                        icon = Icons.Default.Male,
                        isSelected = selectedGender == Gender.MALE,
                        onClick = { onGenderSelected(Gender.MALE) },
                        modifier = Modifier.weight(1f)
                    )

                    GenderOptionCard(
                        gender = Gender.FEMALE,
                        icon = Icons.Default.Female,
                        isSelected = selectedGender == Gender.FEMALE,
                        onClick = { onGenderSelected(Gender.FEMALE) },
                        modifier = Modifier.weight(1f)
                    )

                    GenderOptionCard(
                        gender = Gender.OTHER,
                        icon = Icons.Default.Transgender,
                        isSelected = selectedGender == Gender.OTHER,
                        onClick = { onGenderSelected(Gender.OTHER) },
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // ==========================================
            // CONTINUE BUTTON
            // ==========================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Button(
                    onClick = onContinue,
                    enabled = isFormComplete,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                        disabledContainerColor = colorScheme.onSurface.copy(alpha = 0.12f),
                        disabledContentColor = colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .semantics { contentDescription = "Continue to Home" }
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "Continue",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        )
                    }
                }
            }
        }
    }

    // Material 3 Date Picker Dialog
    if (showDatePickerDialog) {
        val today = Calendar.getInstance().timeInMillis
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = birthDateMillis ?: (today - (18L * 365 * 24 * 60 * 60 * 1000)),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    // Prevent future dates
                    return utcTimeMillis <= System.currentTimeMillis()
                }

                override fun isSelectableYear(year: Int): Boolean {
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                    return year in 1900..currentYear
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            val formatted = formatter.format(Date(selectedMillis))
                            onBirthDateSelected(selectedMillis, formatted)
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text(
                        text = "OK",
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text(text = "Cancel", color = colorScheme.onSurfaceVariant)
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = colorScheme.surface
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    titleContentColor = colorScheme.onSurface,
                    headlineContentColor = colorScheme.onSurface,
                    weekdayContentColor = colorScheme.onSurfaceVariant,
                    subheadContentColor = colorScheme.onSurfaceVariant,
                    yearContentColor = colorScheme.onSurface,
                    currentYearContentColor = colorScheme.primary,
                    selectedYearContentColor = colorScheme.onPrimary,
                    selectedYearContainerColor = colorScheme.primary,
                    dayContentColor = colorScheme.onSurface,
                    selectedDayContentColor = colorScheme.onPrimary,
                    selectedDayContainerColor = colorScheme.primary,
                    todayContentColor = colorScheme.primary,
                    todayDateBorderColor = colorScheme.primary
                )
            )
        }
    }
}

/**
 * Visual Selection Card for Gender Options (Icon + Label).
 * Features high-contrast accessibility and clear selection state.
 */
@Composable
private fun GenderOptionCard(
    gender: Gender,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    val backgroundColor = if (isSelected) {
        colorScheme.primary.copy(alpha = 0.12f)
    } else {
        colorScheme.surface
    }

    val borderColor = if (isSelected) {
        colorScheme.primary
    } else {
        colorScheme.outline.copy(alpha = 0.4f)
    }

    val iconTintColor = if (isSelected) {
        colorScheme.primary
    } else {
        colorScheme.onSurfaceVariant
    }

    val textColor = if (isSelected) {
        colorScheme.onSurface
    } else {
        colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .height(96.dp)
            .semantics { contentDescription = gender.accessibilityLabel }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = if (isSelected) colorScheme.primary.copy(alpha = 0.18f) else colorScheme.onSurface.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTintColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = gender.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp
                ),
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
