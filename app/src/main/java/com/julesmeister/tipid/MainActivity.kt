package com.julesmeister.tipid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.julesmeister.tipid.core.auth.AuthRepository
import com.julesmeister.tipid.ui.theme.TipidTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var authRepository: AuthRepository

    private val authorizationLauncher =
        registerForActivityResult(
            ActivityResultContracts
                .StartActivityForResult()
        ) { result ->
            lifecycleScope.launch {
                authRepository
                    .handleAuthorizationResult(
                        result.data
                    )
            }
        }

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            TipidTheme {
                TipidApp(
                    onLogin = {
                        authorizationLauncher.launch(
                            authRepository
                                .createAuthorizationIntent()
                        )
                    }
                )
            }
        }
    }
}
