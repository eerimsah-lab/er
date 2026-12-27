package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class Aabb(
    val minX: Float, val minY: Float, val minZ: Float,
    val maxX: Float, val maxY: Float, val maxZ: Float,
) {
    fun containsXZ(x: Float, z: Float, margin: Float = 0f): Boolean =
        x >= minX - margin && x <= maxX + margin && z >= minZ - margin && z <= maxZ + margin
}

data class FloorSurface(
    val minX: Float, val maxX: Float,
    val minZ: Float, val maxZ: Float,
    val yAtMinZ: Float,
    val yAtMaxZ: Float,
) {
    fun heightAt(x: Float, z: Float): Float? {
        if (x < minX || x > maxX || z < minZ || z > maxZ) return null
        val dz = (maxZ - minZ)
        if (dz <= 0.001f) return yAtMinZ
        val t = ((z - minZ) / dz).coerceIn(0f, 1f)
        return yAtMinZ + (yAtMaxZ - yAtMinZ) * t
    }
}

data class StaticLight(
    val x: Float, val y: Float, val z: Float,
    val range: Float,
    val r: Float, val g: Float, val b: Float,
    val flicker: Boolean = false,
)

data class Vec3(var x: Float, var y: Float, var z: Float)

data class ValveObject(
    val id: Int,
    val x: Float, val y: Float, val z: Float,
    var activated: Boolean = false,
)

data class BarrelObject(
    val id: Int,
    val x: Float, val y: Float, val z: Float,
    var hp: Float = 45f,
    var exploded: Boolean = false,
)

enum class PickupType { HEALTH, SHIELD, AMMO }

data class PickupObject(
    val id: Int,
    val x: Float, val y: Float, val z: Float,
    val type: PickupType,
    var collected: Boolean = false,
    var respawnTimer: Float = 0f,
)

data class LoreTerminal(
    val loreId: String,
    val x: Float, val y: Float, val z: Float,
    var discovered: Boolean = false,
)

class LevelData(
    val chapterIndex: Int,
    val mood: LevelMood,
    val spawnPos: Vec3,
    val spawnYaw: Float,
    val boundsHalfX: Float,
    val boundsHalfZ: Float,
    val colliders: List<Aabb>,
    val floors: List<FloorSurface>,
    val staticLights: List<StaticLight>,
    val enemySpawns: List<Vec3>,
    val valves: MutableList<ValveObject>,
    val barrels: MutableList<BarrelObject>,
    val pickups: MutableList<PickupObject>,
    val loreTerminal: LoreTerminal,
    val marbleMesh: GlMesh,
    val floorMesh: GlMesh,
    val brassMesh: GlMesh,
    val steelMesh: GlMesh,
    val liquidMesh: GlMesh,
    val crateMesh: GlMesh,
    val vaultMesh: GlMesh?,
)

object LevelBuilder {

