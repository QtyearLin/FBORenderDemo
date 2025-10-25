package com.example.cameravideofbo

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class TestTriangleRenderer : GLSurfaceView.Renderer {
    private val TAG = "TestTriangleRenderer"
    
    private var programId = 0
    
    // 顶点坐标：一个简单的三角形
    private val triangleCoords = floatArrayOf(
        0.0f,  0.5f, 0.0f,  // 顶部
        -0.5f, -0.5f, 0.0f, // 左下
        0.5f, -0.5f, 0.0f   // 右下
    )
    
    // 顶点颜色（RGB）
    private val triangleColors = floatArrayOf(
        1.0f, 0.0f, 0.0f,  // 红色顶部
        0.0f, 1.0f, 0.0f,  // 绿色左下
        0.0f, 0.0f, 1.0f   // 蓝色右下
    )
    
    private val vertexBuffer: FloatBuffer
    private val colorBuffer: FloatBuffer
    
    init {
        // 初始化顶点缓冲区
        vertexBuffer = ByteBuffer.allocateDirect(triangleCoords.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        vertexBuffer.put(triangleCoords)
        vertexBuffer.position(0)
        
        // 初始化颜色缓冲区
        colorBuffer = ByteBuffer.allocateDirect(triangleColors.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        colorBuffer.put(triangleColors)
        colorBuffer.position(0)
    }
    
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        Log.d(TAG, "onSurfaceCreated 开始")
        
        // 设置OpenGL状态
        GLES20.glClearColor(0.1f, 0.1f, 0.3f, 1.0f) // 深蓝色背景
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        
        // 创建着色器程序
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER_CODE)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_CODE)
        
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vertexShader)
        GLES20.glAttachShader(programId, fragmentShader)
        GLES20.glLinkProgram(programId)
        
        // 检查程序链接状态
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] != GLES20.GL_TRUE) {
            Log.e(TAG, "着色器程序链接失败: " + GLES20.glGetProgramInfoLog(programId))
            GLES20.glDeleteProgram(programId)
            programId = 0
        } else {
            Log.d(TAG, "着色器程序链接成功，程序ID: $programId")
        }
        
        Log.d(TAG, "onSurfaceCreated 完成")
    }
    
    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        Log.d(TAG, "onSurfaceChanged: $width x $height")
        GLES20.glViewport(0, 0, width, height)
    }
    
    override fun onDrawFrame(gl: GL10?) {
        Log.d(TAG, "onDrawFrame 开始")
        
        // 清屏为深蓝色背景
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        Log.d(TAG, "清屏完成，背景已设置为深蓝色")
        
        // 检查程序是否有效
        if (programId == 0) {
            Log.e(TAG, "着色器程序ID无效: $programId")
            return
        }
        
        try {
            // 使用着色器程序
            Log.d(TAG, "激活着色器程序: $programId")
            GLES20.glUseProgram(programId)
            
            // 检查着色器程序是否成功激活
            val currentProgram = IntArray(1)
            GLES20.glGetIntegerv(GLES20.GL_CURRENT_PROGRAM, currentProgram, 0)
            Log.d(TAG, "当前激活的程序: ${currentProgram[0]}")
            
            // 设置顶点坐标
            val positionHandle = GLES20.glGetAttribLocation(programId, "aPosition")
            Log.d(TAG, "aPosition位置: $positionHandle")
            if (positionHandle >= 0) {
                GLES20.glEnableVertexAttribArray(positionHandle)
                GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer)
                Log.d(TAG, "顶点坐标设置完成")
            }
            
            // 设置顶点颜色
            val colorHandle = GLES20.glGetAttribLocation(programId, "aColor")
            Log.d(TAG, "aColor位置: $colorHandle")
            if (colorHandle >= 0) {
                GLES20.glEnableVertexAttribArray(colorHandle)
                GLES20.glVertexAttribPointer(colorHandle, 3, GLES20.GL_FLOAT, false, 0, colorBuffer)
                Log.d(TAG, "顶点颜色设置完成")
            }
            
            // 检查OpenGL状态错误
            var error = GLES20.glGetError()
            if (error != GLES20.GL_NO_ERROR) {
                Log.e(TAG, "绘制前错误: $error")
            }
            
            // 绘制三角形
            Log.d(TAG, "开始绘制三角形")
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)
            Log.d(TAG, "绘制完成")
            
            // 检查绘制错误
            error = GLES20.glGetError()
            if (error != GLES20.GL_NO_ERROR) {
                Log.e(TAG, "绘制错误: $error")
            }
            
            // 清理
            if (positionHandle >= 0) GLES20.glDisableVertexAttribArray(positionHandle)
            if (colorHandle >= 0) GLES20.glDisableVertexAttribArray(colorHandle)
            Log.d(TAG, "清理完成")
            
        } catch (e: Exception) {
            Log.e(TAG, "渲染异常: ${e.message}", e)
        }
        Log.d(TAG, "onDrawFrame 结束")
    }
    
    private fun loadShader(type: Int, shaderCode: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) {
            Log.e(TAG, "创建着色器失败")
            return 0
        }
        
        GLES20.glShaderSource(shader, shaderCode)
        GLES20.glCompileShader(shader)
        
        // 检查编译状态
        val compileStatus = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] != GLES20.GL_TRUE) {
            Log.e(TAG, "着色器编译失败: " + GLES20.glGetShaderInfoLog(shader))
            GLES20.glDeleteShader(shader)
            return 0
        }
        
        Log.d(TAG, "着色器编译成功: ${if (type == GLES20.GL_VERTEX_SHADER) "顶点着色器" else "片段着色器"}")
        return shader
    }
    
    companion object {
        private const val VERTEX_SHADER_CODE = """
            attribute vec4 aPosition;
            attribute vec3 aColor;
            varying vec3 vColor;
            void main() {
                vColor = aColor;
                gl_Position = aPosition;
            }
        """
        
        private const val FRAGMENT_SHADER_CODE = """
            precision mediump float;
            varying vec3 vColor;
            void main() {
                gl_FragColor = vec4(vColor, 1.0);
            }
        """
    }
}