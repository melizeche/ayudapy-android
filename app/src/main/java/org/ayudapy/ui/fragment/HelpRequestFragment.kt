package org.ayudapy.ui.fragment

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.viewModels
import coil.load
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.ayudapy.R
import org.ayudapy.api.HelpRequest
import org.ayudapy.databinding.FragmentHelpRequestBinding
import org.ayudapy.db.CompletedItem
import org.ayudapy.db.SavedItem
import java.text.SimpleDateFormat
import java.util.Locale

class HelpRequestFragment : BottomSheetDialogFragment() {

    companion object {
        fun show(manager: FragmentManager, itemId: Int) {
            val fragment = HelpRequestFragment()
            val arguments = Bundle()
            arguments.putInt("id", itemId)
            fragment.arguments = arguments
            fragment.show(manager, "")
        }
    }

    private var _binding: FragmentHelpRequestBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HelpRequestViewModel by viewModels()

    private var itemId: Int = 0
    private var helpRequest: HelpRequest? = null
    private var savedItem: SavedItem? = null
    private var completedItem: CompletedItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        itemId = requireArguments().getInt("id")
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHelpRequestBinding.inflate(inflater, container, false)
        binding.helpRequestGroup.visibility = View.INVISIBLE
        binding.progressBar.visibility = View.VISIBLE
        binding.phoneButton.setOnClickListener { dialPhone() }
        binding.whatsappButton.setOnClickListener { openWhatsApp() }
        binding.addressButton.setOnClickListener { getDirections() }
        binding.shareButton.setOnClickListener { shareIntent() }
        binding.favoritesButton.setOnClickListener { addOrRemoveFavorite() }
        binding.completedButton.setOnClickListener { addOrRemoveCompleted() }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, windowInsets ->
            val navBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.updatePadding(bottom = navBars.bottom)
            windowInsets
        }
        viewModel.getHelpRequest(itemId).observe(viewLifecycleOwner) { item ->
            updateUi(item)
        }
        viewModel.getSavedItem(itemId).observe(viewLifecycleOwner) { item ->
            savedItem = item
            updateUi(item)
        }
        viewModel.getCompletedItem(itemId).observe(viewLifecycleOwner) { item ->
            completedItem = item
            updateUi(item)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateUi(request: HelpRequest) {
        formatDate(request)
        helpRequest = request
        binding.addedView.text = request.addedFormatted
        binding.titleView.text = request.title
        binding.messageView.text = request.message
        binding.addressView.text = request.address
        binding.nameView.text = request.name
        binding.phoneButton.text = request.phone
        val pictureUrl = request.picture?.takeIf { it.isNotBlank() }
        if (pictureUrl != null) {
            binding.pictureCard.visibility = View.VISIBLE
            binding.pictureView.load(pictureUrl) {
                crossfade(true)
            }
        } else {
            binding.pictureCard.visibility = View.GONE
        }
        binding.progressBar.visibility = View.INVISIBLE
        binding.helpRequestGroup.visibility = View.VISIBLE
        binding.shareText.text = getString(R.string.share_text, request.name.split(" ")[0])
    }

    private fun updateUi(item: SavedItem?) {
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
        val formatOutput = SimpleDateFormat(getString(R.string.added_date_format), Locale.getDefault())
        val timestamp = HelpRequest.dateFormat().parse(helpRequest.added)?.time
        helpRequest.addedFormatted = timestamp?.let { formatOutput.format(it) } ?: helpRequest.added
    }

    private fun getDirections() {
        val request = helpRequest ?: return
        val lat = request.location.coordinates[1]
        val lon = request.location.coordinates[0]
        val geoUri = "geo:$lat,$lon?q=$lat,$lon(${Uri.encode(request.title)})".toUri()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, geoUri))
        } catch (_: ActivityNotFoundException) {
            val fallbackUrl = "https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=17/$lat/$lon"
            startActivity(Intent(Intent.ACTION_VIEW, fallbackUrl.toUri()))
        }
    }

    private fun dialPhone() {
        val number = helpRequest?.phone ?: return
        startActivity(Intent(Intent.ACTION_DIAL, "tel:$number".toUri()))
    }

    private fun openWhatsApp() {
        val number = helpRequest?.phone ?: return
        val normalized = normalizeParaguayPhone(number)
        if (normalized.isEmpty()) return
        val uri = "https://wa.me/$normalized".toUri()
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    }

    private fun normalizeParaguayPhone(phone: String): String {
        val digits = phone.replace(Regex("[^0-9+]"), "").removePrefix("+")
        return when {
            digits.startsWith("0") -> "595${digits.substring(1)}"
            digits.length == 9 && digits.startsWith("9") -> "595$digits"
            else -> digits
        }
    }

    private fun shareIntent() {
        val request = helpRequest ?: return
        val parts = request.name.split(" ")
        val extraText = getString(R.string.share_app, parts[0], "" + request.id)
        val shareText = getString(R.string.share_via)
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, extraText)
        }
        startActivity(Intent.createChooser(shareIntent, shareText))
    }

    private fun addOrRemoveFavorite() {
        val currentSaved = savedItem
        if (currentSaved == null) {
            helpRequest?.let { viewModel.addFavorite(it) }
        } else {
            viewModel.removeFavorite(currentSaved)
        }
    }

    private fun addOrRemoveCompleted() {
        val currentCompleted = completedItem
        if (currentCompleted == null) {
            showDialog(R.string.mark_completed_dialog) { viewModel.addCompleted(itemId) }
        } else {
            showDialog(R.string.remove_completed_dialog) { viewModel.removeCompleted(currentCompleted) }
        }
    }

    private fun showDialog(stringId: Int, callback: () -> Unit) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.app_name)
            .setMessage(stringId)
            .setPositiveButton(android.R.string.ok) { _, _ -> callback() }
            .setNegativeButton(android.R.string.cancel) { _, _ -> dismiss() }
            .show()
    }
}
