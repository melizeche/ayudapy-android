package org.ayudapy

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.ayudapy.databinding.FragmentRequestBinding
import java.text.SimpleDateFormat
import java.util.*

class HelpRequestFragment : BottomSheetDialogFragment() {

    companion object {
        fun newInstance(pk: Int): HelpRequestFragment {
            val fragment = HelpRequestFragment()
            val arguments = Bundle()
            arguments.putInt("pk", pk)
            fragment.arguments = arguments
            return fragment
        }
    }

    private var pk: Int = 0
    private val api = ApiBuilder.build()
    private lateinit var binding: FragmentRequestBinding

    private val model: HelpItemViewModel by viewModels()
    private var helpItem: HelpItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pk = arguments?.getInt("pk")!!
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_request, container, false)
        binding.requestGroup.visibility = View.INVISIBLE
        binding.progressBar.visibility = View.VISIBLE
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
            formatDate(it)
            binding.requestGroup.visibility = View.VISIBLE
            binding.progressBar.visibility = View.INVISIBLE
            binding.request = it
        })

        model.getHelpItem(pk).observe(viewLifecycleOwner, Observer {
            helpItem = it
            val id = if (it != null) R.drawable.ic_fav_remove else R.drawable.ic_fav_add
            val drawable = ContextCompat.getDrawable(requireContext(), id)
            binding.favoritesButton.text =
                if (it != null) getString(R.string.favorites_button_remove) else getString(R.string.favorites_button)
            binding.favoritesButton.setCompoundDrawablesWithIntrinsicBounds(
                null,
                drawable,
                null,
                null
            )
        })
    }

    private fun formatDate(helpRequest: HelpRequest) {
        val formatAdded = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX", Locale("es", "ES"))
        val formatOutput = SimpleDateFormat(getString(R.string.added_date_format), Locale("es", "ES"))
        val timestamp = formatAdded.parse(helpRequest.added)?.time
        helpRequest.added = formatOutput.format(timestamp)
    }
}