    fun build(chapterIndex: Int, isArena: Boolean = false): LevelData {
        val spec = StoryCatalog.chapters.getOrElse(chapterIndex) { StoryCatalog.chapters[0] }
        val mood = if (isArena) LevelMood.GOLDEN_DOME else spec.mood
        val isVault = mood == LevelMood.SAPPHIRE_VAULT

        val halfX = when (chapterIndex) {
            4 -> 13f   // Su Kemeri Köprüsü (long narrow tactical bridge!)
            7 -> 26f   // Final Boss Colossal Dome
            else -> 22f
        }
        val halfZ = when (chapterIndex) {
            4 -> 32f
            7 -> 26f
            else -> 24f
        }

        val marble = MeshBuilder(11 * 1200)
        val floor = MeshBuilder(11 * 240)
        val brass = MeshBuilder(11 * 1200)
        val steel = MeshBuilder(11 * 600)
        val liquid = MeshBuilder(11 * 240)
        val crate = MeshBuilder(11 * 480)
        val vault = if (isVault) MeshBuilder(11 * 1200) else null
        val wallBuilder = vault ?: marble

        val colliders = mutableListOf<Aabb>()
        val floors = mutableListOf<FloorSurface>()
        val lights = mutableListOf<StaticLight>()
        val spawns = mutableListOf<Vec3>()
        val valves = mutableListOf<ValveObject>()
        val barrels = mutableListOf<BarrelObject>()
        val pickups = mutableListOf<PickupObject>()

        fun addSolidBox(
            mb: MeshBuilder,
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float,
            uvScale: Float = 0.4f,
            cr: Float = 1f, cg: Float = 1f, cb: Float = 1f,
            collide: Boolean = true,
        ) {
            mb.addBox(minX, minY, minZ, maxX, maxY, maxZ, uvScale, cr, cg, cb)
            if (collide) colliders.add(Aabb(minX, minY, minZ, maxX, maxY, maxZ))
        }

        fun addPillar(cx: Float, cz: Float, height: Float = 9.5f, halfW: Float = 0.95f) {
            wallBuilder.addOrnatePillar(cx, cz, 0f, height, halfW)
            // Gold decorative band around waist
            brass.addBox(cx - halfW * 1.02f, 2.2f, cz - halfW * 1.02f, cx + halfW * 1.02f, 2.45f, cz + halfW * 1.02f, 0.8f, 1.0f, 0.88f, 0.62f)
            colliders.add(Aabb(cx - halfW * 1.15f, 0f, cz - halfW * 1.15f, cx + halfW * 1.15f, height, cz + halfW * 1.15f))
        }

        fun addPerimeterWalls(height: Float = 9.5f, ceiling: Boolean = isVault) {
            val t = 1.6f
            // North / South / East / West walls
            addSolidBox(wallBuilder, -halfX - t, 0f, -halfZ - t, halfX + t, height, -halfZ, 0.28f)
            addSolidBox(wallBuilder, -halfX - t, 0f, halfZ, halfX + t, height, halfZ + t, 0.28f)
            addSolidBox(wallBuilder, -halfX - t, 0f, -halfZ, -halfX, height, halfZ, 0.28f)
            addSolidBox(wallBuilder, halfX, 0f, -halfZ, halfX + t, height, halfZ, 0.28f)

            // Brass dado trim & upper cornice wrapping perimeter
            brass.addBox(-halfX, 1.4f, -halfZ, halfX, 1.65f, -halfZ + 0.14f, 0.5f, 1f, 0.88f, 0.60f)
            brass.addBox(-halfX, 1.4f, halfZ - 0.14f, halfX, 1.65f, halfZ, 0.5f, 1f, 0.88f, 0.60f)
            brass.addBox(-halfX, 1.4f, -halfZ, -halfX + 0.14f, 1.65f, halfZ, 0.5f, 1f, 0.88f, 0.60f)
            brass.addBox(halfX - 0.14f, 1.4f, -halfZ, halfX, 1.65f, halfZ, 0.5f, 1f, 0.88f, 0.60f)

            brass.addBox(-halfX, height - 0.6f, -halfZ, halfX, height, -halfZ + 0.35f, 0.4f, 0.96f, 0.80f, 0.50f)
            brass.addBox(-halfX, height - 0.6f, halfZ - 0.35f, halfX, height, halfZ, 0.4f, 0.96f, 0.80f, 0.50f)

            // Overhead golden pipe arches across the sanctuary for dramatic depth!
            var z = -halfZ + 8f
            while (z < halfZ - 5f) {
                brass.addCylinder(-halfX + 0.8f, height - 1.2f, z, 0.42f, 0.42f, 1.4f, 8, 1f, 0.86f, 0.58f)
                brass.addCylinder(halfX - 0.8f, height - 1.2f, z, 0.42f, 0.42f, 1.4f, 8, 1f, 0.86f, 0.58f)
                steel.addBox(-halfX, height - 0.5f, z - 0.45f, halfX, height + 0.45f, z + 0.45f, 0.35f, 0.85f, 0.80f, 0.72f)
                z += 12f
            }

            if (ceiling) {
                // Dark vaulted ceiling with cobalt emergency strip accents
                wallBuilder.addBox(-halfX - t, height, -halfZ - t, halfX + t, height + 1.0f, halfZ + t, 0.25f, 0.72f, 0.76f, 0.85f)
            }
        }

        // Base mosaic floor
        if (isVault) {
            steel.addFloorQuad(-halfX, -halfZ, halfX, halfZ, 0f, 0.28f, 0.92f, 0.96f, 1.05f)
        } else {
            floor.addFloorQuad(-halfX, -halfZ, halfX, halfZ, 0f, 0.22f, 1.0f, 0.97f, 0.92f)
        }
        floors.add(FloorSurface(-halfX, halfX, -halfZ, halfZ, 0f, 0f))

        // Flowing glowing molten honey-cream channels inlaid into the floor!
        if (chapterIndex == 7 || isArena) {
            // Circular-ish glowing cream sanctuary ring around the central boss plinth
            liquid.addFloorQuad(-5.5f, -5.5f, 5.5f, 5.5f, 0.04f, 0.35f, 1f, 0.96f, 0.80f)
            liquid.addFloorQuad(-1.6f, -halfZ + 2f, 1.6f, halfZ - 2f, 0.03f, 0.35f, 1f, 0.96f, 0.82f)
            liquid.addFloorQuad(-halfX + 2f, -1.6f, halfX - 2f, 1.6f, 0.03f, 0.35f, 1f, 0.96f, 0.82f)
        } else {
            liquid.addFloorQuad(-1.4f, -halfZ + 3f, 1.4f, halfZ - 3f, 0.03f, 0.35f, 1f, 0.95f, 0.78f)
            // Raised brass borders framing the cream channel
            brass.addBox(-1.65f, 0f, -halfZ + 3f, -1.4f, 0.14f, halfZ - 3f, 0.5f, 1f, 0.88f, 0.55f)
            brass.addBox(1.4f, 0f, -halfZ + 3f, 1.65f, 0.14f, halfZ - 3f, 0.5f, 1f, 0.88f, 0.55f)
        }

        // Architectural layout per chapter!
        val wallH = if (chapterIndex == 7) 13.5f else if (chapterIndex == 4) 5.2f else 9.5f
        addPerimeterWalls(wallH, ceiling = isVault)

        when {
            chapterIndex == 7 || isArena -> {
                // Grand Circular Colonnade Dome Boss Arena!
                val ringRadius = 15.5f
                val pillarCount = 8
                for (i in 0 until pillarCount) {
                    val a = i.toFloat() / pillarCount * 2f * PI.toFloat()
                    val px = cos(a) * ringRadius
                    val pz = sin(a) * ringRadius
                    addPillar(px, pz, wallH, 1.05f)
                    if (i % 2 == 0) {
                        lights.add(StaticLight(px * 0.78f, 5.2f, pz * 0.78f, 18f, 1.0f, 0.78f, 0.38f, flicker = true))
                    } else {
                        lights.add(StaticLight(px * 0.85f, 3.8f, pz * 0.85f, 15f, 0.32f, 0.78f, 0.95f))
                    }
                }
                // Central raised altar ring
                brass.addCylinder(0f, 0f, 0f, 4.4f, 4.0f, 0.55f, 18, 1f, 0.88f, 0.58f)
                // Giant hovering ornate brass rings framing the ceiling dome oculus
                brass.addTorus(0f, wallH - 1.5f, 0f, 10.5f, 0.45f, 24, 8, 1f, 0.84f, 0.46f)
                brass.addTorus(0f, wallH - 0.5f, 0f, 6.2f, 0.32f, 20, 8, 1f, 0.92f, 0.65f)
                // Tactical cover crates around arena
                val covers = listOf(-9f to -8f, 9f to -8f, -9f to 8f, 9f to 8f, 0f to 11f)
                for ((cx, cz) in covers) {
                    addSolidBox(crate, cx - 1.3f, 0f, cz - 0.9f, cx + 1.3f, 1.45f, cz + 0.9f, 0.65f)
                }
                // Enemy spawn ring
                spawns.addAll(
                    listOf(
                        Vec3(0f, 0f, -14f), Vec3(-12f, 0f, -10f), Vec3(12f, 0f, -10f),
                        Vec3(-16f, 0f, 0f), Vec3(16f, 0f, 0f), Vec3(-10f, 0f, 12f), Vec3(10f, 0f, 12f),
                    )
                )
                valves.add(ValveObject(0, -14f, 0f, -14f))
                valves.add(ValveObject(1, 14f, 0f, -14f))
                barrels.add(BarrelObject(0, -6f, 0f, -6f))
                barrels.add(BarrelObject(1, 6f, 0f, -6f))
                barrels.add(BarrelObject(2, -7f, 0f, 7f))
                barrels.add(BarrelObject(3, 7f, 0f, 7f))
                pickups.add(PickupObject(0, -18f, 0f, 6f, PickupType.HEALTH))
                pickups.add(PickupObject(1, 18f, 0f, 6f, PickupType.SHIELD))
                pickups.add(PickupObject(2, 0f, 0f, 18f, PickupType.AMMO))
                pickups.add(PickupObject(3, 0f, 0f, -19f, PickupType.HEALTH))
            }

            chapterIndex == 4 -> {
                // Su Kemeri Köprüsü — Dramatic long cloud-top tactical bridge!
                for (z in listOf(-22f, -11f, 0f, 11f, 22f)) {
                    addPillar(-9.2f, z, 6.2f, 0.85f)
                    addPillar(9.2f, z, 6.2f, 0.85f)
                    lights.add(StaticLight(0f, 5.0f, z, 18f, 1.0f, 0.85f, 0.60f, flicker = false))
                }
                // Staggered tactical marble barricades down the bridge
                addSolidBox(marble, -6.5f, 0f, -15f, -2.5f, 1.45f, -13.6f, 0.5f)
                addSolidBox(marble, 2.5f, 0f, -6f, 6.5f, 1.45f, -4.6f, 0.5f)
                addSolidBox(marble, -6.5f, 0f, 4f, -2.5f, 1.45f, 5.4f, 0.5f)
                addSolidBox(marble, 2.5f, 0f, 14f, 6.5f, 1.45f, 15.4f, 0.5f)
                // Giant brass copper vats flanking far north gate
                brass.addCylinder(-6f, 0f, -27f, 2.0f, 1.8f, 4.8f, 14, 1f, 0.85f, 0.52f)
                brass.addCylinder(6f, 0f, -27f, 2.0f, 1.8f, 4.8f, 14, 1f, 0.85f, 0.52f)
                colliders.add(Aabb(-8f, 0f, -29f, -4f, 4.8f, -25f))
                colliders.add(Aabb(4f, 0f, -29f, 8f, 4.8f, -25f))

                spawns.addAll(
                    listOf(
                        Vec3(-5f, 0f, -20f), Vec3(5f, 0f, -20f), Vec3(0f, 0f, -12f),
                        Vec3(-6f, 0f, -2f), Vec3(6f, 0f, -2f), Vec3(0f, 0f, 8f),
                    )
                )
                valves.add(ValveObject(0, -8f, 0f, -8f))
                valves.add(ValveObject(1, 8f, 0f, 2f))
                valves.add(ValveObject(2, 0f, 0f, -25f))
                barrels.add(BarrelObject(0, -3.5f, 0f, -11f))
                barrels.add(BarrelObject(1, 3.5f, 0f, 0f))
                barrels.add(BarrelObject(2, -3.5f, 0f, -21f))
                pickups.add(PickupObject(0, -9f, 0f, 12f, PickupType.HEALTH))
                pickups.add(PickupObject(1, 9f, 0f, -12f, PickupType.SHIELD))
                pickups.add(PickupObject(2, 0f, 0f, 18f, PickupType.AMMO))
            }

            else -> {
                // Rich multi-zone courtyard / refinery / silo / dark vault layouts!
                val layoutShift = (chapterIndex % 3) * 1.4f
                val pillarRows = listOf(-12f, 0f, 12f)
                for (pz in pillarRows) {
                    addPillar(-9.5f - layoutShift * 0.4f, pz, wallH, 0.98f)
                    addPillar(9.5f + layoutShift * 0.4f, pz, wallH, 0.98f)
                }

                // Elevated North Balcony Platform + Walkable Ramp!
                val platMinZ = -halfZ + 2f
                val platMaxZ = -halfZ + 9.5f
                val platY = 2.0f
                val platBuilder = if (isVault) steel else marble
                addSolidBox(platBuilder, -11f, 0f, platMinZ, 11f, platY, platMaxZ, 0.35f, collide = false)
                floors.add(FloorSurface(-11f, 11f, platMinZ, platMaxZ, platY, platY))
                // Walkable ramp on center
                platBuilder.addRampZ(-2.8f, 2.8f, platMaxZ, platMaxZ + 5.2f, platY, 0f)
                floors.add(FloorSurface(-2.8f, 2.8f, platMaxZ, platMaxZ + 5.2f, platY, 0f))
                // Brass guardrails on sides of balcony
                brass.addBox(-11f, platY, platMaxZ - 0.18f, -3.0f, platY + 1.0f, platMaxZ, 0.6f, 1f, 0.88f, 0.56f)
                brass.addBox(3.0f, platY, platMaxZ - 0.18f, 11f, platY + 1.0f, platMaxZ, 0.6f, 1f, 0.88f, 0.56f)

                // Giant Copper / Brass Cream Vats flanking the sanctuary!
                val vatX = halfX - 4.2f
                for (vz in listOf(-6f, 6f)) {
                    brass.addCylinder(-vatX, 0f, vz, 1.9f, 1.7f, 5.2f, 14, 1f, 0.86f, 0.52f)
                    brass.addCylinder(vatX, 0f, vz, 1.9f, 1.7f, 5.2f, 14, 1f, 0.86f, 0.52f)
                    liquid.addCylinder(-vatX, 5.2f, vz, 1.45f, 1.45f, 0.2f, 12, 1f, 0.96f, 0.78f)
                    liquid.addCylinder(vatX, 5.2f, vz, 1.45f, 1.45f, 0.2f, 12, 1f, 0.96f, 0.78f)
                    colliders.add(Aabb(-vatX - 2f, 0f, vz - 2f, -vatX + 2f, 5.2f, vz + 2f))
                    colliders.add(Aabb(vatX - 2f, 0f, vz - 2f, vatX + 2f, 5.2f, vz + 2f))
                }

                // Cover crates and low travertine barricades for crisp tactical peeking
                addSolidBox(crate, -5.5f, 0f, 3.5f, -3.2f, 1.4f, 5.6f, 0.65f)
                addSolidBox(crate, 3.5f, 0f, 1.5f, 5.8f, 1.4f, 3.6f, 0.65f)
                addSolidBox(wallBuilder, -6.8f, 0f, -6.0f, -3.6f, 1.5f, -4.6f, 0.5f)
                addSolidBox(wallBuilder, 3.6f, 0f, -6.0f, 6.8f, 1.5f, -4.6f, 0.5f)

                if (chapterIndex % 2 == 1) {
                    // Extra mid-room central altar/divider for variety
                    addSolidBox(brass, -2.1f, 0f, 0f, 2.1f, 1.4f, 2.0f, 0.5f, 1f, 0.86f, 0.55f)
                }

                // Dynamic atmosphere lights!
                if (isVault) {
                    lights.add(StaticLight(-10f, 4.8f, -12f, 16f, 0.24f, 0.72f, 0.98f))
                    lights.add(StaticLight(10f, 4.8f, 4f, 16f, 0.24f, 0.72f, 0.98f))
                    lights.add(StaticLight(0f, 5.2f, -18f, 16f, 1.0f, 0.62f, 0.24f, flicker = true))
                    lights.add(StaticLight(-12f, 3.6f, 12f, 14f, 1.0f, 0.64f, 0.26f, flicker = true))
                } else {
                    lights.add(StaticLight(-vatX + 2.5f, 5.8f, -6f, 18f, 1.0f, 0.76f, 0.34f, flicker = true))
                    lights.add(StaticLight(vatX - 2.5f, 5.8f, 6f, 18f, 1.0f, 0.76f, 0.34f, flicker = true))
                    lights.add(StaticLight(0f, 6.5f, -17f, 20f, 1.0f, 0.86f, 0.58f))
                }

                // Enemy spawns
                spawns.addAll(
                    listOf(
                        Vec3(-8f, platY, -18f), Vec3(8f, platY, -18f),
                        Vec3(-12f, 0f, -6f), Vec3(12f, 0f, -6f),
                        Vec3(-6f, 0f, -1f), Vec3(6f, 0f, -1f),
                        Vec3(-14f, 0f, 9f), Vec3(14f, 0f, 9f),
                    )
                )

                // Valves based on chapter spec
                val valveSpots = listOf(
                    Triple(-14f, 0f, -10f),
                    Triple(14f, 0f, -10f),
                    Triple(-8f, platY, -19.5f),
                    Triple(8f, platY, -19.5f),
                )
                for (i in 0 until spec.valveCount.coerceAtMost(valveSpots.size)) {
                    val (vx, vy, vz) = valveSpots[i]
                    valves.add(ValveObject(i, vx, vy, vz))
                }

                // Explosive golden pressure barrels
                barrels.add(BarrelObject(0, -4.8f, 0f, -2.5f))
                barrels.add(BarrelObject(1, 5.2f, 0f, -2.5f))
                barrels.add(BarrelObject(2, -10.5f, 0f, 4.5f))
                barrels.add(BarrelObject(3, 10.5f, 0f, 4.5f))

                // Pickups
                pickups.add(PickupObject(0, -16f, 0f, 14f, PickupType.HEALTH))
                pickups.add(PickupObject(1, 16f, 0f, 14f, PickupType.SHIELD))
                pickups.add(PickupObject(2, 0f, 0f, 12f, PickupType.AMMO))
                pickups.add(PickupObject(3, 0f, platY, -20.5f, PickupType.HEALTH))
            }
        }

        val loreSpot = when (chapterIndex) {
            7 -> LoreTerminal(spec.loreId, 16f, 0f, 12f)
            4 -> LoreTerminal(spec.loreId, -7f, 0f, 20f)
            else -> LoreTerminal(spec.loreId, -13.5f, 0f, 15.5f)
        }

        return LevelData(
            chapterIndex = chapterIndex,
            mood = mood,
            spawnPos = Vec3(0f, 0f, halfZ - 5.5f),
            spawnYaw = 0f, // Facing -Z!
            boundsHalfX = halfX - 0.7f,
            boundsHalfZ = halfZ - 0.7f,
            colliders = colliders,
            floors = floors,
            staticLights = lights,
            enemySpawns = spawns,
            valves = valves,
            barrels = barrels,
            pickups = pickups,
            loreTerminal = loreSpot,
            marbleMesh = marble.build(),
            floorMesh = floor.build(),
            brassMesh = brass.build(),
            steelMesh = steel.build(),
            liquidMesh = liquid.build(),
            crateMesh = crate.build(),
            vaultMesh = vault?.build(),
        )
    }
}
