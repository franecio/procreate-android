package com.procreate.android

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class DrawingView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    data class Stroke(val path: Path, val paint: Paint)

    private val layers = mutableListOf<MutableList<Stroke>>()
    private var currentLayer = 0

    private var drawPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 12f
        isAntiAlias = true
        alpha = 255
    }

    private var currentPath = Path()
    private var currentStroke: Stroke? = null
    private var undoStack = mutableListOf<Stroke>()
    private var redoStack = mutableListOf<Stroke>()

    var brushColor: Int = Color.BLACK
        set(value) { field = value; drawPaint.color = value }
    var brushSize: Float = 12f
        set(value) { field = value; drawPaint.strokeWidth = value }
    var brushAlpha: Int = 255
        set(value) { field = value; drawPaint.alpha = value }

    init {
        layers.add(mutableListOf())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.WHITE)
        for (layer in layers) {
            for (stroke in layer) {
                canvas.drawPath(stroke.path, stroke.paint)
            }
        }
        if (currentStroke != null) {
            canvas.drawPath(currentPath, drawPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                currentPath = Path()
                currentPath.moveTo(x, y)
                drawPaint.color = brushColor
                drawPaint.strokeWidth = brushSize
                drawPaint.alpha = brushAlpha
                currentStroke = Stroke(Path(currentPath), Paint(drawPaint))
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                currentPath.lineTo(x, y)
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                currentPath.lineTo(x, y)
                val stroke = Stroke(Path(currentPath), Paint(drawPaint))
                layers[currentLayer].add(stroke)
                undoStack.add(stroke)
                redoStack.clear()
                currentStroke = null
                invalidate()
            }
        }
        return true
    }

    fun undo() {
        if (layers[currentLayer].isNotEmpty()) {
            val last = layers[currentLayer].removeAt(layers[currentLayer].size - 1)
            undoStack.remove(last)
            redoStack.add(last)
            invalidate()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val stroke = redoStack.removeAt(redoStack.size - 1)
            layers[currentLayer].add(stroke)
            undoStack.add(stroke)
            invalidate()
        }
    }

    fun clear() {
        layers[currentLayer].clear()
        undoStack.clear()
        redoStack.clear()
        invalidate()
    }

    fun addLayer() {
        layers.add(mutableListOf())
        currentLayer = layers.size - 1
    }

    fun selectLayer(index: Int) {
        if (index in layers.indices) currentLayer = index
    }

    fun layerCount(): Int = layers.size
    fun currentLayerIndex(): Int = currentLayer

    fun exportBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        draw(c)
        return bmp
    }
}
