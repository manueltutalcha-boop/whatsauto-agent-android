package com.whatsauto.agent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.whatsauto.agent.ui.screens.WhatsAutoApp
import com.whatsauto.agent.ui.state.MainViewModel
import com.whatsauto.agent.ui.theme.WhatsAutoTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF0B0F14.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF141B23.toInt())
        )

        val appContainer = (application as WhatsAutoApplication).container

        setContent {
            WhatsAutoTheme {
                val mainViewModel: MainViewModel = viewModel(
                    factory = MainViewModel.provideFactory(appContainer)
                )
                WhatsAutoApp(viewModel = mainViewModel)
            }
        }
    }
}
