package com.macuguita.npc_assembler_cobblemon

import com.cobblemon.mod.common.Cobblemon
import com.cobblemon.mod.common.api.battles.model.PokemonBattle
import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.cobblemon.mod.common.battles.BattleFormat
import com.cobblemon.mod.common.battles.BattleRegistry
import com.cobblemon.mod.common.battles.BattleSide
import com.cobblemon.mod.common.battles.SuccessfulBattleStart
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor
import com.cobblemon.mod.common.battles.ai.RandomBattleAI
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon
import com.cobblemon.mod.common.pokemon.Pokemon
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.LivingEntity
import net.to0pa.npc_assembler.api.runtime.BlockContext

object BattleHelper {
    fun splitTeam(raw: String): List<String> {
        val text = raw.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (text.isEmpty()) return emptyList()
        return text.split(Regex("[|\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun parseTeam(chunks: List<String>): List<Pokemon> {
        val pokemon = mutableListOf<Pokemon>()
        for (chunk in chunks) {
            try {
                pokemon.add(PokemonProperties.parse(toPropertiesString(chunk)).create())
            } catch (e: RuntimeException) {
                NPCAssemblerCobblemonCommon.LOGGER.warn("Skipping invalid pokemon in NPC team: {}", chunk, e)
            }
        }
        return pokemon
    }

    fun teamEntries(raw: String): List<PokemonProperties> =
        splitTeam(raw).mapNotNull { chunk ->
            try {
                PokemonProperties.parse(toPropertiesString(chunk))
            } catch (e: RuntimeException) {
                NPCAssemblerCobblemonCommon.LOGGER.warn("Skipping invalid pokemon in NPC team: {}", chunk, e)
                null
            }
        }

    fun entriesToTeam(entries: List<PokemonProperties>): String =
        entries.joinToString(" | ") { it.asString() }

    fun toPropertiesString(chunk: String): String =
        chunk.replace(';', ' ')
            .replace('\t', ' ')
            .replace('\n', ' ')
            .trim()
            .replace(Regex(" {2,}"), " ")

    val BATTLE_FORMATS: List<String> = listOf("singles", "doubles", "triples", "multi")

    fun battleFormat(id: String): BattleFormat = when (id.trim().lowercase()) {
        "doubles" -> BattleFormat.GEN_9_DOUBLES
        "triples" -> BattleFormat.GEN_9_TRIPLES
        "multi" -> BattleFormat.GEN_9_MULTI
        else -> BattleFormat.GEN_9_SINGLES
    }

    fun minPokemonFor(formatId: String): Int = battleFormat(formatId).battleType.slotsPerActor

    fun playerBattlePokemon(context: BlockContext): Int =
        Cobblemon.storage.getParty(context.player()).toBattleTeam().size

    /**
     * Starts the battle between the player of [context] and the NPC (or whoever the program runs from) with [team]
     * (properties texts), or returns null when it cannot start.
     */
    fun startBattle(context: BlockContext, team: List<String>, formatId: String): PokemonBattle? {
        val player = context.player()
        val npcTeam = parseTeam(team.map { context.fill(it) })
        if (npcTeam.isEmpty()) {
            NPCAssemblerCobblemonCommon.LOGGER.warn("Start battle block has no valid pokemon in its team")
            return null
        }
        val trainerPokemon = npcTeam.map { BattlePokemon.safeCopyOf(it) }
        val party = Cobblemon.storage.getParty(player)
        val playerPokemon = party.toBattleTeam()
        if (playerPokemon.isEmpty()) {
            NPCAssemblerCobblemonCommon.LOGGER.warn("Player {} has no pokemon to battle with", player.name.string)
            return null
        }
        val source = context.source()
        if (source !is LivingEntity) {
            NPCAssemblerCobblemonCommon.LOGGER.warn("Start battle block has no entity to anchor the NPC side on")
            return null
        }
        val playerActor = PlayerBattleActor(player.uuid, playerPokemon)
        val trainerActor = NpcAssemblerBattleActor(source, trainerPokemon, RandomBattleAI())
        val result = BattleRegistry.startBattle(
            battleFormat(formatId), BattleSide(playerActor), BattleSide(trainerActor), false
        )
        if (result is SuccessfulBattleStart) {
            return result.battle
        }
        NPCAssemblerCobblemonCommon.LOGGER.warn("Battle could not start: {}", result)
        return null
    }

    fun playerWon(battle: PokemonBattle, player: ServerPlayer): Boolean =
        battle.winners.any { it.isForPlayer(player) }
}
