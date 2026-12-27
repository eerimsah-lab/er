package com.example.game

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class GameOutcome {
    PLAYING,
    VICTORY,
    DEFEAT,
}

class EnemyEntity(
    val id: Int,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    var z: Float,
    var hp: Float,
    val maxHp: Float,
    var yaw: Float = 0f,
    var attackTimer: Float = 1.2f,
    var hitFlash: Float = 0f,
    var strafeDir: Float = 1f,
    var strafeTimer: Float = 2f,
    var hoverPhase: Float = 0f,
    var chargeTelegraph: Float = 0f,
    var alive: Boolean = true,
    var phase2: Boolean = false,
)

class ProjectileEntity(
    var x: Float, var y: Float, var z: Float,
    val vx: Float, val vy: Float, val vz: Float,
    val damage: Float,
    var life: Float,
    val fromBoss: Boolean = false,
)

class TracerVfx(
    val x0: Float, val y0: Float, val z0: Float,
    val x1: Float, val y1: Float, val z1: Float,
    val r: Float, val g: Float, val b: Float,
    var life: Float,
    val maxLife: Float,
)

class ParticleVfx(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    val r: Float, val g: Float, val b: Float,
    var size: Float,
    var life: Float,
    val maxLife: Float,
    val gravity: Float = 6.5f,
)

data class HudState(
    val chapterIndex: Int = 0,
    val isArena: Boolean = false,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val shield: Float = 60f,
    val maxShield: Float = 60f,
    val stamina: Float = 100f,
    val weapon: WeaponId = WeaponId.BAL_V4,
    val ammoInMag: Int = 30,
    val ammoReserve: Int = 180,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isAds: Boolean = false,
    val isSliding: Boolean = false,
    val crosshairSpread: Float = 1f,
    val hitMarkerAlpha: Float = 0f,
    val hitMarkerHeadshot: Boolean = false,
    val hitMarkerKill: Boolean = false,
    val damageFlashAlpha: Float = 0f,
    val lowHealthPulse: Float = 0f,
    val objectiveText: String = "",
    val objectiveDistance: Int = 0,
    val valvesDone: Int = 0,
    val valvesTotal: Int = 0,
    val enemiesRemaining: Int = 0,
    val currentWave: Int = 1,
    val totalWaves: Int = 2,
    val bossHpFraction: Float = -1f,
    val bossName: String = "",
    val canInteractLabel: String? = null,
    val radioSpeaker: String? = null,
    val radioText: String? = null,
    val score: Int = 0,
    val headshots: Int = 0,
    val shotsFired: Int = 0,
    val shotsHit: Int = 0,
    val elapsedSeconds: Int = 0,
    val outcome: GameOutcome = GameOutcome.PLAYING,
    val discoveredLoreId: String? = null,
    val enemyOnCrosshair: Boolean = false,
    val killFeedText: String? = null,
)

