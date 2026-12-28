package ru.moemenyu.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.MoeMenuRoot
import ru.moemenyu.app.ui.theme.MoeMenuTheme

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels { AppViewModel.factory(application) }
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoeMenuTheme {
                MoeMenuRoot(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Firebase's own lifecycle callbacks are dispatched right after onResume(); wait a tick
        // so the first screen_view is logged as foreground activity instead of being dropped.
        mainHandler.post { vm.onActivityResumed() }
    }

    override fun onPause() {
        vm.onActivityPaused()
        super.onPause()
    }
}
