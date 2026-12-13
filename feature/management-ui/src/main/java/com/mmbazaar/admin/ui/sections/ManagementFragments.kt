package com.mmbazaar.admin.ui.sections

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.ui.AdminViewModel

/** Safe fallback for an unrecognized legacy section key. All current sections have feature routes. */
class ManagementListFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    internal val viewModel: AdminViewModel by activityViewModels()

    companion object {
        fun newInstance(key: String) = ManagementListFragment().apply {
            arguments = Bundle().apply { putString("KEY", key) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentListWithFabBinding.bind(view)
        _binding = binding
        val key = arguments?.getString("KEY").orEmpty()
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = "সেকশন"
        binding.tvSecDescription.text = "এই সেকশনটি নতুন feature navigation-এ স্থানান্তরিত হয়েছে।"
        binding.fabAdd.visibility = View.GONE
        binding.rvSecList.visibility = View.GONE
        binding.tvSecEmpty.visibility = View.VISIBLE
        binding.tvSecEmpty.text = if (key.isBlank()) "সেকশন পাওয়া যায়নি" else "‘$key’ সেকশনটি পাওয়া যায়নি"
        binding.tvSecCount.text = "০ টি"
        binding.swipeRefreshList.isEnabled = false
        binding.btnSecRefresh.visibility = View.GONE
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
