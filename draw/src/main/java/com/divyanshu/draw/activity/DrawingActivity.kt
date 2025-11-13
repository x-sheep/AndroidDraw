package com.divyanshu.draw.activity

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.activity.OnBackPressedCallback
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.Observer
import com.divyanshu.draw.R
import com.divyanshu.draw.databinding.ActivityDrawingBinding
import com.divyanshu.draw.model.DrawingInfo
import com.divyanshu.draw.model.DrawingViewModel
import kotlin.math.max

class DrawingActivity : AppCompatActivity(), CancelOrDeleteDialogListener, CancelOrSaveDialogListener {

    companion object {
        const val INTENT_EXTRA_ORIGINAL_FILEPATH = "INTENT_EXTRA_ORIGINAL_FILEPATH"
        const val INTENT_EXTRA_DRAWING_INFO = "INTENT_EXTRA_DRAWING_INFO"

        const val RESULT_DELETE_OK = RESULT_FIRST_USER + 1
        const val CANCEL_OR_DELETE_DIALOG_FRAGMENT = "CANCEL_OR_DELETE_DIALOG_FRAGMENT"
        const val CANCEL_OR_SAVE_DIALOG_FRAGMENT = "CANCEL_OR_SAVE_DIALOG_FRAGMENT"

        @JvmStatic
        fun isSupported(context: Context, width: Int, height: Int): Boolean {
            val resources = context.resources
            val w = resources.displayMetrics.widthPixels;
            val h = resources.displayMetrics.heightPixels;
            return (width == w && height == h) || (width == h && height == w)
        }
    }

    private inner class BitmapObserver : Observer<Bitmap?> {
        override fun onChanged(value: Bitmap?) {
            binding.drawView.backgroundBitmap = value
        }
    }

    private inner class DrawingInfoObserver : Observer<DrawingInfo?> {
        override fun onChanged(value: DrawingInfo?) {
            if (value == null) {
                finish()
                return
            }

            val returnIntent = Intent()

            returnIntent.putExtra(INTENT_EXTRA_DRAWING_INFO, value)
            if (originalFilepath != null) {
                returnIntent.putExtra(INTENT_EXTRA_ORIGINAL_FILEPATH, originalFilepath)
            }
            setResult(RESULT_OK, returnIntent)

            finish()
        }
    }

    private val drawingViewModel: DrawingViewModel by viewModels()
    private var originalFilepath: String? = null
    private val bitmapObserver = BitmapObserver()
    private val drawingInfoObserver = DrawingInfoObserver()
    private lateinit var binding: ActivityDrawingBinding

    private var onBackPressed: OnBackPressedCallback? = null

    override fun onSave() {
        val drawingInfo = intent.getParcelableExtra<DrawingInfo>(INTENT_EXTRA_DRAWING_INFO)

        val bitmap = binding.drawView.getRotatedBitmapIfModified()

        if (drawingInfo != null && bitmap != null) {
            drawingViewModel.drawingInfoLiveData.observe(this, drawingInfoObserver)
            drawingViewModel.saveAsync(drawingInfo, bitmap)
        }
    }

    override fun onCancel() {
        finish()
        overridePendingTransition(0, R.anim.slide_discard)
    }

    override fun onDelete() {
        val returnIntent = Intent()
        returnIntent.putExtra(INTENT_EXTRA_ORIGINAL_FILEPATH, originalFilepath)
        setResult(RESULT_DELETE_OK, returnIntent)
        finish()
    }

    fun done() {
        if (binding.drawView.isModified()) {
            onSave()
        } else {
            finish()
        }
    }

    fun confirmCancellation() {
        if (binding.drawView.isModified()) {
            val cancelOrSaveDialogFragment = CancelOrSaveDialogFragment.newInstance()
            cancelOrSaveDialogFragment.show(supportFragmentManager, CANCEL_OR_SAVE_DIALOG_FRAGMENT)
        } else {
            finish()
        }
    }

