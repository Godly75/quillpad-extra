package org.qosp.notes.ui.drawing

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.media.ExifInterface
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.qosp.notes.BuildConfig
import org.qosp.notes.R
import java.io.File
import kotlin.math.min

class DrawingActivity : Activity() {
    private lateinit var drawing: DrawingView
    private var saving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val photo = intent.data
        val bitmap = if (photo == null) null else runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(photo)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply {
                inSampleSize = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 1600) inSampleSize *= 2
            }
            val decoded = contentResolver.openInputStream(photo)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: error("Unable to decode image")
            val orientation = runCatching {
                contentResolver.openInputStream(photo)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
            }.getOrNull() ?: 1
            val matrix = Matrix().apply {
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(270f); postScale(-1f, 1f) }
                }
            }
            if (matrix.isIdentity) decoded else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        }.getOrElse {
            Toast.makeText(this, R.string.extra_photo_error, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        drawing = DrawingView(this, bitmap)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        // Keep the drawing controls clear of status bars, cutouts and navigation bars.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        root.setBackgroundColor(Color.DKGRAY)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        val controls = LinearLayout(this)
        fun button(label: String, action: () -> Unit) {
            controls.addView(Button(this).apply {
                text = label
                minWidth = 0
                setPadding(8, 0, 8, 0)
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        button(getString(R.string.extra_undo)) { drawing.undo() }
        button("Color") {
            val colors = intArrayOf(Color.BLACK, Color.RED, Color.BLUE, Color.YELLOW, Color.WHITE)
            android.app.AlertDialog.Builder(this).setItems(arrayOf("Black", "Red", "Blue", "Yellow", "White")) { _, index ->
                drawing.ink = colors[index]
            }.show()
        }
        button(getString(R.string.action_save)) { save() }
        root.addView(controls)
        root.addView(drawing, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        ViewCompat.requestApplyInsets(root)
    }

    private fun save() {
        if (saving) return
        saving = true
        val image = drawing.render()
        Thread {
            val result = runCatching {
                val dir = File(filesDir, "media").apply { mkdirs() }
                val file = File.createTempFile("drawing_", ".png", dir)
                file.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                FileProvider.getUriForFile(this, BuildConfig.APPLICATION_ID + ".provider", file)
            }
            image.recycle()
            runOnUiThread {
                saving = false
                result.onSuccess { uri ->
                    setResult(RESULT_OK, Intent().setData(uri))
                    finish()
                }.onFailure { Toast.makeText(this, R.string.extra_photo_error, Toast.LENGTH_LONG).show() }
            }
        }.start()
    }

    private class DrawingView(context: android.content.Context, private val photo: Bitmap?) : View(context) {
        private data class Stroke(val path: Path, val color: Int)
        private val widthPx = photo?.width ?: 1600
        private val heightPx = photo?.height ?: 1200
        private val strokes = mutableListOf<Stroke>()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var ink = Color.RED
        private var scaleFactor = 1f
        private var offsetX = 0f
        private var offsetY = 0f
        private var drawing = false

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            scaleFactor = min(w.toFloat() / widthPx, h.toFloat() / heightPx).coerceAtLeast(0.001f)
            offsetX = (w - widthPx * scaleFactor) / 2
            offsetY = (h - heightPx * scaleFactor) / 2
        }

        private fun drawPage(canvas: Canvas) {
            canvas.drawColor(Color.WHITE)
            photo?.let { canvas.drawBitmap(it, 0f, 0f, null) }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (widthPx / 180f).coerceAtLeast(3f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            strokes.forEach { stroke ->
                paint.color = stroke.color
                canvas.drawPath(stroke.path, paint)
            }
        }

        override fun onDraw(canvas: Canvas) {
            canvas.drawColor(Color.DKGRAY)
            canvas.save()
            canvas.translate(offsetX, offsetY)
            canvas.scale(scaleFactor, scaleFactor)
            canvas.clipRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
            drawPage(canvas)
            canvas.restore()
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val x = ((event.x - offsetX) / scaleFactor).coerceIn(0f, widthPx.toFloat())
            val y = ((event.y - offsetY) / scaleFactor).coerceIn(0f, heightPx.toFloat())
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    strokes.add(Stroke(Path().apply { moveTo(x, y); lineTo(x + 0.1f, y + 0.1f) }, ink))
                    drawing = true
                }
                MotionEvent.ACTION_MOVE -> if (drawing) strokes.last().path.lineTo(x, y)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> drawing = false
            }
            invalidate()
            return true
        }

        fun undo() {
            if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
            drawing = false
            invalidate()
        }

        fun render(): Bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888).also {
            drawPage(Canvas(it))
        }
    }
}
