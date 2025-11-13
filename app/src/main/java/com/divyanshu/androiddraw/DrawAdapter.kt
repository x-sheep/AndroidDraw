package com.divyanshu.androiddraw

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.divyanshu.androiddraw.databinding.ItemViewBinding

const val IMAGE_PATH = "image_path"
class DrawAdapter(private val context: Context, private val imageList: ArrayList<String>) : RecyclerView.Adapter<DrawAdapter.ViewHolder>(){

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemViewBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int {
        return imageList.size
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val path = imageList[position]
        Glide.with(context).load(path).into(holder.binding.imageDraw)
        holder.binding.imageDraw.setOnClickListener {
            val intent = Intent(context, ImageActivity::class.java)
            intent.putExtra(IMAGE_PATH,path)
            context.startActivity(intent)
        }
    }

    class ViewHolder(val binding: ItemViewBinding):RecyclerView.ViewHolder(binding.root)

    fun addItem(uri: Uri){
        imageList.add(uri.toString())
        notifyItemInserted(imageList.size-1)
    }
}