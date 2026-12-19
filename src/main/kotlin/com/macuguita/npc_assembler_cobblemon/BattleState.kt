package com.macuguita.npc_assembler_cobblemon

import com.cobblemon.mod.common.api.battles.model.PokemonBattle
import net.to0pa.npc_assembler.api.runtime.BlockContext

/**
 * What one Start battle block remembers while a dialog runs it: whether the player confirmed, the battle itself and
 * how the block goes on (see [Outcome]). Kept in the dialog's data, so every dialog starts with a fresh one.
 */
class BattleState {
    enum class Outcome(val output: Int) {
        WIN(0), LOSE(1), NOT_ENOUGH(2), DECLINED(-1)
    }

    var battle: PokemonBattle? = null
    var failed: Boolean = false
    var outcome: Outcome? = null

    /**
     * True once there is nothing to wait for any more: the battle ended, or it could not start.
     */
    fun isDone(): Boolean = failed || battle?.ended == true

    companion object {
        private const val KEY: String = "npc_assembler_cobblemon:battle"

        /**
         * A fresh state, for the block that is starting a battle now (a dialog can run the block more than once).
         */
        fun begin(context: BlockContext): BattleState {
            val state = context.data(KEY) { BattleState() }
            state.battle = null
            state.failed = false
            state.outcome = null
            return state
        }

        fun of(context: BlockContext): BattleState = context.data(KEY) { BattleState() }
    }
}
