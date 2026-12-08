package com.example.pilahkita.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.pilahkita.databinding.FragmentTutorialPageBinding

abstract class TutorialPageFragment : Fragment() {
    protected abstract val illustrationRes: Int
    protected abstract val titleRes: Int
    protected abstract val descriptionRes: Int

    private var _binding: FragmentTutorialPageBinding? = null
    private val binding get() = requireNotNull(_binding)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTutorialPageBinding.inflate(inflater, container, false)
        binding.imgIllustration.setImageResource(illustrationRes)
        binding.tvTitle.setText(titleRes)
        binding.tvDescription.setText(descriptionRes)
        return binding.root
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
