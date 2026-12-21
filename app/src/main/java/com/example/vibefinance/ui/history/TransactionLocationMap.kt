@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.vibefinance.ui.history

import android.content.ComponentCallbacks
import android.content.res.Configuration
import android.view.Gravity
import android.view.MotionEvent
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.vibefinance.R
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.style.expressions.Expression.*
import org.maplibre.android.style.layers.*
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val PINS = "transaction-pins"
private const val SPENDING_CLUSTER = "spending-cluster"
private const val SPENDING_COUNT = "spending-count"
internal data class SpendingMapPoint(val id: Long, val latitude: Double, val longitude: Double)

private const val ROUTE = "transaction-route"

/** OSM-derived OpenFreeMap vector styles: no Google endpoints or API keys. */
internal const val TRANSACTION_MAP_LIGHT_STYLE = "https://tiles.openfreemap.org/styles/positron"
internal const val TRANSACTION_MAP_DARK_STYLE = "https://tiles.openfreemap.org/styles/dark"

/**
 * Computes the bottom margin (in pixels) for MapLibre's bottom-left logo and attribution controls
 * so floating cards and action buttons at the bottom of a full-screen map never overlap them.
 */
internal fun computeMapAttributionBottomMarginPx(
    bottomOverlayInsetPx: Int,
    density: Float,
): Int {
    val baseGapPx = (8f * density).toInt()
    return if (bottomOverlayInsetPx > 0) bottomOverlayInsetPx + baseGapPx else baseGapPx
}

