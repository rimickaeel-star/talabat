package com.example.talabat.ui.auth

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.talabat.data.AuthRepository
import com.example.talabat.ui.theme.TalabatGray
import com.example.talabat.ui.theme.TalabatOrange

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    val authRepo = remember { AuthRepository() }
    
    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var isVerificationSent by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Welcome to Talabat",
            style = MaterialTheme.typography.headlineLarge,
            color = TalabatOrange,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Login with your phone number",
            style = MaterialTheme.typography.bodyLarge,
            color = TalabatGray
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (!isVerificationSent) {
            // Stage 1: Phone Input
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("Phone Number (+971...)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (phoneNumber.isNotEmpty()) {
                        isLoading = true
                        authRepo.sendOtp(
                            phoneNumber = phoneNumber,
                            activity = context as Activity,
                            onCodeSent = {
                                isLoading = false
                                isVerificationSent = true
                                Toast.makeText(context, "Code Sent!", Toast.LENGTH_SHORT).show()
                            },
                            onVerificationFailed = {
                                isLoading = false
                                Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_LONG).show()
                            }
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = TalabatOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) CircularProgressIndicator(color = Color.White) else Text("Send Code")
            }

        } else {
            // Stage 2: OTP Input
            OutlinedTextField(
                value = otpCode,
                onValueChange = { otpCode = it },
                label = { Text("Enter 6-digit Code") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (otpCode.isNotEmpty()) {
                        isLoading = true
                        authRepo.verifyOtp(
                            code = otpCode,
                            onSuccess = {
                                isLoading = false
                                onLoginSuccess()
                            },
                            onFailure = {
                                isLoading = false
                                Toast.makeText(context, "Verification Failed: ${it.message}", Toast.LENGTH_LONG).show()
                            }
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = TalabatOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) CircularProgressIndicator(color = Color.White) else Text("Verify & Login")
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = { isVerificationSent = false; isLoading = false }) {
                Text("Change Phone Number", color = TalabatGray)
            }
        }
    }
}
