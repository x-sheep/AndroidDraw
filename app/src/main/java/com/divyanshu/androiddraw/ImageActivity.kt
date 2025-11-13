package com.divyanshu.androiddraw

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.divyanshu.androiddraw.databinding.ActivityImageBinding

class ImageActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityImageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val path = intent.getStringExtra(IMAGE_PATH)
        Glide.with(this).load(path).into(binding.imageView)
    }
}
