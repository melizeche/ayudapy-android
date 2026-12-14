package org.ayudapy.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.ayudapy.api.HelpRequest
import org.ayudapy.databinding.FragmentSavedItemsBinding
import org.ayudapy.databinding.SavedItemBinding
import org.ayudapy.db.SavedItem
import java.text.SimpleDateFormat
import java.util.Locale

class SavedItemsFragment : BottomSheetDialogFragment() {

    companion object {
        fun show(manager: FragmentManager) {
            val fragment = SavedItemsFragment()
            fragment.show(manager, "")
        }
    }

    private var _binding: FragmentSavedItemsBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: SavedItemsAdapter
    private val viewModel: HelpRequestViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        adapter = SavedItemsAdapter(onDeleteItemListener = {
            viewModel.removeFavorite(it)
        })
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSavedItemsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, windowInsets ->
            val navBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.updatePadding(bottom = navBars.bottom)
            windowInsets
        }
        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())

        val swipeCallback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    adapter.removeAt(position)
                }
            }
        }
        ItemTouchHelper(swipeCallback).attachToRecyclerView(binding.recyclerView)

        viewModel.getSavedItems().observe(viewLifecycleOwner) {
            adapter.setSavedItems(it)
            adapter.notifyDataSetChanged()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private inner class SavedItemsAdapter(val onDeleteItemListener: (SavedItem) -> Unit) :
        RecyclerView.Adapter<SavedItemViewHolder>() {

        private var savedItems: MutableList<SavedItem> = mutableListOf()

        fun setSavedItems(savedItems: List<SavedItem>) {
            this.savedItems = savedItems.toMutableList()
        }

        fun removeAt(position: Int) {
            if (position in savedItems.indices) {
                val item = savedItems.removeAt(position)
                onDeleteItemListener(item)
                notifyItemRemoved(position)
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SavedItemViewHolder {
            val itemBinding = SavedItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return SavedItemViewHolder(itemBinding)
        }

        override fun getItemCount(): Int = savedItems.size

        override fun onBindViewHolder(holder: SavedItemViewHolder, position: Int) {
            val item = savedItems[position]
            holder.binding.title.text = item.title
            holder.binding.messageView.text = item.message
            holder.binding.dateDay.text = formatDateDay(item.added)
            holder.binding.dateMonth.text = formatDateMonth(item.added)
            holder.binding.cardView.setOnClickListener {
                HelpRequestFragment.show(childFragmentManager, item.id)
            }
        }

        private fun formatDateDay(date: String): String {
            val formatOutputDay = SimpleDateFormat("dd", Locale.getDefault())
            val timestamp = HelpRequest.dateFormat().parse(date)?.time ?: return ""
            return formatOutputDay.format(timestamp)
        }

        private fun formatDateMonth(date: String): String {
            val formatOutputMonth = SimpleDateFormat("MMM", Locale.getDefault())
            val timestamp = HelpRequest.dateFormat().parse(date)?.time ?: return ""
            val formatted = formatOutputMonth.format(timestamp)
            return formatted.uppercase(Locale.getDefault()).replace(".", "")
        }
    }

    private class SavedItemViewHolder(val binding: SavedItemBinding) : RecyclerView.ViewHolder(binding.root)
}
