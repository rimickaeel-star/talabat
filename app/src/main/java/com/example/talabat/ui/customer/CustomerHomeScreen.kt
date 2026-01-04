package com.example.talabat.ui.customer

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.talabat.data.AuthRepository
import com.example.talabat.data.OrderRepository
import com.example.talabat.data.PricingRepository
import com.example.talabat.data.WalletRepository
import com.example.talabat.data.remote.GoogleMapsService
import com.example.talabat.model.Location
import com.example.talabat.model.Order
import com.example.talabat.ui.components.LocationPicker
import com.example.talabat.ui.theme.TalabatGray
import com.example.talabat.ui.theme.TalabatOrange
import com.example.talabat.utils.DistanceCalculator
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import java.util.UUID

@Composable
fun CustomerHomeScreen() {
    val context = LocalContext.current
    
    // State
    var pickupAddress by remember { mutableStateOf("Select Pickup Location") }
    var dropoffAddress by remember { mutableStateOf("Select Dropoff Location") }
    var selectedSize by remember { mutableStateOf("Medium") }
    var selectedPaymentMethod by remember { mutableStateOf("Cash") }
    
    var pickupLatLng by remember { mutableStateOf<LatLng?>(null) }
    var dropoffLatLng by remember { mutableStateOf<LatLng?>(null) }
    var pickingMode by remember { mutableStateOf("None") }
    
    var distance by remember { mutableStateOf(0.0) }
    var cost by remember { mutableStateOf(0.0) }
    var isLoadingDistance by remember { mutableStateOf(false) }
    
    var showConfirmation by remember { mutableStateOf(false) }
    var orderStatus by remember { mutableStateOf("") }
    var showPaymentDialog by remember { mutableStateOf(false) }
    
    // Scheduling State
    var isScheduled by remember { mutableStateOf(false) }
    var scheduledTimestamp by remember { mutableStateOf<Long?>(null) }
    var scheduledTimeString by remember { mutableStateOf("Select Time") }

    // Dynamic Pricing & Wallet
    val pricingRepo = remember { PricingRepository() }
    var costPerKm by remember { mutableStateOf(2.0) }
    val walletRepo = remember { WalletRepository() }
    var walletBalance by remember { mutableStateOf(0.0) }
    var showWalletWarning by remember { mutableStateOf(false) }
    
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        costPerKm = pricingRepo.getCostPerKm()
        val authRepo = AuthRepository()
        val userId = authRepo.getCurrentUser()?.uid ?: ""
        if (userId.isNotEmpty()) walletBalance = walletRepo.getBalance(userId)
    }

    // Scheduling Logic
    fun showDateTimePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(context, { _, year, month, day ->
            TimePickerDialog(context, { _, hour, minute ->
                calendar.set(year, month, day, hour, minute)
                scheduledTimestamp = calendar.timeInMillis
                scheduledTimeString = "${day}/${month + 1} $hour:$minute"
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show()
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    // Location Picker Overlay
    if (pickingMode != "None") {
        LocationPicker(
            initialLocation = if (pickingMode == "Pickup") pickupLatLng ?: LatLng(25.2048, 55.2708) else dropoffLatLng ?: LatLng(25.2048, 55.2708),
            onLocationSelected = { latLng ->
                if (pickingMode == "Pickup") {
                    pickupLatLng = latLng
                    pickupAddress = "${latLng.latitude.toString().take(7)}, ${latLng.longitude.toString().take(7)}"
                } else {
                    dropoffLatLng = latLng
                    dropoffAddress = "${latLng.latitude.toString().take(7)}, ${latLng.longitude.toString().take(7)}"
                }
                pickingMode = "None"
            },
            onCancel = { pickingMode = "None" }
        )
        return
    }

    // Distance Calculation
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // Handle results if needed
    }

    LaunchedEffect(Unit) {
        locationPermissionLauncher.launch(
            arrayOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
        // ... previous logic
        costPerKm = pricingRepo.getCostPerKm()
        val authRepo = AuthRepository()
        val userId = authRepo.getCurrentUser()?.uid ?: ""
        if (userId.isNotEmpty()) walletBalance = walletRepo.getBalance(userId)
    }

    LaunchedEffect(pickupLatLng, dropoffLatLng, selectedSize, costPerKm) {
        if (pickupLatLng != null && dropoffLatLng != null) {
            isLoadingDistance = true
            try {
                // ... rest of logic
                val response = GoogleMapsService.api.getDirections(
                    origin = "${pickupLatLng!!.latitude},${pickupLatLng!!.longitude}",
                    destination = "${dropoffLatLng!!.latitude},${dropoffLatLng!!.longitude}",
                    apiKey = "AIzaSyAYMbFLfyWZ_hFkpmjQcjvebr8NXhRl5kg"
                )
                val route = response.routes.firstOrNull()
                val leg = route?.legs?.firstOrNull()
                distance = if (leg != null) leg.distance.valueMeters / 1000.0 else DistanceCalculator.calculateDistance(pickupLatLng!!.latitude, pickupLatLng!!.longitude, dropoffLatLng!!.latitude, dropoffLatLng!!.longitude)
            } catch (e: Exception) {
                distance = DistanceCalculator.calculateDistance(pickupLatLng!!.latitude, pickupLatLng!!.longitude, dropoffLatLng!!.latitude, dropoffLatLng!!.longitude)
            } finally {
                var baseCost = distance * costPerKm
                val multiplier = when(selectedSize) { "Small" -> 1.0; "Medium" -> 1.2; "Large" -> 1.5; else -> 1.0 }
                cost = baseCost * multiplier
                if (cost < 5.0) cost = 5.0
                isLoadingDistance = false
            }
        }
    }

    fun placeOrder(isPaid: Boolean) {
        val authRepo = AuthRepository()
        val userId = authRepo.getCurrentUser()?.uid ?: "Anonymous"
        val phone = authRepo.getCurrentUser()?.phoneNumber ?: ""
        val repo = OrderRepository()
        
        val order = Order(
            id = UUID.randomUUID().toString(),
            customerId = "$userId ($phone)",
            pickup = Location(pickupLatLng!!.latitude, pickupLatLng!!.longitude, pickupAddress),
            dropoff = Location(dropoffLatLng!!.latitude, dropoffLatLng!!.longitude, dropoffAddress),
            size = selectedSize,
            distanceKm = distance,
            cost = cost,
            paymentMethod = selectedPaymentMethod,
            isPaid = isPaid,
            status = if (isPaid) "Accepted" else "Pending",
            scheduledTime = if (isScheduled) scheduledTimestamp else null
        )
        repo.createOrder(order, 
            onSuccess = { orderStatus = "Order Placed Successfully!"; showConfirmation = true },
            onFailure = { orderStatus = "Failed: ${it.message}"; showConfirmation = true }
        )
    }

    fun proceedToOrder() {
        if (pickupLatLng == null || dropoffLatLng == null) return
        if (isScheduled && scheduledTimestamp == null) {
             orderStatus = "Please select a schedule time."
             showConfirmation = true
             return
        }
        
        if (selectedPaymentMethod == "Card") {
            showPaymentDialog = true
        } else if (selectedPaymentMethod == "Wallet") {
            if (walletBalance >= cost) {
                scope.launch {
                    val authRepo = AuthRepository()
                    val userId = authRepo.getCurrentUser()?.uid ?: ""
                    val success = walletRepo.pay(userId, cost)
                    if (success) {
                        walletBalance -= cost
                        placeOrder(isPaid = true)
                    } else {
                        orderStatus = "Wallet payment failed."
                        showConfirmation = true
                    }
                }
            } else {
                showWalletWarning = true
            }
        } else {
            placeOrder(isPaid = false)
        }
    }

    // UI Structure
    Scaffold(
        bottomBar = {
            if (distance > 0 || isLoadingDistance) {
                Surface(
                    shadowElevation = 16.dp, color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    Column(Modifier.padding(24.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Total Estimate", color = TalabatGray, style = MaterialTheme.typography.bodyMedium)
                                if (isLoadingDistance) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = TalabatOrange)
                                } else {
                                    Text("$%.2f".format(cost), style = MaterialTheme.typography.headlineMedium, color = TalabatOrange, fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (isLoadingDistance) {
                                    Text("Calculating...", style = MaterialTheme.typography.bodySmall, color = TalabatGray)
                                } else {
                                    Text("%.1f km".format(distance), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Driving Distance", style = MaterialTheme.typography.bodySmall, color = TalabatGray)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { proceedToOrder() },
                            enabled = !isLoadingDistance,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TalabatOrange)
                        ) {
                            val actionText = if (selectedPaymentMethod == "Card") "Pay Now" else if (selectedPaymentMethod == "Wallet") "Pay with Wallet" else "Place Order"
                            val timeText = if (isScheduled && scheduledTimestamp != null) " (Scheduled)" else ""
                            Text(actionText + timeText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background).verticalScroll(scrollState)) {
             Box(modifier = Modifier.fillMaxWidth().height(200.dp).background(Brush.verticalGradient(colors = listOf(TalabatOrange, TalabatOrange.copy(alpha = 0.8f))))) {
                Column(modifier = Modifier.padding(24.dp).align(Alignment.BottomStart)) {
                    val authRepo = remember { AuthRepository() }
                    val phone = authRepo.getCurrentUser()?.phoneNumber ?: "Guest"
                    Text("Hello $phone,", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.titleMedium)
                    Text("Where to deliver?", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                }
            }

            Column(Modifier.padding(24.dp)) {
                Text("Locations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                LocationCard("Pickup Point", pickupAddress, Icons.Filled.LocationOn) { pickingMode = "Pickup" }
                Spacer(Modifier.height(12.dp))
                LocationCard("Dropoff Point", dropoffAddress, Icons.Outlined.Place) { pickingMode = "Dropoff" }

                Spacer(Modifier.height(32.dp))
                
                // Scheduling Section
                Text("Schedule Order", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, null, tint = TalabatOrange)
                                Spacer(Modifier.width(8.dp))
                                Text("Schedule for later", fontWeight = FontWeight.Medium)
                            }
                            Switch(checked = isScheduled, onCheckedChange = { isScheduled = it }, colors = SwitchDefaults.colors(checkedThumbColor = TalabatOrange, checkedTrackColor = TalabatOrange.copy(alpha=0.2f)))
                        }
                        if (isScheduled) {
                            Spacer(Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = { showDateTimePicker() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(scheduledTimeString)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))
                Text("Package Size", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PackageSizeCard("Small", selectedSize == "Small", { selectedSize = "Small" }, Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    PackageSizeCard("Medium", selectedSize == "Medium", { selectedSize = "Medium" }, Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    PackageSizeCard("Large", selectedSize == "Large", { selectedSize = "Large" }, Modifier.weight(1f))
                }
                
                Spacer(Modifier.height(32.dp))
                Text("Payment Method", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PaymentMethodCard("Cash", Icons.Default.Star, selectedPaymentMethod == "Cash", { selectedPaymentMethod = "Cash" }, Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    PaymentMethodCard("Card", Icons.Default.Lock, selectedPaymentMethod == "Card", { selectedPaymentMethod = "Card" }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                PaymentMethodCard("Wallet ($%.2f)".format(walletBalance), Icons.Default.Home, selectedPaymentMethod == "Wallet", { selectedPaymentMethod = "Wallet" }, Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(100.dp))
        }
    }

    if (showWalletWarning) {
        AlertDialog(onDismissRequest = { showWalletWarning = false }, title = { Text("Insufficient Funds") }, text = { Text("Your scheduled order check failed. Not enough funds.") }, confirmButton = { Button(onClick = { showWalletWarning = false }) { Text("OK") } })
    }
    if (showPaymentDialog) {
        AlertDialog(onDismissRequest = { showPaymentDialog = false }, title = { Text("Secure Payment") }, text = { Text("Enter Card Details") }, confirmButton = { Button(onClick = { showPaymentDialog = false; placeOrder(true) }, colors = ButtonDefaults.buttonColors(containerColor = TalabatOrange)) { Text("Pay") } }, dismissButton = { TextButton(onClick = { showPaymentDialog = false }) { Text("Cancel") } })
    }
    if (showConfirmation) {
        AlertDialog(onDismissRequest = { showConfirmation = false }, confirmButton = { Button(onClick = { showConfirmation = false }) { Text("OK") } }, title = { Text("Order Status") }, text = { Text(orderStatus) })
    }
}

// Helpers... (Keeping duplicate helpers locally or assuming shared components, keeping concise here)
@Composable fun LocationCard(title: String, address: String, icon: ImageVector, onClick: () -> Unit) { 
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(TalabatOrange.copy(0.1f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = TalabatOrange) }
            Spacer(Modifier.width(16.dp)); Column { Text(title, style = MaterialTheme.typography.labelMedium, color = TalabatGray); Text(address, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1) }
        }
    }
}
@Composable fun PackageSizeCard(label: String, s: Boolean, onClick: () -> Unit, m: Modifier = Modifier) { SelectionCard(label, Icons.Default.ShoppingCart, s, onClick, m) }
@Composable fun PaymentMethodCard(label: String, icon: ImageVector, s: Boolean, onClick: () -> Unit, m: Modifier = Modifier) { SelectionCard(label, icon, s, onClick, m) }
@Composable fun SelectionCard(label: String, icon: ImageVector, s: Boolean, onClick: () -> Unit, m: Modifier = Modifier) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = if (s) TalabatOrange else MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(if (s) 8.dp else 2.dp), shape = RoundedCornerShape(16.dp), modifier = m.height(100.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = if (s) Color.White else TalabatOrange); Spacer(Modifier.height(8.dp)); Text(label, color = if (s) Color.White else Color.Black, fontWeight = if (s) FontWeight.Bold else FontWeight.Normal)
        }
    }
}
