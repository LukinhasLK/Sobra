package com.unasp.sobra.perdidinho.notify

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Devolve uma função que pede a licença de notificações (Android 13+) e avisa o resultado em
 * [onResult]. Se a licença já foi dada, ou o Android é anterior ao 13 (lá não precisa pedir),
 * chama `onResult(true)` na hora, sem abrir o diálogo do sistema.
 *
 * Uso: `val ask = rememberNotificationPermissionRequest { ok -> ... }` e depois `ask()` no clique.
 */
@Composable
fun rememberNotificationPermissionRequest(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    // Sempre a versão mais nova do callback, mesmo que a tela recomponha com outro lambda.
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        currentOnResult(granted)
    }
    return remember(context, launcher) {
        {
            val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) currentOnResult(true) else launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
