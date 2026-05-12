package com.example.ro

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment

class AwarenessFragment : Fragment(R.layout.fragment_awareness) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Back button and title are now handled by MainActivity's adaptive toolbar
    }
}