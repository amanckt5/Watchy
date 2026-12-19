package com.wachy

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.rememberNavController
import com.wachy.navigation.WachyNavGraph
import com.wachy.ui.theme.WachyAccentPreset
import com.wachy.ui.theme.WachyTheme

@Composable
fun WachyApp() {
    val context = LocalContext.current
    val initialAccent = remember(context) {
        val prefs = context.applicationContext.getSharedPreferences("wachy_settings", Context.MODE_PRIVATE)
        WachyAccentPreset.fromId(prefs.getString(WachyAccentPreset.PREFS_KEY, WachyAccentPreset.DEFAULT.id))
    }
    var accentPreset by remember { mutableStateOf(initialAccent) }

    WachyTheme(accentPreset = accentPreset) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val navController = rememberNavController()
            WachyNavGraph(
                navController = navController,
                onAccentChanged = { accentPreset = it }
            )
        }
    }
}
