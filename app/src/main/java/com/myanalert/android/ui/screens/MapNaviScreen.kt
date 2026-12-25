package com.myanalert.android.ui.screens

import android.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.myanalert.android.core.designsystem.component.EmergencySeverityBadge
import com.myanalert.android.core.designsystem.component.EmergencySeverityLevel
import com.myanalert.android.core.designsystem.component.MyanmarSectionCard
import com.myanalert.android.core.model.GeoMath
import com.myanalert.android.core.model.NaviPlaceModel
import com.myanalert.android.ui.viewmodel.MapNaviUiState
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapNaviScreen(
    uiState: MapNaviUiState,
    isBurmese: Boolean,
    isOnline: Boolean,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onLocateUser: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onSelectStart: (NaviPlaceModel) -> Unit,
    onSelectDestination: (NaviPlaceModel) -> Unit,
    onSelectTransportMode: (String) -> Unit,
    onCalculateRoute: () -> Unit,
    onClearRoute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var pickingForStart by remember { mutableStateOf(false) }
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }

    // Initialize MapLibre native engine once per Context
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Update native MapLibre GeoJSON route & marker layers whenever route/location/shelters change
    LaunchedEffect(
        mapInstance,
        uiState.activeRoute,
        uiState.userLocation,
        uiState.startPlace,
        uiState.destinationPlace,
        uiState.shelters,
    ) {
        val map = mapInstance ?: return@LaunchedEffect
        map.getStyle { style ->
            updateMapOverlays(style, uiState)
        }
        val focus = uiState.destinationPlace?.let { LatLng(it.lat, it.lng) }
            ?: uiState.startPlace?.let { LatLng(it.lat, it.lng) }
            ?: uiState.userLocation?.let { LatLng(it.lat, it.lng) }
        if (focus != null) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(focus, 12.0))
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBurmese) "မြန်မာ GIS မြေပုံနှင့် Alert Navi" else "Myanmar GIS Map & Alert Navi",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = if (isOnline) {
                                if (isBurmese) "MapLibre Native · Valhalla လမ်းကြောင်းညွှန်" else "Native MapLibre Vector · Valhalla Routing"
                            } else {
                                if (isBurmese) "အော့ဖ်လိုင်း — မြန်မာဒေသ ၁၅ ခုနှင့် ခိုလှုံရာများ ကြည့်နိုင်သည်" else "Offline — Myanmar states/regions & shelter coordinates cached"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (hasLocationPermission) onLocateUser() else onRequestLocationPermission()
                        },
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (isBurmese) " GPS" else " GPS")
                    }
                }
            }

            // Genuine Native MapLibre MapView (Zero WebView)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(20.dp)),
                ) {
                    AndroidView(
                        factory = {
                            mapView.getMapAsync { mlMap ->
                                mapInstance = mlMap
                                mlMap.cameraPosition = CameraPosition.Builder()
                                    .target(LatLng(uiState.config.myanmarCenterLat, uiState.config.myanmarCenterLng))
                                    .zoom(5.8)
                                    .build()
                                mlMap.setStyle(Style.Builder().fromUri(uiState.config.mapStyleUrl)) { style ->
                                    updateMapOverlays(style, uiState)
                                }
                            }
                            mapView
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            if (uiState.isSearching || uiState.isRouting || uiState.isLocating) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            // Search & Start / Destination Picker
            item {
                MyanmarSectionCard(highlightedBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = pickingForStart,
                            onClick = { pickingForStart = true },
                            label = {
                                Text(
                                    if (isBurmese) {
                                        "စတင်: ${uiState.startPlace?.name ?: "ရွေးပါ"}"
                                    } else {
                                        "Start: ${uiState.startPlace?.name ?: "Pick"}"
                                    },
                                )
                            },
                        )
                        FilterChip(
                            selected = !pickingForStart,
                            onClick = { pickingForStart = false },
                            label = {
                                Text(
                                    if (isBurmese) {
                                        "ဦးတည်: ${uiState.destinationPlace?.name ?: "ရွေးပါ"}"
                                    } else {
                                        "Dest: ${uiState.destinationPlace?.name ?: "Pick"}"
                                    },
                                )
                            },
                        )
                    }

                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text(
                                if (isBurmese) "မြို့နယ်၊ ဆေးရုံ သို့မဟုတ် ခိုလှုံရာ ရှာပါ (ဥပမာ Yangon)..." else "Search Myanmar place, hospital, or township...",
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = onExecuteSearch) {
                                Icon(Icons.Outlined.Search, contentDescription = "Search")
                            }
                        },
                    )

                    if (uiState.searchResults.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.searchResults.take(6).forEach { place ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (pickingForStart) {
                                                onSelectStart(place)
                                                pickingForStart = false
                                            } else {
                                                onSelectDestination(place)
                                            }
                                        },
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = if (isBurmese && place.nameMm.isNotBlank()) place.nameMm else place.name,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = place.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Transport Mode Selector
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val modes = listOf(
                            Triple("car", if (isBurmese) "ကား" else "Car", Icons.Outlined.DirectionsCar),
                            Triple("motorcycle", if (isBurmese) "ဆိုင်ကယ်" else "Moto", Icons.Outlined.TwoWheeler),
                            Triple("bicycle", if (isBurmese) "စက်ဘီး" else "Bike", Icons.Outlined.DirectionsBike),
                            Triple("walking", if (isBurmese) "လမ်းလျှောက်" else "Walk", Icons.AutoMirrored.Outlined.DirectionsWalk),
                        )
                        modes.forEach { (id, label, icon) ->
                            FilterChip(
                                selected = uiState.transportMode == id,
                                onClick = { onSelectTransportMode(id) },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(label) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onCalculateRoute,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(if (isBurmese) " လမ်းကြောင်းတွက်မည်" else " Calculate Route")
                        }
                        if (uiState.activeRoute != null) {
                            OutlinedButton(onClick = onClearRoute) {
                                Text(if (isBurmese) "ဖျက်မည်" else "Clear")
                            }
                        }
                    }

                    uiState.errorMessage?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    uiState.statusMessage?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Active Valhalla Route & Turn-by-Turn Instructions
            uiState.activeRoute?.let { route ->
                item {
                    MyanmarSectionCard(highlightedBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${GeoMath.formatDistance(route.distanceMeters, isBurmese)} · ${GeoMath.formatDuration(route.durationSeconds, isBurmese)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            EmergencySeverityBadge(
                                level = EmergencySeverityLevel.ADVISORY,
                                label = route.transportMode.uppercase(),
                            )
                        }
                        if (route.safetyDisclaimer.isNotBlank()) {
                            Text(
                                text = route.safetyDisclaimer,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (isBurmese) "လမ်းညွှန်အဆင့်များ (${route.steps.size})" else "Turn-by-Turn Steps (${route.steps.size})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        route.steps.take(15).forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. ${step.localizedInstruction(isBurmese)} (${GeoMath.formatDistance(step.distanceMeters, isBurmese)})",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            // Myanmar States & Regions Quick Jump Chips (Offline Dataset)
            item {
                MyanmarSectionCard {
                    Text(
                        text = if (isBurmese) "မြန်မာ တိုင်းဒေသကြီးနှင့် ပြည်နယ်များ (အမြန်ရွေးရန်)" else "Myanmar States & Regions Quick Jump",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        uiState.myanmarLocations.distinctBy { it.regionName }.take(15).forEach { loc ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val place = NaviPlaceModel(
                                        id = loc.id,
                                        name = loc.townshipName,
                                        nameMm = loc.townshipNameMm,
                                        displayName = "${loc.townshipName}, ${loc.regionName}",
                                        lat = loc.lat,
                                        lng = loc.lng,
                                        region = loc.regionName,
                                        township = loc.townshipName,
                                    )
                                    if (pickingForStart) {
                                        onSelectStart(place)
                                        pickingForStart = false
                                    } else {
                                        onSelectDestination(place)
                                    }
                                },
                                label = {
                                    Text(if (isBurmese && loc.regionNameMm.isNotBlank()) loc.regionNameMm else loc.regionName)
                                },
                            )
                        }
                    }
                }
            }

            // Shelters & Rescue Orgs Transparency Card
            item {
                MyanmarSectionCard {
                    Text(
                        text = if (isBurmese) {
                            "ခိုလှုံရာစခန်းများ (${uiState.shelters.size}) နှင့် ကယ်ဆယ်ရေးအဖွဲ့များ (${uiState.rescueOrgs.size})"
                        } else {
                            "Emergency Shelters (${uiState.shelters.size}) & Rescue Organizations (${uiState.rescueOrgs.size})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    uiState.shelters.take(6).forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectDestination(
                                        NaviPlaceModel(
                                            id = s.id,
                                            name = s.name,
                                            nameMm = s.nameMm,
                                            displayName = "${s.name}, ${s.region}",
                                            lat = s.lat,
                                            lng = s.lng,
                                            region = s.region,
                                            township = s.township,
                                            category = "shelter",
                                        ),
                                    )
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBurmese && s.nameMm.isNotBlank()) s.nameMm else s.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "${s.region} · ${s.township} · ${s.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = if (isBurmese) "လမ်းညွှန်" else "Route",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun updateMapOverlays(style: Style, state: MapNaviUiState) {
    // 1. Route LineString GeoJSON
    val routeCoords = state.activeRoute?.coordinates.orEmpty()
    val routeGeoJson = if (routeCoords.size >= 2) {
        val pairs = routeCoords.joinToString(",") { c -> "[${c.getOrElse(0) { 0.0 }},${c.getOrElse(1) { 0.0 }}]" }
        """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":{"type":"LineString","coordinates":[$pairs]},"properties":{}}]}"""
    } else {
        """{"type":"FeatureCollection","features":[]}"""
    }
    upsertGeoJsonSource(style, "myan-route-source", routeGeoJson)
    if (style.getLayer("myan-route-layer") == null) {
        style.addLayer(
            LineLayer("myan-route-layer", "myan-route-source").withProperties(
                PropertyFactory.lineColor(Color.parseColor("#B8862D")),
                PropertyFactory.lineWidth(5.0f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            ),
        )
    }

    // 2. Points GeoJSON (Shelters + Start/Dest + User GPS)
    val pointFeatures = mutableListOf<String>()
    state.shelters.forEach { s ->
        pointFeatures.add("""{"type":"Feature","geometry":{"type":"Point","coordinates":[${s.lng},${s.lat}]},"properties":{"kind":"shelter"}}""")
    }
    state.startPlace?.let { p ->
        pointFeatures.add("""{"type":"Feature","geometry":{"type":"Point","coordinates":[${p.lng},${p.lat}]},"properties":{"kind":"start"}}""")
    }
    state.destinationPlace?.let { p ->
        pointFeatures.add("""{"type":"Feature","geometry":{"type":"Point","coordinates":[${p.lng},${p.lat}]},"properties":{"kind":"dest"}}""")
    }
    state.userLocation?.let { u ->
        pointFeatures.add("""{"type":"Feature","geometry":{"type":"Point","coordinates":[${u.lng},${u.lat}]},"properties":{"kind":"user"}}""")
    }
    val pointsGeoJson = """{"type":"FeatureCollection","features":[${pointFeatures.joinToString(",")}]}"""
    upsertGeoJsonSource(style, "myan-points-source", pointsGeoJson)
    if (style.getLayer("myan-points-layer") == null) {
        style.addLayer(
            CircleLayer("myan-points-layer", "myan-points-source").withProperties(
                PropertyFactory.circleRadius(7.5f),
                PropertyFactory.circleColor(Color.parseColor("#B91C1C")),
                PropertyFactory.circleStrokeWidth(2.0f),
                PropertyFactory.circleStrokeColor(Color.WHITE),
            ),
        )
    }
}

private fun upsertGeoJsonSource(style: Style, id: String, geoJson: String) {
    val existing = style.getSourceAs<GeoJsonSource>(id)
    if (existing != null) {
        existing.setGeoJson(geoJson)
    } else {
        style.addSource(GeoJsonSource(id, geoJson))
    }
}
