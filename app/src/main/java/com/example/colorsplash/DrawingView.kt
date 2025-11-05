package com.example.colorsplash

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View

// Custom View class that lets the user draw on screen
class DrawingView(context: Context, attrs: AttributeSet) : View(context, attrs) {

    // Class used to represent a single finger stroke (path) with its own color and brush size
    internal inner class FingerPath(var color: Int, var brushThickness: Float) : Path()

    // The current path being drawn
    private lateinit var drawPath: FingerPath

    // Paint used for drawing on the canvas bitmap (defines "how" to draw)
    private lateinit var drawPaint: Paint

    // Paint used when drawing the bitmap onto the view canvas
    private lateinit var canvasPaint: Paint

    // The drawing color (default: black)
    private var color = Color.BLACK

    // The off-screen canvas and bitmap that store what’s been drawn
    private lateinit var canvas: Canvas
    private lateinit var canvasBitmap: Bitmap

    // The thickness of the brush
    private var brushSize: Float = 0.toFloat()

    private val paths = mutableListOf<FingerPath>()

    // Initialization block
    init {
        setUpDrawing()
    }
    internal fun getBrushSize() : Float = brushSize
    internal fun getColor() : Int = color

    // Called when the view size changes (e.g., when first created or rotated)
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // Create a new bitmap with the new width/height
        canvasBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        // Create a canvas to draw on that bitmap
        canvas = Canvas(canvasBitmap)
    }

    // Handles user touch input for drawing
    override fun onTouchEvent(event: MotionEvent?): Boolean {
        val touchX = event?.x
        val touchY = event?.y

        when (event?.action) {
            // When user first touches the screen
            MotionEvent.ACTION_DOWN -> {
                drawPath.color = color
                drawPath.brushThickness = brushSize
                // Start a new path at the touched point
                drawPath.reset()
                drawPath.moveTo(touchX!!, touchY!!)
            }

            // When user moves their finger
            MotionEvent.ACTION_MOVE -> {
                // Draw a line from previous point to current touch position
                drawPath.lineTo(touchX!!, touchY!!)
            }

            // When user lifts their finger
            MotionEvent.ACTION_UP -> {
                // Start a new path for the next stroke
                drawPath = FingerPath(color, brushSize)
                paths.add(drawPath)
            }

            else -> return false
        }
        // Redraw the view
        invalidate() // refresh the layout
        return true
    }

    // Draw everything on the screen
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Draw the existing canvas bitmap first
        canvas.drawBitmap(canvasBitmap, 0f, 0f, canvasPaint)

        for(path in paths){
            drawPaint.strokeWidth = path.brushThickness
            drawPaint.color = path.color
            canvas?.drawPath(path,drawPaint)
        }

        // If there is a path currently being drawn, draw it on top
        if (!drawPath.isEmpty) {
            drawPaint.strokeWidth = drawPath.brushThickness
            drawPaint.color = drawPath.color
            canvas.drawPath(drawPath, drawPaint)
        }
    }

    // Sets up initial paint and brush settings
    private fun setUpDrawing() {
        drawPaint = Paint()
        drawPath = FingerPath(color, brushSize)
        drawPaint.color = color
        drawPaint.style = Paint.Style.STROKE   // outline style (not fill)
        drawPaint.strokeJoin = Paint.Join.ROUND
        drawPaint.strokeCap = Paint.Cap.ROUND  // smooth edges for brush
        canvasPaint = Paint(Paint.DITHER_FLAG) // for better color blending
        brushSize = 20.toFloat()               // default brush size
    }

    internal fun changeBrushSize(newSize : Float){
        brushSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            newSize ,
            resources.displayMetrics
        )

        drawPaint.strokeWidth = brushSize
    }

    internal fun changeColor(newColor : Any){
        if(newColor is String){
            color = Color.parseColor(newColor)
            drawPaint.color = color
        }
        else{
            color = newColor as Int
            drawPaint.color = color
        }

    }

    internal fun undoButton(){
        if(paths.size > 0){
            paths.removeAt(paths.size - 1)
            invalidate()
        }
    }
}
