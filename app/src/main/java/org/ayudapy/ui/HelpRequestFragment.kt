package org.ayudapy.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.ContextCompat.checkSelfPermission
import androidx.core.graphics.drawable.DrawableCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.launch
import org.ayudapy.R
import org.ayudapy.api.ApiBuilder
import org.ayudapy.api.HelpRequest
import org.ayudapy.databinding.FragmentRequestBinding
import org.ayudapy.db.AppDatabase
import org.ayudapy.db.CompletedItem
import org.ayudapy.db.HelpItem
import java.text.SimpleDateFormat
import java.util.*

class HelpRequestFragment : BottomSheetDialogFragment() {

    companion object {
        fun newInstance(helpItemId: Int): HelpRequestFragment {
            val fragment = HelpRequestFragment()
            val arguments = Bundle()
            arguments.putInt("helpItemId", helpItemId)
            fragment.arguments = arguments
            return fragment
        }
    }

    private val permission = Manifest.permission.CALL_PHONE

    private lateinit var binding: FragmentRequestBinding

    private val api = ApiBuilder.build()
    private val dao = AppDatabase.get().helpItemDao()

    private var helpItemId: Int = 0
    private var helpItem: HelpItem? = null
    private var completedItem: CompletedItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        helpItemId = arguments?.getInt("helpItemId")!!
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_request, container, false)
        binding.helpRequestGroup.visibility = View.INVISIBLE
        binding.progressBar.visibility = View.VISIBLE
        binding.phoneButton.setOnClickListener { checkCallPermission() }
        binding.addressButton.setOnClickListener { getDirections() }
        binding.shareButton.setOnClickListener { shareIntent() }
        binding.favoritesButton.setOnClickListener { addOrRemoveFavorite() }
        binding.completedButton.setOnClickListener { addOrRemoveCompleted() }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        lifecycleScope.launch {
            val request = api.getHelpRequest(helpItemId)
            updateUi(request)
        }
        dao.getHelpItem(helpItemId).observe(viewLifecycleOwner, Observer { item ->
            helpItem = item
            updateUi(item)
        })
        dao.getCompletedItem(helpItemId).observe(viewLifecycleOwner, Observer { item ->
            completedItem = item
            updateUi(item)
        })
    }

    private fun updateUi(request: HelpRequest) {
        formatDate(request)
        binding.helpRequest = request
        binding.helpRequestGroup.visibility = View.VISIBLE
        binding.progressBar.visibility = View.INVISIBLE
        var delimiter = " "
        val parts = binding.helpRequest!!.name.split(delimiter)
        binding.shareText.text  = getString(R.string.share_text,parts[0])
    }

    private fun updateUi(item: HelpItem?) {
        val id = if (item != null) R.drawable.ic_fav_remove else R.drawable.ic_fav_add
        val drawable = ContextCompat.getDrawable(requireContext(), id)
        binding.favoritesButton.setCompoundDrawablesWithIntrinsicBounds(null, drawable, null, null)
        binding.favoritesButton.setText(if (item != null) R.string.fav_remove else R.string.fav_add)
    }

    private fun updateUi(item: CompletedItem?) {
        val id = if (item != null) R.color.green else R.color.light_gray
        val color = ContextCompat.getColor(requireContext(), id)
        val drawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_check)!!
        DrawableCompat.setTint(DrawableCompat.wrap(drawable), color)
        binding.completedButton.setCompoundDrawablesWithIntrinsicBounds(null, drawable, null, null)
        binding.completedButton.setText(if (item != null) R.string.remove_completed else R.string.mark_completed)
    }

    private fun formatDate(helpRequest: HelpRequest) {
        val formatAdded = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX", Locale("es", "ES"))
        val formatOutput = SimpleDateFormat(getString(R.string.added_date_format), Locale("es", "ES"))
        val timestamp = formatAdded.parse(helpRequest.added)?.time
        helpRequest.addedFormatted = formatOutput.format(timestamp)
    }

    private fun getDirections() {
        val lat = binding.helpRequest!!.location.coordinates[1]
        val lon = binding.helpRequest!!.location.coordinates[0]
        val url = "https://www.google.com/maps/dir/?api=1&destination=$lat,$lon"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        startActivity(intent)
    }

    private fun checkCallPermission() {
        if (PackageManager.PERMISSION_GRANTED == checkSelfPermission(requireContext(), permission)) {
            callPhone()
        } else {
            requestPermissions(arrayOf(permission), 0)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        if (requestCode == 0) {
            if ((grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                callPhone()
            }
            return
        }
    }

    private fun callPhone() {
        val number = binding.helpRequest!!.phone
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel: $number"))
        startActivity(intent)
    }

    private fun shareIntent(){
        var delimiter = " "
        val parts = binding.helpRequest!!.name.split(delimiter)
        val shareIntent = Intent()
        val extraText = getString(R.string.share_app,parts[0],""+binding.helpRequest!!.id)
        shareIntent.action = Intent.ACTION_SEND
        shareIntent.type="text/plain"
        shareIntent.putExtra(Intent.EXTRA_TEXT, extraText);
        startActivity(Intent.createChooser(shareIntent,"Share via"))
    }


    private fun addOrRemoveFavorite() {
        lifecycleScope.launch {
            if (helpItem == null) {
                dao.insert(HelpItem(binding.helpRequest!!))
            } else {
                dao.delete(helpItem!!)
            }
        }
    }

    private fun addOrRemoveCompleted() {
        lifecycleScope.launch {
            if (completedItem == null) {
                dao.insert(CompletedItem(helpItemId))
            } else {
                dao.delete(completedItem!!)
            }
        }
    }
}