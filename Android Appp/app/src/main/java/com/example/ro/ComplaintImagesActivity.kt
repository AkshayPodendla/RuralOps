package com.example.ro

import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2

class ComplaintImagesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_complaint_images)

        val imageUrls = intent.getStringArrayListExtra("imageUrls") ?: arrayListOf()

        val viewPager = findViewById<ViewPager2>(R.id.viewPager)
        viewPager.adapter = ComplaintImagesPagerAdapter(imageUrls)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }
    }
}
