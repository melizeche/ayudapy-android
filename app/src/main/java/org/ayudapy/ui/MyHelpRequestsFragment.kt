package org.ayudapy.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.chauthai.swipereveallayout.SwipeRevealLayout
import com.chauthai.swipereveallayout.ViewBinderHelper
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.android.synthetic.main.fragment_my_request.*
import kotlinx.coroutines.launch
import org.ayudapy.R
import org.ayudapy.db.AppDatabase
import org.ayudapy.db.HelpItem
import java.text.SimpleDateFormat
import java.util.*


class MyHelpRequestsFragment : BottomSheetDialogFragment() {

    companion object {
        fun newInstance(): MyHelpRequestsFragment {
            return MyHelpRequestsFragment()
        }
    }

    private lateinit var adapter: HelpItemsAdapter

    private val dao = AppDatabase.get().helpItemDao()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        adapter = HelpItemsAdapter(onDeleteItemListener = {
            lifecycleScope.launch {
                dao.delete(it)
            }
        })
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_my_request, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recycler_view.adapter = adapter
        recycler_view.layoutManager = LinearLayoutManager(requireContext())
        dao.getHelpItems().observe(viewLifecycleOwner, Observer {
            adapter.setHelpItems(it)
            adapter.notifyDataSetChanged()
        })
    }

    private inner class HelpItemsAdapter(val onDeleteItemListener: (HelpItem) -> Unit) :
        RecyclerView.Adapter<HelpItemViewHolder>() {

        private val viewBinderHelper =
            ViewBinderHelper() // This helps to save/restore the open/close state of each view

        private var helpItems: MutableList<HelpItem>? = null

        init {
            viewBinderHelper.setOpenOnlyOne(true) // to open only one row at a time
        }

        fun setHelpItems(helpItems: List<HelpItem>) {
            this.helpItems = helpItems.toMutableList() // to delete item from list
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HelpItemViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.my_request_item, parent, false)
            return HelpItemViewHolder(view)
        }

        override fun getItemCount(): Int {
            return helpItems?.size ?: 0
        }

        override fun onBindViewHolder(holder: HelpItemViewHolder, position: Int) {
            val helpItem = helpItems!![position]
            holder.title.text = helpItem.title
            holder.message.text = helpItem.message
            holder.day.text = formatDateDay(helpItem.added)
            holder.month.text = formatDateMonth(helpItem.added)
            holder.helpItem = helpItem

            holder.deleteLayout.setOnClickListener {
                onDeleteItemListener(helpItem)
                helpItems?.remove(helpItem)
                notifyItemRemoved(position)
            }

            holder.cardView.setOnClickListener {
                HelpRequestFragment.newInstance(helpItem.id).show(childFragmentManager, "")
            }

            // Save/restore the open/close state.
            // You need to provide a String id which uniquely defines the data object.
            viewBinderHelper.bind(holder.swipeRevealLayout, helpItem.id.toString());
        }

        @SuppressLint("SimpleDateFormat")
        private fun formatDateDay(date: String): String {
            val formatAdded = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX", Locale("es", "ES"))
            val formatOutputDay = SimpleDateFormat("dd")
            val timestamp = formatAdded.parse(date)?.time
            return formatOutputDay.format(timestamp)
        }

        private fun formatDateMonth(date: String): String {
            val formatAdded = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX", Locale("es", "ES"))
            val formatOutputMonth = SimpleDateFormat("MMM", Locale("es", "ES"))
            val timestamp = formatAdded.parse(date)?.time
            val formatted = formatOutputMonth.format(timestamp)
            return formatted.toUpperCase(Locale.getDefault()).replace(".", "")
        }
    }

    private inner class HelpItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val swipeRevealLayout: SwipeRevealLayout = itemView.findViewById(R.id.swipe_layout)
        val deleteLayout: FrameLayout = itemView.findViewById(R.id.delete_layout)
        val cardView: FrameLayout = itemView.findViewById(R.id.card_view)
        val title: TextView = itemView.findViewById(R.id.title)
        val message: TextView = itemView.findViewById(R.id.message_view)
        val day: TextView = itemView.findViewById(R.id.date_day)
        val month: TextView = itemView.findViewById(R.id.date_month)
        var helpItem: HelpItem? = null
    }
}