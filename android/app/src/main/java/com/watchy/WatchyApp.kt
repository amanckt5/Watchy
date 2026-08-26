package com.watchy

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.watchy.navigation.WatchyNavGraph
import com.watchy.ui.theme.WatchyBackground
import com.watchy.ui.theme.WatchyTheme

@Composable
fun WatchyApp() {
    WatchyTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = WatchyBackground
        ) {
            val navController = rememberNavController()
            WatchyNavGraph(navController = navController)
        }
    }
}
