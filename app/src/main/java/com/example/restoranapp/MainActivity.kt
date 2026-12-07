package com.example.restoranapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.restoranapp.ui.theme.RestoranAppRoot
import com.example.restoranapp.ui.theme.RestoranAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RestoranAppTheme {
                RestoranAppRoot()
            }
        }
    }
}