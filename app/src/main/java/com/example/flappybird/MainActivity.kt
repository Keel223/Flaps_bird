package com.example.flappybird

import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.appcompat.app.AppCompatActivity
import kotlin.random.Random

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
        setContentView(GameView(this))
    }
}

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {
    private lateinit var gameThread: GameThread
    private val bird = Bird()
    private val pipes = mutableListOf<Pipe>()
    private var score = 0
    private var gameOver = false
    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 60f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.LEFT
    }
    private val pipePaint = Paint().apply {
        color = Color.rgb(110, 200, 110)
    }
    private val birdPaint = Paint().apply {
        color = Color.YELLOW
    }
    private var lastPipeTime = 0L
    private val pipeInterval = 1800L

    init {
        holder.addCallback(this)
    }

    inner class Bird {
        var x = 200f
        var y = 500f
        var velocity = 0f
        val radius = 50f

        fun update() {
            velocity += 0.8f
            y += velocity
            
            if (y < radius) {
                y = radius
                velocity = 0f
            }
            if (y > height - radius) {
                gameOver = true
            }
        }

        fun flap() {
            velocity = -20f
        }

        fun draw(canvas: Canvas) {
            canvas.drawCircle(x, y, radius, birdPaint)
            canvas.drawCircle(x + 20, y - 15, 10f, Paint().apply { color = Color.BLACK })
            canvas.drawRect(x + 40, y - 10, x + 80, y + 10, Paint().apply { color = Color.RED })
        }

        fun reset() {
            x = 200f
            y = height / 2f
            velocity = 0f
        }
    }

    inner class Pipe(var x: Float) {
        val width = 120f
        var gapY = Random.nextInt(400, height - 400).toFloat()
        val gapHeight = 500f
        val speed = 12f
        
        fun update() {
            x -= speed
            
            val birdRight = bird.x + bird.radius
            val birdLeft = bird.x - bird.radius
            val pipeRight = x + width
            
            if (birdRight > x && birdLeft < pipeRight) {
                if (bird.y - bird.radius < gapY || bird.y + bird.radius > gapY + gapHeight) {
                    gameOver = true
                }
            }
            
            if (x + width < bird.x && !passed) {
                score++
                passed = true
            }
        }
        
        var passed = false
        
        fun draw(canvas: Canvas) {
            canvas.drawRect(x, 0f, x + width, gapY, pipePaint)
            canvas.drawRect(x, gapY + gapHeight, x + width, height.toFloat(), pipePaint)
            val capPaint = Paint().apply { color = Color.rgb(100, 180, 100) }
            canvas.drawRect(x - 10, gapY - 50, x + width + 10, gapY, capPaint)
            canvas.drawRect(x - 10, gapY + gapHeight, x + width + 10, gapY + gapHeight + 50, capPaint)
        }
    }

    inner class GameThread(private val surfaceHolder: SurfaceHolder) : Thread() {
        private var running = true
        
        override fun run() {
            while (running) {
                update()
                draw()
                try {
                    sleep(16)
                } catch (e: InterruptedException) {
                    e.printStackTrace()
                }
            }
        }
        
        fun stopThread() {
            running = false
            try {
                join()
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        gameThread = GameThread(holder)
        gameThread.start()
        bird.reset()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        gameThread.stopThread()
    }

    private fun update() {
        if (gameOver) return
        
        bird.update()
        
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastPipeTime > pipeInterval) {
            pipes.add(Pipe(width.toFloat()))
            lastPipeTime = currentTime
        }
        
        val iterator = pipes.iterator()
        while (iterator.hasNext()) {
            val pipe = iterator.next()
            pipe.update()
            if (pipe.x < -pipe.width) {
                iterator.remove()
            }
        }
    }

    private fun draw() {
        var canvas: Canvas? = null
        try {
            canvas = holder.lockCanvas()
            if (canvas != null) {
                canvas.drawColor(Color.rgb(135, 206, 235))
                
                val cloudPaint = Paint().apply { color = Color.WHITE }
                canvas.drawCircle(300f, 200f, 60f, cloudPaint)
                canvas.drawCircle(380f, 180f, 50f, cloudPaint)
                canvas.drawCircle(450f, 220f, 70f, cloudPaint)
                
                canvas.drawRect(0f, height - 100f, width.toFloat(), height.toFloat(), 
                    Paint().apply { color = Color.rgb(139, 69, 19) })
                
                bird.draw(canvas)
                
                for (pipe in pipes) {
                    pipe.draw(canvas)
                }
                
                canvas.drawText("Score: $score", 50f, 150f, textPaint)
                
                if (gameOver) {
                    val gameOverPaint = Paint().apply {
                        color = Color.RED
                        textSize = 100f
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    val restartPaint = Paint().apply {
                        color = Color.WHITE
                        textSize = 50f
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText("GAME OVER", width / 2f, height / 2f - 50, gameOverPaint)
                    canvas.drawText("Tap to restart", width / 2f, height / 2f + 50, restartPaint)
                }
            }
        } finally {
            if (canvas != null) {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (gameOver) {
                    resetGame()
                } else {
                    bird.flap()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun resetGame() {
        bird.reset()
        pipes.clear()
        score = 0
        gameOver = false
        lastPipeTime = System.currentTimeMillis()
    }
}
