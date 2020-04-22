package org.ayudapy

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import org.ayudapy.custom.RoundedBottomSheetDialogFragment
import org.ayudapy.databinding.FragmentRequestBinding

class HelpRequestFragment : RoundedBottomSheetDialogFragment() {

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
            binding.requestGroup.visibility = View.VISIBLE
            binding.progressBar.visibility = View.INVISIBLE
            binding.request = DataMapper.getHelpRequestFormattedFromSchema(it)
        })

        model.getHelpItem(pk).observe(viewLifecycleOwner, Observer {
            helpItem = it
            val id = if (it != null) R.drawable.ic_fav_remove else R.drawable.ic_fav_add
            val drawable = ContextCompat.getDrawable(requireContext(), id)
            binding.favoritesButton.text = if (it != null) getString(R.string.favorites_button_remove) else getString(R.string.favorites_button)
            binding.favoritesButton.setCompoundDrawablesWithIntrinsicBounds(
                null,
                drawable,
                null,
                null
            )
        })
    }

}