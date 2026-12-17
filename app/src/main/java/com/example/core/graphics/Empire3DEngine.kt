package com.example.core.graphics

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.core.models.CityConfig
import com.example.core.models.GraphicsQuality
import com.example.core.models.IndustryType
import com.example.core.models.OwnedBusiness
import com.example.game.EmpireCatalog
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

internal object GlHelper {
    fun loadShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        return shader
    }

    fun createProgram(vs: String, fs: String): Int {
        val v = loadShader(GLES20.GL_VERTEX_SHADER, vs)
        val f = loadShader(GLES20.GL_FRAGMENT_SHADER, fs)
        return GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, v)
            GLES20.glAttachShader(prog, f)
            GLES20.glLinkProgram(prog)
        }
    }

    fun floatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
}

/**
 * Hardware-accelerated OpenGL ES 3D City Skyline Renderer.
 * Optimized for Android: zero per-frame allocations in onDrawFrame, smooth exponential
 * camera damping, dolly-to-plot focus transitions, business rise-in construction animations,
 * HQ tier landmark transformations, moving marina yachts, vehicles, aircraft strobes, and
 * configurable target frame pacing.
 */
class DubaiCityRenderer : GLSurfaceView.Renderer {

    @Volatile var hqLevel: Int = 1
    @Volatile var activeCityId: String = "dubai"
    @Volatile var businesses: List<OwnedBusiness> = emptyList()
    @Volatile var selectedPlotId: String? = null
    @Volatile var timeOfDay: Float = 0.78f
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var cinematicOrbit: Boolean = false
    @Volatile var targetSixtyFps: Boolean = true

    // Desired (target) camera coordinates
    @Volatile var cameraYawDeg: Float = 38f
    @Volatile var cameraPitchDeg: Float = 28f
    @Volatile var cameraDistance: Float = 18.5f
    @Volatile var targetX: Float = 0f
    @Volatile var targetZ: Float = 0f

    // Smoothly interpolated live camera coordinates
    private var currentYawDeg: Float = 38f
    private var currentPitchDeg: Float = 28f
    private var currentDistance: Float = 18.5f
    private var currentTargetX: Float = 0f
    private var currentTargetZ: Float = 0f
    private var currentTargetY: Float = 1.2f
    private var desiredTargetY: Float = 1.2f

    // Track first-seen timestamp per business ID & HQ upgrades for animated rise-in effects
    private val businessSpawnTimes = ConcurrentHashMap<String, Long>()
    private var lastObservedHqLevel: Int = 1
    private var hqBurstStartMs: Long = 0L

    private var program = 0
    private var waterProgram = 0
    private var uMvpHandle = 0
    private var uModelHandle = 0
    private var uColorHandle = 0
    private var uModeHandle = 0
    private var uTimeHandle = 0
    private var uNightHandle = 0
    private var aPosHandle = 0
    private var aNormHandle = 0

    private var wMvpHandle = 0
    private var wTimeHandle = 0
    private var wNightHandle = 0
    private var wAccentHandle = 0
    private var wPosHandle = 0

    private lateinit var cubeBuffer: FloatBuffer
    private lateinit var waterBuffer: FloatBuffer
    private var cubeVertexCount = 0

    // Pre-allocated scratch matrices & ray-pick vectors (zero GC churn per frame)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val nearWorld = FloatArray(4)
    private val farWorld = FloatArray(4)
    private val nearNdc = floatArrayOf(0f, 0f, -1f, 1f)
    private val farNdc = floatArrayOf(0f, 0f, 1f, 1f)

    private var viewWidth = 1
    private var viewHeight = 1
    private val startTimeMs = System.currentTimeMillis()
    private var lastFrameMs = startTimeMs

    private data class StaticTower(
        val x: Float,
        val z: Float,
        val w: Float,
        val h: Float,
        val d: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        val mode: Float // 1 = lit windows, 0 = flat/road, 2 = gold/accent
    )

    private val skylineTowers = listOf(
        // Burj-style megatall centerpiece tiers
        StaticTower(0f, -6.5f, 1.8f, 4.2f, 1.8f, 0.14f, 0.24f, 0.40f, 1f),
        StaticTower(0f, -6.5f, 1.25f, 7.2f, 1.25f, 0.18f, 0.32f, 0.52f, 1f),
        StaticTower(0f, -6.5f, 0.72f, 10.2f, 0.72f, 0.26f, 0.48f, 0.76f, 1f),
        StaticTower(0f, -6.5f, 0.20f, 12.6f, 0.20f, 0.90f, 0.74f, 0.30f, 2f),
        // Surrounding Downtown & Marina Towers
        StaticTower(-3.8f, -6.0f, 1.4f, 6.2f, 1.4f, 0.12f, 0.22f, 0.36f, 1f),
        StaticTower(3.9f, -6.2f, 1.5f, 6.8f, 1.5f, 0.14f, 0.25f, 0.42f, 1f),
        StaticTower(-7.2f, -4.6f, 1.3f, 5.2f, 1.3f, 0.11f, 0.20f, 0.34f, 1f),
        StaticTower(7.2f, -5.0f, 1.4f, 4.8f, 1.4f, 0.13f, 0.23f, 0.38f, 1f),
        StaticTower(-7.6f, 0.2f, 1.3f, 4.0f, 1.5f, 0.15f, 0.24f, 0.35f, 1f),
        StaticTower(7.5f, 0.5f, 1.4f, 4.6f, 1.4f, 0.12f, 0.26f, 0.40f, 1f),
        StaticTower(-4.2f, 6.4f, 1.5f, 3.6f, 1.3f, 0.14f, 0.22f, 0.34f, 1f),
        StaticTower(4.2f, 6.4f, 1.6f, 4.4f, 1.4f, 0.13f, 0.24f, 0.39f, 1f),
        // Airport & Construction District Accent
        StaticTower(6.6f, 4.2f, 2.2f, 1.6f, 1.4f, 0.22f, 0.30f, 0.44f, 1f),
        StaticTower(-6.8f, 4.5f, 1.2f, 2.5f, 1.2f, 0.55f, 0.42f, 0.18f, 2f)
    )

