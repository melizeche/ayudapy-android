package org.ayudapy.ui.fragment

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.ayudapy.api.DonationCenterFeature
import org.ayudapy.databinding.FragmentDonationCenterBinding
import org.ayudapy.ui.activity.WebActivity

class DonationCenterFragment : BottomSheetDialogFragment() {

    companion object {
        private const val ARG_NAME = "name"
        private const val ARG_DESCRIPTION = "description"
        private const val ARG_SCHEDULE = "schedule"
        private const val ARG_ADDRESS = "address"
        private const val ARG_CONTACT_NAME = "contact_name"
        private const val ARG_PHONE = "phone"
        private const val ARG_SOURCE_URL = "source_url"
        private const val ARG_LAT = "lat"
        private const val ARG_LON = "lon"

        fun show(manager: FragmentManager, feature: DonationCenterFeature) {
            val props = feature.properties
            val coords = feature.geometry.coordinates
            val fragment = DonationCenterFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_NAME, props.name)
                    putString(ARG_DESCRIPTION, props.description)
                    putString(ARG_SCHEDULE, props.schedule)
                    putString(ARG_ADDRESS, props.address)
                    putString(ARG_CONTACT_NAME, props.contactName)
                    putString(ARG_PHONE, props.phone)
                    putString(ARG_SOURCE_URL, props.sourceUrl)
                    if (coords.size >= 2) {
                        putDouble(ARG_LON, coords[0])
                        putDouble(ARG_LAT, coords[1])
                    }
                }
            }
            fragment.show(manager, "donation_center")
        }
    }

    private var _binding: FragmentDonationCenterBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDonationCenterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, windowInsets ->
            val navBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.updatePadding(bottom = navBars.bottom)
            windowInsets
        }

        val args = requireArguments()
        val name = args.getString(ARG_NAME).orEmpty()
        val description = args.getString(ARG_DESCRIPTION)?.trim().orEmpty()
        val schedule = args.getString(ARG_SCHEDULE)?.trim().orEmpty()
        val address = args.getString(ARG_ADDRESS)?.trim().orEmpty()
        val contactName = args.getString(ARG_CONTACT_NAME)?.trim().orEmpty()
        val phone = args.getString(ARG_PHONE)?.trim().orEmpty()
        val sourceUrl = args.getString(ARG_SOURCE_URL)?.trim().orEmpty()
        val lat = args.getDouble(ARG_LAT, Double.NaN)
        val lon = args.getDouble(ARG_LON, Double.NaN)

        binding.nameView.text = name

        binding.descriptionView.visibility = if (description.isNotEmpty()) View.VISIBLE else View.GONE
        binding.descriptionView.text = description

        val hasSchedule = schedule.isNotEmpty()
        binding.scheduleLabel.visibility = if (hasSchedule) View.VISIBLE else View.GONE
        binding.scheduleView.visibility = if (hasSchedule) View.VISIBLE else View.GONE
        binding.scheduleView.text = schedule

        val hasAddress = address.isNotEmpty()
        binding.addressLabel.visibility = if (hasAddress) View.VISIBLE else View.GONE
        binding.addressView.visibility = if (hasAddress) View.VISIBLE else View.GONE
        binding.addressView.text = address

        val hasCoords = !lat.isNaN() && !lon.isNaN()
        binding.addressButton.visibility = if (hasCoords) View.VISIBLE else View.GONE
        binding.addressButton.setOnClickListener {
            openDirections(lat, lon, name)
        }

        val hasContact = contactName.isNotEmpty() || phone.isNotEmpty()
        binding.contactLabel.visibility = if (hasContact) View.VISIBLE else View.GONE
        binding.contactNameView.visibility = if (contactName.isNotEmpty()) View.VISIBLE else View.GONE
        binding.contactNameView.text = contactName

        binding.phoneButton.visibility = if (phone.isNotEmpty()) View.VISIBLE else View.GONE
        binding.phoneButton.text = phone
        binding.phoneButton.setOnClickListener {
            startActivity(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
        }

        val whatsappNumber = normalizeParaguayMobile(phone)
        binding.whatsappButton.visibility = if (whatsappNumber != null) View.VISIBLE else View.GONE
        binding.whatsappButton.setOnClickListener {
            whatsappNumber?.let {
                startActivity(Intent(Intent.ACTION_VIEW, "https://wa.me/$it".toUri()))
            }
        }

        binding.sourceButton.visibility = if (sourceUrl.isNotEmpty()) View.VISIBLE else View.GONE
        binding.sourceButton.setOnClickListener {
            WebActivity.start(requireContext(), sourceUrl)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun openDirections(lat: Double, lon: Double, label: String) {
        val geoUri = "geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})".toUri()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, geoUri))
        } catch (_: ActivityNotFoundException) {
            val fallbackUrl = "https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=17/$lat/$lon"
            startActivity(Intent(Intent.ACTION_VIEW, fallbackUrl.toUri()))
        }
    }

    private fun normalizeParaguayMobile(phone: String): String? {
        val digits = phone.replace(Regex("[^0-9+]"), "").removePrefix("+")
        return when {
            digits.startsWith("09") && digits.length >= 10 -> "595${digits.substring(1)}"
            digits.startsWith("9") && digits.length == 9 -> "595$digits"
            digits.startsWith("5959") && digits.length >= 12 -> digits
            else -> null
        }
    }
}
