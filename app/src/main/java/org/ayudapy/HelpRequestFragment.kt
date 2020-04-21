package org.ayudapy

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import android.widget.Button
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import com.google.android.gms.maps.model.LatLng
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.ayudapy.databinding.FragmentRequestBinding


class HelpRequestFragment : BottomSheetDialogFragment() {

    companion object {
        fun newInstance(pk: Int, position: LatLng): HelpRequestFragment {
            val fragment = HelpRequestFragment()
            val arguments = Bundle()
            arguments.putInt("pk", pk)
            arguments.putDouble("lat",position.latitude)
            arguments.putDouble("lon",position.longitude)
            fragment.arguments = arguments
            return fragment
        }
    }

    private var pk: Int = 0
    private var lat:Double = 0.0
    private var lon:Double = 0.0
    private var number:String =""
    private val api = ApiBuilder.build()
    private lateinit var binding: FragmentRequestBinding
    private val permission = Manifest.permission.CALL_PHONE

    private val model: HelpItemViewModel by viewModels()
    private var helpItem: HelpItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pk = arguments?.getInt("pk")!!
        lat = arguments?.getDouble("lat")!!
        lon = arguments?.getDouble("lon")!!
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_request, container, false)
        binding.requestGroup.visibility = View.INVISIBLE
        binding.progressBar.visibility = View.VISIBLE
        binding.phoneButton.setOnClickListener { v->
            val b = v as Button
            this.number = b.text.toString()
            checkCall()
        }
        binding.addressButton.setOnClickListener { getDirections() }
        binding.favoritesButton.setOnClickListener {
            if (helpItem == null) {
                model.addToFavorites(binding.request!!)
            } else {
                model.removeFromFavorites(helpItem!!)
            }
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        api.getHelpRequest(pk).enqueue(ApiCallback<HelpRequest>("HelpRequestFragment") {
            binding.requestGroup.visibility = View.VISIBLE
            binding.progressBar.visibility = View.INVISIBLE
            binding.request = it
        })
        model.getHelpItem(pk).observe(viewLifecycleOwner, Observer {
            helpItem = it
            val id = if (it != null) R.drawable.ic_fav_remove else R.drawable.ic_fav_add
            val drawable = ContextCompat.getDrawable(requireContext(), id)
            binding.favoritesButton.setCompoundDrawablesWithIntrinsicBounds(null, drawable, null, null)
        })
    }
    private fun getDirections(){
        val intent = Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon"))
        intent.component = ComponentName("com.google.android.apps.maps","com.google.android.maps.MapsActivity")
        startActivity(intent)
    }
    private fun checkCall(){
        if (PackageManager.PERMISSION_GRANTED == context?.let { ContextCompat.checkSelfPermission(it,permission) }) {
            callPhone()
        } else {
            requestPermissions(arrayOf(permission), 0)
            }
    }

    override fun onRequestPermissionsResult(requestCode: Int,permissions: Array<String>, grantResults: IntArray) {
        if (requestCode == 0) {
            if ((grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                callPhone()
            }
            return
        }
    }

    private fun callPhone(){
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel: $number"))
        startActivity(intent)
    }
}
