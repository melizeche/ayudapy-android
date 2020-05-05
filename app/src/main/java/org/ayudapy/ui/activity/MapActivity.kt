package org.ayudapy.ui.activity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.ActivityCompat.checkSelfPermission
import androidx.lifecycle.Observer
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.GoogleMap.OnCameraMoveStartedListener
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.clustering.ClusterManager
import com.google.maps.android.clustering.view.DefaultClusterRenderer
import kotlinx.android.synthetic.main.activity_map.*
import kotlinx.android.synthetic.main.menu_buttons.*
import org.ayudapy.R
import org.ayudapy.api.ApiBuilder
import org.ayudapy.api.ApiCallback
import org.ayudapy.api.HelpRequests
import org.ayudapy.db.AppDatabase
import org.ayudapy.ui.fragment.HelpRequestFragment
import org.ayudapy.ui.fragment.SavedItemsFragment


class MapActivity : AppCompatActivity(), OnMapReadyCallback, OnCameraMoveStartedListener {

    private val permission = Manifest.permission.ACCESS_FINE_LOCATION

    private lateinit var request: LocationRequest
    private lateinit var callback: LocationCallback
    private lateinit var client: FusedLocationProviderClient

    private lateinit var map: GoogleMap
    private lateinit var clusterManager: ItemClusterManager

    private var api = ApiBuilder.build()
    private val dao = AppDatabase.get().appDao()

    private var helpRequests: HelpRequests? = null
    private var savedItemIds: List<Int> = emptyList()
    private var completedItemIds: List<Int> = emptyList()
    private var cachedItemIds: MutableList<Int> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        menu_fab.setOnClickListener {
            menu_layout.visibility = View.VISIBLE
            menu_fab.animate().scaleX(0f).scaleY(0f)
            menu_layout.animate().scaleX(1f).scaleY(1f)
        }

        info_button.setOnClickListener {
            startActivity(Intent(this, InfoActivity::class.java))
        }

        favs_button.setOnClickListener {
            SavedItemsFragment.newInstance().show(supportFragmentManager, "request_fragment")
        }

        help_text.setOnClickListener {
            val intent = Intent(this, WebViewActivity::class.java).apply {
                putExtra("pageUrl", "https://ayudapy.org/recibir")
            }
            startActivity(intent)
        }

        val fragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        fragment.getMapAsync(this)

        dao.getSavedItems().observe(this, Observer { items ->
            savedItemIds = items.map { it.id }
            showMarkers()
        })

        dao.getCompletedItems().observe(this, Observer { items ->
            completedItemIds = items.map { it.id }
            showMarkers()
        })
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        map.setPadding(0, 120, 0, 0)
        clusterManager = ItemClusterManager(this, map)
        clusterManager.renderer = ItemRenderer(this, map, clusterManager)
        clusterManager.setOnClusterItemClickListener(ItemClickListener())
        map.setOnCameraIdleListener(clusterManager)
        map.setOnMarkerClickListener(clusterManager)
        setupLocationRequest()
        setUpLocationButton()
    }

    private fun setupLocationRequest() {
        request = LocationRequest()
        client = LocationServices.getFusedLocationProviderClient(this)
        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                super.onLocationResult(result)
                client.removeLocationUpdates(this)
                onLocationResult(result.lastLocation)
            }
        }
    }

    private fun onLocationResult(location: Location) {
        val latLng = LatLng(location.latitude, location.longitude)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
        map.setOnCameraMoveStartedListener(this)
    }

    private fun setUpLocationButton() {
        if (PackageManager.PERMISSION_GRANTED == checkSelfPermission(this, permission)) {
            map.isMyLocationEnabled = true
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } else {
            map.isMyLocationEnabled = false
            ActivityCompat.requestPermissions(this, arrayOf(permission), 0)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String?>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 0) {
            if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) {
                setUpLocationButton()
            }
        }
    }

    private fun getHelpRequests() {
        val ne = map.projection.visibleRegion.latLngBounds.northeast
        val sw = map.projection.visibleRegion.latLngBounds.southwest
        val box = "${ne.longitude},${ne.latitude},${sw.longitude},${sw.latitude}"
        api.getHelpRequests(box).enqueue(ApiCallback<HelpRequests>(this) {
            helpRequests = it
            showMarkers()
        })
    }

    private fun showMarkers() {
        if (helpRequests == null) {
            return
        }
        for (feature in helpRequests?.features!!) {
            val id = feature.properties.pk
            if (cachedItemIds.contains(id)) {
                continue
            }
            cachedItemIds.add(id)
            val name = feature.properties.name.split(" ")[0]
            val title = getString(R.string.marder_title, name)
            val coordinates = feature.geometry.coordinates
            val position = LatLng(coordinates[1], coordinates[0])
            val item = Item(id, position, title)
            clusterManager.addItem(item)
        }
        clusterManager.update()
    }

    private fun getDrawableId(id: Int): Int {
        return when {
            completedItemIds.contains(id) -> R.drawable.pin_checked
            savedItemIds.contains(id) -> R.drawable.pin_fav
            else -> R.drawable.pin
        }
    }

    override fun onCameraMoveStarted(p0: Int) {
        menu_layout.animate().scaleX(0f).scaleY(0f)
        menu_fab.animate().scaleX(1f).scaleY(1f)
        menu_layout.visibility = View.GONE
    }

    private inner class ItemClusterManager(context: Context, map: GoogleMap) : ClusterManager<Item>(context, map) {

        override fun onCameraIdle() {
            getHelpRequests()
        }

        fun update() {
            super.onCameraIdle()
        }
    }

    private inner class ItemClickListener : ClusterManager.OnClusterItemClickListener<Item> {

        override fun onClusterItemClick(item: Item): Boolean {
            HelpRequestFragment.newInstance(item.id).show(supportFragmentManager, "")
            return true
        }
    }

    private inner class ItemRenderer(context: Context, map: GoogleMap, manager: ItemClusterManager) :
        DefaultClusterRenderer<Item>(context, map, manager) {

        override fun onBeforeClusterItemRendered(item: Item, options: MarkerOptions) {
            val resId = getDrawableId(item.id)
            val bitmap = BitmapDescriptorFactory.fromResource(resId)
            options.icon(bitmap)
        }
    }

    private inner class Item(val id: Int, private val position: LatLng, private val title: String) : ClusterItem {

        override fun getPosition(): LatLng {
            return position
        }

        override fun getTitle(): String? {
            return title
        }

        override fun getSnippet(): String? {
            return null
        }
    }
}
