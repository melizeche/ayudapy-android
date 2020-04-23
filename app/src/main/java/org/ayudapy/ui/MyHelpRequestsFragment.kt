package org.ayudapy.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.ayudapy.R

class MyHelpRequestsFragment : BottomSheetDialogFragment() {

    companion object {
        fun newInstance(): MyHelpRequestsFragment {
            val fragment = MyHelpRequestsFragment()
            val arguments = Bundle()
//            arguments.putInt("pk", pk)
            fragment.arguments = arguments
            return fragment
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_my_request, container, false)
    }

}