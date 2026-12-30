package com.example.game

import android.opengl.GLSurfaceView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.CharacterDef
import com.example.data.model.GraphicsQuality
import com.example.data.model.PetDef
import com.example.data.model.PreviewAnimMode
import com.example.data.model.SkinDef
import com.example.data.model.WeaponDef
import com.example.ui.theme.AccentPurple9333
import com.example.ui.theme.AlertRed
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.PlatformMatte
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import io.github.sceneview.ModelLoadState
import io.github.sceneview.RenderQuality
import io.github.sceneview.SceneStage
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoadState
import io.github.sceneview.rememberModelLoader
import kotlin.math.PI

private fun io.github.sceneview.node.ModelNode.playIdleAnimationSafe() {
    try {
        val count = animationCount
        var targetIdx = -1
        for (i in 0 until count) {
            val clipName = animator.getAnimationName(i) ?: ""
            if (clipName.equals("idle", ignoreCase = true) || clipName.contains("idle", ignoreCase = true)) {
                targetIdx = i
                break
            }
        }
        playingAnimations.clear()
        if (targetIdx >= 0) {
            playAnimation(targetIdx, speed = 1f, loop = true)
        } else if (count > 0) {
            playAnimation(0, speed = 1f, loop = true)
        }
    } catch (_: Exception) {}
}

@androidx.compose.runtime.Stable
class Cyber3DPreviewController(
    initialViewId: String = "lobby",
    initialItemId: String? = null
) {
    var activeViewId by mutableStateOf(initialViewId)
        private set
    var activeItemId by mutableStateOf(initialItemId)
        private set

    fun setPreviewMode(viewId: String, itemId: String?) {
        activeViewId = viewId
        activeItemId = itemId
    }
}

@Composable
fun rememberCyber3DPreviewController(
    initialViewId: String = "lobby",
    initialItemId: String? = null
): Cyber3DPreviewController = remember { Cyber3DPreviewController(initialViewId, initialItemId) }

