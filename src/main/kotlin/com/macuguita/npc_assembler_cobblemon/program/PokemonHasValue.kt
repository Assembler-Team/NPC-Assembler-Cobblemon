@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.program

import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.CobblemonFunctions
import com.macuguita.npc_assembler_cobblemon.PokemonValues
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.api.block.BlockCompiler
import net.to0pa.npc_assembler.api.block.BlockKind
import net.to0pa.npc_assembler.api.block.ExternalSetting
import net.to0pa.npc_assembler.api.block.ProgramValue
import net.to0pa.npc_assembler.api.value.ValueType
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput
import net.to0pa.npc_assembler.impl.block.InlineValue

/**
 * The Logic value block "[pokemon] same pokemon has [pokemon]": true when the first pokemon is the species of the second. With
 * "Included properties" on, everything written in the second one (level, shiny, nature, moves...) must match too, and
 * what it leaves out is not checked. An empty hole is false.
 */
class PokemonHasValue(id: String?, var includeProperties: Boolean) : InlineValue<Boolean>(id) {
    init {
        openHoles()
    }

    override fun valueType(): ValueType<Boolean> = ValueType.BOOLEAN

    override fun kind(): BlockKind = CobblemonBlocks.POKEMON_HAS_VALUE

    override fun externalSettings(): List<ExternalSetting<*>> = SETTINGS

    override fun symbolText(index: Int): Component = Component.translatable("npc_assembler_cobblemon.editor.pokemon_has.inline")

    override fun ownValue(setting: ExternalSetting<*>): Any? = if (setting in SETTINGS) "" else null

    override fun compileValue(compiler: BlockCompiler): ProgramValue =
        compiler.call(
            CobblemonFunctions.POKEMON_HAS,
            compiler.setting(POKEMON_SETTING, ""),
            compiler.setting(WANTED_SETTING, ""),
            compiler.flag(includeProperties)
        )

    override fun write(output: ValueOutput) {
        output.putBoolean("include_properties", includeProperties)
    }

    override fun copy(): PokemonHasValue = copyExternals(PokemonHasValue(id, includeProperties))

    companion object {
        val POKEMON_SETTING: ExternalSetting<String> =
            ExternalSetting("pokemon", "npc_assembler_cobblemon.editor.pokemon_has.pokemon", PokemonValues.POKEMON)
        val WANTED_SETTING: ExternalSetting<String> =
            ExternalSetting("wanted", "npc_assembler_cobblemon.editor.pokemon_has.wanted", PokemonValues.POKEMON)
        private val SETTINGS: List<ExternalSetting<*>> = listOf(POKEMON_SETTING, WANTED_SETTING)

        fun createDefault(): PokemonHasValue = PokemonHasValue(null, false)

        fun read(id: String?, input: ValueInput): PokemonHasValue =
            PokemonHasValue(id, input.getBooleanOr("include_properties", false))
    }
}
