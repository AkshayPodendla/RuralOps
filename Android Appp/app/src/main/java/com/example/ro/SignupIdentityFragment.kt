package com.example.ro

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.button.MaterialButton

class SignupIdentityFragment : Fragment() {

    private val viewModel: SignupViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_signup_identity, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etFullName = view.findViewById<EditText>(R.id.etFullName)
        val etFatherName = view.findViewById<EditText>(R.id.etFatherName)
        val etPhone = view.findViewById<EditText>(R.id.etPhone)
        val etEmail = view.findViewById<EditText>(R.id.etEmail)
        val btnContinue = view.findViewById<MaterialButton>(R.id.btnContinue)

        val tilFullName = view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilFullName)
        val tilFatherName = view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilFatherName)
        val tilPhone = view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilPhone)
        val tilEmail = view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilEmail)

        // Pre-fill from ViewModel
        etFullName.setText(viewModel.fullName.value)
        etFatherName.setText(viewModel.fatherName.value)
        etPhone.setText(viewModel.phone.value)
        etEmail.setText(viewModel.email.value)

        // Clear error on text change
        etFullName.addTextChangedListener(SimpleTextWatcher { tilFullName.error = null })
        etFatherName.addTextChangedListener(SimpleTextWatcher { tilFatherName.error = null })
        etPhone.addTextChangedListener(SimpleTextWatcher { tilPhone.error = null })
        etEmail.addTextChangedListener(SimpleTextWatcher { tilEmail.error = null })

        btnContinue.setOnClickListener {
            val name = etFullName.text.toString().trim()
            val father = etFatherName.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val email = etEmail.text.toString().trim()

            if (validate(name, father, phone, email, tilFullName, tilFatherName, tilPhone, tilEmail)) {
                viewModel.fullName.value = name
                viewModel.fatherName.value = father
                viewModel.phone.value = phone
                viewModel.email.value = email

                (activity as? Signup)?.goToNextStep()
            }
        }
    }

    private fun validate(
        name: String, father: String, phone: String, email: String,
        tilName: com.google.android.material.textfield.TextInputLayout,
        tilFather: com.google.android.material.textfield.TextInputLayout,
        tilPhone: com.google.android.material.textfield.TextInputLayout,
        tilEmail: com.google.android.material.textfield.TextInputLayout
    ): Boolean {
        var isValid = true
        if (name.isEmpty()) {
            tilName.error = "Enter full name"
            isValid = false
        }
        if (father.isEmpty()) {
            tilFather.error = "Enter father's name"
            isValid = false
        }
        if (phone.length != 10) {
            tilPhone.error = "Enter valid 10-digit phone"
            isValid = false
        }
        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.error = "Enter valid email"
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