@Composable
fun Cyber3DLobbyView(
    character: CharacterDef,
    weapon: WeaponDef?,
    lobbyBgResId: Int?,
    yawOffset: Float,
    modifier: Modifier = Modifier,
    skin: SkinDef? = null,
    pet: PetDef? = null,
    focusPetOnly: Boolean = false,
    quality: GraphicsQuality = GraphicsQuality.HIGH,
    shadowsEnabled: Boolean = true,
    emoteTrigger: Int = 0,
    zoom: Float = 1.0f,
    animMode: PreviewAnimMode = PreviewAnimMode.IDLE,
    hidePedestalFloor: Boolean = false,
    rainEnabled: Boolean = true,
    showCircularPlatform: Boolean = false
) {
    if (focusPetOnly && pet != null) {
        Cyber3DPetLegacyView(
            character = character,
            weapon = weapon,
            lobbyBgResId = lobbyBgResId,
            yawOffset = yawOffset,
            modifier = modifier,
            skin = skin,
            pet = pet,
            quality = quality,
            shadowsEnabled = shadowsEnabled,
            emoteTrigger = emoteTrigger,
            zoom = zoom,
            animMode = animMode,
            hidePedestalFloor = hidePedestalFloor,
            rainEnabled = rainEnabled
        )
        return
    }

    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current
    val glbModel = remember(character.id, skin?.id, skin?.neonTrimColor, skin?.primaryColor) {
        GlbCharacterResolver.resolve(character, skin)
    }

    var retryToken by remember { mutableIntStateOf(0) }
    var cachedUri by remember(glbModel) {
        mutableStateOf(
            if (inPreview) null else GlbModelCache.getCachedUriIfValid(context, glbModel)
        )
    }
    var downloadError by remember(glbModel) { mutableStateOf<String?>(null) }

    LaunchedEffect(glbModel, retryToken, inPreview) {
        if (inPreview) return@LaunchedEffect
        val existing = GlbModelCache.getCachedUriIfValid(context, glbModel)
        if (existing != null) {
            cachedUri = existing
            downloadError = null
            return@LaunchedEffect
        }
        downloadError = null
        cachedUri = null
        val res = GlbModelCache.getOrDownloadModelUri(context, glbModel)
        res.onSuccess { uri ->
            cachedUri = uri
            downloadError = null
        }.onFailure { err ->
            downloadError = err.localizedMessage?.takeIf { it.isNotBlank() }
                ?: err::class.simpleName
                ?: "Error al descargar ${glbModel.fileName}"
        }
    }

    Box(modifier = modifier.background(VoidBlack)) {
        if (lobbyBgResId != null) {
            val previewPainter = if (inPreview) painterResource(id = lobbyBgResId) else null
            AsyncImage(
                model = lobbyBgResId,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showCircularPlatform) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            0.0f to AccentPurple9333.copy(alpha = 0.14f),
                            0.36f to Color.Transparent,
                            0.72f to VoidBlack.copy(alpha = 0.45f),
                            1.0f to VoidBlack.copy(alpha = 0.78f)
                        )
                    )
            )
        }

        if (inPreview) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Cargando",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            return@Box
        }

        val currentError = downloadError
        val fileUri = cachedUri
        when {
            currentError != null -> {
                CharacterModelErrorOverlay(
                    message = currentError,
                    onRetry = { retryToken++ },
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            fileUri == null -> {
                CharacterModelLoadingOverlay(
                    progressFraction = null,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            else -> {
                val engine = rememberEngine()
                val modelLoader = rememberModelLoader(engine)
                val materialLoader = rememberMaterialLoader(engine)
                val loadState = rememberModelLoadState(modelLoader, fileUri)
                val renderQuality = when (quality) {
                    GraphicsQuality.LOW -> RenderQuality.Performance
                    GraphicsQuality.MEDIUM -> RenderQuality.Default
                    GraphicsQuality.HIGH -> RenderQuality.Default
                    GraphicsQuality.ULTRA -> RenderQuality.Cinematic
                }
                val platformMat = remember(materialLoader, showCircularPlatform) {
                    if (showCircularPlatform) {
                        materialLoader.createColorInstance(PlatformMatte, metallic = 0.18f, roughness = 0.88f)
                    } else null
                }
                val ringMat = remember(materialLoader, showCircularPlatform) {
                    if (showCircularPlatform) {
                        materialLoader.createUnlitColorInstance(AccentPurple9333)
                    } else null
                }

                val mainLightNode = rememberMainLightNode(engine) {
                    intensity = 150_000f
                    isShadowCaster = shadowsEnabled
                }

                if (showCircularPlatform && platformMat != null && ringMat != null) {
                    val lobbyCameraNode = rememberCameraNode(engine) {
                        position = Position(x = 0f, y = 1.32f, z = 4.45f)
                        lookAt(Position(x = 0f, y = 1.02f, z = 0f))
                    }
                    SceneView(
                        modifier = Modifier.fillMaxSize(),
                        surfaceType = SurfaceType.TextureSurface,
                        isOpaque = false,
                        engine = engine,
                        modelLoader = modelLoader,
                        materialLoader = materialLoader,
                        cameraNode = lobbyCameraNode,
                        mainLightNode = mainLightNode,
                        cameraManipulator = null,
                        autoCenterContent = false,
                        autoFitContent = false,
                        renderQuality = renderQuality
                    ) {
                        ShadowGround()
                        CylinderNode(
                            radius = 0.96f,
                            height = 0.06f,
                            sideCount = 48,
                            materialInstance = platformMat,
                            position = Position(x = 0f, y = -0.03f, z = 0f)
                        )
                        TorusNode(
                            majorRadius = 0.94f,
                            minorRadius = 0.011f,
                            majorSegments = 48,
                            minorSegments = 8,
                            materialInstance = ringMat,
                            position = Position(x = 0f, y = 0.004f, z = 0f)
                        )
                        if (loadState is ModelLoadState.Ready) {
                            androidx.compose.runtime.key(fileUri) {
                                val yawDeg = 180f + (yawOffset * 180f / PI.toFloat())
                                Node(scale = Scale(zoom.coerceIn(0.65f, 1.8f))) {
                                    ModelNode(
                                        modelInstance = loadState.instance,
                                        autoAnimate = false,
                                        scaleToUnits = 1.85f,
                                        centerOrigin = Position(x = 0f, y = -1f, z = 0f),
                                        rotation = Rotation(x = 0f, y = yawDeg, z = 0f),
                                        apply = { playIdleAnimationSafe() }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    SceneView(
                        modifier = Modifier.fillMaxSize(),
                        engine = engine,
                        modelLoader = modelLoader,
                        materialLoader = materialLoader,
                        mainLightNode = mainLightNode,
                        renderQuality = renderQuality,
                        stage = SceneStage(
                            groundShadow = shadowsEnabled,
                            darkBackground = true
                        )
                    ) {
                        if (loadState is ModelLoadState.Ready) {
                            androidx.compose.runtime.key(fileUri) {
                                val yawDeg = 180f + (yawOffset * 180f / PI.toFloat())
                                Node(scale = Scale(zoom.coerceIn(0.65f, 1.8f))) {
                                    ModelNode(
                                        modelInstance = loadState.instance,
                                        autoAnimate = false,
                                        scaleToUnits = 1.85f,
                                        centerOrigin = Position(x = 0f, y = 0f, z = 0f),
                                        rotation = Rotation(x = 0f, y = yawDeg, z = 0f),
                                        apply = { playIdleAnimationSafe() }
                                    )
                                }
                            }
                        }
                    }
                }

                when (loadState) {
                    is ModelLoadState.Loading -> {
                        CharacterModelLoadingOverlay(
                            progressFraction = loadState.progress.fraction,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    is ModelLoadState.Failed -> {
                        val errMsg = loadState.error.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: loadState.error::class.simpleName
                            ?: "Error al cargar el modelo 3D"
                        CharacterModelErrorOverlay(
                            message = errMsg,
                            onRetry = { retryToken++ },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    is ModelLoadState.Ready -> Unit
                }
            }
        }
    }
}

@Composable
internal fun CharacterModelLoadingOverlay(
    progressFraction: Float?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(PanelGlass, RoundedCornerShape(12.dp))
            .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (progressFraction != null && progressFraction > 0f) {
            CircularProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                color = NeonCyan,
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp
            )
        } else {
            CircularProgressIndicator(
                color = NeonCyan,
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp
            )
        }
        Text(
            text = "Cargando",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun CharacterModelErrorOverlay(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(PanelGlass, RoundedCornerShape(12.dp))
            .border(1.dp, AlertRed.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Error: $message",
            color = Color(0xFFFF8A8A),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan.copy(alpha = 0.22f),
                contentColor = NeonCyan
            )
        ) {
            Text("Reintentar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Cyber3DPetLegacyView(
    character: CharacterDef,
    weapon: WeaponDef?,
    lobbyBgResId: Int?,
    yawOffset: Float,
    modifier: Modifier = Modifier,
    skin: SkinDef? = null,
    pet: PetDef? = null,
    quality: GraphicsQuality = GraphicsQuality.HIGH,
    shadowsEnabled: Boolean = true,
    emoteTrigger: Int = 0,
    zoom: Float = 1.0f,
    animMode: PreviewAnimMode = PreviewAnimMode.IDLE,
    hidePedestalFloor: Boolean = false,
    rainEnabled: Boolean = true
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember(lobbyBgResId) {
        Cyber3DRenderer(context.applicationContext, Cyber3DRenderer.RenderMode.LOBBY, lobbyBgResId)
    }
    LaunchedEffect(character, skin, weapon, pet, yawOffset, quality, shadowsEnabled, zoom, animMode, hidePedestalFloor, rainEnabled) {
        renderer.previewCharacter = character
        renderer.previewSkin = skin
        renderer.previewWeapon = weapon
        renderer.previewPet = pet
        renderer.focusPetOnly = true
        renderer.previewYawOffset = yawOffset
        renderer.previewZoom = zoom.coerceIn(0.65f, 1.8f)
        renderer.previewAnimMode = animMode
        renderer.hideLobbyFloor = hidePedestalFloor
        renderer.graphicsQuality = quality
        renderer.shadowsEnabled = shadowsEnabled
        renderer.rainEnabled = rainEnabled && quality != GraphicsQuality.LOW
    }
    LaunchedEffect(emoteTrigger) {
        if (emoteTrigger > 0) renderer.emotePulse = 1.2f
    }
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    AndroidView(factory = { glView }, modifier = modifier)
}

@Composable
fun Cyber3DWeaponPreview(
    weapon: WeaponDef,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember {
        Cyber3DRenderer(context.applicationContext, Cyber3DRenderer.RenderMode.WEAPON_PREVIEW, null)
    }
    LaunchedEffect(weapon) {
        renderer.previewWeapon = weapon
    }
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    AndroidView(factory = { glView }, modifier = modifier)
}

@Composable
fun Cyber3DCombatView(
    engine: CombatEngine,
    quality: GraphicsQuality,
    inputProvider: () -> PlayerInputState,
    onHudSnapshot: (HudSnapshot) -> Unit,
    onFpsSample: (Int) -> Unit,
    modifier: Modifier = Modifier,
    skin: SkinDef? = null,
    shadowsEnabled: Boolean = true
) {
    Cyber3DCombatSceneView(
        engine = engine,
        quality = quality,
        inputProvider = inputProvider,
        onHudSnapshot = onHudSnapshot,
        onFpsSample = onFpsSample,
        modifier = modifier,
        skin = skin,
        shadowsEnabled = shadowsEnabled
    )
}
