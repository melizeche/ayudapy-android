package org.ayudapy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.ImageButton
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
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetBehavior.BottomSheetCallback
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.floatingactionbutton.FloatingActionButton


class HelpRequestsActivity : AppCompatActivity(), OnMapReadyCallback, OnCameraIdleListener,
    OnMarkerClickListener, OnCameraMoveStartedListener {

    private val permission = Manifest.permission.ACCESS_FINE_LOCATION
    private lateinit var mainSheetBehavior: BottomSheetBehavior<View>
    private lateinit var menuFab: ExtendedFloatingActionButton
    private lateinit var infoFab: FloatingActionButton
    private lateinit var myPendingFab: FloatingActionButton
    private lateinit var helpButton: ImageButton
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

        menuFab = findViewById(R.id.menu_fab)
        infoFab = findViewById(R.id.info_fab)
        myPendingFab = findViewById(R.id.my_pending_fab)

        helpButton = findViewById(R.id.helpMeImageButton)

        mainSheetBehavior = BottomSheetBehavior.from(findViewById(R.id.menu_sheet))

        menuFab.setOnClickListener {
            mainSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        infoFab.setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ayudapy.org/")))
        }

        myPendingFab.setOnClickListener {
            MyHelpRequestsFragment.newInstance().show(supportFragmentManager, "request_fragment")
        }

        helpButton.setOnClickListener {
            Toast.makeText(this, "HelpRequest Form!", Toast.LENGTH_SHORT).show()
        }


        // callback for do something
        mainSheetBehavior.addBottomSheetCallback(object : BottomSheetCallback() {
            override fun onStateChanged(view: View, newState: Int) {
                when (newState) {
                    BottomSheetBehavior.STATE_HIDDEN -> {
                        menuFab.visibility = View.VISIBLE
                    }
                    BottomSheetBehavior.STATE_EXPANDED -> {
                        menuFab.visibility = View.GONE
                    }
                    BottomSheetBehavior.STATE_COLLAPSED -> {
                        menuFab.visibility = View.VISIBLE
                    }
                    BottomSheetBehavior.STATE_DRAGGING -> {
                    }
                    BottomSheetBehavior.STATE_SETTLING -> {
                    }
                    BottomSheetBehavior.STATE_HALF_EXPANDED -> {
                        TODO()
                    }
                }
            }

            override fun onSlide(view: View, v: Float) {
                menuFab.alpha = 1 - v //fade menuFab animation
            }
        })
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        map.setOnCameraIdleListener(this)
        map.setOnMarkerClickListener(this)
        map.setOnCameraMoveStartedListener(this)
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


    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String?>,
        results: IntArray
    ) {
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
        HelpRequestFragment.newInstance(pk).show(supportFragmentManager, "request_fragment")
        return true
    }


    //TODO onCameraMoveStarted it is not being called. Add here main button animations
    override fun onCameraMoveStarted(p0: Int) {
        Log.d("", "onCameraMoved")
        if (menuFab.visibility == View.GONE) {
            menuFab.visibility = View.VISIBLE
        }
    }
}
