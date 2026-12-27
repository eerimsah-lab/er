package com.example.game

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Multi-pass OpenGL ES 2.0/3.0 renderer for KAYMAK:
 * 1) Atmospheric sunlit sky dome
 * 2) Static & animated architectural level meshes with 8 real-time point lights & fog
 * 3) Articulated multi-part 3D enemies, valves, barrels, pickups, lore terminal
 * 4) Additive glowing VFX (plasma orbs, tracers, sparks, explosion bursts)
 * 5) Depth-cleared 3D sculpted weapon viewmodels (all 4 distinct weapons!)
 */
class KaymakRenderer(
    private val engine: GameEngine,
    private val graphicsQuality: () -> Int,
) : GLSurfaceView.Renderer {

    private lateinit var worldShader: WorldShaderProgram
    private lateinit var skyShader: SkyShaderProgram
    private lateinit var vfxShader: VfxShaderProgram
    private lateinit var textures: ProceduralTextures

    // Shared reusable unit & entity meshes
    private lateinit var skyMesh: GlMesh
    private lateinit var unitCube: GlMesh
    private lateinit var barrelMesh: GlMesh
    private lateinit var valveWheelMesh: GlMesh
    private lateinit var sphereMesh: GlMesh
    private lateinit var torusMesh: GlMesh
    private lateinit var muzzleStarMesh: GlMesh
    private lateinit var weaponMeshes: Map<WeaponId, WeaponViewMesh>

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val vpNoTransMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vmProjMatrix = FloatArray(16)
    private val vmModelMatrix = FloatArray(16)

    // Dynamic light uniform packing arrays
    private val lightPosArr = FloatArray(WorldShaderProgram.MAX_LIGHTS * 4)
    private val lightColArr = FloatArray(WorldShaderProgram.MAX_LIGHTS * 3)

    private var screenW = 1
    private var screenH = 1
    private var lastTimeNs = System.nanoTime()

    private class WeaponViewMesh(
        val body: GlMesh,
        val brassTrim: GlMesh,
        val glowCoil: GlMesh,
        val muzzleZ: Float,
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glClearColor(0.08f, 0.06f, 0.05f, 1f)

        worldShader = WorldShaderProgram()
        skyShader = SkyShaderProgram()
        vfxShader = VfxShaderProgram()

        val texSize = when (graphicsQuality()) {
            0 -> 128
            1 -> 256
            else -> 256
        }
        textures = ProceduralTextures(texSize)
        textures.buildAll()

        skyMesh = MeshBuilder(11 * 400).apply {
            addSphere(0f, 0f, 0f, 1f, 10, 16)
        }.build()

        unitCube = MeshBuilder(11 * 36).apply {
            addBox(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 1f)
        }.build()

        barrelMesh = MeshBuilder(11 * 180).apply {
            addCylinder(0f, 0f, 0f, 0.48f, 0.48f, 1.38f, 14, 1f, 1f, 1f)
        }.build()

        valveWheelMesh = MeshBuilder(11 * 260).apply {
            addTorus(0f, 0f, 0f, 0.44f, 0.075f, 18, 6, 1f, 0.85f, 0.55f)
            addBox(-0.42f, -0.04f, -0.04f, 0.42f, 0.04f, 0.04f, 1f)
            addBox(-0.04f, -0.04f, -0.42f, 0.04f, 0.04f, 0.42f, 1f)
        }.build()

        sphereMesh = MeshBuilder(11 * 360).apply {
            addSphere(0f, 0f, 0f, 1f, 8, 12)
        }.build()

        torusMesh = MeshBuilder(11 * 300).apply {
            addTorus(0f, 0f, 0f, 1f, 0.14f, 20, 6)
        }.build()

        muzzleStarMesh = MeshBuilder(11 * 36).apply {
            addMuzzleStar(0.11f)
        }.build()

        weaponMeshes = WeaponId.entries.associateWith { buildWeaponViewModel(it) }
        lastTimeNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenW = width.coerceAtLeast(1)
        screenH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, screenW, screenH)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastTimeNs = now

        engine.step(dt)

        val level = engine.level
        val mood = level.mood
        val aspect = screenW.toFloat() / screenH.toFloat()

        Matrix.perspectiveM(projMatrix, 0, engine.currentFov, aspect, 0.15f, 140f)
        val (ex, ey, ez) = engine.getEyePosition()
        val (dx, dy, dz) = engine.getCameraDir()
        // Camera up vector with subtle roll tilt during strafing/sliding
        val roll = engine.cameraRoll
        val upX = sin(roll)
        val upY = cos(roll)
        Matrix.setLookAtM(viewMatrix, 0, ex, ey, ez, ex + dx, ey + dy, ez + dz, upX, upY, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Pass 1: Atmospheric Sky Dome
        drawSkyDome(mood, aspect)

        // Pass 2: Collect up to 8 dynamic lights (muzzle flash, braziers, explosions, enemy cores)
        val lightCount = gatherLights(level, ex, ey, ez, dx, dy, dz)

        // Bind world shader globals
        worldShader.use()
        GLES20.glUniform3f(worldShader.uCameraPos, ex, ey, ez)
        GLES20.glUniform3f(worldShader.uCameraDir, dx, dy, dz)
        GLES20.glUniform3fv(worldShader.uFogColor, 1, mood.fogColor, 0)
        GLES20.glUniform1f(worldShader.uFogStart, mood.fogStart)
        GLES20.glUniform1f(worldShader.uFogEnd, mood.fogEnd)
        GLES20.glUniform3fv(worldShader.uSunDir, 1, mood.sunDir, 0)
        GLES20.glUniform3fv(worldShader.uSunColor, 1, mood.sunColor, 0)
        GLES20.glUniform3fv(worldShader.uAmbientSky, 1, mood.ambientSky, 0)
        GLES20.glUniform3fv(worldShader.uAmbientGround, 1, mood.ambientGround, 0)
        GLES20.glUniform1f(worldShader.uFlashlight, if (mood.flashlightOn) 1.45f else 0.0f)
        GLES20.glUniform1i(worldShader.uLightCount, lightCount)
        GLES20.glUniform4fv(worldShader.uLightPos, WorldShaderProgram.MAX_LIGHTS, lightPosArr, 0)
        GLES20.glUniform3fv(worldShader.uLightColor, WorldShaderProgram.MAX_LIGHTS, lightColArr, 0)
        GLES20.glUniform1i(worldShader.uTex, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        // Static Level Meshes
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        drawWorldMesh(level.marbleMesh, TexId.MARBLE, 0f, 0f, 1f, 1f, 1f, 1f, 0f, 24f, 0.28f)
        level.vaultMesh?.let {
            drawWorldMesh(it, TexId.VAULT_SLATE, 0f, 0f, 1f, 1f, 1f, 1f, 0f, 32f, 0.36f)
        }
        drawWorldMesh(level.floorMesh, TexId.FLOOR_MOSAIC, 0f, 0f, 1f, 1f, 1f, 1f, 0f, 44f, 0.42f)
        drawWorldMesh(level.brassMesh, TexId.BRASS, 0f, 0f, 1f, 1f, 1f, 1f, 0.06f, 64f, 0.85f)
        drawWorldMesh(level.steelMesh, TexId.DARK_STEEL, 0f, 0f, 1f, 1f, 1f, 1f, 0f, 48f, 0.55f)
        drawWorldMesh(level.crateMesh, TexId.CRATE_WALNUT, 0f, 0f, 1f, 1f, 1f, 1f, 0f, 18f, 0.18f)

        // Animated glowing honey-cream molten fluid channels!
        val flowU = engine.animTime * 0.12f
        val flowV = engine.animTime * 0.22f
        drawWorldMesh(level.liquidMesh, TexId.CREAM_GOLD, flowU, flowV, 1f, 0.94f, 0.72f, 1f, 0.58f, 96f, 0.95f)

        // Pass 3: Dynamic world objects (barrels, valves, pickups, lore terminal, enemies)
        drawBarrels(level)
        drawValves(level)
        drawPickups(level)
        drawLoreTerminal(level)
        drawEnemies()

        // Pass 4: Additive VFX (plasma orbs, tracers, particles)
        drawVfx()

        // Pass 5: Depth-cleared First-Person Sculpted 3D Weapon Viewmodel!
        drawWeaponViewmodel(aspect)
    }

    private fun drawSkyDome(mood: LevelMood, aspect: Float) {
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        skyShader.use()
        // Strip translation from viewMatrix
        val viewNoTrans = viewMatrix.copyOf()
        viewNoTrans[12] = 0f; viewNoTrans[13] = 0f; viewNoTrans[14] = 0f
        Matrix.multiplyMM(vpNoTransMatrix, 0, projMatrix, 0, viewNoTrans, 0)
        GLES20.glUniformMatrix4fv(skyShader.uVpNoTrans, 1, false, vpNoTransMatrix, 0)
        GLES20.glUniform3fv(skyShader.uSkyTop, 1, mood.skyTop, 0)
        GLES20.glUniform3fv(skyShader.uSkyHorizon, 1, mood.skyHorizon, 0)
        GLES20.glUniform3fv(skyShader.uSunDir, 1, mood.sunDir, 0)
        GLES20.glUniform3fv(skyShader.uSunColor, 1, mood.sunColor, 0)

        skyMesh.buffer.position(0)
        GLES20.glEnableVertexAttribArray(skyShader.aPos)
        GLES20.glVertexAttribPointer(skyShader.aPos, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, skyMesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, skyMesh.vertexCount)
        GLES20.glDisableVertexAttribArray(skyShader.aPos)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun gatherLights(level: LevelData, ex: Float, ey: Float, ez: Float, dx: Float, dy: Float, dz: Float): Int {
        var count = 0
        // Dynamic muzzle flash light right in front of the player!
        if (engine.muzzleFlashTimer > 0f) {
            setLight(count++, ex + dx * 0.8f, ey - 0.1f + dy * 0.8f, ez + dz * 0.8f, 11f, 1.0f, 0.82f, 0.42f)
        }
        for (l in level.staticLights) {
            if (count >= WorldShaderProgram.MAX_LIGHTS) break
            val flick = if (l.flicker) 0.85f + 0.18f * sin(engine.animTime * 9f + l.x) else 1f
            setLight(count++, l.x, l.y, l.z, l.range, l.r * flick, l.g * flick, l.b * flick)
        }
        // Highlight nearby active enemies with subtle cyan core glow
        for (e in engine.enemies) {
            if (!e.alive || count >= WorldShaderProgram.MAX_LIGHTS) break
            if (e.type == EnemyType.KROM_BOSS || e.chargeTelegraph > 0.2f) {
                setLight(count++, e.x, e.y + 1.5f, e.z, 9f, 0.35f, 0.88f, 1.0f)
            }
        }
        return count
    }

    private fun setLight(idx: Int, x: Float, y: Float, z: Float, range: Float, r: Float, g: Float, b: Float) {
        lightPosArr[idx * 4] = x
        lightPosArr[idx * 4 + 1] = y
        lightPosArr[idx * 4 + 2] = z
        lightPosArr[idx * 4 + 3] = range
        lightColArr[idx * 3] = r
        lightColArr[idx * 3 + 1] = g
        lightColArr[idx * 3 + 2] = b
    }

    private fun drawWorldMesh(
        mesh: GlMesh,
        tex: TexId,
        uvOffX: Float, uvOffY: Float,
        tr: Float, tg: Float, tb: Float, ta: Float,
        emissive: Float,
        specPower: Float,
        specStrength: Float,
        useVp: FloatArray = vpMatrix,
        m: FloatArray = modelMatrix,
    ) {
        if (mesh.vertexCount == 0) return
        Matrix.multiplyMM(mvpMatrix, 0, useVp, 0, m, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(tex))
        GLES20.glUniformMatrix4fv(worldShader.uModel, 1, false, m, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform2f(worldShader.uUvOffset, uvOffX, uvOffY)
        GLES20.glUniform4f(worldShader.uTint, tr, tg, tb, ta)
        GLES20.glUniform1f(worldShader.uEmissive, emissive)
        GLES20.glUniform1f(worldShader.uSpecPower, specPower)
        GLES20.glUniform1f(worldShader.uSpecStrength, specStrength)

        val fb = mesh.buffer
        fb.position(0)
        GLES20.glEnableVertexAttribArray(worldShader.aPos)
        GLES20.glVertexAttribPointer(worldShader.aPos, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)
        fb.position(3)
        GLES20.glEnableVertexAttribArray(worldShader.aNormal)
        GLES20.glVertexAttribPointer(worldShader.aNormal, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)
        fb.position(6)
        GLES20.glEnableVertexAttribArray(worldShader.aUv)
        GLES20.glVertexAttribPointer(worldShader.aUv, 2, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)
        fb.position(8)
        GLES20.glEnableVertexAttribArray(worldShader.aColor)
        GLES20.glVertexAttribPointer(worldShader.aColor, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)

        GLES20.glDisableVertexAttribArray(worldShader.aPos)
        GLES20.glDisableVertexAttribArray(worldShader.aNormal)
        GLES20.glDisableVertexAttribArray(worldShader.aUv)
        GLES20.glDisableVertexAttribArray(worldShader.aColor)
    }

    private fun drawBarrels(level: LevelData) {
        for (b in level.barrels) {
            if (b.exploded) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, b.x, b.y, b.z)
            drawWorldMesh(barrelMesh, TexId.BARREL_GOLD, 0f, 0f, 1f, 0.96f, 0.85f, 1f, 0.12f, 40f, 0.55f)
        }
    }

    private fun drawValves(level: LevelData) {
        for (v in level.valves) {
            // Pedestal
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, v.x, v.y + 0.65f, v.z)
            Matrix.scaleM(modelMatrix, 0, 0.42f, 1.3f, 0.42f)
            drawWorldMesh(unitCube, TexId.DARK_STEEL, 0f, 0f, 1f, 1f, 1f, 1f, 0f, 40f, 0.5f)
            // Spinning wheel (red until opened, emerald-gold once opened!)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, v.x, v.y + 1.48f, v.z)
            val spin = if (v.activated) engine.animTime * 110f else sin(engine.animTime * 3f) * 18f
            Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
            if (v.activated) {
                drawWorldMesh(valveWheelMesh, TexId.CREAM_GOLD, 0f, 0f, 0.45f, 1f, 0.62f, 1f, 0.65f, 64f, 0.8f)
            } else {
                drawWorldMesh(valveWheelMesh, TexId.VALVE_RED, 0f, 0f, 1f, 0.42f, 0.30f, 1f, 0.45f, 48f, 0.65f)
            }
        }
    }

    private fun drawPickups(level: LevelData) {
        val bob = sin(engine.animTime * 3.4f) * 0.14f
        val spin = engine.animTime * 68f
        for (pk in level.pickups) {
            if (pk.collected) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pk.x, pk.y + 0.85f + bob, pk.z)
            Matrix.rotateM(modelMatrix, 0, spin, 0f, 1f, 0f)
            when (pk.type) {
                PickupType.HEALTH -> {
                    Matrix.scaleM(modelMatrix, 0, 0.45f, 0.45f, 0.45f)
                    drawWorldMesh(unitCube, TexId.CREAM_GOLD, 0f, 0f, 0.35f, 1f, 0.56f, 1f, 0.65f, 64f, 0.9f)
                }
                PickupType.SHIELD -> {
                    Matrix.scaleM(modelMatrix, 0, 0.38f, 0.38f, 0.38f)
                    drawWorldMesh(sphereMesh, TexId.ACID_COBALT, 0f, 0f, 0.38f, 0.86f, 1f, 1f, 0.7f, 64f, 0.9f)
                }
                PickupType.AMMO -> {
                    Matrix.scaleM(modelMatrix, 0, 0.55f, 0.34f, 0.36f)
                    drawWorldMesh(unitCube, TexId.BRASS, 0f, 0f, 1f, 0.88f, 0.42f, 1f, 0.42f, 48f, 0.8f)
                }
            }
        }
    }

    private fun drawLoreTerminal(level: LevelData) {
        val lt = level.loreTerminal
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, lt.x, lt.y + 0.7f, lt.z)
        Matrix.scaleM(modelMatrix, 0, 0.52f, 1.4f, 0.36f)
        drawWorldMesh(unitCube, TexId.BRASS, 0f, 0f, 1f, 0.9f, 0.65f, 1f, 0.08f, 64f, 0.8f)
        // Floating glowing gold holo crystal
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, lt.x, lt.y + 1.85f + sin(engine.animTime * 2.5f) * 0.1f, lt.z)
        Matrix.rotateM(modelMatrix, 0, engine.animTime * 55f, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.24f, 0.32f, 0.24f)
        val em = if (lt.discovered) 0.2f else 0.85f
        drawWorldMesh(unitCube, TexId.CREAM_GOLD, 0f, 0f, 1f, 0.86f, 0.36f, 1f, em, 96f, 0.95f)
    }

    private fun drawEnemies() {
        for (e in engine.enemies) {
            if (!e.alive) continue
            val flash = e.hitFlash
            val baseR = 1f + flash * 1.4f
            val baseG = 1f + flash * 0.5f
            val baseB = 1f + flash * 0.5f
            val yawDeg = Math.toDegrees(e.yaw.toDouble()).toFloat()

            when (e.type) {
                EnemyType.ACID_DRONE -> {
                    // Central spherical chassis
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, e.y, e.z)
                    Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.42f, 0.38f, 0.46f)
                    drawWorldMesh(sphereMesh, TexId.ACID_COBALT, 0f, 0f, baseR, baseG, baseB, 1f, 0.18f + flash * 0.5f, 64f, 0.9f)
                    // Glowing cyan visor eye (headshot weak point!)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, e.y, e.z)
                    Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                    Matrix.translateM(modelMatrix, 0, 0f, 0f, 0.38f)
                    Matrix.scaleM(modelMatrix, 0, 0.18f, 0.14f, 0.14f)
                    drawWorldMesh(sphereMesh, TexId.CREAM_GOLD, 0f, 0f, 0.45f + e.chargeTelegraph * 0.6f, 0.95f - e.chargeTelegraph * 0.4f, 1f, 1f, 0.95f, 96f, 1f)
                    // Brass hovering rotor ring
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, e.y, e.z)
                    Matrix.rotateM(modelMatrix, 0, engine.animTime * 140f, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.62f, 0.32f, 0.62f)
                    drawWorldMesh(torusMesh, TexId.BRASS, 0f, 0f, 1f, 0.85f, 0.48f, 1f, 0.1f, 64f, 0.85f)
                }

                EnemyType.FOAM_STRIKER -> {
                    val stride = sin(engine.animTime * 9f + e.id) * 0.15f
                    // Legs/torso
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, e.y + 0.85f, e.z)
                    Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.68f, 1.15f, 0.46f)
                    drawWorldMesh(unitCube, TexId.ACID_COBALT, 0f, 0f, baseR, baseG, baseB, 1f, 0.12f + flash * 0.4f, 48f, 0.7f)
                    // Glowing head sphere
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, e.y + e.type.headCenterY + stride * 0.2f, e.z)
                    Matrix.scaleM(modelMatrix, 0, 0.28f, 0.28f, 0.28f)
                    drawWorldMesh(sphereMesh, TexId.CREAM_GOLD, 0f, 0f, 0.35f, 0.92f, 1f, 1f, 0.85f, 96f, 0.95f)
                    // Two angled razor arms
                    for (side in listOf(-1f, 1f)) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, e.x, e.y + 1.05f, e.z)
                        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                        Matrix.translateM(modelMatrix, 0, side * 0.48f, stride * side, 0.28f)
                        Matrix.scaleM(modelMatrix, 0, 0.18f, 0.22f, 0.72f)
                        drawWorldMesh(unitCube, TexId.BRASS, 0f, 0f, 1f, 0.88f, 0.50f, 1f, 0.08f, 64f, 0.85f)
                    }
                }

                EnemyType.CAULDRON_GUARD -> {
                    // Heavy cylindrical armored torso
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, e.y, e.z)
                    Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 1.38f, 1.38f, 1.38f)
                    drawWorldMesh(barrelMesh, TexId.DARK_STEEL, 0f, 0f, baseR * 0.85f, baseG * 0.95f, baseB * 1.15f, 1f, 0.08f + flash * 0.45f, 48f, 0.75f)
                    // Brass shoulder pauldrons
                    for (side in listOf(-1f, 1f)) {
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, e.x, e.y + 1.55f, e.z)
                        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                        Matrix.translateM(modelMatrix, 0, side * 0.85f, 0f, 0f)
                        Matrix.scaleM(modelMatrix, 0, 0.52f, 0.58f, 0.72f)
                        drawWorldMesh(unitCube, TexId.BRASS, 0f, 0f, baseR, baseG * 0.88f, baseB * 0.58f, 1f, 0.08f, 64f, 0.9f)
                    }
                    // Glowing cyan helmet core (headshot!)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, e.y + e.type.headCenterY, e.z)
                    Matrix.scaleM(modelMatrix, 0, 0.36f, 0.36f, 0.36f)
                    drawWorldMesh(sphereMesh, TexId.ACID_COBALT, 0f, 0f, 0.4f + e.chargeTelegraph * 0.6f, 0.9f, 1f, 1f, 0.9f, 96f, 1f)
                }

                EnemyType.KROM_BOSS -> {
                    val coreY = e.y + 2.1f
                    // Pulsing molten-gold/cyan core sphere
                    val pulse = 0.78f + sin(engine.animTime * 5f) * 0.06f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, coreY, e.z)
                    Matrix.scaleM(modelMatrix, 0, pulse, pulse, pulse)
                    val cr = if (e.phase2) 1.0f else 0.35f + flash
                    val cg = if (e.phase2) 0.45f else 0.90f
                    val cb = if (e.phase2) 0.25f else 1.0f
                    drawWorldMesh(sphereMesh, TexId.CREAM_GOLD, 0f, 0f, cr, cg, cb, 1f, 0.92f, 96f, 1f)

                    // Outer gyroscopic bronze ring 1
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, coreY, e.z)
                    Matrix.rotateM(modelMatrix, 0, engine.animTime * 55f, 0f, 1f, 0f)
                    Matrix.rotateM(modelMatrix, 0, 35f, 1f, 0f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 1.85f, 1.1f, 1.85f)
                    drawWorldMesh(torusMesh, TexId.BRASS, 0f, 0f, baseR, baseG * 0.86f, baseB * 0.50f, 1f, 0.16f + flash * 0.4f, 64f, 0.95f)

                    // Inner counter-rotating ring 2
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, e.x, coreY, e.z)
                    Matrix.rotateM(modelMatrix, 0, -engine.animTime * 88f, 1f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 1.38f, 0.95f, 1.38f)
                    drawWorldMesh(torusMesh, TexId.ACID_COBALT, 0f, 0f, 0.45f, 0.88f, 1f, 1f, 0.48f, 80f, 0.95f)
                }
            }
        }
    }

    private fun drawVfx() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        vfxShader.use()

        // Enemy plasma orbs
        for (p in engine.projectiles) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            val s = if (p.fromBoss) 0.30f else 0.19f
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(vfxShader.uMvp, 1, false, mvpMatrix, 0)
            if (p.fromBoss) GLES20.glUniform4f(vfxShader.uColor, 1f, 0.55f, 0.18f, 0.95f)
            else GLES20.glUniform4f(vfxShader.uColor, 0.32f, 0.90f, 1.0f, 0.95f)
            drawVfxMesh(sphereMesh)
        }

        // Explosion/spark particles
        for (pt in engine.particles) {
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pt.x, pt.y, pt.z)
            val s = pt.size * (0.4f + alpha * 0.8f)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(vfxShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(vfxShader.uColor, pt.r, pt.g, pt.b, alpha)
            drawVfxMesh(unitCube)
        }

        // Bullet tracers (thin GL_LINES ribbons)
        for (tr in engine.tracers) {
            val alpha = (tr.life / tr.maxLife).coerceIn(0f, 1f)
            val verts = floatArrayOf(tr.x0, tr.y0, tr.z0, tr.x1, tr.y1, tr.z1)
            val fb: FloatBuffer = ByteBuffer.allocateDirect(24).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(verts); position(0)
            }
            GLES20.glUniformMatrix4fv(vfxShader.uMvp, 1, false, vpMatrix, 0)
            GLES20.glUniform4f(vfxShader.uColor, tr.r, tr.g, tr.b, alpha)
            GLES20.glLineWidth(3.5f)
            GLES20.glEnableVertexAttribArray(vfxShader.aPos)
            GLES20.glVertexAttribPointer(vfxShader.aPos, 3, GLES20.GL_FLOAT, false, 0, fb)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)
            GLES20.glDisableVertexAttribArray(vfxShader.aPos)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawVfxMesh(mesh: GlMesh) {
        val fb = mesh.buffer
        fb.position(0)
        GLES20.glEnableVertexAttribArray(vfxShader.aPos)
        GLES20.glVertexAttribPointer(vfxShader.aPos, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, fb)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(vfxShader.aPos)
    }

    private fun drawWeaponViewmodel(aspect: Float) {
        val wm = weaponMeshes[engine.currentWeapon] ?: return
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        Matrix.perspectiveM(vmProjMatrix, 0, 58f, aspect, 0.05f, 10f)

        val ads = engine.adsLerp
        val kick = engine.weaponKick
        val bobX = cos(engine.walkBobTime) * 0.012f * (1f - ads * 0.7f)
        val bobY = sin(engine.walkBobTime * 2f) * 0.010f * (1f - ads * 0.7f)
        val reloadT = engine.getReloadProgress()
        val reloadDip = sin(reloadT * PI.toFloat()) * -0.18f
        val switchDip = engine.weaponSwitchAnim * -0.22f
        val slideTilt = if (engine.slideTimer > 0f) -18f else 0f

        val baseX = 0.21f * (1f - ads) + bobX
        val baseY = (-0.21f + 0.065f * ads) + bobY + reloadDip + switchDip
        val baseZ = -0.44f + 0.08f * ads + kick * 0.065f

        Matrix.setIdentityM(vmModelMatrix, 0)
        Matrix.translateM(vmModelMatrix, 0, baseX, baseY, baseZ)
        Matrix.rotateM(vmModelMatrix, 0, kick * 9.5f, 1f, 0f, 0f)
        Matrix.rotateM(vmModelMatrix, 0, slideTilt + sin(reloadT * PI.toFloat()) * -24f, 0f, 0f, 1f)

        worldShader.use()
        GLES20.glUniform3f(worldShader.uCameraPos, 0f, 0f, 0f)
        GLES20.glUniform3f(worldShader.uCameraDir, 0f, 0f, -1f)
        GLES20.glUniform1f(worldShader.uFogStart, 50f)
        GLES20.glUniform1f(worldShader.uFogEnd, 100f)
        GLES20.glUniform1f(worldShader.uFlashlight, 0f)
        if (engine.muzzleFlashTimer > 0f) {
            setLight(0, 0.1f, 0.05f, wm.muzzleZ, 4.5f, 1.0f, 0.84f, 0.44f)
            GLES20.glUniform1i(worldShader.uLightCount, 1)
            GLES20.glUniform4fv(worldShader.uLightPos, WorldShaderProgram.MAX_LIGHTS, lightPosArr, 0)
            GLES20.glUniform3fv(worldShader.uLightColor, WorldShaderProgram.MAX_LIGHTS, lightColArr, 0)
        } else {
            GLES20.glUniform1i(worldShader.uLightCount, 0)
        }

        drawWorldMesh(wm.body, TexId.DARK_STEEL, 0f, 0f, 1f, 1f, 1f, 1f, 0.04f, 64f, 0.85f, vmProjMatrix, vmModelMatrix)
        drawWorldMesh(wm.brassTrim, TexId.BRASS, 0f, 0f, 1f, 0.90f, 0.56f, 1f, 0.08f, 96f, 1.0f, vmProjMatrix, vmModelMatrix)
        val glowCol = engine.currentWeapon.tracerColor
        val gr = ((glowCol shr 16) and 0xFF) / 255f
        val gg = ((glowCol shr 8) and 0xFF) / 255f
        val gb = (glowCol and 0xFF) / 255f
        drawWorldMesh(wm.glowCoil, TexId.CREAM_GOLD, engine.animTime * 0.5f, 0f, gr, gg, gb, 1f, 0.85f, 96f, 1f, vmProjMatrix, vmModelMatrix)

        // 3D Muzzle flash burst!
        if (engine.muzzleFlashTimer > 0f) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            Matrix.translateM(vmModelMatrix, 0, 0f, 0.045f, wm.muzzleZ)
            Matrix.rotateM(vmModelMatrix, 0, engine.animTime * 1400f, 0f, 0f, 1f)
            drawWorldMesh(muzzleStarMesh, TexId.CREAM_GOLD, 0f, 0f, 1f, 0.9f, 0.45f, 0.95f, 1.0f, 12f, 0f, vmProjMatrix, vmModelMatrix)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
    }

    private fun buildWeaponViewModel(id: WeaponId): WeaponViewMesh {
        val body = MeshBuilder(11 * 180)
        val brass = MeshBuilder(11 * 180)
        val glow = MeshBuilder(11 * 72)
        val muzzleZ: Float
        when (id) {
            WeaponId.SIYAH_9 -> {
                body.addBox(-0.032f, -0.02f, -0.26f, 0.032f, 0.055f, 0.14f, 2f)
                body.addBox(-0.024f, -0.15f, 0.02f, 0.024f, -0.02f, 0.11f, 2f)
                brass.addBox(-0.034f, 0.015f, -0.24f, 0.034f, 0.038f, 0.10f, 3f)
                brass.addBox(-0.010f, 0.055f, -0.24f, 0.010f, 0.072f, -0.22f, 3f)
                glow.addBox(-0.012f, 0.055f, 0.06f, 0.012f, 0.072f, 0.09f, 2f)
                muzzleZ = -0.32f
            }
            WeaponId.KREMA_12 -> {
                // Heavy double-barrel pressurized brass shotgun!
                body.addBox(-0.055f, -0.02f, -0.44f, 0.055f, 0.065f, 0.18f, 1.8f)
                body.addBox(-0.038f, -0.12f, 0.06f, 0.038f, -0.02f, 0.18f, 1.8f)
                brass.addBox(-0.042f, 0.015f, -0.52f, -0.008f, 0.056f, -0.08f, 3f)
                brass.addBox(0.008f, 0.015f, -0.52f, 0.042f, 0.056f, -0.08f, 3f)
                brass.addBox(-0.058f, 0.02f, -0.22f, 0.058f, 0.07f, -0.14f, 2.4f)
                glow.addBox(-0.048f, 0.00f, -0.08f, 0.048f, 0.025f, 0.08f, 2f)
                muzzleZ = -0.52f
            }
            WeaponId.BAL_V4 -> {
                // Sleek tactical Anatolian bullpup-inspired brass & espresso assault rifle
                body.addBox(-0.042f, -0.03f, -0.46f, 0.042f, 0.068f, 0.22f, 1.8f)
                body.addBox(-0.032f, -0.14f, -0.14f, 0.032f, -0.03f, -0.04f, 2f) // magazine
                body.addBox(-0.028f, -0.13f, 0.08f, 0.028f, -0.03f, 0.18f, 2f)
                brass.addBox(-0.045f, 0.024f, -0.42f, 0.045f, 0.052f, 0.16f, 2.4f)
                brass.addBox(-0.018f, 0.068f, -0.06f, 0.018f, 0.105f, 0.08f, 3f) // sight hood
                brass.addBox(-0.014f, 0.02f, -0.60f, 0.014f, 0.048f, -0.44f, 3f) // barrel
                glow.addBox(-0.028f, 0.074f, 0.02f, 0.028f, 0.092f, 0.04f, 2f) // holo reticle bar
                glow.addBox(-0.046f, 0.008f, -0.26f, 0.046f, 0.024f, -0.08f, 2f) // honey pressure tube
                muzzleZ = -0.66f
            }
            WeaponId.KEHRIBAR -> {
                // Long crystalline amber thermal rail sniper!
                body.addBox(-0.038f, -0.025f, -0.62f, 0.038f, 0.062f, 0.24f, 1.6f)
                brass.addBox(-0.042f, 0.02f, -0.58f, 0.042f, 0.048f, 0.16f, 2f)
                brass.addBox(-0.026f, 0.068f, -0.20f, 0.026f, 0.118f, 0.08f, 2f) // scope body
                glow.addBox(-0.018f, 0.015f, -0.54f, 0.018f, 0.038f, -0.04f, 2f) // glowing cyan rail core
                glow.addBox(-0.016f, 0.082f, 0.07f, 0.016f, 0.104f, 0.09f, 2f) // scope ocular glow
                muzzleZ = -0.68f
            }
        }
        return WeaponViewMesh(body.build(), brass.build(), glow.build(), muzzleZ)
    }

    fun release() {
        if (::textures.isInitialized) textures.release()
        if (::worldShader.isInitialized) worldShader.release()
        if (::skyShader.isInitialized) skyShader.release()
        if (::vfxShader.isInitialized) vfxShader.release()
    }
}
