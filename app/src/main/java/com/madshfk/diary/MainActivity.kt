package com.madshfk.diary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madshfk.diary.ui.DiaryTheme
import com.madshfk.diary.ui.LoginScreen
import com.madshfk.diary.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialTab = intent?.getIntExtra("tab", -1) ?: -1
        setContent {
            val vm: DiaryViewModel = viewModel()
            val state by vm.state.collectAsState()
            var tabHandled by remember { mutableStateOf(false) }
            LaunchedEffect(initialTab, state.loggedIn) {
                if (!tabHandled && state.loggedIn && initialTab >= 0) {
                    tabHandled = true
                    vm.selectTab(initialTab)
                }
            }
            DiaryTheme(
                paletteId = state.appearance.palette,
                accentId = state.appearance.accent,
                fontScale = state.appearance.fontScale,
                cardDensity = state.appearance.cardDensity
            ) {
                if (state.loggedIn) {
                    MainScreen(state, vm)
                } else {
                    LoginScreen(
                        state = state,
                        onCookie = vm::loginWithCookie,
                        onRetry = vm::clearLoginError
                    )
                }
            }
        }
    }
}
