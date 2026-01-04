package com.example.talabat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.talabat.data.AuthRepository
import com.example.talabat.ui.auth.LoginScreen
import com.example.talabat.ui.customer.CustomerHomeScreen
import com.example.talabat.ui.driver.DriverHomeScreen
import com.example.talabat.ui.theme.TalabatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TalabatTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    TalabatApp()
                }
            }
        }
    }
}

@Composable
fun TalabatApp() {
    val authRepo = remember { AuthRepository() }
    val currentUser = authRepo.getCurrentUser()
    
    // Determine start destination
    // If user is null -> Auth
    // If user exists -> Customer (For now, defaulting to customer)
    var currentScreen by remember { mutableStateOf(if (currentUser != null) "customer" else "auth") }

    when (currentScreen) {
        "auth" -> LoginScreen(onLoginSuccess = {
            currentScreen = "customer" // Default to customer after login
        })
        "customer" -> CustomerHomeScreen()
        "driver" -> DriverHomeScreen()
    }
}