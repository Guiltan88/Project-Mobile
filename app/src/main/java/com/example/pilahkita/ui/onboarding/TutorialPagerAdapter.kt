package com.example.pilahkita.ui.onboarding

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

class TutorialPagerAdapter(activity: TutorialActivity) : FragmentStateAdapter(activity) {
    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> TutorialOneFragment()
        1 -> TutorialTwoFragment()
        else -> TutorialThreeFragment()
    }
}
