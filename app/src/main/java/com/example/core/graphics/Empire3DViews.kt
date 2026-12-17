package com.example.core.graphics

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.models.CityConfig
import com.example.core.models.GraphicsQuality
import com.example.core.models.OwnedBusiness

@SuppressLint("ClickableViewAccessibility")
@Composable
fun DubaiCity3DView(
    hqLevel: Int,
    businesses: List<OwnedBusiness>,
    selectedPlotId: String?,
    timeOfDay: Float,
    graphicsQuality: GraphicsQuality,
    cameraSensitivity: Float,
    cinematicOrbit: Boolean = false,
    activeCityId: String = "dubai",
    targetSixtyFps: Boolean = true,
    resetCameraTrigger: Int = 0,
    onPlotTapped: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember { DubaiCityRenderer() }
    val latestOnPlotTapped by rememberUpdatedState(onPlotTapped)
    val latestSensitivity by rememberUpdatedState(cameraSensitivity)

    LaunchedEffect(
        hqLevel,
        businesses,
        selectedPlotId,
        timeOfDay,
        graphicsQuality,
        cinematicOrbit,
        activeCityId,
        targetSixtyFps
    ) {
        renderer.hqLevel = hqLevel
        renderer.businesses = businesses
        renderer.selectedPlotId = selectedPlotId
        renderer.timeOfDay = timeOfDay
        renderer.graphicsQuality = graphicsQuality
        renderer.cinematicOrbit = cinematicOrbit
        renderer.activeCityId = activeCityId
        renderer.targetSixtyFps = targetSixtyFps
    }

    LaunchedEffect(selectedPlotId) {
        if (!cinematicOrbit) {
            renderer.focusOnPlot(selectedPlotId)
        }
    }

    LaunchedEffect(resetCameraTrigger) {
        if (resetCameraTrigger > 0) {
            renderer.resetCameraOverview()
        }
    }

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    DisposableEffect(glView, cinematicOrbit) {
        if (!cinematicOrbit) {
            val scaleDetector = ScaleGestureDetector(
                context,
                object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    override fun onScale(detector: ScaleGestureDetector): Boolean {
                        renderer.cameraDistance =
                            (renderer.cameraDistance / detector.scaleFactor).coerceIn(8.5f, 30f)
                        return true
                    }
                }
            )
            val gestureDetector = GestureDetector(
                context,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onScroll(
                        e1: MotionEvent?,
                        e2: MotionEvent,
                        distanceX: Float,
                        distanceY: Float
                    ): Boolean {
                        val sens = latestSensitivity.coerceIn(0.4f, 2.2f)
                        renderer.cameraYawDeg = (renderer.cameraYawDeg + distanceX * 0.25f * sens) % 360f
                        renderer.cameraPitchDeg =
                            (renderer.cameraPitchDeg + distanceY * 0.16f * sens).coerceIn(14f, 65f)
                        return true
                    }

                    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                        val picked = renderer.pickPlotAt(e.x, e.y)
                        latestOnPlotTapped(picked)
                        return true
                    }

                    override fun onDoubleTap(e: MotionEvent): Boolean {
                        renderer.resetCameraOverview()
                        latestOnPlotTapped(null)
                        return true
                    }
                }
            )
            glView.setOnTouchListener { _, event ->
                scaleDetector.onTouchEvent(event)
                gestureDetector.onTouchEvent(event)
                true
            }
        } else {
            glView.setOnTouchListener(null)
        }
        onDispose {
            glView.setOnTouchListener(null)
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun GlobalEarth3DView(
    unlockedCityIds: Set<String>,
    activeCityId: String,
    focusedCity: CityConfig? = null,
    autoRotate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember { GlobalGlobeRenderer() }

    LaunchedEffect(unlockedCityIds, activeCityId, autoRotate) {
        renderer.unlockedCityIds = unlockedCityIds
        renderer.activeCityId = activeCityId
        renderer.autoRotate = autoRotate
    }

    LaunchedEffect(focusedCity) {
        if (focusedCity != null) {
            renderer.focusCity(focusedCity)
        }
    }

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    DisposableEffect(glView, autoRotate) {
        if (!autoRotate) {
            val detector = GestureDetector(
                context,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onScroll(
                        e1: MotionEvent?,
                        e2: MotionEvent,
                        distanceX: Float,
                        distanceY: Float
                    ): Boolean {
                        renderer.manualYawDeg = (renderer.manualYawDeg - distanceX * 0.32f) % 360f
                        renderer.manualPitchDeg =
                            (renderer.manualPitchDeg - distanceY * 0.25f).coerceIn(-55f, 55f)
                        return true
                    }
                }
            )
            glView.setOnTouchListener { _, event ->
                detector.onTouchEvent(event)
                true
            }
        } else {
            glView.setOnTouchListener(null)
        }
        onDispose { glView.setOnTouchListener(null) }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}
