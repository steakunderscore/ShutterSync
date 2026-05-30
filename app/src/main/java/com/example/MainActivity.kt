package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ShutterSyncDatabase
import com.example.data.repository.ShutterSyncRepository
import com.example.ui.ShutterSyncDashboard
import com.example.ui.ShutterSyncViewModel
import com.example.ui.ShutterSyncViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    
    val database = ShutterSyncDatabase.getDatabase(applicationContext)
    val dao = database.shutterSyncDao()
    val repository = ShutterSyncRepository(dao)
    val factory = ShutterSyncViewModelFactory(application, repository)

    setContent {
      MyApplicationTheme {
        val viewModel: ShutterSyncViewModel = viewModel(factory = factory)
        ShutterSyncDashboard(viewModel = viewModel)
      }
    }
  }
}

