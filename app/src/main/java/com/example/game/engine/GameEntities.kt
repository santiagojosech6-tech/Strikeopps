package com.example.game.engine

import com.example.game.model.AnimePower
import com.example.game.model.CharacterSpec
import com.example.game.model.WeaponSpec

data class BotAgent(
    val id: String,
    val name: String,
    val character: CharacterSpec,
    val isAlly: Boolean,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawRad: Float,
    var pitchRad: Float = 0f,
    var walkPhase: Float = 0f,
    var health: Int = 100,
    var armor: Int = 50,
    var weapon: WeaponSpec,
    var kills: Int = 0,
    var deaths: Int = 0,
    var headshots: Int = 0,
    var isAlive: Boolean = true,
    var respawnTimer: Float = 0f,
    var fireCooldown: Float = 0f,
    var reactionTimer: Float = 0f,
    var strafeDir: Float = 1f,
    var strafeTimer: Float = 1.5f,
    var waypointIndex: Int = 0,
    var waypointTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var revealedTimer: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
    var isZombie: Boolean = false,
    var isRemotePlayer: Boolean = false,
    var botPowerCooldown: Float = 10f,
    var moveSpeed: Float = 0f
)

data class ShellCasingEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var rotX: Float,
    var rotY: Float,
    var life: Float,
    val maxLife: Float
)

data class BulletTracer(
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float,
    var life: Float,
    val maxLife: Float,
    val isPlayer: Boolean,
    val isAlly: Boolean,
    val customColor: FloatArray? = null
)

data class EnergyBeamEffect(
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float,
    val radius: Float,
    var life: Float,
    val maxLife: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

data class ImpactSpark(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    val maxLife: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

data class GrenadeEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var fuseTimer: Float,
    val ownerIsPlayer: Boolean,
    val ownerIsAlly: Boolean,
    val ownerName: String
)

data class ExplosionEffect(
    val x: Float,
    val y: Float,
    val z: Float,
    var life: Float,
    val maxLife: Float,
    val r: Float = 1.0f,
    val g: Float = 0.55f,
    val b: Float = 0.12f,
    val maxScale: Float = 6.0f
)

data class PickupEntity(
    val x: Float,
    val z: Float,
    val isArmor: Boolean,
    var active: Boolean = true,
    var respawnTimer: Float = 0f
)

data class PowerOrbEntity(
    val x: Float,
    val z: Float,
    var power: AnimePower,
    var active: Boolean = true,
    var respawnTimer: Float = 0f
)

data class CaptureZoneEntity(
    val label: String,
    val x: Float,
    val z: Float,
    var ownerTeam: Int = 0, // 1 = Ally, -1 = Enemy, 0 = Neutral
    var progress: Float = 0f // -1.0f (Enemy) .. +1.0f (Ally)
)
