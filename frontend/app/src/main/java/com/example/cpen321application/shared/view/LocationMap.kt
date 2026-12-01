package com.example.cpen321application.shared.view

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.cpen321application.R
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import kotlin.math.floor

// An approximate area is the 0.02° grid cell the point is in, drawn as a circle around the cell's centre,
// so the circle never sits on the real address. 1.6 km reaches every corner of a cell, so the point is
// always inside the circle.
private const val GRID_DEGREES = 0.02
private const val CELL_MIDDLE = 0.5
private const val AREA_RADIUS_M = 1_600.0
private const val AREA_ZOOM = 12f
private const val PIN_ZOOM = 15f
private const val AREA_FILL_ALPHA = 0.2f
private const val AREA_OUTLINE_WIDTH = 4f

// The pin's tip is at the middle of its bottom edge, so that is the point placed on the location.
private const val PIN_ANCHOR_X = 0.5f
private const val PIN_ANCHOR_Y = 1f

/**
 * A small Google map that ignores touches. With approximate, it shows a circle around
 * the area the point is in instead of a pin on the point.
 */
@Composable
fun LocationMap(latitude: Double, longitude: Double, approximate: Boolean, modifier: Modifier = Modifier) {
    val colour = MaterialTheme.colorScheme.primary
    val centre = if (approximate) LatLng(cellCentre(latitude), cellCentre(longitude)) else LatLng(latitude, longitude)
    Box(modifier) {
        AndroidView(
            // Lite mode draws a still image of the map, so it needs only onCreate, not the other lifecycle calls.
            factory = { context ->
                MapView(context, GoogleMapOptions().liteMode(true).mapToolbarEnabled(false)).apply {
                    onCreate(null)
                }
            },
            onRelease = MapView::onDestroy,
            update = { view ->
                view.getMapAsync { map ->
                    map.clear()
                    if (approximate) area(map, centre, colour) else pin(map, view.context, centre)
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(centre, if (approximate) AREA_ZOOM else PIN_ZOOM))
                }
            },
            modifier = Modifier.matchParentSize(),
        )
        // Takes the touches, so the map cannot be dragged and the screen around it still scrolls.
        Box(Modifier.matchParentSize().pointerInput(Unit) {})
    }
}

private fun cellCentre(degrees: Double): Double = (floor(degrees / GRID_DEGREES) + CELL_MIDDLE) * GRID_DEGREES

private fun area(map: GoogleMap, centre: LatLng, colour: Color) {
    map.addCircle(
        CircleOptions()
            .center(centre)
            .radius(AREA_RADIUS_M)
            .fillColor(colour.copy(alpha = AREA_FILL_ALPHA).toArgb())
            .strokeColor(colour.toArgb())
            .strokeWidth(AREA_OUTLINE_WIDTH)
    )
}

// The Maps SDK takes only bitmaps as marker icons, so the vector pin is drawn into one at its own size.
private fun pin(map: GoogleMap, context: Context, point: LatLng) {
    val icon = checkNotNull(ContextCompat.getDrawable(context, R.drawable.ic_map_pin)).toBitmap()
    map.addMarker(
        MarkerOptions()
            .position(point)
            .icon(BitmapDescriptorFactory.fromBitmap(icon))
            .anchor(PIN_ANCHOR_X, PIN_ANCHOR_Y)
    )
}
