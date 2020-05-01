package org.ayudapy.ui.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.ActivityCompat.checkSelfPermission
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.GoogleMap.*
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.android.synthetic.main.activity_map.*
import kotlinx.android.synthetic.main.menu_buttons.*
import kotlinx.coroutines.launch
import org.ayudapy.R
import org.ayudapy.api.ApiBuilder
import org.ayudapy.api.HelpRequests
import org.ayudapy.db.AppDatabase
import org.ayudapy.ui.fragment.HelpRequestFragment
import org.ayudapy.ui.fragment.SavedItemsFragment
import retrofit2.HttpException


class MapActivity : AppCompatActivity(), OnMapReadyCallback, OnCameraIdleListener, OnCameraMoveStartedListener,
    OnMarkerClickListener {

    private val permission = Manifest.permission.ACCESS_FINE_LOCATION

    private lateinit var request: LocationRequest
    private lateinit var callback: LocationCallback
    private lateinit var client: FusedLocationProviderClient
    private lateinit var map: GoogleMap

    private var api = ApiBuilder.build()
    private val dao = AppDatabase.get().appDao()

    private var helpRequests: HelpRequests? = null
    private var savedItemIds: List<Int> = emptyList()
    private var completedItemIds: List<Int> = emptyList()

    // I don't want to redraw the same markers again and again on top of each other, I don't know if the Google Maps
    // SDK somehow optimizes the process. That's why I keep a list of all the markers that where drawn in the last api
    // request, when I do a new api request I draw all the markers to reflect the possible changes (added to favorites,
    // removed from favorites or marked as completed) and finally I remove the markers that where added in the previous
    // api request, that where cached in this list.
    private var cached: MutableList<Marker> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        menu_fab.setOnClickListener {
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
        map.setOnCameraIdleListener(this)
        map.setOnMarkerClickListener(this)
        map.setPadding(0, 120, 0, 0)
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

    override fun onCameraIdle() {
        val ne = map.projection.visibleRegion.latLngBounds.northeast
        val sw = map.projection.visibleRegion.latLngBounds.southwest
        val box = "${ne.longitude},${ne.latitude},${sw.longitude},${sw.latitude}"
        lifecycleScope.launch {
            val response = api.getHelpRequests(box)
            try {
                if (response.isSuccessful) {
                    helpRequests = response.body()
                    showMarkers()
                } else {
                    Toast.makeText(applicationContext ,"Error: ${response.code()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: HttpException) {
                Toast.makeText(applicationContext ,"Exception ${e.message}", Toast.LENGTH_LONG).show()
            } catch (e: Throwable) {
                Toast.makeText(applicationContext ,"Ooops: Something else went wrong", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showMarkers() {
        if (helpRequests == null) {
            return
        }
        val cache = mutableListOf<Marker>()
        for (feature in helpRequests?.features!!) {
            val id = feature.properties.pk
            val name = feature.properties.name.split(" ")[0]
            val title = getString(R.string.marder_title, name)
            val position = feature.geometry.coordinates
            val location = LatLng(position[1], position[0])
            val resId = getDrawableId(id)
            val bitmap = BitmapDescriptorFactory.fromResource(resId)
            val marker = map.addMarker(MarkerOptions().position(location).title(title).icon(bitmap))
            marker.tag = id
            cache.add(marker)
        }
        cached.forEach { marker -> marker.remove() }
        cached.addAll(cache)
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
    }

    override fun onMarkerClick(marker: Marker?): Boolean {
        marker?.showInfoWindow()
        val id = marker?.tag as Int
        HelpRequestFragment.newInstance(id).show(supportFragmentManager, "")
        return true
    }
}
