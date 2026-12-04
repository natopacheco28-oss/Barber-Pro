package com.barberpro.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.barberpro.app.ui.navigation.BarberProNavHost
import com.barberpro.app.ui.theme.BarberProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BarberProTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BarberProNavHost()
                }
            }
        }
    }
}