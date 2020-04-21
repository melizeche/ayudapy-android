package org.ayudapy

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.ActivityCompat.checkSelfPermission
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.GoogleMap.OnCameraIdleListener
import com.google.android.gms.maps.GoogleMap.OnMarkerClickListener
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions

class HelpRequestsActivity : AppCompatActivity(), OnMapReadyCallback, OnCameraIdleListener,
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
        val fragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        fragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        map.setOnCameraIdleListener(this)
        map.setOnMarkerClickListener(this)
        setupLocationRequest()
        setUpLocationButton()
    }

    private fun setupLocationRequest() {
        request = LocationRequest()
        client = LocationServices.getFusedLocationProviderClient(this)
        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                super.onLocationResult(result)
                val location = result.lastLocation
                val latLng = LatLng(location.latitude, location.longitude)
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
                client.removeLocationUpdates(this)
            }
        }
    }

    private fun setUpLocationButton() {
        if (PackageManager.PERMISSION_GRANTED == checkSelfPermission(this, permission)) {
            map.isMyLocationEnabled = true
            map.uiSettings.isMyLocationButtonEnabled = true
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } else {
            map.isMyLocationEnabled = false
            map.uiSettings.isMyLocationButtonEnabled = false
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

    override fun onMarkerClick(marker: Marker?): Boolean {
        val pk = marker?.tag as Int

        HelpRequestFragment.newInstance(pk,marker.position).show(supportFragmentManager, "request_fragment")
        return true
    }
}
