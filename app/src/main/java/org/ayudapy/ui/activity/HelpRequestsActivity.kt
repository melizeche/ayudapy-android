package org.ayudapy.ui.activity

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Point
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.ContextCompat.checkSelfPermission
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.snackbar.Snackbar
import org.ayudapy.R
import org.ayudapy.api.DonationCenters
import org.ayudapy.api.HelpRequests
import org.ayudapy.databinding.ActivityMapBinding
import org.ayudapy.ui.InAppUpdater
import org.ayudapy.ui.fragment.DonationCenterFragment
import org.ayudapy.ui.fragment.HelpRequestFragment
import org.ayudapy.ui.fragment.SavedItemsFragment
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import kotlin.math.min

class HelpRequestsActivity : AppCompatActivity() {

    companion object {
        private val ASUNCION = GeoPoint(-25.2637, -57.5759)
        private const val DEFAULT_ZOOM = 11.0
        private const val USER_LOCATION_ZOOM = 13.0
        private const val MAX_CLUSTER_ZOOM = 17.5
        private const val PREFS = "map_settings"
        private const val KEY_MAX_AGE_DAYS = "max_age_days"
        private const val DEFAULT_MAX_AGE_DAYS = 180

        private val AGE_FILTER_OPTIONS = listOf(
            7 to R.string.age_filter_week,
            30 to R.string.age_filter_month,
            90 to R.string.age_filter_3_months,
            180 to R.string.age_filter_6_months
        )
    }

    private val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    private lateinit var binding: ActivityMapBinding
    private lateinit var request: LocationRequest
    private lateinit var callback: LocationCallback
    private lateinit var client: FusedLocationProviderClient

    private val markerOverlay = FolderOverlay()
    private val donationCenterOverlay = FolderOverlay()
    private var myLocationOverlay: MyLocationNewOverlay? = null
    private val clusterDrawableCache = mutableMapOf<String, Drawable>()

    private val viewModel: HelpRequestsViewModel by viewModels()
    private var helpRequests: HelpRequests? = null
    private var donationCenters: DonationCenters? = null
    private var savedItemIds: List<Int> = emptyList()
    private var completedItemIds: List<Int> = emptyList()
    private var menuVisible = true
    private var centerOnNextLocation = false
    private var maxAgeDays = DEFAULT_MAX_AGE_DAYS
    private var helpRequestsToken = 0
    private var updateSnackbar: Snackbar? = null

