package org.ayudapy.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.ActivityCompat.checkSelfPermission
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.GoogleMap.*
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.android.synthetic.main.activity_requests.*
import kotlinx.android.synthetic.main.menu_buttons.*
import org.ayudapy.R
import org.ayudapy.api.ApiBuilder
import org.ayudapy.api.ApiCallback
import org.ayudapy.api.HelpRequests


class HelpRequestsActivity : AppCompatActivity(), OnMapReadyCallback, OnCameraIdleListener, OnCameraMoveStartedListener,
    OnMarkerClickListener {

    private val permission = Manifest.permission.ACCESS_FINE_LOCATION

    private lateinit var request: LocationRequest
    private lateinit var callback: LocationCallback
    private lateinit var client: FusedLocationProviderClient
    private lateinit var map: GoogleMap
    private var api = ApiBuilder.build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_requests)

        menu_fab.setOnClickListener {
            menu_fab.animate().scaleX(0f).scaleY(0f)
            menu_layout.animate().scaleX(1f).scaleY(1f)
        }

        info_button.setOnClickListener {
            startActivity(Intent(this, InfoActivity::class.java))
        }

        favs_button.setOnClickListener {
            MyHelpRequestsFragment.newInstance().show(supportFragmentManager, "request_fragment")
        }

        help_text.setOnClickListener {
            val intent = Intent(this, WebShowActivity::class.java).apply {
            putExtra("pageUrl", "https://ayudapy.org/recibir")
        }
        startActivity(intent)
        }

        val fragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        fragment.getMapAsync(this)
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
        api.getHelpRequests(box).enqueue(ApiCallback<HelpRequests>("HelpRequestsActivity") { requests ->
            for (feature in requests.features) {
                val title = feature.properties.name
                val position = feature.geometry.coordinates
                val location = LatLng(position[1], position[0])
                val marker = map.addMarker(MarkerOptions().position(location).title(title))
                marker.tag = feature.properties.pk
            }
        })
    }

    override fun onCameraMoveStarted(p0: Int) {
        menu_layout.animate().scaleX(0f).scaleY(0f)
        menu_fab.animate().scaleX(1f).scaleY(1f)
    }

    override fun onMarkerClick(marker: Marker?): Boolean {
        val pk = marker?.tag as Int
        HelpRequestFragment.newInstance(pk).show(supportFragmentManager, "request_fragment")
        return true
    }
}
