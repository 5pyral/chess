package com.seamus.chess.engine

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class DuelFighter(
    val type: Int,
    var hp: Int,
    val maxHp: Int,
    var x: Float,
    var z: Float,
    var yaw: Float,
    var cooldown: Float,
    val damage: Int,
    val speed: Float,
    val range: Float,
)

class DuelSim(
    playerType: Int,
    enemyType: Int,
) {
    val player = fighter(playerType, x = 0f, z = -4.2f, yaw = 0f)
    val enemy = fighter(enemyType, x = 0f, z = 4.2f, yaw = Math.PI.toFloat())
    var timeLeft = 28f
        private set
    var over = false
        private set
    var playerWon = false
        private set
    var playerShotFlash = 0f
        private set
    var enemyShotFlash = 0f
        private set

    fun tick(dt: Float, strafe: Float, advance: Float, lookDelta: Float, fire: Boolean) {
        if (over) return
        val step = dt.coerceIn(0.008f, 0.05f)
        timeLeft -= step
        playerShotFlash = (playerShotFlash - step).coerceAtLeast(0f)
        enemyShotFlash = (enemyShotFlash - step).coerceAtLeast(0f)
        player.yaw += lookDelta
        player.cooldown = (player.cooldown - step).coerceAtLeast(0f)
        enemy.cooldown = (enemy.cooldown - step).coerceAtLeast(0f)

        val fx = sin(player.yaw)
        val fz = cos(player.yaw)
        val rx = cos(player.yaw)
        val rz = -sin(player.yaw)
        player.x = (player.x + (rx * strafe + fx * advance) * player.speed * step).coerceIn(-7f, 7f)
        player.z = (player.z + (rz * strafe + fz * advance) * player.speed * step).coerceIn(-7f, 7f)

        val dx = player.x - enemy.x
        val dz = player.z - enemy.z
        val dist = hypot(dx, dz).coerceAtLeast(0.2f)
        enemy.yaw = atan2(dx, dz)
        val approach = if (dist > enemy.range * 0.7f) 1f else -0.35f
        enemy.x = (enemy.x + sin(enemy.yaw) * enemy.speed * approach * step).coerceIn(-7f, 7f)
        enemy.z = (enemy.z + cos(enemy.yaw) * enemy.speed * approach * step).coerceIn(-7f, 7f)

        if (fire && player.cooldown <= 0f && canHit(player, enemy)) {
            enemy.hp -= player.damage
            player.cooldown = 0.38f
            playerShotFlash = 0.12f
        }
        if (enemy.cooldown <= 0f && canHit(enemy, player)) {
            player.hp -= enemy.damage
            enemy.cooldown = 0.55f
            enemyShotFlash = 0.12f
        }

        when {
            enemy.hp <= 0 -> finish(true)
            player.hp <= 0 -> finish(false)
            timeLeft <= 0f -> finish(player.hp >= enemy.hp)
        }
    }

    private fun canHit(from: DuelFighter, to: DuelFighter): Boolean {
        val dx = to.x - from.x
        val dz = to.z - from.z
        val dist = hypot(dx, dz)
        if (dist > from.range) return false
        val aim = atan2(dx, dz)
        var delta = aim - from.yaw
        while (delta > Math.PI) delta -= (Math.PI * 2).toFloat()
        while (delta < -Math.PI) delta += (Math.PI * 2).toFloat()
        return kotlin.math.abs(delta) < 0.38f
    }

    private fun finish(won: Boolean) {
        over = true
        playerWon = won
        player.hp = player.hp.coerceAtLeast(0)
        enemy.hp = enemy.hp.coerceAtLeast(0)
    }

    companion object {
        fun fighter(type: Int, x: Float, z: Float, yaw: Float): DuelFighter {
            val stats = when (pieceType(type)) {
                PAWN -> intArrayOf(42, 9) to (2.4f to 7.2f)
                KNIGHT -> intArrayOf(58, 12) to (3.3f to 6.4f)
                BISHOP -> intArrayOf(52, 13) to (2.6f to 9.0f)
                ROOK -> intArrayOf(78, 15) to (2.1f to 7.6f)
                QUEEN -> intArrayOf(86, 17) to (2.8f to 8.6f)
                else -> intArrayOf(70, 11) to (2.0f to 6.0f)
            }
            val hp = stats.first[0]
            return DuelFighter(
                type = type,
                hp = hp,
                maxHp = hp,
                x = x,
                z = z,
                yaw = yaw,
                cooldown = 0.2f,
                damage = stats.first[1],
                speed = stats.second.first,
                range = stats.second.second,
            )
        }
    }
}
