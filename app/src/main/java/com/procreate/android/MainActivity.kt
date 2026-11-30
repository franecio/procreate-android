package com.procreate.android

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var canvas: DrawingView
    private lateinit var colorPalette: LinearLayout
    private lateinit var sizeSeekBar: SeekBar
    private lateinit var alphaSeekBar: SeekBar

    private val colors = listOf(
        Color.BLACK, Color.WHITE, Color.RED, Color.parseColor("#FF0066"),
        Color.parseColor("#FF6600"), Color.parseColor("#FFCC00"), Color.parseColor("#99CC00"),
        Color.parseColor("#00CC99"), Color.parseColor("#0099FF"), Color.parseColor("#6633FF"),
        Color.parseColor("#CC00FF"), Color.parseColor("#8B4513"), Color.parseColor("#808080"),
        Color.parseColor("#C0C0C0")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        canvas = findViewById(R.id.canvas)
        colorPalette = findViewById(R.id.colorPalette)
        sizeSeekBar = findViewById(R.id.sizeSeekBar)
        alphaSeekBar = findViewById(R.id.alphaSeekBar)

        buildPalette()

        sizeSeekBar.max = 100
        sizeSeekBar.progress = 12
        sizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) {
                canvas.brushSize = (p + 1).toFloat()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        alphaSeekBar.max = 255
        alphaSeekBar.progress = 255
        alphaSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) {
                canvas.brushAlpha = p.coerceAtLeast(10)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        findViewById<Button>(R.id.btnUndo).setOnClickListener { canvas.undo() }
        findViewById<Button>(R.id.btnRedo).setOnClickListener { canvas.redo() }
        findViewById<Button>(R.id.btnClear).setOnClickListener { canvas.clear() }
        findViewById<Button>(R.id.btnAddLayer).setOnClickListener {
            canvas.addLayer()
            Toast.makeText(this, "Camada ${canvas.layerCount()}", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnExport).setOnClickListener { exportImage() }
        findViewById<Button>(R.id.btnEraser).setOnClickListener {
            canvas.brushColor = Color.WHITE
            highlightSelected(Color.WHITE)
        }
    }

    private fun buildPalette() {
        colors.forEach { c ->
            val v = View(this)
            val params = LinearLayout.LayoutParams(48, 48)
            params.setMargins(4, 4, 4, 4)
            v.layoutParams = params
            v.setBackgroundColor(c)
            v.setOnClickListener {
                canvas.brushColor = c
                highlightSelected(c)
            }
            colorPalette.addView(v)
        }
    }

    private fun highlightSelected(c: Int) {
        for (i in 0 until colorPalette.childCount) {
            val v = colorPalette.getChildAt(i)
            v.scaleX = 1f
            v.scaleY = 1f
        }
    }

    private fun exportImage() {
        val bmp = canvas.exportBitmap()
        val file = File(cacheDir, "drawing_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(share, "Exportar desenho"))
    }
}
