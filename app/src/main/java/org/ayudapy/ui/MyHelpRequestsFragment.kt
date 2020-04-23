package org.ayudapy.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.android.synthetic.main.fragment_my_request.*
import org.ayudapy.R
import org.ayudapy.db.HelpItem

class MyHelpRequestsFragment : BottomSheetDialogFragment() {

    companion object {
        fun newInstance(): MyHelpRequestsFragment {
            return MyHelpRequestsFragment()
        }
    }

    private val model: HelpItemsViewModel by viewModels()
    private lateinit var adapter: HelpItemsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        adapter = HelpItemsAdapter()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_my_request, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recycler_view.adapter = adapter
        recycler_view.layoutManager = LinearLayoutManager(requireContext())
        model.getHelpItems().observe(viewLifecycleOwner, Observer {
            adapter.setHelpItems(it)
            adapter.notifyDataSetChanged()
        })
    }

    private inner class HelpItemsAdapter : RecyclerView.Adapter<HelpItemViewHolder>() {

        private var helpItems: List<HelpItem>? = null

        fun setHelpItems(helpItems: List<HelpItem>) {
            this.helpItems = helpItems
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HelpItemViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_1, parent, false)
            return HelpItemViewHolder(view)
        }

        override fun getItemCount(): Int {
            return helpItems?.size ?: 0
        }

        override fun onBindViewHolder(holder: HelpItemViewHolder, position: Int) {
            val helpItem = helpItems!![position]
            holder.name.text = helpItem.name
            holder.helpItem = helpItem
        }
    }

    private inner class HelpItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = itemView.findViewById(android.R.id.text1)
        lateinit var helpItem: HelpItem

        init {
            itemView.setOnClickListener {
                val pk = helpItem.id
                HelpRequestFragment.newInstance(pk).show(childFragmentManager, "request_fragment")
            }
        }
    }
}