@Composable
internal fun TransactionLocationMap(
    latitude: Double, longitude: Double,
    startLatitude: Double?, startLongitude: Double?, description: String,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    cornerRadius: Dp = 28.dp,
    onMapClick: ((Double, Double) -> Unit)? = null,
    onPreviewClick: (() -> Unit)? = null,
    spendingPoints: List<SpendingMapPoint>? = null,
    fitRequest: Int = 0,
    overviewBottomInsetPx: Int = 0,
    onSpendingPointsClick: ((Set<Long>) -> Unit)? = null,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val chinese = LocalConfiguration.current.locales[0].language == "zh"
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val labelColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val haloColor = MaterialTheme.colorScheme.surface.toArgb()
    val styleUrl = if (dark) TRANSACTION_MAP_DARK_STYLE else TRANSACTION_MAP_LIGHT_STYLE
    val spendingOverview = spendingPoints != null
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val clusterTextColor = MaterialTheme.colorScheme.onPrimary.toArgb()
    val coordinates = remember(latitude, longitude, startLatitude, startLongitude, spendingPoints) {
        if (spendingPoints != null) return@remember spendingPoints.map { LatLng(it.latitude, it.longitude) }.distinct()
        fun valid(lat: Double?, lng: Double?) = lat != null && lng != null && lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0
        if (!valid(latitude, longitude)) emptyList() else buildList {
            if (startLatitude != null && startLongitude != null && valid(startLatitude, startLongitude)) {
                add(LatLng(startLatitude, startLongitude))
            }
            add(LatLng(latitude, longitude))
        }.distinct()
    }
    val currentCoordinates by rememberUpdatedState(coordinates)
    val currentInteractive by rememberUpdatedState(interactive)
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var readyStyle by remember { mutableStateOf<Style?>(null) }
    var wasAlreadyInteractive by remember { mutableStateOf(false) }
    var overviewCameraMoved by remember { mutableStateOf(false) }
    val currentSpendingClick by rememberUpdatedState(onSpendingPointsClick)
    val currentPointCount by rememberUpdatedState(spendingPoints?.size ?: 0)
    val currentOverviewBottomInset by rememberUpdatedState(overviewBottomInsetPx)
    fun centerCameraOnCoordinates(animate: Boolean) {
        val activeMap = map ?: return
        val coords = currentCoordinates
        if (coords.isEmpty()) return
        if (spendingOverview) {
            val density = context.resources.displayMetrics.density
            val edge = (28 * density).toInt()
            val top = if (currentInteractive) (64 * density).toInt() else edge
            val bottom = if (currentInteractive) maxOf((128 * density).toInt(), currentOverviewBottomInset) else edge
            val padding = intArrayOf(edge, top, edge, bottom)
            val overviewCamera = if (coords.size == 1) {
                CameraPosition.Builder().target(coords.single()).zoom(12.0).build()
            } else {
                activeMap.getCameraForLatLngBounds(LatLngBounds.Builder().includes(coords).build(), padding)
                    ?.let { CameraPosition.Builder(it).zoom(it.zoom.coerceAtMost(12.0)).build() }
            }
            overviewCamera?.let { activeMap.moveCamera(CameraUpdateFactory.newCameraPosition(it)) }
        } else if (animate) {
            activeMap.easeCamera(CameraUpdateFactory.newLatLng(coords.last()), 250)
        } else if (coords.size > 1) {
            activeMap.moveCamera(CameraUpdateFactory.newLatLngBounds(
                LatLngBounds.Builder().includes(coords).build(),
                (24 * context.resources.displayMetrics.density).toInt(),
                (56 * context.resources.displayMetrics.density).toInt(),
                (24 * context.resources.displayMetrics.density).toInt(),
                (32 * context.resources.displayMetrics.density).toInt()))
        } else {
            activeMap.moveCamera(CameraUpdateFactory.newLatLngZoom(coords.last(), 16.0))
        }
    }
    val mapView = remember(context) {
        MapLibre.getInstance(context)
        HttpRequestUtil.setOkHttpClient(OkHttpClient.Builder().addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder()
                .header("User-Agent", "${context.packageName} (Android; MapLibre)").build())
        }.build())
        MapView(context, MapLibreMapOptions.createFromAttributes(context)
            .textureMode(true).localIdeographFontFamily("sans-serif")).apply {
            onCreate(null)
            addOnDidFinishRenderingMapListener { fullyRendered ->
                if (fullyRendered && readyStyle != null && currentCoordinates.isNotEmpty()) { loading = false; failed = false }
            }
            addOnDidFailLoadingMapListener { failed = true; loading = false }
            getMapAsync { loadedMap ->
                loadedMap.uiSettings.setAllGesturesEnabled(currentInteractive)
                if (spendingOverview) loadedMap.addOnCameraMoveStartedListener { reason ->
                    if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                        overviewCameraMoved = true
                    }
                }
                loadedMap.addOnMapClickListener { latLng ->
                    val spendingClick = currentSpendingClick
                    if (currentInteractive && spendingClick != null) {
                        val feature = loadedMap.queryRenderedFeatures(
                            loadedMap.projection.toScreenLocation(latLng), SPENDING_CLUSTER, "transaction-pin"
                        ).firstOrNull() ?: return@addOnMapClickListener false
                        val selected = if (feature.hasProperty("point_count")) {
                            readyStyle?.getSourceAs<GeoJsonSource>(PINS)?.getClusterLeaves(
                                feature, currentPointCount.toLong(), 0L
                            )?.features().orEmpty()
                        } else listOf(feature)
                        val ids = selected.mapNotNull { it.getStringProperty("spending_id")?.toLongOrNull() }.toSet()
                        if (ids.isEmpty()) return@addOnMapClickListener false
                        spendingClick(ids)
                        return@addOnMapClickListener true
                    }
                    val callback = currentOnMapClick
                    if (currentInteractive && callback != null) {
                        callback(latLng.latitude, latLng.longitude)
                        true
                    } else {
                        false
                    }
                }
                map = loadedMap
            }
            setOnTouchListener { view, event ->
                if (currentInteractive) {
                    view.parent?.requestDisallowInterceptTouchEvent(
                        event.actionMasked != MotionEvent.ACTION_UP && event.actionMasked != MotionEvent.ACTION_CANCEL
                    )
                }
                false
            }
        }
    }
    LaunchedEffect(map, interactive) {
        map?.uiSettings?.setAllGesturesEnabled(interactive)
        if (!interactive) wasAlreadyInteractive = false
    }
    LaunchedEffect(map, interactive, overviewBottomInsetPx) {
        val uiSettings = map?.uiSettings ?: return@LaunchedEffect
        val density = context.resources.displayMetrics.density
        val bottomMargin = computeMapAttributionBottomMarginPx(
            bottomOverlayInsetPx = if (interactive) overviewBottomInsetPx else 0,
            density = density,
        )
        val logoLeft = uiSettings.logoMarginLeft.coerceAtLeast((12f * density).toInt())
        val attrLeft = uiSettings.attributionMarginLeft.coerceAtLeast(logoLeft + (88f * density).toInt())
        uiSettings.logoGravity = Gravity.BOTTOM or Gravity.START
        uiSettings.attributionGravity = Gravity.BOTTOM or Gravity.START
        uiSettings.setLogoMargins(logoLeft, 0, logoLeft, bottomMargin)
        uiSettings.setAttributionMargins(attrLeft, 0, logoLeft, bottomMargin)
    }
    DisposableEffect(mapView, owner) {
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> { mapView.onStart(); started = true }
                Lifecycle.Event.ON_RESUME -> { mapView.onResume(); resumed = true }
                Lifecycle.Event.ON_PAUSE -> { mapView.onPause(); resumed = false }
                Lifecycle.Event.ON_STOP -> { mapView.onStop(); started = false }
                else -> Unit
            }
        }
        val memory = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            override fun onLowMemory() = mapView.onLowMemory()
        }
        fun shouldRefit() = if (spendingOverview) !overviewCameraMoved else !currentInteractive
        val layoutListener = android.view.View.OnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            val width = right - left
            val height = bottom - top
            val oldWidth = oldRight - oldLeft
            val oldHeight = oldBottom - oldTop
            if (width > 0 && height > 0 && (width != oldWidth || height != oldHeight) &&
                shouldRefit() && (spendingOverview || readyStyle != null) && currentCoordinates.isNotEmpty()
            ) {
                mapView.post {
                    if (shouldRefit() && (spendingOverview || readyStyle != null)) centerCameraOnCoordinates(animate = false)
                }
            }
        }
        mapView.addOnLayoutChangeListener(layoutListener)
        context.applicationContext.registerComponentCallbacks(memory)
        owner.lifecycle.addObserver(observer)
        onDispose {
            readyStyle = null
            map = null
            mapView.removeOnLayoutChangeListener(layoutListener)
            owner.lifecycle.removeObserver(observer)
            context.applicationContext.unregisterComponentCallbacks(memory)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }
    LaunchedEffect(map, styleUrl, chinese, labelColor, haloColor, retry, primaryColor, clusterTextColor) {
        val activeMap = map ?: return@LaunchedEffect
        loading = true; failed = false; readyStyle = null; wasAlreadyInteractive = false
        activeMap.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            applyStreetPalette(style, dark)
            style.layers.filterIsInstance<SymbolLayer>().forEach { layer ->
                // Preserve route shields/house numbers; only adapt name labels.
                val field = layer.textField.expression?.toString() ?: layer.textField.value?.toString().orEmpty()
                if (field.contains("name")) {
                    if (chinese) layer.setProperties(textField(coalesce(get("name:zh-Hant"), get("name:zh"),
                        get("name:nonlatin"), get("name"), get("name:latin"))))
                    layer.setProperties(textColor(labelColor), textHaloColor(haloColor), textHaloWidth(1f))
                }
            }
            val points = FeatureCollection.fromFeatures(emptyArray<Feature>())
            style.addSource(if (spendingOverview) {
                GeoJsonSource(PINS, points, GeoJsonOptions().withCluster(true).withClusterRadius(44))
            } else GeoJsonSource(PINS, points))
            style.addSource(GeoJsonSource(ROUTE, FeatureCollection.fromFeatures(emptyArray<Feature>())))
            style.addLayer(LineLayer("transaction-line", ROUTE).withProperties(
                lineColor("#2563EB"), lineWidth(3f), lineCap(Property.LINE_CAP_ROUND)))
            style.addLayer(CircleLayer("transaction-pin-halo", PINS).withProperties(
                circleColor(get("color")), circleRadius(11f), circleOpacity(0.25f), circleBlur(0.3f)))
            style.addLayer(CircleLayer("transaction-pin", PINS).withProperties(
                circleColor(get("color")), circleRadius(7f), circleStrokeColor("#FFFFFF"), circleStrokeWidth(2f)))
            if (spendingOverview) {
                val clusterFilter = has("point_count")
                style.getLayerAs<CircleLayer>("transaction-pin-halo")?.setFilter(not(clusterFilter))
                style.getLayerAs<CircleLayer>("transaction-pin")?.setFilter(not(clusterFilter))
                style.addLayer(CircleLayer(SPENDING_CLUSTER, PINS).withFilter(clusterFilter).withProperties(
                    circleColor(primaryColor), circleRadius(17f), circleStrokeColor(haloColor), circleStrokeWidth(2f)
                ))
                style.addLayer(SymbolLayer(SPENDING_COUNT, PINS).withFilter(clusterFilter).withProperties(
                    textField(toString(get("point_count"))), textFont(arrayOf("Noto Sans Regular")), textColor(clusterTextColor),
                    textSize(12f), textAllowOverlap(true), textIgnorePlacement(true)
                ))
            }
            readyStyle = style
        }
        delay(30_000)
        if (loading) { failed = true; loading = false }
    }
    LaunchedEffect(fitRequest) {
        if (spendingOverview) overviewCameraMoved = false
    }
    LaunchedEffect(map, coordinates, interactive, fitRequest, overviewBottomInsetPx) {
        if (spendingOverview && !overviewCameraMoved) {
            mapView.post { if (!overviewCameraMoved) centerCameraOnCoordinates(animate = false) }
        }
    }
    LaunchedEffect(readyStyle, coordinates, interactive, spendingPoints, primaryColor) {
        val style = readyStyle ?: return@LaunchedEffect
        if (coordinates.isEmpty()) { loading = false; failed = true; return@LaunchedEffect }
        val points = coordinates.map { Point.fromLngLat(it.longitude, it.latitude) }
        val pins = spendingPoints?.map { expense ->
            Feature.fromGeometry(Point.fromLngLat(expense.longitude, expense.latitude)).apply {
                addStringProperty("spending_id", expense.id.toString())
                addStringProperty("color", String.format(java.util.Locale.ROOT, "#%06X", primaryColor and 0xFFFFFF))
            }
        } ?: points.mapIndexed { index, point -> Feature.fromGeometry(point).apply {
            addStringProperty("color", if (points.size == 1) "#007AFE" else if (index == 0) "#10B981" else "#EF4444")
        } }
        style.getSourceAs<GeoJsonSource>(PINS)?.setGeoJson(FeatureCollection.fromFeatures(pins))
        style.getSourceAs<GeoJsonSource>(ROUTE)?.setGeoJson(FeatureCollection.fromFeatures(
            if (!spendingOverview && points.size > 1) listOf(Feature.fromGeometry(LineString.fromLngLats(points))) else emptyList()))
        mapView.post {
            if (!spendingOverview && readyStyle === style) {
                if (wasAlreadyInteractive && currentInteractive && currentOnMapClick != null) {
                    centerCameraOnCoordinates(animate = true)
                } else {
                    centerCameraOnCoordinates(animate = false)
                    wasAlreadyInteractive = currentInteractive && currentOnMapClick != null
                }
            }
        }
    }
    val containerShape = RoundedCornerShape(cornerRadius)
    val frameModifier = if (cornerRadius > 0.dp) {
        modifier.clip(containerShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), containerShape)
    } else {
        modifier
    }
    Box(frameModifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize().semantics { contentDescription = description })
        if (!interactive && onPreviewClick != null && !failed) {
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(onClick = onPreviewClick)
                    .testTag("OsmMiniMapPreviewTap")
            )
        }
        if (loading && !failed) ContainedLoadingIndicator(modifier = Modifier.align(Alignment.Center).size(36.dp))
        if (failed) Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text(stringResource(R.string.transaction_map_unavailable))
                com.example.vibefinance.ui.components.CompletePressTextButton(
                    onClick = { retry++ },
                    shapes = com.example.vibefinance.ui.components.AppButtonDefaults.shapes(),
                ) { Text(stringResource(R.string.transaction_map_retry)) }
            }
        }
        // Visible data attribution; native attribution control retains provider/license links.
        val attributionInsets = if (interactive && cornerRadius == 0.dp) {
            Modifier.windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
        } else {
            Modifier
        }
        Surface(
            Modifier.align(Alignment.TopEnd).then(attributionInsets).padding(8.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Text("© OpenStreetMap", Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
    }
}

/** Cartographic colors stay consistent across wallpaper palettes, like familiar street maps. */
private fun applyStreetPalette(style: Style, dark: Boolean) {
    fun color(light: String, night: String) = if (dark) night else light
    val land = color("#F8F9FA", "#202124")
    val water = color("#A8C7FA", "#17263C")
    val park = color("#CDE8C5", "#263C32")
    val road = color("#FFFFFF", "#3C4043")
    val roadEdge = color("#DADCE0", "#292D31")
    val highway = color("#FCE8B2", "#8A7E57")
    style.layers.forEach { layer ->
        when (layer) {
            is BackgroundLayer -> layer.setProperties(backgroundColor(land))
            is FillLayer -> when (layer.sourceLayer) {
                "water" -> layer.setProperties(fillColor(water))
                "park" -> layer.setProperties(fillColor(park))
                "landcover" -> if (layer.id.contains("wood")) layer.setProperties(fillColor(park))
                "landuse" -> layer.setProperties(fillColor(if (layer.id.contains("park")) park else color("#F1F3F4", "#24272B")))
                "building" -> layer.setProperties(fillColor(color("#E3E6E8", "#303438")), fillOutlineColor(roadEdge))
                "transportation" -> layer.setProperties(fillColor(land))
                "aeroway" -> layer.setProperties(fillColor(color("#E8EAED", "#303438")))
            }
            is LineLayer -> when (layer.sourceLayer) {
                "waterway" -> layer.setProperties(lineColor(water))
                "aeroway" -> layer.setProperties(lineColor(color("#DADCE0", "#4A4E52")))
                "transportation" -> {
                    val id = layer.id
                    val value = when {
                        id.contains("pier") -> land
                        id.contains("railway") -> if (id.contains("dashline")) road else color("#B8BDC4", "#666C75")
                        id.contains("casing") -> roadEdge
                        id.contains("motorway") -> highway
                        id.contains("path") -> color("#E5E7EB", "#454B52")
                        else -> road
                    }
                    layer.setProperties(lineColor(value))
                }
            }
        }
    }
}
