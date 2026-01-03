package com.example.talabat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.talabat.ui.auth.LoginScreen
import com.example.talabat.ui.customer.CustomerHomeScreen
import com.example.talabat.ui.driver.DriverHomeScreen
import com.example.talabat.ui.theme.TalabatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TalabatTheme {
                // A surface container using the 'background' color from the theme
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    TalabatApp()
                }
            }
        }
    }
}

@Composable
fun TalabatApp() {
    // Simple state-based navigation for MVP
    // "auth", "customer", "driver"
    var currentScreen by remember { mutableStateOf("auth") }

    when (currentScreen) {
        "auth" -> LoginScreen(onLoginSuccess = { role ->
            currentScreen = role // "customer" or "driver"
        })
        "customer" -> CustomerHomeScreen()
        "driver" -> DriverHomeScreen()
    }
}