package com.example.ro

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class SignupViewModel : ViewModel() {
    // Step 1: Identity
    val fullName = MutableLiveData<String>("")
    val fatherName = MutableLiveData<String>("")
    val phone = MutableLiveData<String>("")
    val email = MutableLiveData<String>("")

    // Step 2: Documents
    val aadhaar = MutableLiveData<String>("")
    val ration = MutableLiveData<String>("")

    // Step 3: Confirm
    val selectedVillageId = MutableLiveData<Int>(-1)
}
