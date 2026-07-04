package com.example.pc02pillco23101244

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConverterScreen(onNavigateToHistory: () -> Unit, onLogout: () -> Unit) {
    val currencies = listOf("USD", "EUR", "PEN", "GBP", "JPY")
    var amount by remember { mutableStateOf("") }
    var fromCurrency by remember { mutableStateOf("USD") }
    var toCurrency by remember { mutableStateOf("EUR") }
    var result by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var fromExpanded by remember { mutableStateOf(false) }
    var toExpanded by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Conversor de Divisas",
                style = MaterialTheme.typography.headlineSmall
            )
            Button(onClick = {
                FirebaseAuth.getInstance().signOut()
                onLogout()
            }) {
                Text("Salir")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Monto
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Monto") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Moneda origen
        Text("De", style = MaterialTheme.typography.labelMedium)
        ExposedDropdownMenuBox(
            expanded = fromExpanded,
            onExpandedChange = { fromExpanded = it }
        ) {
            OutlinedTextField(
                value = fromCurrency,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = fromExpanded,
                onDismissRequest = { fromExpanded = false }
            ) {
                currencies.forEach { currency ->
                    DropdownMenuItem(
                        text = { Text(currency) },
                        onClick = {
                            fromCurrency = currency
                            fromExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Icono de intercambio
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = {
                val temp = fromCurrency
                fromCurrency = toCurrency
                toCurrency = temp
            }) {
                Text("⇅ Intercambiar", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Moneda destino
        Text("A", style = MaterialTheme.typography.labelMedium)
        ExposedDropdownMenuBox(
            expanded = toExpanded,
            onExpandedChange = { toExpanded = it }
        ) {
            OutlinedTextField(
                value = toCurrency,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = toExpanded,
                onDismissRequest = { toExpanded = false }
            ) {
                currencies.forEach { currency ->
                    DropdownMenuItem(
                        text = { Text(currency) },
                        onClick = {
                            toCurrency = currency
                            toExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Botón Convertir
        Button(
            onClick = {
                val monto = amount.toDoubleOrNull()
                if (monto == null || monto <= 0) {
                    errorMessage = "Ingrese un monto válido"
                    return@Button
                }
                isLoading = true
                errorMessage = null
                result = null

                scope.launch {
                    try {
                        // Llamar a la API de ExchangeRate
                        val response = RetrofitClient.api.getRates(fromCurrency)
                        val rate = response.conversion_rates[toCurrency]
                        if (rate != null) {
                            val converted = monto * rate
                            val convertedFormatted = String.format("%.2f", converted)
                            result = "$amount $fromCurrency equivalen a $convertedFormatted $toCurrency"

                            // Guardar la tasa en Firestore (colección rates)
                            val rateData = hashMapOf(
                                "base" to fromCurrency,
                                "target" to toCurrency,
                                "rate" to rate,
                                "updated" to SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                            )
                            db.collection("rates").add(rateData)

                            // Guardar la conversión en Firestore (colección conversions)
                            val conversionData = hashMapOf(
                                "uid" to (auth.currentUser?.uid ?: ""),
                                "fecha" to SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
                                "monto" to monto,
                                "moneda_origen" to fromCurrency,
                                "moneda_destino" to toCurrency,
                                "resultado" to converted,
                                "resultado_texto" to "$amount $fromCurrency equivalen a $convertedFormatted $toCurrency"
                            )
                            db.collection("conversions").add(conversionData)
                        } else {
                            errorMessage = "No se encontró la tasa para $toCurrency"
                        }
                    } catch (e: Exception) {
                        errorMessage = "Error al obtener tasas: ${e.message}"
                    } finally {
                        isLoading = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading && amount.isNotBlank()
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Convertir")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Resultado
        result?.let {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Botón ver historial
        OutlinedButton(
            onClick = onNavigateToHistory,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ver Historial de Conversiones")
        }
    }
}