class GameEngine(
    context: Context,
    val audio: AudioEngine,
) {
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    // Settings
    @Volatile var lookSensitivity: Float = 1.0f
    @Volatile var invertY: Boolean = false
    @Volatile var aimAssist: Boolean = true
    @Volatile var autoFire: Boolean = false
    @Volatile var vibrationEnabled: Boolean = true

    // Input state (written from UI thread, read in GL render loop)
    @Volatile var moveX: Float = 0f // -1 left .. +1 right
    @Volatile var moveY: Float = 0f // -1 back .. +1 forward
    @Volatile var firingHeld: Boolean = false
    @Volatile var fireQueued: Boolean = false
    @Volatile var adsHeld: Boolean = false
    @Volatile var jumpQueued: Boolean = false
    @Volatile var slideQueued: Boolean = false
    @Volatile var reloadQueued: Boolean = false
    @Volatile var interactQueued: Boolean = false
    @Volatile var paused: Boolean = false

    private var pendingYawDelta = 0f
    private var pendingPitchDelta = 0f
    private val inputLock = Any()

    // Active level & entities
    @Volatile var level: LevelData = LevelBuilder.build(0)
        private set
    val enemies = mutableListOf<EnemyEntity>()
    val projectiles = mutableListOf<ProjectileEntity>()
    val tracers = mutableListOf<TracerVfx>()
    val particles = mutableListOf<ParticleVfx>()
    @Volatile var worldRevision: Int = 1

    // Player kinematics
    var playerX = 0f
    var playerY = 0f
    var playerZ = 0f
    var velX = 0f
    var velY = 0f
    var velZ = 0f
    var yaw = 0f   // 0 = looking along -Z
    var pitch = 0f // radians
    var grounded = true
    private var coyoteTimer = 0f
    private var eyeOffset = 1.66f
    private var landDip = 0f
    var cameraRoll = 0f
    var walkBobTime = 0f
    private var stepAccum = 0f
    var slideTimer = 0f
    private var slideDirX = 0f
    private var slideDirZ = -1f
    var stamina = 100f

    // Player combat state
    var health = 100f
    var shield = 60f
    private var shieldRegenDelay = 0f
    var currentWeapon: WeaponId = WeaponId.BAL_V4
    private val magCounts = IntArray(WeaponId.entries.size) { WeaponId.entries[it].magSize }
    private val reserveCounts = IntArray(WeaponId.entries.size) { WeaponId.entries[it].reserveMax }
    private var fireCooldown = 0f
    private var reloading = false
    private var reloadTimer = 0f
    var adsLerp = 0f
    var recoilPitchOffset = 0f
    var recoilYawOffset = 0f
    var weaponKick = 0f
    var weaponSwitchAnim = 0f
    var muzzleFlashTimer = 0f
    var currentFov = 68f
    private var spreadBloom = 0f
    var screenShake = 0f

    // Feedback
    private var hitMarkerTimer = 0f
    private var hitMarkerHead = false
    private var hitMarkerKill = false
    private var damageFlash = 0f
    private var killFeedText: String? = null
    private var killFeedTimer = 0f
    private var enemyOnCrosshair = false

    // Story & wave progression
    var chapterIndex = 0
    var isArenaMode = false
    private var currentWave = 1
    private var totalWaves = 2
    private var nextEnemyId = 1
    var score = 0
    var headshots = 0
    var shotsFired = 0
    var shotsHit = 0
    var elapsedTime = 0f
    var outcome: GameOutcome = GameOutcome.PLAYING
    private var discoveredLoreId: String? = null
    private var midLineTriggered = false
    private var radioQueue = ArrayDeque<RadioLine>()
    private var activeRadio: RadioLine? = null
    private var radioTimer = 0f
    private var rng = Random(System.currentTimeMillis())

    @Volatile var hudState: HudState = HudState()
        private set
    private var hudAccum = 0f
    var animTime = 0f

    fun startMission(chapterIdx: Int, arena: Boolean = false) {
        synchronized(inputLock) {
            pendingYawDelta = 0f
            pendingPitchDelta = 0f
        }
        chapterIndex = chapterIdx.coerceIn(0, StoryCatalog.chapters.lastIndex)
        isArenaMode = arena
        level = LevelBuilder.build(if (arena) 7 else chapterIndex, isArena = arena)
        worldRevision++

        playerX = level.spawnPos.x
        playerY = level.spawnPos.y
        playerZ = level.spawnPos.z
        velX = 0f; velY = 0f; velZ = 0f
        yaw = level.spawnYaw
        pitch = 0f
        grounded = true
        eyeOffset = 1.66f
        slideTimer = 0f
        stamina = 100f
        cameraRoll = 0f
        landDip = 0f

        health = 100f
        shield = 60f
        shieldRegenDelay = 0f
        currentWeapon = if (chapterIdx == 0 && !arena) WeaponId.BAL_V4 else currentWeapon
        WeaponId.entries.forEachIndexed { idx, w ->
            magCounts[idx] = w.magSize
            reserveCounts[idx] = w.reserveMax
        }
        reloading = false
        reloadTimer = 0f
        fireCooldown = 0f
        adsLerp = 0f
        recoilPitchOffset = 0f
        recoilYawOffset = 0f
        weaponKick = 0f
        muzzleFlashTimer = 0f
        spreadBloom = 0f
        screenShake = 0f

        enemies.clear()
        projectiles.clear()
        tracers.clear()
        particles.clear()
        nextEnemyId = 1

        val spec = StoryCatalog.chapters[chapterIndex]
        currentWave = 1
        totalWaves = if (arena) 999 else spec.totalWaves
        score = 0
        headshots = 0
        shotsFired = 0
        shotsHit = 0
        elapsedTime = 0f
        outcome = GameOutcome.PLAYING
        discoveredLoreId = null
        midLineTriggered = false
        paused = false
        firingHeld = false
        adsHeld = false
        killFeedText = null

        radioQueue.clear()
        if (arena) {
            radioQueue.addLast(RadioLine("ELA", "Hayatta Kalma Arenası aktif. Dalgaları kır ve rekorunu geliştir!"))
        } else {
            spec.introLines.forEach { radioQueue.addLast(it) }
        }
        activeRadio = null
        radioTimer = 0f

        spawnWave(1)
        pushHudState()
    }

    fun addLookDelta(dxPx: Float, dyPx: Float) {
        val sens = 0.0034f * lookSensitivity * (if (adsHeld) 0.56f else 1.0f)
        synchronized(inputLock) {
            pendingYawDelta -= dxPx * sens
            pendingPitchDelta -= dyPx * sens * (if (invertY) -1f else 1f)
        }
    }

    fun switchWeapon(weapon: WeaponId) {
        if (weapon == currentWeapon) return
        currentWeapon = weapon
        reloading = false
        reloadTimer = 0f
        weaponSwitchAnim = 1f
        fireCooldown = 0.16f
        audio.playWeaponSwitch()
        pushHudState()
    }

    fun cycleWeapon() {
        val list = WeaponId.entries
        switchWeapon(list[(currentWeapon.ordinal + 1) % list.size])
    }

    fun getEyePosition(): Triple<Float, Float, Float> {
        val bobY = if (grounded && slideTimer <= 0f) sin(walkBobTime * 2f) * 0.042f * moveMagnitude() else 0f
        val shakeY = if (screenShake > 0f) (rng.nextFloat() - 0.5f) * screenShake * 0.12f else 0f
        return Triple(playerX, playerY + eyeOffset + bobY + landDip + shakeY, playerZ)
    }

    fun getCameraDir(): Triple<Float, Float, Float> {
        val p = (pitch + recoilPitchOffset).coerceIn(-1.35f, 1.35f)
        val y = yaw + recoilYawOffset
        val cp = cos(p)
        val dx = -sin(y) * cp
        val dy = sin(p)
        val dz = -cos(y) * cp
        return Triple(dx, dy, dz)
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        animTime += dt
        if (paused || outcome != GameOutcome.PLAYING) {
            return
        }

        elapsedTime += dt

        // Apply look input smoothly ("kaymak" crisp response)
        var dYaw = 0f
        var dPitch = 0f
        synchronized(inputLock) {
            dYaw = pendingYawDelta
            dPitch = pendingPitchDelta
            pendingYawDelta = 0f
            pendingPitchDelta = 0f
        }
        yaw += dYaw
        pitch = (pitch + dPitch).coerceIn(-1.30f, 1.30f)

        updatePlayerMovement(dt)
        updateWeaponAndCombat(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateVfx(dt)
        updateWorldObjects(dt)
        updateRadio(dt)
        checkWaveProgression()

        hudAccum += dt
        if (hudAccum >= 0.032f) {
            hudAccum = 0f
            pushHudState()
        }
    }

    private fun moveMagnitude(): Float = sqrt(moveX * moveX + moveY * moveY).coerceIn(0f, 1f)

    private fun updatePlayerMovement(dt: Float) {
        val fwdX = -sin(yaw)
        val fwdZ = -cos(yaw)
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)

        val rawInputX = moveX
        val rawInputY = moveY
        val mag = sqrt(rawInputX * rawInputX + rawInputY * rawInputY)
        val wishDirX = if (mag > 0.05f) (rightX * rawInputX + fwdX * rawInputY) / max(1f, mag) else 0f
        val wishDirZ = if (mag > 0.05f) (rightZ * rawInputX + fwdZ * rawInputY) / max(1f, mag) else 0f

        // KAYMAK SLIDE trigger!
        if (slideQueued) {
            slideQueued = false
            if (slideTimer <= 0f && grounded && stamina >= 22f) {
                slideTimer = 0.72f
                stamina = (stamina - 24f).coerceAtLeast(0f)
                if (mag > 0.1f) {
                    val norm = 1f / max(0.01f, sqrt(wishDirX * wishDirX + wishDirZ * wishDirZ))
                    slideDirX = wishDirX * norm
                    slideDirZ = wishDirZ * norm
                } else {
                    slideDirX = fwdX
                    slideDirZ = fwdZ
                }
                velX = slideDirX * 14.5f
                velZ = slideDirZ * 14.5f
                audio.playSlide()
                vibrate(25)
            }
        }

        if (slideTimer > 0f) {
            slideTimer -= dt
            val decel = 7.8f
            velX -= velX * decel * dt * 0.25f
            velZ -= velZ * decel * dt * 0.25f
            eyeOffset += (0.88f - eyeOffset) * (dt * 12f).coerceAtMost(1f)
            cameraRoll += (0.085f - cameraRoll) * (dt * 10f).coerceAtMost(1f)
        } else {
            val baseSpeed = if (adsHeld) 4.4f else 7.6f
            val targetVx = wishDirX * baseSpeed
            val targetVz = wishDirZ * baseSpeed
            val accel = if (grounded) 14f else 5.5f
            velX += (targetVx - velX) * (accel * dt).coerceAtMost(1f)
            velZ += (targetVz - velZ) * (accel * dt).coerceAtMost(1f)
            eyeOffset += (1.66f - eyeOffset) * (dt * 10f).coerceAtMost(1f)
            val targetRoll = -rawInputX * 0.025f
            cameraRoll += (targetRoll - cameraRoll) * (dt * 8f).coerceAtMost(1f)
            stamina = (stamina + 20f * dt).coerceAtMost(100f)
        }

        // Jump with coyote time
        if (grounded) coyoteTimer = 0.12f else coyoteTimer -= dt
        if (jumpQueued) {
            jumpQueued = false
            if (coyoteTimer > 0f) {
                velY = 7.6f
                grounded = false
                coyoteTimer = 0f
                slideTimer = 0f
                audio.playStep()
            }
        }

        // Gravity
        velY -= 19.5f * dt
        val prevY = playerY

        // Move XZ with smooth wall sliding
        val r = 0.52f
        val nextX = (playerX + velX * dt).coerceIn(-level.boundsHalfX, level.boundsHalfX)
        if (!hitsWall(nextX, playerZ, playerY, r)) {
            playerX = nextX
        } else {
            velX = 0f
        }
        val nextZ = (playerZ + velZ * dt).coerceIn(-level.boundsHalfZ, level.boundsHalfZ)
        if (!hitsWall(playerX, nextZ, playerY, r)) {
            playerZ = nextZ
        } else {
            velZ = 0f
        }

        // Vertical floor / balcony ramp height
        playerY += velY * dt
        val floorH = floorHeightAt(playerX, playerZ, prevY + 0.7f)
        if (playerY <= floorH) {
            if (!grounded && velY < -6.5f) {
                landDip = -0.18f
                audio.playLand()
            }
            playerY = floorH
            velY = 0f
            grounded = true
        } else {
            grounded = false
        }
        landDip *= max(0f, 1f - dt * 11f)

        // Walk bob & footstep audio
        val horizSpeed = sqrt(velX * velX + velZ * velZ)
        if (grounded && slideTimer <= 0f && horizSpeed > 1.2f) {
            walkBobTime += dt * horizSpeed * 0.9f
            stepAccum += dt * horizSpeed
            if (stepAccum > 3.1f) {
                stepAccum = 0f
                audio.playStep()
            }
        }

        // Shield gentle regen after 4 seconds out of danger
        shieldRegenDelay -= dt
        if (shieldRegenDelay <= 0f && shield < 60f) {
            shield = (shield + 14f * dt).coerceAtMost(60f)
        }
    }

    private fun hitsWall(x: Float, z: Float, y: Float, radius: Float): Boolean {
        for (box in level.colliders) {
            if (y + 1.6f < box.minY || y + 0.45f > box.maxY) continue
            if (box.containsXZ(x, z, radius)) return true
        }
        return false
    }

    private fun floorHeightAt(x: Float, z: Float, maxAllowedY: Float): Float {
        var best = 0f
        for (f in level.floors) {
            val h = f.heightAt(x, z) ?: continue
            if (h <= maxAllowedY && h > best) best = h
        }
        return best
    }

    private fun updateWeaponAndCombat(dt: Float) {
        val targetAds = if (adsHeld && !reloading) 1f else 0f
        adsLerp += (targetAds - adsLerp) * (dt * 12f).coerceAtMost(1f)
        val targetFov = 68f + (currentWeapon.adsFov - 68f) * adsLerp + (if (slideTimer > 0f) 7f else 0f)
        currentFov += (targetFov - currentFov) * (dt * 10f).coerceAtMost(1f)

        // Spring recoil & bloom recovery
        recoilPitchOffset *= max(0f, 1f - dt * 11.5f)
        recoilYawOffset *= max(0f, 1f - dt * 11.5f)
        weaponKick *= max(0f, 1f - dt * 14f)
        weaponSwitchAnim = max(0f, weaponSwitchAnim - dt * 4.5f)
        muzzleFlashTimer = max(0f, muzzleFlashTimer - dt)
        spreadBloom = max(0f, spreadBloom - dt * 0.14f)
        screenShake = max(0f, screenShake - dt * 4.2f)
        hitMarkerTimer = max(0f, hitMarkerTimer - dt * 3.6f)
        damageFlash = max(0f, damageFlash - dt * 2.8f)
        if (killFeedTimer > 0f) {
            killFeedTimer -= dt
            if (killFeedTimer <= 0f) killFeedText = null
        }

        // Check enemy on crosshair (for reticle color + optional soft aim assist & auto-fire)
        val aimTarget = findAimTarget(maxAngle = if (aimAssist) 0.085f else 0.045f)
        enemyOnCrosshair = aimTarget != null
        if (aimAssist && aimTarget != null && adsHeld) {
            val (_, tx, ty, tz) = aimTarget
            val (ex, ey, ez) = getEyePosition()
            val dx = tx - ex; val dy = ty - ey; val dz = tz - ez
            val desiredYaw = Math.atan2(-dx.toDouble(), -dz.toDouble()).toFloat()
            val desiredPitch = Math.atan2(dy.toDouble(), sqrt(dx * dx + dz * dz).toDouble()).toFloat()
            var diffY = desiredYaw - yaw
            while (diffY > PI) diffY -= (2 * PI).toFloat()
            while (diffY < -PI) diffY += (2 * PI).toFloat()
            yaw += diffY * dt * 2.6f
            pitch += (desiredPitch - pitch) * dt * 2.2f
        }

        // Reload logic
        if (reloadQueued) {
            reloadQueued = false
            startReload()
        }
        if (reloading) {
            reloadTimer += dt
            if (reloadTimer >= currentWeapon.reloadTime) {
                val idx = currentWeapon.ordinal
                val need = currentWeapon.magSize - magCounts[idx]
                val take = min(need, reserveCounts[idx])
                magCounts[idx] += take
                reserveCounts[idx] -= take
                reloading = false
                reloadTimer = 0f
            }
        }

        fireCooldown = max(0f, fireCooldown - dt)
        val wantFire = fireQueued || (firingHeld && (currentWeapon.automatic || fireCooldown <= 0f)) || (autoFire && enemyOnCrosshair && !reloading)
        fireQueued = false

        if (wantFire && fireCooldown <= 0f && !reloading) {
            val idx = currentWeapon.ordinal
            if (magCounts[idx] <= 0) {
                audio.playDryFire()
                fireCooldown = 0.25f
                if (reserveCounts[idx] > 0) startReload()
            } else {
                fireWeapon()
            }
        }
    }

    private fun startReload() {
        if (reloading) return
        val idx = currentWeapon.ordinal
        if (magCounts[idx] >= currentWeapon.magSize || reserveCounts[idx] <= 0) return
        reloading = true
        reloadTimer = 0f
        audio.playReload()
    }

    private fun fireWeapon() {
        val w = currentWeapon
        val idx = w.ordinal
        magCounts[idx]--
        fireCooldown = 1f / w.fireRate
        muzzleFlashTimer = 0.065f
        weaponKick = 1.0f
        screenShake = max(screenShake, if (w == WeaponId.KREMA_12 || w == WeaponId.KEHRIBAR) 0.55f else 0.16f)
        shotsFired++

        audio.playWeaponShot(w)
        vibrate(if (w == WeaponId.KREMA_12) 38 else 18)

        val (ex, ey, ez) = getEyePosition()
        val (baseDx, baseDy, baseDz) = getCameraDir()
        val spread = (w.spreadHip + (w.spreadAds - w.spreadHip) * adsLerp) + spreadBloom

        var anyHit = false
        var anyHead = false
        var anyKill = false

        // Compute muzzle world origin slightly right-down from eye
        val rightX = cos(yaw); val rightZ = -sin(yaw)
        val mx = ex + rightX * 0.22f + baseDx * 0.55f
        val my = ey - 0.14f + baseDy * 0.55f
        val mz = ez + rightZ * 0.22f + baseDz * 0.55f

        val trR = ((w.tracerColor shr 16) and 0xFF) / 255f
        val trG = ((w.tracerColor shr 8) and 0xFF) / 255f
        val trB = (w.tracerColor and 0xFF) / 255f

        for (p in 0 until w.pellets) {
            val jx = (rng.nextFloat() - 0.5f) * 2f * spread
            val jy = (rng.nextFloat() - 0.5f) * 2f * spread
            val jz = (rng.nextFloat() - 0.5f) * 2f * spread
            var dx = baseDx + jx; var dy = baseDy + jy; var dz = baseDz + jz
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.001f)
            dx /= len; dy /= len; dz /= len

            var bestDist = w.range
            var hitEnemy: EnemyEntity? = null
            var isHeadshot = false
            var hitBarrel: BarrelObject? = null

            // Wall ray distance clamp
            val wallDist = raycastWalls(ex, ey, ez, dx, dy, dz, bestDist)
            bestDist = wallDist

            // Check enemy hitboxes (head sphere first, then body cylinder!)
            for (e in enemies) {
                if (!e.alive) continue
                val headY = e.y + e.type.headCenterY
                val hd = raySphereDist(ex, ey, ez, dx, dy, dz, e.x, headY, e.z, e.type.headRadius * 1.15f)
                if (hd != null && hd < bestDist) {
                    bestDist = hd
                    hitEnemy = e
                    hitBarrel = null
                    isHeadshot = true
                    continue
                }
                val bodyMidY = e.y + e.type.height * 0.45f
                val bodyDist = raySphereDist(ex, ey, ez, dx, dy, dz, e.x, bodyMidY, e.z, e.type.radius * 1.12f)
                if (bodyDist != null && bodyDist < bestDist) {
                    bestDist = bodyDist
                    hitEnemy = e
                    hitBarrel = null
                    isHeadshot = false
                }
            }

            // Check explosive barrels
            for (b in level.barrels) {
                if (b.exploded) continue
                val bd = raySphereDist(ex, ey, ez, dx, dy, dz, b.x, b.y + 0.72f, b.z, 0.72f)
                if (bd != null && bd < bestDist) {
                    bestDist = bd
                    hitBarrel = b
                    hitEnemy = null
                }
            }

            val endX = ex + dx * bestDist
            val endY = ey + dy * bestDist
            val endZ = ez + dz * bestDist

            tracers.add(TracerVfx(mx, my, mz, endX, endY, endZ, trR, trG, trB, 0.09f, 0.09f))

            if (hitEnemy != null) {
                val dmg = w.damage * (if (isHeadshot) w.headshotMult else 1f)
                damageEnemy(hitEnemy, dmg, isHeadshot, endX, endY, endZ)
                anyHit = true
                if (isHeadshot) anyHead = true
                if (!hitEnemy.alive) anyKill = true
            } else if (hitBarrel != null) {
                hitBarrel.hp -= w.damage
                spawnSparks(endX, endY, endZ, 1f, 0.72f, 0.22f, 8)
                if (hitBarrel.hp <= 0f && !hitBarrel.exploded) explodeBarrel(hitBarrel)
                anyHit = true
            } else if (bestDist < w.range) {
                spawnSparks(endX, endY, endZ, 1f, 0.85f, 0.50f, 5)
            }
        }

        if (anyHit) {
            shotsHit++
            hitMarkerTimer = 1f
            hitMarkerHead = anyHead
            hitMarkerKill = anyKill
            audio.playHit(anyHead, anyKill)
        }

        // Apply recoil kick
        val adsMult = 1f - adsLerp * 0.42f
        recoilPitchOffset += w.recoilPitch * adsMult
        recoilYawOffset += (rng.nextFloat() - 0.5f) * 2f * w.recoilYaw * adsMult
        spreadBloom = (spreadBloom + 0.012f).coerceAtMost(0.06f)

        if (magCounts[idx] == 0 && reserveCounts[idx] > 0) {
            startReload()
        }
    }

    private fun damageEnemy(e: EnemyEntity, dmg: Float, headshot: Boolean, hx: Float, hy: Float, hz: Float) {
        e.hp -= dmg
        e.hitFlash = 1f
        spawnSparks(hx, hy, hz, if (headshot) 1f else 0.35f, if (headshot) 0.85f else 0.9f, if (headshot) 0.25f else 1f, if (headshot) 14 else 8)
        if (e.hp <= 0f && e.alive) {
            e.alive = false
            val pts = e.type.scoreValue + (if (headshot) 100 else 0)
            score += pts
            if (headshot) headshots++
            killFeedText = if (headshot) "KAFA VURUŞU • ${e.type.displayName} +$pts" else "${e.type.displayName} +$pts"
            killFeedTimer = 2.0f
            spawnExplosionParticles(e.x, e.y + e.type.height * 0.5f, e.z, 0.32f, 0.86f, 1.0f, 22)
            audio.playExplosion()
            vibrate(45)
        } else if (e.type == EnemyType.KROM_BOSS && !e.phase2 && e.hp < e.maxHp * 0.5f) {
            e.phase2 = true
            radioQueue.addLast(StoryCatalog.chapters[chapterIndex].midLine)
            spawnExplosionParticles(e.x, e.y + 1.8f, e.z, 1.0f, 0.72f, 0.20f, 26)
        }
    }

    private fun explodeBarrel(barrel: BarrelObject) {
        if (barrel.exploded) return
        barrel.exploded = true
        audio.playExplosion()
        screenShake = max(screenShake, 0.85f)
        vibrate(95)
        spawnExplosionParticles(barrel.x, barrel.y + 0.9f, barrel.z, 1.0f, 0.68f, 0.16f, 32)
        val radius = 7.5f
        for (e in enemies) {
            if (!e.alive) continue
            val d = dist3(e.x, e.y + 1f, e.z, barrel.x, barrel.y + 0.8f, barrel.z)
            if (d < radius) {
                val dmg = (1f - d / radius) * 260f
                damageEnemy(e, dmg, false, e.x, e.y + 1f, e.z)
            }
        }
        val pd = dist3(playerX, playerY + 1f, playerZ, barrel.x, barrel.y + 0.8f, barrel.z)
        if (pd < radius * 0.75f) {
            applyPlayerDamage((1f - pd / (radius * 0.75f)) * 28f)
        }
        // Chain reaction!
        for (other in level.barrels) {
            if (!other.exploded && dist3(other.x, other.y, other.z, barrel.x, barrel.y, barrel.z) < 6.0f) {
                explodeBarrel(other)
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        val (ex, ey, ez) = getEyePosition()
        for (e in enemies) {
            if (!e.alive) continue
            e.hitFlash = max(0f, e.hitFlash - dt * 5f)
            e.hoverPhase += dt * (if (e.type == EnemyType.KROM_BOSS) 1.8f else 3.2f)
            e.strafeTimer -= dt
            if (e.strafeTimer <= 0f) {
                e.strafeTimer = 1.6f + rng.nextFloat() * 1.8f
                e.strafeDir = if (rng.nextBoolean()) 1f else -1f
            }

            val dx = ex - e.x
            val dz = ez - e.z
            val horizDist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            val dirX = dx / horizDist
            val dirZ = dz / horizDist
            e.yaw = Math.atan2(dirX.toDouble(), dirZ.toDouble()).toFloat()

            // Flying bob height
            if (e.type.flying) {
                val baseHover = if (e.type == EnemyType.KROM_BOSS) 2.2f else 1.95f
                e.y = baseHover + sin(e.hoverPhase) * 0.32f
            }

            // Movement AI
            val desiredMinDist = when (e.type) {
                EnemyType.FOAM_STRIKER -> 1.6f
                EnemyType.ACID_DRONE -> 8.5f
                EnemyType.CAULDRON_GUARD -> 10.5f
                EnemyType.KROM_BOSS -> 12.0f
            }
            val moveSpd = e.type.moveSpeed * (if (e.phase2) 1.32f else 1f)
            var mvX = 0f; var mvZ = 0f
            if (horizDist > desiredMinDist) {
                mvX += dirX * moveSpd
                mvZ += dirZ * moveSpd
            } else if (horizDist < desiredMinDist * 0.6f && e.type != EnemyType.FOAM_STRIKER) {
                mvX -= dirX * moveSpd * 0.7f
                mvZ -= dirZ * moveSpd * 0.7f
            }
            if (e.type != EnemyType.FOAM_STRIKER) {
                mvX += -dirZ * e.strafeDir * moveSpd * 0.65f
                mvZ += dirX * e.strafeDir * moveSpd * 0.65f
            }
            val nx = (e.x + mvX * dt).coerceIn(-level.boundsHalfX + 0.8f, level.boundsHalfX - 0.8f)
            val nz = (e.z + mvZ * dt).coerceIn(-level.boundsHalfZ + 0.8f, level.boundsHalfZ - 0.8f)
            if (e.type.flying || !hitsWall(nx, nz, e.y, e.type.radius)) {
                e.x = nx; e.z = nz
            }

            // Attack telegraph & firing
            e.attackTimer -= dt
            if (e.attackTimer < 0.35f && horizDist < e.type.attackRange) {
                e.chargeTelegraph = 1f - (e.attackTimer / 0.35f).coerceIn(0f, 1f)
            } else {
                e.chargeTelegraph = 0f
            }

            if (e.attackTimer <= 0f && horizDist < e.type.attackRange) {
                e.attackTimer = e.type.attackCooldown * (if (e.phase2) 0.68f else 1f) + rng.nextFloat() * 0.45f
                e.chargeTelegraph = 0f
                if (e.type == EnemyType.FOAM_STRIKER) {
                    // Quick lunge melee hit
                    if (horizDist < 3.0f) {
                        applyPlayerDamage(e.type.attackDamage)
                    }
                } else {
                    // Dodgeable plasma orb projectile!
                    val origY = e.y + e.type.height * 0.55f
                    val pDx = ex - e.x; val pDy = (ey - 0.15f) - origY; val pDz = ez - e.z
                    val pLen = sqrt(pDx * pDx + pDy * pDy + pDz * pDz).coerceAtLeast(0.01f)
                    val speed = if (e.type == EnemyType.KROM_BOSS) 16.5f else 13.5f
                    val volley = if (e.type == EnemyType.KROM_BOSS) (if (e.phase2) 3 else 2) else 1
                    for (v in 0 until volley) {
                        val spreadAngle = (v - (volley - 1) * 0.5f) * 0.14f
                        val c = cos(spreadAngle); val s = sin(spreadAngle)
                        val vx = (pDx / pLen * c - pDz / pLen * s) * speed
                        val vz = (pDx / pLen * s + pDz / pLen * c) * speed
                        projectiles.add(
                            ProjectileEntity(
                                x = e.x, y = origY, z = e.z,
                                vx = vx, vy = pDy / pLen * speed, vz = vz,
                                damage = e.type.attackDamage,
                                life = 4.0f,
                                fromBoss = e.type == EnemyType.KROM_BOSS,
                            )
                        )
                    }
                }
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        val (ex, ey, ez) = getEyePosition()
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.life -= dt
            if (p.life <= 0f || abs(p.x) > level.boundsHalfX + 2f || abs(p.z) > level.boundsHalfZ + 2f || p.y < 0.05f) {
                it.remove()
                continue
            }
            if (hitsWall(p.x, p.z, p.y - 0.5f, 0.2f)) {
                spawnSparks(p.x, p.y, p.z, 0.35f, 0.85f, 1f, 4)
                it.remove()
                continue
            }
            val playerHitRadius = if (slideTimer > 0f) 0.52f else 0.78f
            if (dist3(p.x, p.y, p.z, ex, ey - 0.3f, ez) < playerHitRadius) {
                applyPlayerDamage(p.damage)
                it.remove()
            }
        }
    }

    private fun applyPlayerDamage(rawDmg: Float) {
        val dmg = if (slideTimer > 0f) rawDmg * 0.55f else rawDmg // Slide reduces grazing damage!
        shieldRegenDelay = 4.2f
        damageFlash = 1f
        screenShake = max(screenShake, 0.42f)
        audio.playDamage()
        vibrate(55)

        if (shield > 0f) {
            val absorb = min(shield, dmg)
            shield -= absorb
            health -= (dmg - absorb)
        } else {
            health -= dmg
        }
        if (health <= 0f) {
            health = 0f
            outcome = GameOutcome.DEFEAT
            pushHudState()
        }
    }

    private fun updateVfx(dt: Float) {
        val trIt = tracers.iterator()
        while (trIt.hasNext()) {
            val t = trIt.next()
            t.life -= dt
            if (t.life <= 0f) trIt.remove()
        }
        val ptIt = particles.iterator()
        while (ptIt.hasNext()) {
            val p = ptIt.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.vy -= p.gravity * dt
            if (p.y < 0.05f) {
                p.y = 0.05f
                p.vy *= -0.35f
            }
            p.life -= dt
            if (p.life <= 0f) ptIt.remove()
        }
    }

    private fun updateWorldObjects(dt: Float) {
        // Pickups
        for (pk in level.pickups) {
            if (pk.collected) {
                if (isArenaMode) {
                    pk.respawnTimer -= dt
                    if (pk.respawnTimer <= 0f) pk.collected = false
                }
                continue
            }
            val d = dist3(playerX, playerY, playerZ, pk.x, pk.y, pk.z)
            if (d < 1.9f) {
                var used = false
                when (pk.type) {
                    PickupType.HEALTH -> if (health < 100f) { health = (health + 45f).coerceAtMost(100f); used = true }
                    PickupType.SHIELD -> if (shield < 60f) { shield = (shield + 40f).coerceAtMost(60f); used = true }
                    PickupType.AMMO -> {
                        WeaponId.entries.forEachIndexed { i, w -> reserveCounts[i] = min(w.reserveMax, reserveCounts[i] + w.magSize * 2) }
                        used = true
                    }
                }
                if (used) {
                    pk.collected = true
                    pk.respawnTimer = 18f
                    audio.playPickup()
                    killFeedText = when (pk.type) {
                        PickupType.HEALTH -> "+45 CAN"
                        PickupType.SHIELD -> "+40 ZIRH"
                        PickupType.AMMO -> "+CEPHANE"
                    }
                    killFeedTimer = 1.6f
                }
            }
        }

        // Interaction check for Valves & Lore Terminal
        if (interactQueued) {
            interactQueued = false
            for (v in level.valves) {
                if (!v.activated && dist3(playerX, playerY, playerZ, v.x, v.y, v.z) < 3.4f) {
                    v.activated = true
                    score += 300
                    audio.playValve()
                    vibrate(50)
                    spawnSparks(v.x, v.y + 1.2f, v.z, 1f, 0.85f, 0.3f, 16)
                    killFeedText = "BASINÇ VANASI AÇILDI +300"
                    killFeedTimer = 2.0f
                    break
                }
            }
            val lt = level.loreTerminal
            if (!lt.discovered && dist3(playerX, playerY, playerZ, lt.x, lt.y, lt.z) < 3.2f) {
                lt.discovered = true
                discoveredLoreId = lt.loreId
                score += 400
                audio.playPickup()
                val entry = StoryCatalog.loreForChapter(chapterIndex)
                radioQueue.addLast(RadioLine("ARŞİV", "Günlük açıldı: ${entry.title}"))
            }
        }
    }

    private fun checkWaveProgression() {
        val aliveCount = enemies.count { it.alive }
        val valvesDone = level.valves.count { it.activated }
        val valvesTotal = level.valves.size

        if (isArenaMode) {
            if (aliveCount == 0) {
                currentWave++
                spawnWave(currentWave)
                score += 250 * currentWave
                radioQueue.addLast(RadioLine("ELA", "Dalga $currentWave başlıyor! Hazır ol!"))
            }
            return
        }

        if (aliveCount == 0) {
            if (currentWave < totalWaves) {
                currentWave++
                if (!midLineTriggered) {
                    midLineTriggered = true
                    radioQueue.addLast(StoryCatalog.chapters[chapterIndex].midLine)
                }
                spawnWave(currentWave)
            } else if (valvesDone >= valvesTotal) {
                outcome = GameOutcome.VICTORY
                audio.playVictory()
                pushHudState()
            }
        }
    }

    private fun spawnWave(wave: Int) {
        val spawns = level.enemySpawns
        if (spawns.isEmpty()) return
        val spec = StoryCatalog.chapters[chapterIndex]
        val count = if (isArenaMode) 3 + wave.coerceAtMost(8) else 3 + wave + (chapterIndex / 2)

        for (i in 0 until count) {
            val sp = spawns[(i + wave * 2) % spawns.size]
            val type = when {
                isArenaMode && wave % 4 == 0 && i == 0 -> EnemyType.KROM_BOSS
                !isArenaMode && spec.hasBoss && wave == totalWaves && i == 0 -> EnemyType.KROM_BOSS
                chapterIndex == 3 && i % 2 == 0 -> EnemyType.FOAM_STRIKER
                i % 4 == 3 && (chapterIndex >= 1 || isArenaMode) -> EnemyType.CAULDRON_GUARD
                i % 3 == 1 -> EnemyType.FOAM_STRIKER
                else -> EnemyType.ACID_DRONE
            }
            val jitterX = (rng.nextFloat() - 0.5f) * 2.2f
            val jitterZ = (rng.nextFloat() - 0.5f) * 2.2f
            val hpScale = if (isArenaMode) 1f + (wave - 1) * 0.12f else 1f + chapterIndex * 0.08f
            val e = EnemyEntity(
                id = nextEnemyId++,
                type = type,
                x = (sp.x + jitterX).coerceIn(-level.boundsHalfX + 1.5f, level.boundsHalfX - 1.5f),
                y = if (type.flying) 2.1f else sp.y,
                z = (sp.z + jitterZ).coerceIn(-level.boundsHalfZ + 1.5f, level.boundsHalfZ - 1.5f),
                hp = type.baseHp * hpScale,
                maxHp = type.baseHp * hpScale,
                hoverPhase = rng.nextFloat() * 6.28f,
                attackTimer = 1.0f + rng.nextFloat() * 1.4f,
            )
            enemies.add(e)
        }
    }

    private fun updateRadio(dt: Float) {
        if (radioTimer > 0f) {
            radioTimer -= dt
            if (radioTimer <= 0f) activeRadio = null
        } else if (radioQueue.isNotEmpty()) {
            activeRadio = radioQueue.removeFirst()
            radioTimer = 4.5f
        }
    }

    private fun findAimTarget(maxAngle: Float): TargetHit? {
        val (ex, ey, ez) = getEyePosition()
        val (dx, dy, dz) = getCameraDir()
        var best: TargetHit? = null
        var bestCos = cos(maxAngle)
        for (e in enemies) {
            if (!e.alive) continue
            val tx = e.x; val ty = e.y + e.type.headCenterY; val tz = e.z
            val vx = tx - ex; val vy = ty - ey; val vz = tz - ez
            val len = sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(0.01f)
            if (len > currentWeapon.range) continue
            val dot = (vx * dx + vy * dy + vz * dz) / len
            if (dot > bestCos) {
                bestCos = dot
                best = TargetHit(e, tx, ty, tz)
            }
        }
        return best
    }

    private data class TargetHit(val enemy: EnemyEntity, val x: Float, val y: Float, val z: Float)

    private fun raycastWalls(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxDist: Float): Float {
        var tMin = maxDist
        val step = 0.45f
        var t = 0.5f
        while (t < maxDist) {
            val px = ox + dx * t
            val py = oy + dy * t
            val pz = oz + dz * t
            if (py <= 0.02f || abs(px) > level.boundsHalfX + 0.7f || abs(pz) > level.boundsHalfZ + 0.7f) {
                tMin = t; break
            }
            var hit = false
            for (b in level.colliders) {
                if (px >= b.minX && px <= b.maxX && py >= b.minY && py <= b.maxY && pz >= b.minZ && pz <= b.maxZ) {
                    hit = true; break
                }
            }
            if (hit) { tMin = t; break }
            t += step
        }
        return tMin
    }

    private fun raySphereDist(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cy: Float, cz: Float,
        r: Float,
    ): Float? {
        val lx = ox - cx; val ly = oy - cy; val lz = oz - cz
        val b = lx * dx + ly * dy + lz * dz
        val c = lx * lx + ly * ly + lz * lz - r * r
        val disc = b * b - c
        if (disc < 0f) return null
        val t = -b - sqrt(disc)
        return if (t >= 0f) t else null
    }

    private fun spawnSparks(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        repeat(count) {
            if (particles.size > 140) return@repeat
            val vx = (rng.nextFloat() - 0.5f) * 8f
            val vy = rng.nextFloat() * 6f + 1f
            val vz = (rng.nextFloat() - 0.5f) * 8f
            val life = 0.22f + rng.nextFloat() * 0.28f
            particles.add(ParticleVfx(x, y, z, vx, vy, vz, r, g, b, 0.11f, life, life))
        }
    }

    private fun spawnExplosionParticles(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        repeat(count) {
            if (particles.size > 160) return@repeat
            val vx = (rng.nextFloat() - 0.5f) * 12f
            val vy = rng.nextFloat() * 9f + 2f
            val vz = (rng.nextFloat() - 0.5f) * 12f
            val life = 0.38f + rng.nextFloat() * 0.45f
            particles.add(ParticleVfx(x, y, z, vx, vy, vz, r, g, b, 0.26f, life, life, gravity = 9f))
        }
    }

    private fun dist3(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float): Float {
        val dx = x1 - x2; val dy = y1 - y2; val dz = z1 - z2
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private fun vibrate(ms: Long) {
        if (!vibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }

    fun getReloadProgress(): Float = if (!reloading) 0f else (reloadTimer / currentWeapon.reloadTime).coerceIn(0f, 1f)

    fun pushHudState() {
        val idx = currentWeapon.ordinal
        val valvesDone = level.valves.count { it.activated }
        val valvesTotal = level.valves.size
        val aliveEnemies = enemies.filter { it.alive }
        val boss = aliveEnemies.firstOrNull { it.type == EnemyType.KROM_BOSS }

        // Nearest objective marker (unopened valve > nearest enemy)
        var objDist = 0
        val nextValve = level.valves.firstOrNull { !it.activated }
        val objText = when {
            isArenaMode -> "Dalga $currentWave • ${aliveEnemies.size} düşman"
            boss != null -> "KROM-09 Baş Muhafız'ı yok et"
            aliveEnemies.isNotEmpty() -> "Bölgeyi temizle (${aliveEnemies.size})"
            nextValve != null -> "Basınç vanasını aç ($valvesDone/$valvesTotal)"
            else -> "Bölüm tamamlanıyor..."
        }
        if (nextValve != null && aliveEnemies.isEmpty()) {
            objDist = dist3(playerX, playerY, playerZ, nextValve.x, nextValve.y, nextValve.z).toInt()
        } else if (aliveEnemies.isNotEmpty()) {
            objDist = aliveEnemies.minOf { dist3(playerX, playerY, playerZ, it.x, it.y, it.z) }.toInt()
        }

        // Check interact prompt
        var prompt: String? = null
        for (v in level.valves) {
            if (!v.activated && dist3(playerX, playerY, playerZ, v.x, v.y, v.z) < 3.4f) {
                prompt = "VANAYI AÇ"
                break
            }
        }
        if (prompt == null && !level.loreTerminal.discovered &&
            dist3(playerX, playerY, playerZ, level.loreTerminal.x, level.loreTerminal.y, level.loreTerminal.z) < 3.2f
        ) {
            prompt = "GÜNLÜĞÜ OKU"
        }

        val spreadNorm = ((currentWeapon.spreadHip + (currentWeapon.spreadAds - currentWeapon.spreadHip) * adsLerp + spreadBloom) / 0.04f).coerceIn(0.35f, 2.2f)
        val lowPulse = if (health < 35f) (sin(animTime * 6f) * 0.5f + 0.5f) else 0f

        hudState = HudState(
            chapterIndex = chapterIndex,
            isArena = isArenaMode,
            health = health,
            shield = shield,
            stamina = stamina,
            weapon = currentWeapon,
            ammoInMag = magCounts[idx],
            ammoReserve = reserveCounts[idx],
            isReloading = reloading,
            reloadProgress = getReloadProgress(),
            isAds = adsHeld,
            isSliding = slideTimer > 0f,
            crosshairSpread = spreadNorm,
            hitMarkerAlpha = hitMarkerTimer.coerceIn(0f, 1f),
            hitMarkerHeadshot = hitMarkerHead,
            hitMarkerKill = hitMarkerKill,
            damageFlashAlpha = damageFlash.coerceIn(0f, 1f),
            lowHealthPulse = lowPulse,
            objectiveText = objText,
            objectiveDistance = objDist,
            valvesDone = valvesDone,
            valvesTotal = valvesTotal,
            enemiesRemaining = aliveEnemies.size,
            currentWave = currentWave,
            totalWaves = totalWaves,
            bossHpFraction = boss?.let { (it.hp / it.maxHp).coerceIn(0f, 1f) } ?: -1f,
            bossName = boss?.type?.displayName ?: "",
            canInteractLabel = prompt,
            radioSpeaker = activeRadio?.speaker,
            radioText = activeRadio?.text,
            score = score,
            headshots = headshots,
            shotsFired = shotsFired,
            shotsHit = shotsHit,
            elapsedSeconds = elapsedTime.toInt(),
            outcome = outcome,
            discoveredLoreId = discoveredLoreId,
            enemyOnCrosshair = enemyOnCrosshair,
            killFeedText = killFeedText,
        )
    }
}
