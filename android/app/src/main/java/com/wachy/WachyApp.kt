package com.wachy

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.wachy.navigation.WachyNavGraph
import com.wachy.ui.theme.WachyTheme

@Composable
fun WachyApp() {
    WachyTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val navController = rememberNavController()
            WachyNavGraph(navController = navController)
        }
    }
}
