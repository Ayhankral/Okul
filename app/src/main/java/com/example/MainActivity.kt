package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalPreferences
import com.example.data.local.PreferencesRepository
import com.example.data.model.AccountStatus
import com.example.data.model.ThemePreference
import com.example.data.remote.GoogleAuthHelper
import com.example.ui.EduCoreAppShell
import com.example.ui.screens.AccountStatusGateScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.RegistrationProfileScreen
import com.example.ui.theme.EduCoreUltraTheme
import com.example.ui.viewmodel.EduCoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { PreferencesRepository(context) }
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = LocalPreferences())
            val systemDark = isSystemInDarkTheme()
            val darkActive = when (prefs.themePreference) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> systemDark
            }
            val rootScope = rememberCoroutineScope()

            EduCoreUltraTheme(darkTheme = darkActive) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    EduCoreRoot(
                        rememberMe = prefs.rememberMe,
                        isDarkActive = darkActive,
                        onRememberMeChange = { rootScope.launch { prefsRepo.setRememberMe(it) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun EduCoreRoot(
    rememberMe: Boolean,
    isDarkActive: Boolean,
    onRememberMeChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val performSignOut: () -> Unit = {
        GoogleAuthHelper.signOut(credentialManager, scope) {
            currentUser = null
        }
    }

    if (currentUser == null) {
        AuthScreen(
            rememberMe = rememberMe,
            onRememberMeChange = onRememberMeChange,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            val viewModel: EduCoreViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer { EduCoreViewModel.create(context, uid) }
                }
            )
            val profile by viewModel.userProfile.collectAsStateWithLifecycle()
            val loadFinished by viewModel.profileLoadFinished.collectAsStateWithLifecycle()
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

            when {
                !loadFinished -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("EduCore Ultra yükleniyor...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                profile == null -> {
                    RegistrationProfileScreen(
                        email = viewModel.currentEmail(),
                        initialDisplayName = viewModel.currentDisplayName(),
                        isVerifiedSuperAdmin = viewModel.isVerifiedSuperAdminEmail(),
                        isBusy = isBusy,
                        onSubmit = viewModel::completeRegistration,
                        onSignOut = performSignOut,
                    )
                }
                profile!!.statusEnum != AccountStatus.ACTIVE -> {
                    AccountStatusGateScreen(
                        profile = profile!!,
                        onSignOut = performSignOut,
                    )
                }
                else -> {
                    EduCoreAppShell(
                        viewModel = viewModel,
                        profile = profile!!,
                        isDarkActive = isDarkActive,
                        onSignOut = performSignOut,
                    )
                }
            }
        }
    }
}
