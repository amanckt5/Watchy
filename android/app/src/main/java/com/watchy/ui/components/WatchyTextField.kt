package com.watchy.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.VisualTransformation
import com.watchy.ui.theme.CardShape
import com.watchy.ui.theme.Dimens
import com.watchy.ui.theme.WatchyError
import com.watchy.ui.theme.WatchyOutline
import com.watchy.ui.theme.WatchyPrimary
import com.watchy.ui.theme.WatchySurfaceVariant

@Composable
fun WatchyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            isError = isError,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            shape = CardShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = WatchyPrimary,
                unfocusedBorderColor = WatchyOutline,
                focusedContainerColor = WatchySurfaceVariant,
                unfocusedContainerColor = WatchySurfaceVariant,
                cursorColor = WatchyPrimary,
                errorBorderColor = WatchyError,
                focusedLabelColor = WatchyPrimary,
                unfocusedLabelColor = Color(0xFFA4B0BE)
            ),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth()
        )

        if (isError && !errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(Dimens.spacingXs))
            Text(
                text = errorMessage,
                color = WatchyError,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
