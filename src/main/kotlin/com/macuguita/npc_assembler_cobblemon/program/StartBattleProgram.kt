@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.program

import com.macuguita.npc_assembler_cobblemon.BattleHelper
import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.CobblemonFunctions
import com.macuguita.npc_assembler_cobblemon.PokemonValues
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.api.block.BlockCompiler
import net.to0pa.npc_assembler.api.block.BlockKind
import net.to0pa.npc_assembler.api.block.ExternalSetting
import net.to0pa.npc_assembler.api.block.Program
import net.to0pa.npc_assembler.api.block.ProgramValue
import net.to0pa.npc_assembler.api.value.ValueType
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput

/**
 * Battles the player with a team of pokemon. The team is the text [team] (pokemon properties separated by `|`); the
 * pokemon, the format and the confirmation can each be turned external (see [externalSettings]).
 */
class StartBattleProgram(
    id: String?,
    var team: String,
    var format: String = DEFAULT_FORMAT,
    var skipConfirmation: Boolean = false
) : Program(id) {
    val branches: List<MutableList<Program>> = listOf(mutableListOf(), mutableListOf(), mutableListOf())

    override fun kind(): BlockKind = CobblemonBlocks.START_BATTLE

    override fun branchCount(): Int = 3

    override fun branch(index: Int): MutableList<Program> = branches[index]

    override fun branchKey(index: Int): String = KEYS[index]

    override fun branchLabel(index: Int): Component =
        Component.translatable("npc_assembler_cobblemon.editor.branch.${LABELS[index]}")

    /**
     * The pokemon of the block's own team (what the menu shows), without any that is turned external.
     */
    fun members(): List<String> = BattleHelper.splitTeam(team)

    fun setMembers(members: List<String>) {
        team = members.joinToString(" | ")
    }

    override fun externalSettings(): List<ExternalSetting<*>> {
        val settings = mutableListOf<ExternalSetting<*>>()
        for (index in members().indices.take(CobblemonFunctions.MAX_TEAM)) {
            settings.add(pokemonSetting(index))
        }
        settings.add(FORMAT_SETTING)
        settings.add(SKIP_SETTING)
        return settings
    }

    override fun ownValue(setting: ExternalSetting<*>): Any? {
        val index = pokemonIndex(setting)
        return when {
            index >= 0 -> members().getOrNull(index)
            setting == FORMAT_SETTING -> format
            setting == SKIP_SETTING -> skipConfirmation
            else -> null
        }
    }

    override fun setOwnValue(setting: ExternalSetting<*>, value: Any) {
        val index = pokemonIndex(setting)
        if (index >= 0 && value is String) {
            val members = members().toMutableList()
            if (index < members.size) {
                members[index] = value
                setMembers(members)
            }
        } else if (setting == FORMAT_SETTING && value is String) {
            format = value
        } else if (setting == SKIP_SETTING && value is Boolean) {
            skipConfirmation = value
        }
    }

    /**
     * Adds a pokemon to the team.
     */
    fun addMember(properties: String) {
        setMembers(members() + properties)
    }

    /**
     * Takes the pokemon at [index] out of the team. What was external moves with the pokemon after it.
     */
    fun removeMember(index: Int) {
        val members = members().toMutableList()
        if (index !in members.indices) return
        setExternal(pokemonSetting(index).key(), false)
        for (next in index + 1 until members.size) {
            moveExternal(pokemonSetting(next).key(), pokemonSetting(next - 1).key())
        }
        members.removeAt(index)
        setMembers(members)
    }

    override fun compile(compiler: BlockCompiler) {
        val members = members()
        val arguments = mutableListOf<ProgramValue>()
        arguments.add(compiler.setting(FORMAT_SETTING, format))
        arguments.add(compiler.setting(SKIP_SETTING, skipConfirmation))
        for (index in 0 until CobblemonFunctions.MAX_TEAM) {
            val member = members.getOrNull(index)
            arguments.add(
                if (member == null) compiler.setting(pokemonSetting(index))
                else compiler.setting(pokemonSetting(index), member)
            )
        }
        compiler.call(CobblemonFunctions.START_BATTLE, *arguments.toTypedArray())
        // the player said no: the dialog ends
        compiler.`when`(compiler.call(CobblemonFunctions.BATTLE_DECLINED)) { compiler.end() }
        compiler.runOutput(compiler.call(CobblemonFunctions.BATTLE_OUTCOME))
    }

    override fun write(output: ValueOutput) {
        output.putString("team", team)
        output.putString("format", format)
        output.putBoolean("skip_confirmation", skipConfirmation)
        writeBranches(output)
    }

    override fun copy(): StartBattleProgram {
        val copy = StartBattleProgram(id, team, format, skipConfirmation)
        for (index in branches.indices) {
            copy.branches[index].addAll(copyList(branches[index]))
        }
        return copyExternals(copy)
    }

    companion object {
        private val KEYS = arrayOf("win", "lose", "not_enough")
        private val LABELS = arrayOf("battle_won", "battle_lost", "not_enough")

        const val DEFAULT_TEAM: String = "pikachu level=50"
        const val DEFAULT_FORMAT: String = "singles"

        val FORMAT_SETTING: ExternalSetting<String> =
            ExternalSetting("format", "npc_assembler_cobblemon.editor.start_battle.format_label", ValueType.TEXT)
        val SKIP_SETTING: ExternalSetting<Boolean> =
            ExternalSetting("skip_confirmation", "npc_assembler_cobblemon.editor.start_battle.skip_confirmation", ValueType.BOOLEAN)

        private val POKEMON_SETTINGS: List<ExternalSetting<String>> = (0 until CobblemonFunctions.MAX_TEAM).map {
            ExternalSetting(
                "pokemon_$it", "npc_assembler_cobblemon.editor.start_battle.pokemon_line",
                PokemonValues.POKEMON, "pokemon_$it", (it + 1).toString()
            )
        }

        /**
         * The external setting of the pokemon at [index] of the team.
         */
        fun pokemonSetting(index: Int): ExternalSetting<String> = POKEMON_SETTINGS[index]

        private fun pokemonIndex(setting: ExternalSetting<*>): Int = POKEMON_SETTINGS.indexOfFirst { it == setting }

        fun createDefault(): StartBattleProgram = StartBattleProgram(null, DEFAULT_TEAM, DEFAULT_FORMAT, false)

        fun read(id: String?, input: ValueInput): StartBattleProgram {
            val block = StartBattleProgram(
                id,
                input.getStringOr("team", DEFAULT_TEAM),
                input.getStringOr("format", DEFAULT_FORMAT),
                input.getBooleanOr("skip_confirmation", false)
            )
            block.readBranches(input)
            return block
        }
    }
}
