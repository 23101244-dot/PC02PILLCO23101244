package com.example.pc02pillco23101244

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    val navController = rememberNavController()
                    val auth = FirebaseAuth.getInstance()

                    // Si ya está logueado, ir directo al converter
                    val startDestination = if (auth.currentUser != null) "converter" else "login"

                    NavHost(navController = navController, startDestination = startDestination) {
                        composable("login") {
                            LoginScreen(
                                onLoginSuccess = {
                                    navController.navigate("converter") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("converter") {
                            ConverterScreen(
                                onNavigateToHistory = {
                                    navController.navigate("history")
                                },
                                onLogout = {
                                    navController.navigate("login") {
                                        popUpTo("converter") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("history") {
                            HistoryScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}