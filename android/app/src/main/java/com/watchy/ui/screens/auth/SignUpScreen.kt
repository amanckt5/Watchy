package com.watchy.ui.screens.auth

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.runtime.Composable
import com.watchy.ui.components.WatchyPlaceholderScreen

@Composable
fun SignUpScreen(
    onSignUpSuccess: () -> Unit,
    onNavigateLogin: () -> Unit,
    onNavigateBack: () -> Unit
) {
    WatchyPlaceholderScreen(
        title = "Create Your Account",
        destinationName = "4 / 12 (Sign Up)",
        description = "Pick your unique avatar and nickname to start hosting watch parties with friends.",
        icon = Icons.Default.PersonAdd,
        canNavigateBack = true,
        onNavigateBack = onNavigateBack,
        primaryActionLabel = "Sign Up (Continue)",
        onPrimaryAction = onSignUpSuccess,
        secondaryActionLabel = "Already registered? Log In",
        onSecondaryAction = onNavigateLogin
    )
}
