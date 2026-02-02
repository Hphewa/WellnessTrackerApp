package com.example.labexam03_wellnesstracker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment

class OnboardingFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val v = inflater.inflate(R.layout.fragment_onboarding, container, false)

        val img   = v.findViewById<ImageView>(R.id.img)
        val title = v.findViewById<TextView>(R.id.title)
        val desc  = v.findViewById<TextView>(R.id.desc)

        arguments?.let { b ->
            title.text = b.getString(ARG_TITLE)
            desc.text  = b.getString(ARG_DESC)
            img.setImageResource(b.getInt(ARG_IMAGE))
        }
        return v
    }

    companion object {
        private const val ARG_TITLE = "arg_title"
        private const val ARG_DESC  = "arg_desc"
        private const val ARG_IMAGE = "arg_image"

        fun newInstance(title: String, desc: String, imageRes: Int): OnboardingFragment =
            OnboardingFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_TITLE, title)
                    putString(ARG_DESC, desc)
                    putInt(ARG_IMAGE, imageRes)
                }
            }
    }
}
