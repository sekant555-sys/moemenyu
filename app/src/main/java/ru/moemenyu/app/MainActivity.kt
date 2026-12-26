package ru.moemenyu.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.MoeMenuRoot
import ru.moemenyu.app.ui.theme.MoeMenuTheme

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels { AppViewModel.factory(application) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoeMenuTheme {
                MoeMenuRoot(vm)
            }
        }
    }
}
