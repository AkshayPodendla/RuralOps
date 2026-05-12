package com.example.ro

import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import coil.load

class ComplaintImagesPagerAdapter(
    private val imageUrls: List<String>
) : RecyclerView.Adapter<ComplaintImagesPagerAdapter.Holder>() {

    class Holder(val imageView: ImageView) : RecyclerView.ViewHolder(imageView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val imageView = ImageView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
        }
        return Holder(imageView)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val url = imageUrls[position]
        holder.imageView.load(url) {
            placeholder(R.drawable.ic_trash)
            error(R.drawable.ic_trash)
            crossfade(true)
        }
    }

    override fun getItemCount(): Int = imageUrls.size
}