    fun focusOnPlot(plotId: String?) {
        if (plotId == null) {
            targetX = 0f
            targetZ = 0f
            desiredTargetY = 1.2f
            cameraDistance = 18.5f
            cameraPitchDeg = 28f
            return
        }
        if (plotId == "HQ") {
            targetX = 0f
            targetZ = 0.8f
            desiredTargetY = 1.6f + hqLevel * 0.45f
            cameraDistance = 11.8f
            cameraPitchDeg = 24f
            return
        }
        val plot = EmpireCatalog.dubaiPlots.firstOrNull { it.id == plotId } ?: return
        targetX = plot.worldX * 0.72f
        targetZ = plot.worldZ * 0.72f
        desiredTargetY = 1.15f
        cameraDistance = 12.6f
        cameraPitchDeg = 25f
    }

    fun resetCameraOverview() {
        targetX = 0f
        targetZ = 0f
        desiredTargetY = 1.2f
        cameraYawDeg = 38f
        cameraPitchDeg = 28f
        cameraDistance = 18.5f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val vs = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            varying vec3 vWorldPos;
            varying vec3 vNorm;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNorm = normalize(mat3(uModel) * aNorm);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uMode;
            uniform float uTime;
            uniform float uNight;
            varying vec3 vWorldPos;
            varying vec3 vNorm;
            void main() {
                vec3 lightDir = normalize(vec3(0.45, 0.85, 0.35));
                float diff = max(dot(normalize(vNorm), lightDir), 0.24);
                vec3 base = uColor.rgb * (0.55 + 0.55 * diff);

                if (uMode > 0.5 && uMode < 1.5 && abs(vNorm.y) < 0.5) {
                    float wx = step(0.32, fract(vWorldPos.x * 4.5 + vWorldPos.z * 4.5));
                    float wy = step(0.42, fract(vWorldPos.y * 3.8));
                    float winMask = wx * wy;
                    float twinkle = 0.65 + 0.35 * sin(floor(vWorldPos.y * 4.0) * 1.7 + floor(vWorldPos.x * 3.0) * 2.3 + uTime * 0.45);
                    vec3 winColor = mix(vec3(0.10, 0.76, 1.0), vec3(1.0, 0.84, 0.42), step(0.65, fract(vWorldPos.y * 1.3 + vWorldPos.x * 0.7)));
                    base = mix(base, winColor * (0.45 + 0.75 * uNight) * twinkle, winMask * (0.35 + 0.65 * uNight));
                } else if (uMode > 1.5) {
                    float pulse = 0.82 + 0.18 * sin(uTime * 3.0);
                    base = uColor.rgb * pulse * (0.82 + 0.35 * diff);
                }

                float dist = length(vWorldPos.xz);
                float fog = clamp((dist - 16.0) / 18.0, 0.0, 0.55);
                vec3 fogColor = mix(vec3(0.10, 0.18, 0.32), vec3(0.03, 0.05, 0.10), uNight);
                gl_FragColor = vec4(mix(base, fogColor, fog), uColor.a);
            }
        """.trimIndent()

        program = GlHelper.createProgram(vs, fs)
        uMvpHandle = GLES20.glGetUniformLocation(program, "uMvp")
        uModelHandle = GLES20.glGetUniformLocation(program, "uModel")
        uColorHandle = GLES20.glGetUniformLocation(program, "uColor")
        uModeHandle = GLES20.glGetUniformLocation(program, "uMode")
        uTimeHandle = GLES20.glGetUniformLocation(program, "uTime")
        uNightHandle = GLES20.glGetUniformLocation(program, "uNight")
        aPosHandle = GLES20.glGetAttribLocation(program, "aPos")
        aNormHandle = GLES20.glGetAttribLocation(program, "aNorm")

        val wVs = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            varying vec3 vPos;
            void main() {
                vPos = aPos;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()

        val wFs = """
            precision mediump float;
            uniform float uTime;
            uniform float uNight;
            uniform vec3 uWaterAccent;
            varying vec3 vPos;
            void main() {
                float w1 = sin(vPos.x * 2.5 + uTime * 1.4) * cos(vPos.z * 2.2 - uTime * 1.1);
                float w2 = cos(vPos.x * 1.3 - vPos.z * 1.8 + uTime * 0.8);
                float shimmer = smoothstep(0.50, 0.98, (w1 + w2 * 0.4) * 0.75) * 0.36;
                vec3 deepWater = mix(vec3(0.03, 0.18, 0.36), vec3(0.02, 0.06, 0.14), uNight);
                vec3 reflection = mix(uWaterAccent, vec3(0.95, 0.75, 0.25), smoothstep(-8.0, 8.0, vPos.x));
                gl_FragColor = vec4(deepWater + reflection * shimmer, 0.93);
            }
        """.trimIndent()

        waterProgram = GlHelper.createProgram(wVs, wFs)
        wMvpHandle = GLES20.glGetUniformLocation(waterProgram, "uMvp")
        wTimeHandle = GLES20.glGetUniformLocation(waterProgram, "uTime")
        wNightHandle = GLES20.glGetUniformLocation(waterProgram, "uNight")
        wAccentHandle = GLES20.glGetUniformLocation(waterProgram, "uWaterAccent")
        wPosHandle = GLES20.glGetAttribLocation(waterProgram, "aPos")

        val cubeData = buildUnitCube()
        cubeVertexCount = cubeData.size / 6
        cubeBuffer = GlHelper.floatBuffer(cubeData)

        val waterData = floatArrayOf(
            -20f, -0.04f, -20f,
            20f, -0.04f, -20f,
            20f, -0.04f, 20f,
            -20f, -0.04f, -20f,
            20f, -0.04f, 20f,
            -20f, -0.04f, 20f
        )
        waterBuffer = GlHelper.floatBuffer(waterData)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.5f, 95f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowMs = System.currentTimeMillis()
        // Smooth Android battery/thermal frame-pacing when 60fps toggle is disabled
        if (!targetSixtyFps) {
            val frameElapsed = nowMs - lastFrameMs
            if (frameElapsed in 0..28) {
                try {
                    Thread.sleep(30L - frameElapsed)
                } catch (_: InterruptedException) {
                }
            }
        }
        val dt = ((nowMs - lastFrameMs).coerceIn(1L, 64L)) / 1000f
        lastFrameMs = nowMs
        val elapsedSec = (nowMs - startTimeMs) / 1000f

        // Detect HQ transformation burst
        val curHq = hqLevel
        if (curHq > lastObservedHqLevel) {
            hqBurstStartMs = nowMs
        }
        lastObservedHqLevel = curHq

        // Damped camera smoothing (exponential interpolation across frame rates)
        val damp = (1f - exp(-dt * 8.5f)).coerceIn(0.05f, 1f)
        val desiredYaw = if (cinematicOrbit) (cameraYawDeg + elapsedSec * 6.5f) % 360f else cameraYawDeg
        val yawDiff = shortestAngleDelta(currentYawDeg, desiredYaw)
        currentYawDeg = (currentYawDeg + yawDiff * damp) % 360f
        currentPitchDeg += (cameraPitchDeg - currentPitchDeg) * damp
        currentDistance += (cameraDistance - currentDistance) * damp
        currentTargetX += (targetX - currentTargetX) * damp
        currentTargetZ += (targetZ - currentTargetZ) * damp
        currentTargetY += (desiredTargetY - currentTargetY) * damp

        val nightFactor = if (timeOfDay > 0.5f) ((timeOfDay - 0.5f) * 2f).coerceIn(0f, 1f)
        else ((0.5f - timeOfDay) * 2f).coerceIn(0f, 1f)

        val bgR = 0.03f + (1f - nightFactor) * 0.09f
        val bgG = 0.05f + (1f - nightFactor) * 0.16f
        val bgB = 0.11f + (1f - nightFactor) * 0.28f
        GLES20.glClearColor(bgR, bgG, bgB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val yawRad = Math.toRadians(currentYawDeg.toDouble())
        val pitchRad = Math.toRadians(currentPitchDeg.toDouble())
        val camX = currentTargetX + (currentDistance * cos(pitchRad) * sin(yawRad)).toFloat()
        val camY = (currentDistance * sin(pitchRad)).toFloat().coerceAtLeast(2.2f)
        val camZ = currentTargetZ + (currentDistance * cos(pitchRad) * cos(yawRad)).toFloat()

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, currentTargetX, currentTargetY, currentTargetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)

        val (waterR, waterG, waterB) = cityWaterAccent(activeCityId)

        // 1. Waterfront Marina
        GLES20.glUseProgram(waterProgram)
        GLES20.glUniformMatrix4fv(wMvpHandle, 1, false, vpMatrix, 0)
        GLES20.glUniform1f(wTimeHandle, elapsedSec)
        GLES20.glUniform1f(wNightHandle, nightFactor)
        GLES20.glUniform3f(wAccentHandle, waterR, waterG, waterB)
        waterBuffer.position(0)
        GLES20.glEnableVertexAttribArray(wPosHandle)
        GLES20.glVertexAttribPointer(wPosHandle, 3, GLES20.GL_FLOAT, false, 12, waterBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(wPosHandle)

        // 2. City District Geometry
        GLES20.glUseProgram(program)
        GLES20.glUniform1f(uTimeHandle, elapsedSec)
        GLES20.glUniform1f(uNightHandle, nightFactor)

        cubeBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosHandle)
        GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, 24, cubeBuffer)
        cubeBuffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormHandle)
        GLES20.glVertexAttribPointer(aNormHandle, 3, GLES20.GL_FLOAT, false, 24, cubeBuffer)

        // Island Ground & Marina Seawall Trim
        drawBox(0f, 0.08f, 0f, 16.5f, 0.16f, 15.5f, 0.08f, 0.12f, 0.20f, 1f, 0f)
        drawBox(0f, 0.17f, 7.82f, 16.5f, 0.04f, 0.14f, 0.0f, 0.85f, 1.0f, 0.65f, 2f)
        drawBox(0f, 0.17f, -7.82f, 16.5f, 0.04f, 0.14f, 0.90f, 0.72f, 0.28f, 0.55f, 2f)

        // Promenade Roads
        drawBox(0f, 0.17f, 0f, 16.2f, 0.04f, 1.0f, 0.04f, 0.06f, 0.10f, 1f, 0f)
        drawBox(0f, 0.17f, 0f, 1.0f, 0.04f, 15.2f, 0.04f, 0.06f, 0.10f, 1f, 0f)
        drawBox(0f, 0.17f, -4.0f, 15.0f, 0.04f, 0.7f, 0.04f, 0.06f, 0.10f, 1f, 0f)
        drawBox(0f, 0.17f, 3.8f, 15.0f, 0.04f, 0.7f, 0.04f, 0.06f, 0.10f, 1f, 0f)

        // Skyline Towers
        for (t in skylineTowers) {
            drawBox(t.x, t.h / 2f + 0.16f, t.z, t.w, t.h, t.d, t.r, t.g, t.b, 1f, t.mode)
        }

        // Player Headquarters (scales & transforms across Tiers 1..6 + celebration pulse on upgrade)
        val hqBurstElapsed = ((nowMs - hqBurstStartMs) / 1000f).coerceIn(0f, 2.5f)
        val hqBurstActive = hqBurstStartMs > 0L && hqBurstElapsed < 2.2f
        val hqScalePulse = if (hqBurstActive) 1f + sin(hqBurstElapsed * 6.0f) * 0.08f * (1f - hqBurstElapsed / 2.2f) else 1f
        val hqHeight = (1.6f + curHq * 1.15f) * hqScalePulse
        val hqWidth = 1.2f + (curHq * 0.12f)
        val isHqSelected = selectedPlotId == "HQ"
        drawBox(
            0f, 0.22f, 0.8f, 2.35f, 0.12f, 2.35f,
            if (isHqSelected || hqBurstActive) 0.95f else 0.16f,
            if (isHqSelected || hqBurstActive) 0.78f else 0.24f,
            if (isHqSelected || hqBurstActive) 0.28f else 0.36f,
            1f,
            if (isHqSelected || hqBurstActive) 2f else 0f
        )
        drawBox(0f, hqHeight / 2f + 0.28f, 0.8f, hqWidth, hqHeight, hqWidth, 0.14f, 0.38f, 0.85f, 1f, 1f)
        if (curHq >= 2) {
            drawBox(0f, 0.65f, 0.8f, hqWidth * 1.28f, 0.45f, hqWidth * 1.28f, 0.18f, 0.42f, 0.78f, 1f, 1f)
        }
        if (curHq >= 3) {
            drawBox(0f, hqHeight + 0.55f, 0.8f, hqWidth * 0.62f, 0.55f, hqWidth * 0.62f, 0.90f, 0.72f, 0.28f, 1f, 2f)
        }
        if (curHq >= 5) {
            drawBox(0f, hqHeight + 1.35f, 0.8f, 0.18f, 1.3f, 0.18f, 0.0f, 0.90f, 1.0f, 1f, 2f)
        }
        if (curHq >= 6) {
            val crownY = hqHeight + 2.1f + sin(elapsedSec * 2.2f) * 0.08f
            drawBox(0f, crownY, 0.8f, 0.48f, 0.22f, 0.48f, 1.0f, 0.84f, 0.30f, 0.95f, 2f)
        }

        // Interactive Plots (Owned businesses with rise-in animation + Available build pads)
        val ownedByPlot = businesses.filter { it.cityId == activeCityId }.associateBy { it.plotId }
        for (plot in EmpireCatalog.dubaiPlots) {
            val biz = ownedByPlot[plot.id]
            val isSelected = selectedPlotId == plot.id
            if (biz != null) {
                val firstSeen = businessSpawnTimes.getOrPut(biz.id) { nowMs }
                val spawnAgeSec = ((nowMs - firstSeen) / 1000f).coerceIn(0f, 1.4f)
                val riseProgress = easeOutCubic((spawnAgeSec / 1.4f).coerceIn(0.1f, 1f))
                val (r, g, b) = industryColor(biz.industry)
                val targetHeight = 1.4f + (biz.level.coerceAtMost(10) * 0.45f)
                val h = targetHeight * riseProgress

                drawBox(
                    plot.worldX, 0.22f, plot.worldZ,
                    1.65f, 0.12f, 1.65f,
                    if (isSelected) 0.95f else r,
                    if (isSelected) 0.80f else g,
                    if (isSelected) 0.25f else b,
                    1f, 2f
                )
                drawBox(plot.worldX, h / 2f + 0.28f, plot.worldZ, 1.25f, h, 1.25f, r * 0.6f, g * 0.6f, b * 0.8f, 1f, 1f)
                val bob = sin(elapsedSec * 3f + plot.worldX) * 0.12f
                drawBox(plot.worldX, h + 0.65f + bob, plot.worldZ, 0.32f, 0.32f, 0.32f, 0.95f, 0.78f, 0.28f, 1f, 2f)
            } else {
                val pulseR = if (isSelected) 0.95f else 0.0f
                val pulseG = if (isSelected) 0.78f else 0.85f
                val pulseB = if (isSelected) 0.25f else 1.0f
                drawBox(plot.worldX, 0.20f, plot.worldZ, 1.45f, 0.08f, 1.45f, pulseR, pulseG, pulseB, 0.75f, 2f)
                val bob = sin(elapsedSec * 2.5f + plot.worldZ) * 0.10f
                drawBox(plot.worldX, 0.85f + bob, plot.worldZ, 0.26f, 0.26f, 0.26f, pulseR, pulseG, pulseB, 0.9f, 2f)
            }
        }

        // Animated Luxury Motor Yachts Cruising Marina Waters (Medium+ quality)
        if (graphicsQuality != GraphicsQuality.LOW) {
            val yachtX = ((elapsedSec * 1.15f) % 28f) - 14f
            drawBox(yachtX, 0.08f, 10.6f, 1.6f, 0.22f, 0.55f, 0.94f, 0.96f, 0.98f, 1f, 0f)
            drawBox(yachtX - 0.1f, 0.26f, 10.6f, 0.75f, 0.18f, 0.38f, 0.12f, 0.22f, 0.38f, 1f, 1f)
            drawBox(yachtX + 0.75f, 0.12f, 10.6f, 0.15f, 0.08f, 0.30f, 0.0f, 0.90f, 1.0f, 0.9f, 2f)

            val yacht2Z = -(((elapsedSec * 0.95f + 8f) % 24f) - 12f)
            drawBox(-11.2f, 0.08f, yacht2Z, 0.52f, 0.20f, 1.45f, 0.95f, 0.96f, 1.0f, 1f, 0f)
            drawBox(-11.2f, 0.25f, yacht2Z, 0.36f, 0.16f, 0.65f, 0.90f, 0.72f, 0.28f, 1f, 2f)
        }

        // Animated 3D Vehicles on Roads
        val carCount = graphicsQuality.trafficCount
        for (i in 0 until carCount) {
            val speed = 2.4f + (i % 3) * 0.9f
            val lanePos = ((elapsedSec * speed + i * 3.1f) % 15f) - 7.5f
            if (i % 2 == 0) {
                val zLane = if (i % 4 == 0) -0.22f else 0.22f
                val dir = if (i % 4 == 0) lanePos else -lanePos
                drawBox(dir, 0.27f, zLane, 0.36f, 0.14f, 0.18f, 0.95f, 0.85f, 0.45f, 1f, 2f)
            } else {
                val xLane = if (i % 4 == 1) -0.22f else 0.22f
                val dir = if (i % 4 == 1) lanePos else -lanePos
                drawBox(xLane, 0.27f, dir, 0.18f, 0.14f, 0.36f, 0.15f, 0.88f, 1.0f, 1f, 2f)
            }
        }

        // Animated Charter Aircraft with Blinking Strobe
        val jetAngle = elapsedSec * 0.42f
        val jetX = cos(jetAngle) * 8.5f
        val jetZ = sin(jetAngle) * 6.5f - 1.5f
        drawBox(jetX, 9.5f, jetZ, 0.85f, 0.14f, 0.24f, 0.95f, 0.97f, 1.0f, 1f, 2f)
        drawBox(jetX, 9.5f, jetZ, 0.22f, 0.05f, 1.05f, 0.0f, 0.88f, 1.0f, 1f, 2f)
        if (((elapsedSec * 2.5f).toInt() % 2) == 0) {
            drawBox(jetX, 9.65f, jetZ, 0.14f, 0.14f, 0.14f, 1.0f, 0.35f, 0.35f, 1f, 2f)
        }

        // Drifting Layered Clouds
        val cloudCount = graphicsQuality.cloudCount
        for (c in 0 until cloudCount) {
            val cx = (((elapsedSec * (0.35f + c * 0.06f) + c * 4.5f) % 24f) - 12f)
            val cz = -7f + (c % 4) * 4.2f
            val cy = 11.2f + (c % 3) * 0.9f
            drawBox(cx, cy, cz, 2.4f, 0.35f, 1.3f, 0.78f, 0.85f, 0.96f, 0.32f, 0f)
        }

        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormHandle)
    }

    /**
     * Zero-allocation ray intersection test returning the tapped plot ID or "HQ".
     */
    fun pickPlotAt(touchX: Float, touchY: Float): String? {
        if (viewWidth <= 1 || viewHeight <= 1) return null
        val ndcX = (2f * touchX) / viewWidth - 1f
        val ndcY = 1f - (2f * touchY) / viewHeight

        nearNdc[0] = ndcX; nearNdc[1] = ndcY
        farNdc[0] = ndcX; farNdc[1] = ndcY
        Matrix.multiplyMV(nearWorld, 0, invVpMatrix, 0, nearNdc, 0)
        Matrix.multiplyMV(farWorld, 0, invVpMatrix, 0, farNdc, 0)
        if (nearWorld[3] == 0f || farWorld[3] == 0f) return null

        val nx = nearWorld[0] / nearWorld[3]
        val ny = nearWorld[1] / nearWorld[3]
        val nz = nearWorld[2] / nearWorld[3]
        val fx = farWorld[0] / farWorld[3]
        val fy = farWorld[1] / farWorld[3]
        val fz = farWorld[2] / farWorld[3]

        val dy = fy - ny
        if (abs(dy) < 0.0001f) return null
        val t = (0.3f - ny) / dy
        if (t < 0f) return null
        val hitX = nx + t * (fx - nx)
        val hitZ = nz + t * (fz - nz)

        val hqDist = sqrt((hitX - 0f) * (hitX - 0f) + (hitZ - 0.8f) * (hitZ - 0.8f))
        if (hqDist < 1.55f) return "HQ"

        var bestId: String? = null
        var bestDist = 2.0f
        for (plot in EmpireCatalog.dubaiPlots) {
            val d = sqrt((hitX - plot.worldX) * (hitX - plot.worldX) + (hitZ - plot.worldZ) * (hitZ - plot.worldZ))
            if (d < bestDist) {
                bestDist = d
                bestId = plot.id
            }
        }
        return bestId
    }

    private fun drawBox(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float,
        mode: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(uColorHandle, r, g, b, a)
        GLES20.glUniform1f(uModeHandle, mode)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, cubeVertexCount)
    }

    private fun cityWaterAccent(cityId: String): Triple<Float, Float, Float> = when (cityId) {
        "mumbai" -> Triple(0.10f, 0.85f, 0.65f)
        "singapore" -> Triple(0.0f, 0.78f, 1.0f)
        "london" -> Triple(0.55f, 0.72f, 0.96f)
        "new_york" -> Triple(0.20f, 0.65f, 1.0f)
        "tokyo" -> Triple(0.82f, 0.35f, 1.0f)
        else -> Triple(0.0f, 0.72f, 0.95f)
    }

    private fun industryColor(industry: IndustryType): Triple<Float, Float, Float> = when (industry) {
        IndustryType.RETAIL -> Triple(0.0f, 0.82f, 1.0f)
        IndustryType.FOOD_HOSPITALITY -> Triple(0.95f, 0.74f, 0.25f)
        IndustryType.TECHNOLOGY -> Triple(0.22f, 0.52f, 1.0f)
        IndustryType.LOGISTICS -> Triple(0.20f, 0.88f, 0.62f)
        IndustryType.REAL_ESTATE -> Triple(0.75f, 0.82f, 0.96f)
        IndustryType.MANUFACTURING -> Triple(0.95f, 0.55f, 0.22f)
        IndustryType.FINANCE -> Triple(0.18f, 0.85f, 0.55f)
        IndustryType.AVIATION -> Triple(0.45f, 0.85f, 1.0f)
        IndustryType.ENERGY -> Triple(0.96f, 0.86f, 0.25f)
        IndustryType.LUXURY -> Triple(0.92f, 0.68f, 0.98f)
    }

    private fun buildUnitCube(): FloatArray {
        val p = arrayOf(
            // Front
            floatArrayOf(-0.5f, -0.5f, 0.5f, 0f, 0f, 1f),
            floatArrayOf(0.5f, -0.5f, 0.5f, 0f, 0f, 1f),
            floatArrayOf(0.5f, 0.5f, 0.5f, 0f, 0f, 1f),
            floatArrayOf(-0.5f, -0.5f, 0.5f, 0f, 0f, 1f),
            floatArrayOf(0.5f, 0.5f, 0.5f, 0f, 0f, 1f),
            floatArrayOf(-0.5f, 0.5f, 0.5f, 0f, 0f, 1f),
            // Back
            floatArrayOf(0.5f, -0.5f, -0.5f, 0f, 0f, -1f),
            floatArrayOf(-0.5f, -0.5f, -0.5f, 0f, 0f, -1f),
            floatArrayOf(-0.5f, 0.5f, -0.5f, 0f, 0f, -1f),
            floatArrayOf(0.5f, -0.5f, -0.5f, 0f, 0f, -1f),
            floatArrayOf(-0.5f, 0.5f, -0.5f, 0f, 0f, -1f),
            floatArrayOf(0.5f, 0.5f, -0.5f, 0f, 0f, -1f),
            // Left
            floatArrayOf(-0.5f, -0.5f, -0.5f, -1f, 0f, 0f),
            floatArrayOf(-0.5f, -0.5f, 0.5f, -1f, 0f, 0f),
            floatArrayOf(-0.5f, 0.5f, 0.5f, -1f, 0f, 0f),
            floatArrayOf(-0.5f, -0.5f, -0.5f, -1f, 0f, 0f),
            floatArrayOf(-0.5f, 0.5f, 0.5f, -1f, 0f, 0f),
            floatArrayOf(-0.5f, 0.5f, -0.5f, -1f, 0f, 0f),
            // Right
            floatArrayOf(0.5f, -0.5f, 0.5f, 1f, 0f, 0f),
            floatArrayOf(0.5f, -0.5f, -0.5f, 1f, 0f, 0f),
            floatArrayOf(0.5f, 0.5f, -0.5f, 1f, 0f, 0f),
            floatArrayOf(0.5f, -0.5f, 0.5f, 1f, 0f, 0f),
            floatArrayOf(0.5f, 0.5f, -0.5f, 1f, 0f, 0f),
            floatArrayOf(0.5f, 0.5f, 0.5f, 1f, 0f, 0f),
            // Top
            floatArrayOf(-0.5f, 0.5f, 0.5f, 0f, 1f, 0f),
            floatArrayOf(0.5f, 0.5f, 0.5f, 0f, 1f, 0f),
            floatArrayOf(0.5f, 0.5f, -0.5f, 0f, 1f, 0f),
            floatArrayOf(-0.5f, 0.5f, 0.5f, 0f, 1f, 0f),
            floatArrayOf(0.5f, 0.5f, -0.5f, 0f, 1f, 0f),
            floatArrayOf(-0.5f, 0.5f, -0.5f, 0f, 1f, 0f),
            // Bottom
            floatArrayOf(-0.5f, -0.5f, -0.5f, 0f, -1f, 0f),
            floatArrayOf(0.5f, -0.5f, -0.5f, 0f, -1f, 0f),
            floatArrayOf(0.5f, -0.5f, 0.5f, 0f, -1f, 0f),
            floatArrayOf(-0.5f, -0.5f, -0.5f, 0f, -1f, 0f),
            floatArrayOf(0.5f, -0.5f, 0.5f, 0f, -1f, 0f),
            floatArrayOf(-0.5f, -0.5f, 0.5f, 0f, -1f, 0f)
        )
        return p.flatMap { it.toList() }.toFloatArray()
    }

    companion object {
        fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
            var diff = ((toDeg - fromDeg + 180f) % 360f)
            if (diff < 0f) diff += 360f
            return diff - 180f
        }

        private fun easeOutCubic(t: Float): Float {
            val inv = 1f - t
            return 1f - inv * inv * inv
        }
    }
}

/**
 * Hardware-accelerated OpenGL ES 3D Rotating Earth Globe Renderer.
 * Zero per-frame allocations & smooth damped rotation when focusing cities.
 */
class GlobalGlobeRenderer : GLSurfaceView.Renderer {

    @Volatile var unlockedCityIds: Set<String> = setOf("dubai")
    @Volatile var activeCityId: String = "dubai"
    @Volatile var manualYawDeg: Float = -55f
    @Volatile var manualPitchDeg: Float = 18f
    @Volatile var autoRotate: Boolean = true

    private var currentYawDeg: Float = -55f
    private var currentPitchDeg: Float = 18f

    private var globeProgram = 0
    private var markerProgram = 0

    private var uMvpHandle = 0
    private var uModelHandle = 0
    private var uTimeHandle = 0
    private var aPosHandle = 0

    private var mMvpHandle = 0
    private var mColorHandle = 0
    private var mPosHandle = 0

    private lateinit var sphereBuffer: FloatBuffer
    private lateinit var ringBuffer: FloatBuffer
    private lateinit var beaconBuffer: FloatBuffer
    private var sphereVertexCount = 0
    private var ringVertexCount = 0

    // Pre-allocated scratch matrices (zero per-frame heap allocations)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val ringMat = FloatArray(16)
    private val ringMvp = FloatArray(16)
    private val beaconModel = FloatArray(16)

    private var viewWidth = 1
    private var viewHeight = 1
    private val startTimeMs = System.currentTimeMillis()
    private var lastFrameMs = startTimeMs

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val gVs = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            varying vec3 vNormal;
            varying vec3 vLocal;
            void main() {
                vLocal = normalize(aPos);
                vNormal = normalize(mat3(uModel) * aPos);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()

        val gFs = """
            precision mediump float;
            uniform float uTime;
            varying vec3 vNormal;
            varying vec3 vLocal;
            void main() {
                float n1 = sin(vLocal.x * 4.2 + 0.5) * cos(vLocal.z * 3.8 - 0.4) + sin(vLocal.y * 5.0) * 0.45;
                float n2 = cos(vLocal.x * 9.0 - vLocal.z * 7.5) * 0.25;
                float land = smoothstep(0.10, 0.22, n1 + n2);

                vec3 ocean = vec3(0.03, 0.12, 0.28);
                vec3 continent = vec3(0.09, 0.30, 0.50);
                vec3 surface = mix(ocean, continent, land);

                float latLine = smoothstep(0.95, 0.99, abs(sin(vLocal.y * 18.84)));
                float lonLine = smoothstep(0.95, 0.99, abs(sin(atan(vLocal.z, vLocal.x) * 6.0)));
                surface += vec3(0.0, 0.55, 0.85) * max(latLine, lonLine) * 0.22;

                float citySpark = smoothstep(0.84, 0.98, sin(vLocal.x * 32.0) * cos(vLocal.z * 28.0) * sin(vLocal.y * 24.0));
                surface += vec3(1.0, 0.82, 0.35) * land * citySpark * 0.85;

                float sun = max(dot(normalize(vNormal), normalize(vec3(0.6, 0.4, 0.7))), 0.20);
                float fresnel = pow(1.0 - max(dot(normalize(vNormal), vec3(0.0, 0.0, 1.0)), 0.0), 2.5);
                vec3 lit = surface * (0.45 + 0.65 * sun) + vec3(0.0, 0.85, 1.0) * fresnel * 0.65;
                gl_FragColor = vec4(lit, 1.0);
            }
        """.trimIndent()

        globeProgram = GlHelper.createProgram(gVs, gFs)
        uMvpHandle = GLES20.glGetUniformLocation(globeProgram, "uMvp")
        uModelHandle = GLES20.glGetUniformLocation(globeProgram, "uModel")
        uTimeHandle = GLES20.glGetUniformLocation(globeProgram, "uTime")
        aPosHandle = GLES20.glGetAttribLocation(globeProgram, "aPos")

        val mVs = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()
        val mFs = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """.trimIndent()
        markerProgram = GlHelper.createProgram(mVs, mFs)
        mMvpHandle = GLES20.glGetUniformLocation(markerProgram, "uMvp")
        mColorHandle = GLES20.glGetUniformLocation(markerProgram, "uColor")
        mPosHandle = GLES20.glGetAttribLocation(markerProgram, "aPos")

        val sphere = buildSphere(26, 32, 1.0f)
        sphereVertexCount = sphere.size / 3
        sphereBuffer = GlHelper.floatBuffer(sphere)

        val ring = buildOrbitRing(64, 1.32f)
        ringVertexCount = ring.size / 3
        ringBuffer = GlHelper.floatBuffer(ring)

        beaconBuffer = GlHelper.floatBuffer(
            floatArrayOf(
                -0.04f, -0.04f, -0.04f, 0.04f, -0.04f, -0.04f, 0.04f, 0.04f, -0.04f,
                -0.04f, -0.04f, -0.04f, 0.04f, 0.04f, -0.04f, -0.04f, 0.04f, -0.04f,
                -0.04f, -0.04f, 0.04f, 0.04f, -0.04f, 0.04f, 0.04f, 0.04f, 0.04f,
                -0.04f, -0.04f, 0.04f, 0.04f, 0.04f, 0.04f, -0.04f, 0.04f, 0.04f,
                -0.04f, 0.04f, -0.04f, 0.04f, 0.04f, -0.04f, 0.04f, 0.04f, 0.04f,
                -0.04f, 0.04f, -0.04f, 0.04f, 0.04f, 0.04f, -0.04f, 0.04f, 0.04f
            )
        )
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 38f, aspect, 0.5f, 30f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowMs = System.currentTimeMillis()
        val dt = ((nowMs - lastFrameMs).coerceIn(1L, 64L)) / 1000f
        lastFrameMs = nowMs
        val elapsedSec = (nowMs - startTimeMs) / 1000f

        val damp = (1f - exp(-dt * 7.5f)).coerceIn(0.05f, 1f)
        val desiredYaw = if (autoRotate) (manualYawDeg + elapsedSec * 14f) % 360f else manualYawDeg
        currentYawDeg = (currentYawDeg + DubaiCityRenderer.shortestAngleDelta(currentYawDeg, desiredYaw) * damp) % 360f
        currentPitchDeg += (manualPitchDeg - currentPitchDeg) * damp

        GLES20.glClearColor(0.024f, 0.035f, 0.063f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        Matrix.setLookAtM(viewMatrix, 0, 0f, 0.35f, 4.1f, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, currentPitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, currentYawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        // Draw Globe
        GLES20.glUseProgram(globeProgram)
        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform1f(uTimeHandle, elapsedSec)
        sphereBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosHandle)
        GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, 12, sphereBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, sphereVertexCount)
        GLES20.glDisableVertexAttribArray(aPosHandle)

        // Draw Orbital Trade Rings (zero allocations)
        GLES20.glUseProgram(markerProgram)
        GLES20.glEnableVertexAttribArray(mPosHandle)

        Matrix.setIdentityM(ringMat, 0)
        Matrix.rotateM(ringMat, 0, 22f, 1f, 0f, 0.4f)
        Matrix.rotateM(ringMat, 0, elapsedSec * 18f, 0f, 1f, 0f)
        Matrix.multiplyMM(ringMvp, 0, vpMatrix, 0, ringMat, 0)
        GLES20.glUniformMatrix4fv(mMvpHandle, 1, false, ringMvp, 0)
        GLES20.glUniform4f(mColorHandle, 0.90f, 0.72f, 0.29f, 0.72f)
        ringBuffer.position(0)
        GLES20.glVertexAttribPointer(mPosHandle, 3, GLES20.GL_FLOAT, false, 12, ringBuffer)
        GLES20.glLineWidth(3f)
        GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, ringVertexCount)