    override fun finish() {
        binding.drawView.savePaintOptions()
        super.finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        binding = ActivityDrawingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        originalFilepath = intent.getStringExtra(INTENT_EXTRA_ORIGINAL_FILEPATH)
        drawingViewModel.filepath = originalFilepath

        if (originalFilepath != null) {
            drawingViewModel.bitmapLiveData.observe(this, bitmapObserver)
        }

        onBackPressed = onBackPressedDispatcher.addCallback(this, false) {
            confirmCancellation()
        }

        binding.imageCloseDrawing.setOnClickListener {
            if (originalFilepath == null) {
                confirmCancellation()
            } else {
                val cancelOrDeleteDialogFragment = CancelOrDeleteDialogFragment.newInstance()
                cancelOrDeleteDialogFragment.show(supportFragmentManager, CANCEL_OR_DELETE_DIALOG_FRAGMENT)
            }
        }

        binding.imageDoneDrawing.setOnClickListener {
            done()
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val minimum = (10).toPx.toInt()
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())

            binding.imageCloseDrawing.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                leftMargin = max(minimum, insets.left)
                topMargin = max(minimum, insets.top)
                rightMargin = max(minimum, insets.right)
            }
            binding.imageDoneDrawing.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                leftMargin = max(minimum, insets.left)
                topMargin = max(minimum, insets.top)
                rightMargin = max(minimum, insets.right)
            }
            binding.drawTools.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                leftMargin = insets.left
                bottomMargin = insets.bottom
                rightMargin = insets.right
            }

            WindowInsetsCompat.CONSUMED
        }

        setUpDrawTools()

        colorSelector()

        setPaintAlpha()

        setPaintWidth()
    }

    private fun setUpDrawTools() {
        binding.circleViewOpacity.setCircleRadius(100f)
        binding.imageDrawEraser.setOnClickListener {
            binding.drawView.toggleEraser()
            setDrawToolBar(0)
            binding.imageDrawEraser.isSelected = binding.drawView.isEraserOn
            binding.imageDrawWidth.isSelected = false
            binding.imageDrawOpacity.isSelected = false
            binding.imageDrawColor.isSelected = false
        }
        binding.imageDrawEraser.setOnLongClickListener {
            binding.drawView.clearCanvas()
            setDrawToolBar(0)
            true
        }
        binding.imageDrawWidth.setOnClickListener {
            val newValue = if (binding.openedSubBar == 1) 0 else 1

            binding.drawView.offEraser()
            setDrawToolBar(newValue)
            binding.imageDrawEraser.isSelected = false
            binding.imageDrawWidth.isSelected = binding.openedSubBar == 1
            binding.imageDrawOpacity.isSelected = false
            binding.imageDrawColor.isSelected = false

            binding.circleViewWidth.visibility = View.VISIBLE
            binding.circleViewOpacity.visibility = View.GONE
            binding.seekBarWidth.visibility = View.VISIBLE
            binding.seekBarOpacity.visibility = View.GONE
            binding.drawColorPalette.root.visibility = View.GONE
        }
        binding.imageDrawOpacity.setOnClickListener {
            val newValue = if (binding.openedSubBar == 3) 0 else 3

            binding.drawView.offEraser()
            setDrawToolBar(newValue)
            binding.imageDrawEraser.isSelected = false
            binding.imageDrawWidth.isSelected = false
            binding.imageDrawOpacity.isSelected = binding.openedSubBar == 3
            binding.imageDrawColor.isSelected = false

            binding.circleViewWidth.visibility = View.GONE
            binding.circleViewOpacity.visibility = View.VISIBLE
            binding.seekBarWidth.visibility = View.GONE
            binding.seekBarOpacity.visibility = View.VISIBLE
            binding.drawColorPalette.root.visibility = View.GONE
        }
        binding.imageDrawColor.setOnClickListener {
            val newValue = if (binding.openedSubBar == 2) 0 else 2

            binding.drawView.offEraser()
            setDrawToolBar(newValue)
            binding.imageDrawEraser.isSelected = false
            binding.imageDrawWidth.isSelected = false
            binding.imageDrawOpacity.isSelected = false
            binding.imageDrawColor.isSelected = binding.openedSubBar == 2

            binding.circleViewWidth.visibility = View.GONE
            binding.circleViewOpacity.visibility = View.GONE
            binding.seekBarWidth.visibility = View.GONE
            binding.seekBarOpacity.visibility = View.GONE
            binding.drawColorPalette.root.visibility = View.VISIBLE
        }
        binding.imageDrawUndo.setOnClickListener {
            binding.drawView.undo()
            setDrawToolBar(0)
        }
        binding.imageDrawRedo.setOnClickListener {
            binding.drawView.redo()
            setDrawToolBar(0)
        }
    }

    private fun setDrawToolBar(newValue: Int) {
        val oldValue = binding.openedSubBar
        val view = binding.drawTools
        val collapsedSize = 56.toPx.toInt()
        val openedSize = 112.toPx.toInt()
        binding.openedSubBar = newValue

        if (oldValue > 0 && newValue == 0) {
            val anim = ValueAnimator.ofInt(openedSize, collapsedSize)
            anim.addUpdateListener { valueAnimator ->
                val value = valueAnimator.getAnimatedValue() as Int
                val layoutParams: ViewGroup.LayoutParams = view.layoutParams
                layoutParams.height = value
                view.setLayoutParams(layoutParams)
            }
            anim.setDuration(300)
            anim.start()
        } else if (oldValue == 0 && newValue > 0) {
            val anim = ValueAnimator.ofInt(collapsedSize, openedSize)
            anim.addUpdateListener { valueAnimator ->
                val value = valueAnimator.getAnimatedValue() as Int
                val layoutParams: ViewGroup.LayoutParams = view.layoutParams
                layoutParams.height = value
                view.setLayoutParams(layoutParams)
            }
            anim.setDuration(300)
            anim.start()
        }
    }

    private fun getColorCompat(colorResourceId: Int): Int {
        return ResourcesCompat.getColor(resources, colorResourceId,null)
    }

    private fun colorSelector() {
        binding.drawColorPalette.imageColorBlack.setOnClickListener {
            val color = getColorCompat(R.color.color_black)
            binding.drawView.setColor(color)
            binding.circleViewOpacity.setColor(color)
            binding.circleViewWidth.setColor(color)
            scaleColorView(binding.drawColorPalette.imageColorBlack)
        }
        binding.drawColorPalette.imageColorRed.setOnClickListener {
            val color = getColorCompat(R.color.color_red)
            binding.drawView.setColor(color)
            binding.circleViewOpacity.setColor(color)
            binding.circleViewWidth.setColor(color)
            scaleColorView(binding.drawColorPalette.imageColorRed)
        }
        binding.drawColorPalette.imageColorYellow.setOnClickListener {
            val color = getColorCompat(R.color.color_yellow)
            binding.drawView.setColor(color)
            binding.circleViewOpacity.setColor(color)
            binding.circleViewWidth.setColor(color)
            scaleColorView(binding.drawColorPalette.imageColorYellow)
        }
        binding.drawColorPalette.imageColorGreen.setOnClickListener {
            val color = getColorCompat(R.color.color_green)
            binding.drawView.setColor(color)
            binding.circleViewOpacity.setColor(color)
            binding.circleViewWidth.setColor(color)
            scaleColorView(binding.drawColorPalette.imageColorGreen)
        }
        binding.drawColorPalette.imageColorBlue.setOnClickListener {
            val color = getColorCompat(R.color.color_blue)
            binding.drawView.setColor(color)
            binding.circleViewOpacity.setColor(color)
            binding.circleViewWidth.setColor(color)
            scaleColorView(binding.drawColorPalette.imageColorBlue)
        }
        binding.drawColorPalette.imageColorPink.setOnClickListener {
            val color = getColorCompat(R.color.color_pink)
            binding.drawView.setColor(color)
            binding.circleViewOpacity.setColor(color)
            binding.circleViewWidth.setColor(color)
            scaleColorView(binding.drawColorPalette.imageColorPink)
        }
        binding.drawColorPalette.imageColorBrown.setOnClickListener {
            val color =  getColorCompat(R.color.color_brown)
            binding.drawView.setColor(color)
            binding.circleViewOpacity.setColor(color)
            binding.circleViewWidth.setColor(color)
            scaleColorView(binding.drawColorPalette.imageColorBrown)
        }

        // Set alpha component to 0xFF.
        val color: Int = binding.drawView.getColor() or (0xFF_00_00_00).toInt()
        if (color == getColorCompat(R.color.color_black)) {
            binding.drawColorPalette.imageColorBlack.performClick()
        } else if (color == getColorCompat(R.color.color_red)) {
            binding.drawColorPalette.imageColorRed.performClick()
        } else if (color == getColorCompat(R.color.color_yellow)) {
            binding.drawColorPalette.imageColorYellow.performClick()
        } else if (color == getColorCompat(R.color.color_green)) {
            binding.drawColorPalette.imageColorGreen.performClick()
        } else if (color == getColorCompat(R.color.color_blue)) {
            binding.drawColorPalette.imageColorBlue.performClick()
        } else if (color == getColorCompat(R.color.color_pink)) {
            binding.drawColorPalette.imageColorPink.performClick()
        } else if (color == getColorCompat(R.color.color_brown)) {
            binding.drawColorPalette.imageColorBrown.performClick()
        }
    }

    private fun scaleColorView(view: View) {
        //reset scale of all views
        binding.drawColorPalette.imageColorBlack.scaleX = 1f
        binding.drawColorPalette.imageColorBlack.scaleY = 1f

        binding.drawColorPalette.imageColorRed.scaleX = 1f
        binding.drawColorPalette.imageColorRed.scaleY = 1f

        binding.drawColorPalette.imageColorYellow.scaleX = 1f
        binding.drawColorPalette.imageColorYellow.scaleY = 1f

        binding.drawColorPalette.imageColorGreen.scaleX = 1f
        binding.drawColorPalette.imageColorGreen.scaleY = 1f

        binding.drawColorPalette.imageColorBlue.scaleX = 1f
        binding.drawColorPalette.imageColorBlue.scaleY = 1f

        binding.drawColorPalette.imageColorPink.scaleX = 1f
        binding.drawColorPalette.imageColorPink.scaleY = 1f

        binding.drawColorPalette.imageColorBrown.scaleX = 1f
        binding.drawColorPalette.imageColorBrown.scaleY = 1f

        //set scale of selected view
        view.scaleX = 1.5f
        view.scaleY = 1.5f
    }

    private fun setPaintWidth() {
        binding.seekBarWidth.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.drawView.setStrokeWidth(progress.toFloat())
                binding.circleViewWidth.setCircleRadius(progress.toFloat())
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.seekBarWidth.progress = binding.drawView.getStrokeWidth().toInt()
    }

    private fun setPaintAlpha() {
        binding.seekBarOpacity.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.drawView.setAlpha(progress)
                binding.circleViewOpacity.setAlpha(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.seekBarOpacity.progress = binding.drawView.getAlphaAsProgress()
    }

    fun onModifiedUpdated(isModified: Boolean) {
        onBackPressed?.isEnabled = isModified
    }

    private val Int.toPx: Float
        get() = (this * Resources.getSystem().displayMetrics.density)
}