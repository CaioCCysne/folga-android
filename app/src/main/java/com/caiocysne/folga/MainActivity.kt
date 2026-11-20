package com.caiocysne.folga

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Conteúdo atrás das barras do sistema; ícones claros sobre o cabeçalho cobalto.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val store = Store(applicationContext)
        setContent {
            FolgaTheme {
                FolgaApp(store)
            }
        }
    }
}
