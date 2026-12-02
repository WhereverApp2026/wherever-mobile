package com.wherever.mobile.feature.plans.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.wherever.mobile.R
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.feature.plans.domain.Maneuver
import com.wherever.mobile.feature.plans.domain.TravelMode
import java.util.Locale
import kotlin.math.ceil

private const val SECONDS_PER_MINUTE = 60.0
private const val MINUTES_PER_HOUR = 60
private const val METERS_PER_KM = 1000
private const val ROUND_METERS = 10

/** Ícono de la maniobra (líneas del Boceto 2). */
@DrawableRes
fun Maneuver.icon(): Int = when (this) {
    Maneuver.LEFT, Maneuver.SHARP_LEFT -> R.drawable.ic_wh_turn_left
    Maneuver.RIGHT, Maneuver.SHARP_RIGHT -> R.drawable.ic_wh_turn_right
    Maneuver.SLIGHT_LEFT, Maneuver.KEEP_LEFT -> R.drawable.ic_wh_slight_left
    Maneuver.SLIGHT_RIGHT, Maneuver.KEEP_RIGHT -> R.drawable.ic_wh_slight_right
    Maneuver.ENTER_ROUNDABOUT, Maneuver.EXIT_ROUNDABOUT -> R.drawable.ic_wh_roundabout
    Maneuver.U_TURN -> R.drawable.ic_wh_u_turn
    Maneuver.ARRIVE -> R.drawable.ic_flag
    Maneuver.DEPART -> R.drawable.ic_wh_navigation
    Maneuver.STRAIGHT -> R.drawable.ic_wh_straight
}

/** Nombre de la pestaña (A pie, Coche, Bus). */
fun TravelMode.label(): Int = when (this) {
    TravelMode.WALK, TravelMode.BIKE -> R.string.route_mode_walk
    TravelMode.CAR -> R.string.route_mode_car
    TravelMode.TRANSIT -> R.string.route_mode_transit
}

/** «8 min» o «1 h 5 min»; nunca «0 min» mientras falte algo. */
@Composable
fun routeDuration(seconds: Int): String {
    val minutes = ceil(seconds / SECONDS_PER_MINUTE).toInt().coerceAtLeast(1)
    return if (minutes < MINUTES_PER_HOUR) {
        stringResource(R.string.route_minutes, minutes)
    } else {
        stringResource(R.string.route_hours_minutes, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
    }
}

/** «650 m» (de 10 en 10) o «1.2 km». */
@Composable
fun routeDistance(meters: Int): String = if (meters < METERS_PER_KM) {
    stringResource(R.string.route_meters, (meters / ROUND_METERS) * ROUND_METERS)
} else {
    stringResource(R.string.route_km, String.format(Locale.US, "%.1f", meters / METERS_PER_KM.toDouble()))
}

/** Ícono de maniobra dentro de un círculo. */
@Composable
fun ManeuverBadge(maneuver: Maneuver, container: Color, content: Color, size: Dp = Sizes.TouchTarget) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size).clip(CircleShape).background(container)) {
        Icon(
            painterResource(maneuver.icon()),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(Sizes.IconL)
        )
    }
}

/**
 * «Iniciar ruta»: pide la ubicación precisa una sola vez, solo para navegar (D-30k), y sigue a 18_Navegando
 * con la respuesta que sea; sin la precisa se navega con la aproximada.
 */
@Composable
fun rememberStartNavigation(onGo: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val go by rememberUpdatedState(onGo)
    // La respuesta llega antes de que la pantalla vuelva al frente y la navegación la ignoraría: se espera.
    var answered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(answered) {
        if (answered) {
            lifecycle.withResumed {
                answered = false
                go()
            }
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        answered = true
    }
    return {
        val precise = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (precise) {
            onGo()
        } else {
            ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }
}

/** En vistas previas y capturas el mapa real no tiene teselas: un fondo liso ocupa su lugar. */
@Composable
fun PreviewMapBackground() {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
}
