package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.CitizenRegistrationRequest
import com.example.ro.api.VillagePublicResponse
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class SignupConfirmFragment : Fragment() {

    private val viewModel: SignupViewModel by activityViewModels()
    private lateinit var villages: List<VillagePublicResponse>

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_signup_confirm, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val spVillage = view.findViewById<Spinner>(R.id.spVillage)
        val btnBack = view.findViewById<MaterialButton>(R.id.btnBack)
        val btnSignup = view.findViewById<MaterialButton>(R.id.btnSignup)

        // Summary Views
        val summaryFullName = view.findViewById<TextView>(R.id.summaryFullName)
        val summaryFatherName = view.findViewById<TextView>(R.id.summaryFatherName)
        val summaryPhone = view.findViewById<TextView>(R.id.summaryPhone)
        val summaryEmail = view.findViewById<TextView>(R.id.summaryEmail)
        val summaryAadhaar = view.findViewById<TextView>(R.id.summaryAadhaar)
        val summaryRation = view.findViewById<TextView>(R.id.summaryRation)

        // Update Summary
        summaryFullName.text = viewModel.fullName.value
        summaryFatherName.text = viewModel.fatherName.value
        summaryPhone.text = viewModel.phone.value
        summaryEmail.text = viewModel.email.value
        summaryAadhaar.text = mask(viewModel.aadhaar.value ?: "")
        summaryRation.text = viewModel.ration.value

        // Village Spinner
        villages = frontendVillageList()
        val labels = buildList {
            add("— Select your village —")
            addAll(villages.map { "${it.name} (${it.id})" })
        }
        spVillage.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels)

        btnBack.setOnClickListener {
            (activity as? Signup)?.goToPreviousStep()
        }

        btnSignup.setOnClickListener {
            val selectedPos = spVillage.selectedItemPosition
            if (selectedPos <= 0) {
                Toast.makeText(context, "Please select your village", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val villageId = villages[selectedPos - 1].id
            performSignup(villageId, btnSignup)
        }
    }

    private fun mask(s: String): String {
        if (s.length < 4) return s
        return "•••• •••• " + s.substring(s.length - 4)
    }

    private fun performSignup(villageId: String, btn: MaterialButton) {
        btn.isEnabled = false
        lifecycleScope.launch {
            try {
                val req = CitizenRegistrationRequest(
                    fullName = viewModel.fullName.value.orEmpty(),
                    fatherName = viewModel.fatherName.value.orEmpty(),
                    aadhaarNumber = viewModel.aadhaar.value.orEmpty(),
                    rationCardNumber = viewModel.ration.value.orEmpty(),
                    phoneNumber = viewModel.phone.value.orEmpty(),
                    email = viewModel.email.value.orEmpty(),
                    villageId = villageId
                )

                val res = ApiClient.api.registerCitizen(req)

                if (res.isSuccessful) {
                    Toast.makeText(context, "Registration submitted. Await VAO approval.", Toast.LENGTH_LONG).show()
                    val session = SessionManager(requireContext())
                    session.saveEmail(req.email)
                    session.savePhone(req.phoneNumber)
                    
                    startActivity(
                        Intent(requireContext(), CitizenOnboardingActivity::class.java)
                            .putExtra(CitizenOnboardingActivity.EXTRA_PHONE, req.phoneNumber)
                    )
                    activity?.finish()
                } else {
                    Toast.makeText(context, ApiErrorParser.message(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: "Network error", Toast.LENGTH_LONG).show()
            } finally {
                btn.isEnabled = true
            }
        }
    }

    private fun frontendVillageList(): List<VillagePublicResponse> = listOf(
        VillagePublicResponse("ALM-5889", "Alamanda"),
        VillagePublicResponse("ALKP-9828", "Alamandakothapalle"),
        VillagePublicResponse("BTP-4500", "Bethapudi"),
        VillagePublicResponse("BDP-6154", "Boddapadu"),
        VillagePublicResponse("BKT-9041", "Boilakintada"),
        VillagePublicResponse("CNP-4834", "Chainulapalem"),
        VillagePublicResponse("CGV-9124", "Chinagangavaram"),
        VillagePublicResponse("CNDP-8757", "Chinanandipalle"),
        VillagePublicResponse("CSP-9511", "Chinasompuram"),
        VillagePublicResponse("CTP-1278", "Chintalapudi"),
        VillagePublicResponse("DVP-1335", "Devarapalle"),
        VillagePublicResponse("GRS-6975", "Garisingi"),
        VillagePublicResponse("JDP-9896", "Juttadapalem"),
        VillagePublicResponse("KGT-9618", "Kaligotla"),
        VillagePublicResponse("KPR-4633", "Kasipathirajupuram"),
        VillagePublicResponse("KSP-3037", "Kasipuram"),
        VillagePublicResponse("KDB-6677", "Kondakodabu"),
        VillagePublicResponse("KTP-6085", "Kothapenta"),
        VillagePublicResponse("LMP-5650", "Lovamukundapuram"),
        VillagePublicResponse("MDP-9975", "Mamidipalle"),
        VillagePublicResponse("MRP-8869", "Marepalle"),
        VillagePublicResponse("MKP-8644", "Mulakalapalle"),
        VillagePublicResponse("MSP-9051", "Mushidipalle"),
        VillagePublicResponse("NGP-8186", "Nagayyapeta"),
        VillagePublicResponse("NGGN-4888", "Narasimha Gajapathinagaram"),
        VillagePublicResponse("PKD-4575", "Pallapukodabu"),
        VillagePublicResponse("PNP-2254", "Pedanandipalle Agraharam"),
        VillagePublicResponse("RWD-3591", "Raiwada"),
        VillagePublicResponse("SBP-6101", "Sambuvanipalem"),
        VillagePublicResponse("SMD-9892", "Sammeda"),
        VillagePublicResponse("STP-6311", "Seetampeta"),
        VillagePublicResponse("SRCP-8818", "Sivaramachainulapalem"),
        VillagePublicResponse("TMB-7921", "Tamarabba"),
        VillagePublicResponse("TRV-4709", "Taruva"),
        VillagePublicResponse("TNP-9280", "Tenugupudi"),
        VillagePublicResponse("THM-6757", "Thimiram"),
        VillagePublicResponse("VKP-4189", "Vakapalle"),
        VillagePublicResponse("VLB-4973", "Valabu"),
        VillagePublicResponse("VCL-9779", "Vechalam"),
        VillagePublicResponse("VRP-8413", "Venkatarajupuram")
    )
}
