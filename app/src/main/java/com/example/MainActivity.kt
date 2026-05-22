package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.data.AppDatabase
import com.example.data.LingoRepository
import com.example.ui.LingoAppMainScreen
import com.example.ui.LingoViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Room Database persistence reactively and dynamically
        val database = AppDatabase.getDatabase(applicationContext, lifecycleScope)
        val repository = LingoRepository(database.lingoDao())
        
        // Factory for constructors injection of LingoViewModel
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(LingoViewModel::class.java)) {
                    return LingoViewModel(application, repository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class representation")
            }
        }
        
        val viewModel = ViewModelProvider(this, factory)[LingoViewModel::class.java]

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                // Call main application interface root
                LingoAppMainScreen(viewModel = viewModel)
            }
        }
    }
}