    private val inAppUpdater = InAppUpdater(this) { showUpdateDownloaded() }

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            val granted = grants.values.any { it } || hasLocationPermission()
            if (granted) {
                setUpLocationButton()
                if (centerOnNextLocation) {
                    centerOnNextLocation = false
                    centerOnUserLocation()
                }
            } else if (centerOnNextLocation) {
                centerOnNextLocation = false
                if (!canRequestLocationPermissionRationale()) {
                    showLocationSettingsDialog()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarInsets()
        setUpMenuButtons()
        setUpAgeFilter()
        setUpMap()
        setUpObservers()
        setupLocationRequest()
        setUpLocationButton()
    }

    override fun onResume() {
        super.onResume()
        binding.map.onResume()
        myLocationOverlay?.enableMyLocation()
    }

    override fun onPause() {
        myLocationOverlay?.disableMyLocation()
        binding.map.onPause()
        super.onPause()
    }

    private fun applySystemBarInsets() {
        val density = resources.displayMetrics.density
        val baseHeaderHeight = (60 * density).toInt()
        val baseLogoTop = (4 * density).toInt()
        val baseLocationFabTop = (64 * density).toInt()
        val baseBottomMargin = (24 * density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())

            binding.headerGradient.updateLayoutParams<ViewGroup.LayoutParams> {
                height = baseHeaderHeight + bars.top
            }
            binding.logoImage.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = baseLogoTop + bars.top
            }
            binding.loadingIndicator.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = bars.top
            }
            binding.myLocationFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = baseLocationFabTop + bars.top
            }
            binding.ageFilterChip.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = baseLocationFabTop + bars.top
            }
            binding.menuFab.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = baseBottomMargin + bars.bottom
            }
            binding.menuLayout.root.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = baseBottomMargin + bars.bottom
            }
            windowInsets
        }
    }

    private fun setUpMenuButtons() {
        binding.menuFab.setOnClickListener { showMenuButtons() }
        binding.myLocationFab.setOnClickListener { centerOnUserLocation() }
        binding.menuLayout.infoButton.setOnClickListener { InfoActivity.start(this) }
        binding.menuLayout.helpText.setOnClickListener { WebActivity.start(this, "https://ayudapy.org/recibir") }
        binding.menuLayout.favsButton.setOnClickListener { SavedItemsFragment.show(supportFragmentManager) }
    }

    private fun setUpAgeFilter() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        maxAgeDays = prefs.getInt(KEY_MAX_AGE_DAYS, DEFAULT_MAX_AGE_DAYS)
            .takeIf { days -> AGE_FILTER_OPTIONS.any { it.first == days } } ?: DEFAULT_MAX_AGE_DAYS
        updateAgeFilterChip()

        val showMenu = View.OnClickListener { anchor ->
            val popup = PopupMenu(this, anchor)
            AGE_FILTER_OPTIONS.forEachIndexed { index, (days, label) ->
                popup.menu.add(0, days, index, label).isChecked = days == maxAgeDays
            }
            popup.menu.setGroupCheckable(0, true, true)
            popup.setOnMenuItemClickListener { item ->
                if (item.itemId != maxAgeDays) {
                    maxAgeDays = item.itemId
                    prefs.edit { putInt(KEY_MAX_AGE_DAYS, maxAgeDays) }
                    updateAgeFilterChip()
                    getHelpRequests()
                }
                true
            }
            popup.show()
        }
        binding.ageFilterChip.setOnClickListener(showMenu)
        binding.ageFilterChip.setOnCloseIconClickListener(showMenu)
    }

    private fun updateAgeFilterChip() {
        val label = AGE_FILTER_OPTIONS.first { it.first == maxAgeDays }.second
        binding.ageFilterChip.setText(label)
    }

    private fun showUpdateDownloaded() {
        if (updateSnackbar?.isShown == true) return
        updateSnackbar = Snackbar.make(binding.root, R.string.update_downloaded, Snackbar.LENGTH_INDEFINITE)
            .setAction(R.string.update_restart) { inAppUpdater.completeUpdate() }
            .setAnchorView(if (menuVisible) binding.menuLayout.root else binding.menuFab)
            .also { it.show() }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setUpMap() {
        val map = binding.map
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        map.isTilesScaledToDpi = true
        map.minZoomLevel = 4.0
        map.maxZoomLevel = 20.0
        map.controller.setZoom(DEFAULT_ZOOM)
        map.controller.setCenter(ASUNCION)
        map.overlays.add(markerOverlay)
        map.overlays.add(donationCenterOverlay)

        map.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_MOVE && menuVisible) {
                hideMenuButtons()
            }
            false
        }

        map.addMapListener(
            DelayedMapListener(
                object : MapListener {
                    override fun onScroll(event: ScrollEvent?): Boolean {
                        getHelpRequests()
                        return false
                    }

                    override fun onZoom(event: ZoomEvent?): Boolean {
                        getHelpRequests()
                        return false
                    }
                },
                350L
            )
        )

        map.post { getHelpRequests() }
    }

    private fun setUpObservers() {
        viewModel.isLoading.observe(this) { isLoading ->
            binding.loadingIndicator.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        viewModel.getSavedItems().observe(this) { items ->
            savedItemIds = items.map { it.id }
            showMarkers()
        }
        viewModel.getCompletedItems().observe(this) { items ->
            completedItemIds = items.map { it.id }
            showMarkers()
        }
    }

    private fun showMenuButtons() {
        menuVisible = true
        binding.menuLayout.root.visibility = View.VISIBLE
        binding.menuFab.animate().scaleX(0f).scaleY(0f)
        binding.menuLayout.root.animate().scaleX(1f).scaleY(1f)
    }

    private fun hideMenuButtons() {
        menuVisible = false
        binding.menuLayout.root.animate().scaleX(0f).scaleY(0f)
        binding.menuFab.animate().scaleX(1f).scaleY(1f)
        binding.menuLayout.root.visibility = View.GONE
    }

    private fun setupLocationRequest() {
        request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000L).build()
        client = LocationServices.getFusedLocationProviderClient(this)
        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                super.onLocationResult(result)
                client.removeLocationUpdates(this)
                result.lastLocation?.let { onLocationResult(it) }
            }
        }
    }

    private fun onLocationResult(location: Location) {
        if (location.latitude in -27.7..-19.2 && location.longitude in -62.7..-54.2) {
            val point = GeoPoint(location.latitude, location.longitude)
            binding.map.controller.setZoom(USER_LOCATION_ZOOM)
            binding.map.controller.setCenter(point)
            getHelpRequests()
        }
    }

    private fun hasLocationPermission(): Boolean {
        return checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun canRequestLocationPermissionRationale(): Boolean {
        return ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION) ||
            ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    private fun showLocationSettingsDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.my_location)
            .setMessage(R.string.location_permission_settings_message)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                )
                startActivity(intent)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    @SuppressLint("MissingPermission")
    private fun setUpLocationButton() {
        if (hasLocationPermission()) {
            if (myLocationOverlay == null) {
                val overlay = MyLocationNewOverlay(GpsMyLocationProvider(this), binding.map)
                overlay.enableMyLocation()
                myLocationOverlay = overlay
                binding.map.overlays.add(overlay)
            }
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } else {
            locationPermissionLauncher.launch(locationPermissions)
        }
    }

    @SuppressLint("MissingPermission")
    private fun centerOnUserLocation() {
        if (!hasLocationPermission()) {
            centerOnNextLocation = true
            locationPermissionLauncher.launch(locationPermissions)
            return
        }
        val overlayLocation = myLocationOverlay?.myLocation
        if (overlayLocation != null) {
            binding.map.controller.animateTo(overlayLocation, USER_LOCATION_ZOOM, 400L)
            return
        }
        client.lastLocation
            .addOnSuccessListener { last ->
                if (last != null) {
                    binding.map.controller.animateTo(GeoPoint(last.latitude, last.longitude), USER_LOCATION_ZOOM, 400L)
                } else {
                    fetchCurrentLocation()
                }
            }
            .addOnFailureListener { fetchCurrentLocation() }
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentLocation() {
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    val point = GeoPoint(location.latitude, location.longitude)
                    binding.map.controller.animateTo(point, USER_LOCATION_ZOOM, 400L)
                } else {
                    Toast.makeText(this, R.string.location_unavailable, Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, R.string.location_unavailable, Toast.LENGTH_SHORT).show()
            }
    }

    private fun getHelpRequests() {
        val box = binding.map.boundingBox
        if (box.latNorth == box.latSouth || box.lonEast == box.lonWest) return
        val bboxParam = "${box.lonEast},${box.latNorth},${box.lonWest},${box.latSouth}"
        // ignore responses from requests that were superseded by a newer one
        val token = ++helpRequestsToken
        val liveData = viewModel.getHelpRequests(bboxParam, maxAgeDays)
        liveData.observe(this) {
            liveData.removeObservers(this)
            if (token != helpRequestsToken) return@observe
            helpRequests = it
            showMarkers()
        }
        val centersLiveData = viewModel.getDonationCenters(bboxParam)
        centersLiveData.observe(this) {
            centersLiveData.removeObservers(this)
            donationCenters = it
            showDonationCenters()
        }
    }

    private fun showDonationCenters() {
        val features = donationCenters?.features ?: return
        val map = binding.map
        donationCenterOverlay.items.clear()
        val donationPin = ContextCompat.getDrawable(this, R.drawable.pin_donation_center)
        for (feature in features) {
            if (!feature.properties.active) continue
            val coordinates = feature.geometry.coordinates
            if (coordinates.size < 2) continue
            val marker = Marker(map).apply {
                position = GeoPoint(coordinates[1], coordinates[0])
                title = feature.properties.name
                icon = donationPin
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setInfoWindow(null)
                setOnMarkerClickListener { _, _ ->
                    DonationCenterFragment.show(supportFragmentManager, feature)
                    true
                }
            }
            donationCenterOverlay.add(marker)
        }
        map.invalidate()
    }

    private fun showMarkers() {
        val features = helpRequests?.features ?: return
        val map = binding.map
        val projection = map.projection
        val width = map.width
        val height = map.height
        if (width == 0 || height == 0) return

        val clusterEnabled = map.zoomLevelDouble < MAX_CLUSTER_ZOOM
        val cellSizePx = (52 * resources.displayMetrics.density).toInt().coerceAtLeast(1)
        val screenPoint = Point()
        val buckets = LinkedHashMap<Long, MutableList<PinItem>>()

        for (feature in features) {
            val coordinates = feature.geometry.coordinates
            if (coordinates.size < 2) continue
            val position = GeoPoint(coordinates[1], coordinates[0])
            projection.toPixels(position, screenPoint)
            if (screenPoint.x < -cellSizePx || screenPoint.x > width + cellSizePx ||
                screenPoint.y < -cellSizePx || screenPoint.y > height + cellSizePx
            ) {
                continue
            }

            val id = feature.properties.pk
            val name = feature.properties.name.split(" ")[0]
            val title = getString(R.string.marder_title, name)
            val item = PinItem(id, position, title)

            val key = if (clusterEnabled) {
                val cellX = Math.floorDiv(screenPoint.x, cellSizePx).toLong()
                val cellY = Math.floorDiv(screenPoint.y, cellSizePx).toLong()
                (cellX shl 32) or (cellY and 0xffffffffL)
            } else {
                id.toLong()
            }
            buckets.getOrPut(key) { mutableListOf() }.add(item)
        }

        markerOverlay.items.clear()
        val defaultPin = ContextCompat.getDrawable(this, R.drawable.pin)
        val favPin = ContextCompat.getDrawable(this, R.drawable.pin_fav)
        val checkedPin = ContextCompat.getDrawable(this, R.drawable.pin_checked)

        for (group in buckets.values) {
            if (group.size == 1) {
                val item = group[0]
                val marker = Marker(map).apply {
                    position = item.position
                    title = item.title
                    icon = when {
                        completedItemIds.contains(item.id) -> checkedPin
                        savedItemIds.contains(item.id) -> favPin
                        else -> defaultPin
                    }
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ ->
                        HelpRequestFragment.show(supportFragmentManager, item.id)
                        true
                    }
                }
                markerOverlay.add(marker)
            } else {
                val avgLat = group.map { it.position.latitude }.average()
                val avgLon = group.map { it.position.longitude }.average()
                val center = GeoPoint(avgLat, avgLon)
                val marker = Marker(map).apply {
                    position = center
                    icon = getClusterDrawable(group.size)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    setInfoWindow(null)
                    setOnMarkerClickListener { _, _ ->
                        val nextZoom = min(map.zoomLevelDouble + 2.0, 18.0)
                        map.controller.animateTo(center, nextZoom, 300L)
                        true
                    }
                }
                markerOverlay.add(marker)
            }
        }

        map.invalidate()
    }

    private fun getClusterDrawable(count: Int): Drawable {
        val label = if (count > 99) "99+" else count.toString()
        return clusterDrawableCache.getOrPut(label) {
            val density = resources.displayMetrics.density
            val sizePx = (40 * density).toInt()
            val bitmap = createBitmap(sizePx, sizePx)
            val canvas = Canvas(bitmap)
            val cx = sizePx / 2f
            val cy = sizePx / 2f
            val radius = (sizePx / 2f) - (2f * density)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ContextCompat.getColor(this@HelpRequestsActivity, R.color.pink)
                style = Paint.Style.FILL
            }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 2.5f * density
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 13f * density
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }

            canvas.drawCircle(cx, cy, radius, fillPaint)
            canvas.drawCircle(cx, cy, radius, strokePaint)
            val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(label, cx, textY, textPaint)
            bitmap.toDrawable(resources)
        }
    }

    private data class PinItem(
        val id: Int,
        val position: GeoPoint,
        val title: String
    )
}
