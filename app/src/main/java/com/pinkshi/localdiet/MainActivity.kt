package com.pinkshi.localdiet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.pinkshi.localdiet.ui.AppViewModel
import com.pinkshi.localdiet.ui.navigation.PinkDietApp
import com.pinkshi.localdiet.ui.theme.PinkDietTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels { AppViewModel.factory(application) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PinkDietTheme {
                PinkDietApp(viewModel)
            }
        }
    }
}
