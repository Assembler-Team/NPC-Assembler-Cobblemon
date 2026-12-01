@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon

import com.cobblemon.mod.common.api.battles.model.PokemonBattle
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.macuguita.npc_assembler_cobblemon.mixin.DialogManagerAccessor
import net.minecraft.server.level.ServerPlayer
import net.to0pa.npc_assembler.impl.server.DialogManager
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object BattleTracker {
    const val STATE_KEY: String = "npc_assembler_cobblemon:battle"

    private val PENDING: MutableMap<UUID, PokemonBattle> = ConcurrentHashMap()

    class BattleState {
        var started: Boolean = false
        var confirmed: Boolean = false
        var battle: PokemonBattle? = null
    }

    fun init() {
        CobblemonEvents.BATTLE_ENDED.subscribe { event -> onBattleEnded(event.battle) }
    }

    fun track(player: ServerPlayer, battle: PokemonBattle) {
        PENDING[player.uuid] = battle
    }

    private fun onBattleEnded(battle: PokemonBattle) {
        for (player in battle.players) {
            if (PENDING.remove(player.uuid, battle) && player.server != null) {
                val server = player.server
                if (server.isSameThread) {
                    answerPending(player)
                } else {
                    server.execute { answerPending(player) }
                }
            }
        }
    }

    fun answerPending(player: ServerPlayer) {
        val sessions = DialogManagerAccessor.`npcAssCob$sessions`() ?: return
        val session = sessions[player.uuid] ?: return
        if (session is CobblemonSessionAccess && session.`npcAssCob$hasPendingAsk`()) {
            DialogManager.choose(player, session.`npcAssCob$sequence`(), 0)
        }
    }
}