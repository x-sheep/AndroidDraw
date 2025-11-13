package com.divyanshu.androiddraw

import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.divyanshu.androiddraw.databinding.ActivityMainBinding
import com.divyanshu.draw.activity.DrawingActivity
import com.divyanshu.draw.activity.DrawingActivity.Companion.INTENT_EXTRA_DRAWING_INFO
import com.divyanshu.draw.model.DrawingInfo
import java.io.File
import java.util.UUID
import kotlin.math.max

private const val REQUEST_CODE_DRAW = 101
class MainActivity : AppCompatActivity() {

    lateinit var adapter: DrawAdapter
    lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)

        adapter = DrawAdapter(this,getFilesPath())
        binding.recyclerView.adapter = adapter

        ViewCompat.setOnApplyWindowInsetsListener(binding.recyclerView) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            WindowInsetsCompat.CONSUMED
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.fabAddDraw) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                val minimum = (16 * Resources.getSystem().displayMetrics.density).toInt()

                leftMargin = max(minimum, insets.left)
                bottomMargin = max(minimum, insets.bottom)
                rightMargin = max(minimum, insets.right)
            }
            WindowInsetsCompat.CONSUMED
        }

        binding.fabAddDraw.setOnClickListener {
            val intent = Intent(this, DrawingActivity::class.java)

            intent.putExtra(INTENT_EXTRA_DRAWING_INFO, generateDrawingInfo())

            startActivityForResult(intent, REQUEST_CODE_DRAW)
        }
    }

    private fun generateDrawingInfo(): DrawingInfo {
        val path = File(getExternalFilesDir(null), "Android Draw")
        path.mkdirs()
        Log.e("path", path.toString())
        val fileName = UUID.randomUUID().toString().lowercase() + ".png"
        val file = File(path, fileName)

        return DrawingInfo(
                0,
                fileName,
                file.absolutePath,
                0,
                null,
                0,
                0
        )
    }

    private fun getFilesPath(): ArrayList<String>{
        val resultList = ArrayList<String>()
        val path = File(getExternalFilesDir(null), "Android Draw");
        path.mkdirs()
        val imageList = path.listFiles()
        imageList?.forEach {
            resultList.add(it.absolutePath)
        }
        return resultList
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (data != null && resultCode == RESULT_OK) {
            when(requestCode){
                REQUEST_CODE_DRAW -> {
                    val imageInfo = data.getParcelableExtra<DrawingInfo>(INTENT_EXTRA_DRAWING_INFO)
                    if (imageInfo != null) {
                        updateRecyclerView(Uri.fromFile(File(imageInfo.path)))
                    }

                }
            }
        }
    }
    
    private fun updateRecyclerView(uri: Uri) {
        adapter.addItem(uri)
    }
}