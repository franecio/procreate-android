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

    var tool: Tool = Tool.BRUSH
    var brushColor: Int = Color.BLACK
        set(value) { field = value; drawPaint.color = value }
    var brushSize: Float = 12f
        set(value) { field = value; drawPaint.strokeWidth = value }
    var brushAlpha: Int = 255
        set(value) { field = value; drawPaint.alpha = value }

    private var startX = 0f
    private var startY = 0f
    private var lastX = 0f
    private var lastY = 0f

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
        if (tool == Tool.BRUSH || tool == Tool.ERASER) {
            canvas.drawPath(currentPath, drawPaint)
        } else if (tool == Tool.LINE) {
            canvas.drawLine(startX, startY, lastX, lastY, drawPaint)
        } else if (tool == Tool.RECT) {
            canvas.drawRect(startX, startY, lastX, lastY, drawPaint)
        } else if (tool == Tool.CIRCLE) {
            val cx = (startX + lastX) / 2f
            val cy = (startY + lastY) / 2f
            val r = Math.hypot((lastX - startX).toDouble(), (lastY - startY).toDouble()).toFloat() / 2f
            canvas.drawCircle(cx, cy, r, drawPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startX = x; startY = y; lastX = x; lastY = y
                currentPath = Path()
                drawPaint.color = if (tool == Tool.ERASER) Color.WHITE else brushColor
                drawPaint.strokeWidth = brushSize
                drawPaint.alpha = if (tool == Tool.ERASER) 255 else brushAlpha
                when (tool) {
                    Tool.BRUSH, Tool.ERASER -> currentPath.moveTo(x, y)
                    else -> {}
                }
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                lastX = x; lastY = y
                when (tool) {
                    Tool.BRUSH, Tool.ERASER -> {
                        currentPath.lineTo(x, y)
                    }
                    Tool.LINE, Tool.RECT, Tool.CIRCLE -> {
                        // preview handled in onDraw via startX/startY/x/y
                    }
                    else -> {}
                }
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                when (tool) {
                    Tool.BRUSH, Tool.ERASER -> {
                        currentPath.lineTo(x, y)
                        val stroke = Stroke(Path(currentPath), Paint(drawPaint))
                        layers[currentLayer].add(stroke)
                        undoStack.add(stroke)
                        redoStack.clear()
                    }
                    Tool.LINE -> {
                        val p = Path().apply { moveTo(startX, startY); lineTo(x, y) }
                        val stroke = Stroke(p, Paint(drawPaint))
                        layers[currentLayer].add(stroke)
                        undoStack.add(stroke)
                        redoStack.clear()
                    }
                    Tool.RECT -> {
                        val p = Path().apply { addRect(startX, startY, x, y, Path.Direction.CW) }
                        val stroke = Stroke(p, Paint(drawPaint))
                        layers[currentLayer].add(stroke)
                        undoStack.add(stroke)
                        redoStack.clear()
                    }
                    Tool.CIRCLE -> {
                        val cx = (startX + x) / 2f
                        val cy = (startY + y) / 2f
                        val r = Math.hypot((x - startX).toDouble(), (y - startY).toDouble()).toFloat() / 2f
                        val p = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
                        val stroke = Stroke(p, Paint(drawPaint))
                        layers[currentLayer].add(stroke)
                        undoStack.add(stroke)
                        redoStack.clear()
                    }
                    Tool.FILL -> {
                        // flood fill not implemented; paint rect as placeholder
                    }
                }
                currentPath = Path()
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
