package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.presentation.SodoyApp
import com.example.presentation.SodoyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SodoyApplication
        setContent {
            val viewModel: SodoyViewModel = viewModel(
                factory = SodoyViewModel.Factory(app.container)
            )
            SodoyApp(viewModel = viewModel)
        }
    }
}
