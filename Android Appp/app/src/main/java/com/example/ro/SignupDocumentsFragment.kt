package com.example.ro

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.button.MaterialButton

class SignupDocumentsFragment : Fragment() {

    private val viewModel: SignupViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_signup_documents, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etAadhaar = view.findViewById<EditText>(R.id.etAadhaar)
        val etRation = view.findViewById<EditText>(R.id.etRation)
        val btnBack = view.findViewById<MaterialButton>(R.id.btnBack)
        val btnContinue = view.findViewById<MaterialButton>(R.id.btnContinue)

        val tilAadhaar = view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilAadhaar)
        val tilRation = view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilRation)

        // Pre-fill
        etAadhaar.setText(viewModel.aadhaar.value)
        etRation.setText(viewModel.ration.value)

        // Clear error on text change
        etAadhaar.addTextChangedListener(SimpleTextWatcher { tilAadhaar.error = null })
        etRation.addTextChangedListener(SimpleTextWatcher { tilRation.error = null })

        btnBack.setOnClickListener {
            (activity as? Signup)?.goToPreviousStep()
        }

        btnContinue.setOnClickListener {
            val aadhaar = etAadhaar.text.toString().trim()
            val ration = etRation.text.toString().trim()

            if (validate(aadhaar, ration, tilAadhaar, tilRation)) {
                viewModel.aadhaar.value = aadhaar
                viewModel.ration.value = ration
                (activity as? Signup)?.goToNextStep()
            }
        }
    }

    private fun validate(
        aadhaar: String, ration: String,
        tilAadhaar: com.google.android.material.textfield.TextInputLayout,
        tilRation: com.google.android.material.textfield.TextInputLayout
    ): Boolean {
        var isValid = true
        if (aadhaar.length != 12) {
            tilAadhaar.error = "Enter valid 12-digit Aadhaar"
            isValid = false
        }
        if (ration.isEmpty()) {
            tilRation.error = "Enter Ration Card number"
            isValid = false
        }

        if (!isValid) {
            android.widget.Toast.makeText(context, "Please fill all required fields", android.widget.Toast.LENGTH_SHORT).show()
        }
        return isValid
    }

    private class SimpleTextWatcher(val onTextChange: () -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { onTextChange() }
        override fun afterTextChanged(s: android.text.Editable?) {}
    }
}