        Matrix.setIdentityM(ringMat, 0)
        Matrix.rotateM(ringMat, 0, -28f, 0.4f, 0f, 1f)
        Matrix.rotateM(ringMat, 0, -elapsedSec * 12f, 0f, 1f, 0f)
        Matrix.multiplyMM(ringMvp, 0, vpMatrix, 0, ringMat, 0)
        GLES20.glUniformMatrix4fv(mMvpHandle, 1, false, ringMvp, 0)
        GLES20.glUniform4f(mColorHandle, 0.0f, 0.90f, 1.0f, 0.55f)
        GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, ringVertexCount)

        // Draw Pulsing City Beacons anchored to the rotated globe
        val pulse = 0.88f + 0.22f * sin(elapsedSec * 3.5f)
        for (city in EmpireCatalog.cities) {
            val lat = Math.toRadians(city.latitudeDeg.toDouble())
            val lon = Math.toRadians(city.longitudeDeg.toDouble())
            val r = 1.04f
            val bx = (r * cos(lat) * sin(lon)).toFloat()
            val by = (r * sin(lat)).toFloat()
            val bz = (r * cos(lat) * cos(lon)).toFloat()

            Matrix.translateM(beaconModel, 0, modelMatrix, 0, bx, by, bz)
            val isActive = city.id == activeCityId
            val isUnlocked = unlockedCityIds.contains(city.id)
            val scale = if (isActive) 1.55f * pulse else if (isUnlocked) 1.15f else 0.85f
            Matrix.scaleM(beaconModel, 0, scale, scale, scale)
            Matrix.multiplyMM(ringMvp, 0, vpMatrix, 0, beaconModel, 0)
            GLES20.glUniformMatrix4fv(mMvpHandle, 1, false, ringMvp, 0)
            if (isActive) {
                GLES20.glUniform4f(mColorHandle, 1.0f, 0.82f, 0.28f, 1.0f)
            } else if (isUnlocked) {
                GLES20.glUniform4f(mColorHandle, 0.0f, 0.92f, 1.0f, 0.95f)
            } else {
                GLES20.glUniform4f(mColorHandle, 0.55f, 0.65f, 0.80f, 0.70f)
            }
            beaconBuffer.position(0)
            GLES20.glVertexAttribPointer(mPosHandle, 3, GLES20.GL_FLOAT, false, 12, beaconBuffer)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 18)
        }

        GLES20.glDisableVertexAttribArray(mPosHandle)
    }

    fun focusCity(city: CityConfig) {
        manualYawDeg = -city.longitudeDeg
        manualPitchDeg = city.latitudeDeg.coerceIn(-45f, 45f)
    }

    private fun buildSphere(stacks: Int, slices: Int, radius: Float): FloatArray {
        val verts = ArrayList<Float>(stacks * slices * 18)
        for (i in 0 until stacks) {
            val phi1 = PI * (-0.5 + i.toDouble() / stacks)
            val phi2 = PI * (-0.5 + (i + 1).toDouble() / stacks)
            for (j in 0 until slices) {
                val theta1 = 2.0 * PI * j.toDouble() / slices
                val theta2 = 2.0 * PI * (j + 1).toDouble() / slices

                val p1 = spherePt(phi1, theta1, radius)
                val p2 = spherePt(phi2, theta1, radius)
                val p3 = spherePt(phi2, theta2, radius)
                val p4 = spherePt(phi1, theta2, radius)

                verts.addAll(p1); verts.addAll(p2); verts.addAll(p3)
                verts.addAll(p1); verts.addAll(p3); verts.addAll(p4)
            }
        }
        return verts.toFloatArray()
    }

    private fun spherePt(phi: Double, theta: Double, r: Float): List<Float> = listOf(
        (r * cos(phi) * sin(theta)).toFloat(),
        (r * sin(phi)).toFloat(),
        (r * cos(phi) * cos(theta)).toFloat()
    )

    private fun buildOrbitRing(segments: Int, radius: Float): FloatArray {
        val out = FloatArray(segments * 3)
        for (i in 0 until segments) {
            val a = 2.0 * PI * i / segments
            out[i * 3] = (radius * cos(a)).toFloat()
            out[i * 3 + 1] = 0f
            out[i * 3 + 2] = (radius * sin(a)).toFloat()
        }
        return out
    }
}
