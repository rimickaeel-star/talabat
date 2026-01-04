package com.example.talabat.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.talabat.data.AuthRepository
import com.example.talabat.data.Transaction
import com.example.talabat.data.WalletRepository
import com.example.talabat.ui.theme.TalabatOrange
import com.example.talabat.ui.theme.TalabatSurface
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(onBack: () -> Unit) {
    val walletRepo = remember { WalletRepository() }
    val authRepo = remember { AuthRepository() }
    val userId = authRepo.getCurrentUser()?.uid ?: "user_demo"
    
    var balance by remember { mutableStateOf(0.0) }
    var transactions by remember { mutableStateOf<List<Transaction>>(emptyList()) }
    var showTopUpDialog by remember { mutableStateOf(false) }
    var topUpAmount by remember { mutableStateOf("") }
    
    val scope = rememberCoroutineScope()

    fun refreshData() {
        scope.launch {
            balance = walletRepo.getBalance(userId)
            transactions = walletRepo.getTransactions(userId)
        }
    }

    LaunchedEffect(Unit) { refreshData() }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("My Wallet") }, navigationIcon = {
                Button(onClick = onBack) { Text("Back") }
            })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Balance Card
            Card(
                colors = CardDefaults.cardColors(containerColor = TalabatOrange),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(150.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Current Balance", color = Color.White.copy(alpha = 0.8f))
                    Text("$%.2f".format(balance), color = Color.White, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(Modifier.height(24.dp))
            
            Button(
                onClick = { showTopUpDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Top Up Credit")
            }

            Spacer(Modifier.height(24.dp))
            
            Text("Recent Transactions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            
            LazyColumn {
                items(transactions) { trans ->
                    TransactionItem(trans)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
    
    if (showTopUpDialog) {
        AlertDialog(
            onDismissRequest = { showTopUpDialog = false },
            title = { Text("Top Up Wallet") },
            text = {
                OutlinedTextField(
                    value = topUpAmount,
                    onValueChange = { topUpAmount = it },
                    label = { Text("Amount ($)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val amount = topUpAmount.toDoubleOrNull()
                    if (amount != null && amount > 0) {
                        scope.launch {
                            walletRepo.topUp(userId, amount)
                            showTopUpDialog = false
                            topUpAmount = ""
                            refreshData()
                        }
                    }
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { showTopUpDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun TransactionItem(trans: Transaction) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TalabatSurface),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(trans.type, fontWeight = FontWeight.Bold)
                Text(trans.date.toString().take(16), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Text(
                text = (if (trans.type == "TopUp") "+" else "-") + "$${trans.amount}",
                color = if (trans.type == "TopUp") Color(0xFF2ECC71) else Color.Red,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
