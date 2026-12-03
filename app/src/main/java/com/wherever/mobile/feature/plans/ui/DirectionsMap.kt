package com.wherever.mobile.feature.plans.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wherever.mobile.core.designsystem.RouteBlue
import com.wherever.mobile.core.designsystem.Sizes
import com.wherever.mobile.core.designsystem.Strokes
import com.wherever.mobile.core.location.GeoPoint
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as OsmPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

private const val FOLLOW_ZOOM = 18.0
private const val DASH_SCALE = 3f
private const val USER_RING = 0.25f

/** Margen del encuadre en áreas táctiles: deja libres la píldora o la tarjeta de arriba y los botones. */
private const val FRAME_TOUCH_TARGETS = 3

/** Un tramo más del recorrido del plan (specs/nv-94): punteado si es estimado. */
data class DirectionsMapLeg(val path: List<GeoPoint>, val dashed: Boolean)

/** Pin numerado de otra parada del plan. */
data class DirectionsMapPin(val point: GeoPoint, val number: Int)

/**
 * Lo que dibuja el mapa de 15_Llegar, 18_Navegando y «Tu recorrido». [legs] y [pins] son los demás tramos y
 * paradas del plan completo (specs/nv-94); vacíos al ir a una sola parada.
 */
data class DirectionsMapState(
    val path: List<GeoPoint>,
    val dashed: Boolean,
    val destination: GeoPoint?,
    val destinationNumber: Int,
    val user: GeoPoint?,
    val following: Boolean = false,
    val overview: Int = 0,
    val legs: List<DirectionsMapLeg> = emptyList(),
    val pins: List<DirectionsMapPin> = emptyList()
)

/**
 * Ruta de `GET /geo/ruta` sobre osmdroid (E-04): línea por las calles, punteada si la ruta es estimada,
 * el pin numerado de la parada y un punto azul para la persona.
 */
@SuppressLint("ClickableViewAccessibility") // El toque solo avisa que el mapa se movió; no es un botón.
@Composable
fun DirectionsMap(state: DirectionsMapState, modifier: Modifier = Modifier, onMoved: () -> Unit = {}) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val map = remember { newRouteMap(context) }
    val shownOverview = remember { mutableIntStateOf(-1) }
    DisposableEffect(lifecycle, map) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> map.onResume()
                Lifecycle.Event.ON_PAUSE -> map.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        map.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_MOVE) onMoved()
            false
        }
        onDispose {
            lifecycle.removeObserver(observer)
            map.setOnTouchListener(null)
            map.onDetach()
        }
    }
    AndroidView(
        factory = { map },
        update = { view ->
            view.overlays.clear()
            val path = state.path.map { OsmPoint(it.lat, it.lng) }
            val legs = state.legs.map { leg -> leg.path.map { OsmPoint(it.lat, it.lng) } to leg.dashed }
            legs.filter { it.first.size > 1 }.forEach { (leg, dashed) ->
                view.overlays.add(routeLine(view, density, leg, dashed))
            }
            if (path.size > 1) view.overlays.add(routeLine(view, density, path, state.dashed))
            val pins = state.pins.map { it.point to it.number } +
                listOfNotNull(state.destination?.let { it to state.destinationNumber })
            pins.forEach { (point, number) ->
                view.overlays.add(
                    Marker(view).apply {
                        position = OsmPoint(point.lat, point.lng)
                        icon = numberPin(view.context, density, number)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    }
                )
            }
            state.user?.let { point ->
                view.overlays.add(
                    Marker(view).apply {
                        position = OsmPoint(point.lat, point.lng)
                        icon = userDot(view.context, density)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    }
                )
            }
            // La vista completa se da por hecha solo cuando hay ruta que encuadrar (al abrir llega después).
            val framed = path + legs.flatMap { it.first }
            if (frame(view, state, framed, shownOverview.intValue != state.overview, density)) {
                shownOverview.intValue = state.overview
            }
            view.invalidate()
        },
        modifier = modifier.testTag("directions_map")
    )
}

private fun routeLine(view: MapView, density: Density, path: List<OsmPoint>, dashed: Boolean) = Polyline(view).apply {
    setPoints(path)
    val width = with(density) { Strokes.Thin.toPx() } * ROUTE_WIDTH_SCALE
    outlinePaint.color = RouteBlue.toArgb()
    outlinePaint.strokeWidth = width
    outlinePaint.strokeCap = Paint.Cap.ROUND
    if (dashed) outlinePaint.pathEffect = DashPathEffect(floatArrayOf(width * DASH_SCALE, width * DASH_SCALE), 0f)
}

/**
 * Sigue a la persona, o encuadra toda la ruta al abrir y cada vez que se pide la vista completa.
 * Devuelve si encuadró la ruta completa.
 */
private fun frame(
    view: MapView,
    state: DirectionsMapState,
    path: List<OsmPoint>,
    overviewAsked: Boolean,
    density: Density
): Boolean {
    val user = state.user
    val points = path + listOfNotNull(user?.let { OsmPoint(it.lat, it.lng) })
    val canOverview = overviewAsked && points.size > 1
    if (canOverview) {
        val box = BoundingBox.fromGeoPoints(points)
        val border = with(density) { Sizes.TouchTarget.roundToPx() } * FRAME_TOUCH_TARGETS
        view.post { view.zoomToBoundingBox(box, false, border) }
    } else if (state.following && user != null) {
        view.controller.setZoom(FOLLOW_ZOOM)
        view.controller.animateTo(OsmPoint(user.lat, user.lng))
    }
    return canOverview
}

/** Punto azul con borde blanco, como «Tú» en la maqueta. */
private fun userDot(context: Context, density: Density): BitmapDrawable {
    val size = with(density) { Sizes.IconL.roundToPx() }
    val bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap)
    val radius = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color.White.toArgb()
    canvas.drawCircle(radius, radius, radius, paint)
    paint.color = RouteBlue.toArgb()
    canvas.drawCircle(radius, radius, radius * (1 - USER_RING), paint)
    return bitmap.toDrawable(context.resources)
}
