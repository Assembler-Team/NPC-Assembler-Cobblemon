@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.program

import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.CobblemonFunctions
import com.macuguita.npc_assembler_cobblemon.PokemonValues
import net.to0pa.npc_assembler.api.block.BlockCompiler
import net.to0pa.npc_assembler.api.block.BlockKind
import net.to0pa.npc_assembler.api.block.ExternalSetting
import net.to0pa.npc_assembler.api.block.ProgramValue
import net.to0pa.npc_assembler.api.value.ValueType
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput
import net.to0pa.npc_assembler.impl.block.InlineValue

/**
 * The Text value block "Name of [pokemon]": the nickname of the pokemon in its hole, or its species name when it has
 * none. An empty hole gives nothing, so the setting keeps its own value.
 */
class PokemonNameValue(id: String?) : InlineValue<String>(id) {
    init {
        openHoles()
    }

    override fun valueType(): ValueType<String> = ValueType.TEXT

    override fun kind(): BlockKind = CobblemonBlocks.POKEMON_NAME_VALUE

    override fun externalSettings(): List<ExternalSetting<*>> = SETTINGS

    override fun prefixKey(): String = "npc_assembler_cobblemon.editor.pokemon_name.inline"

    override fun ownValue(setting: ExternalSetting<*>): Any? = if (setting == POKEMON_SETTING) "" else null

    override fun compileValue(compiler: BlockCompiler): ProgramValue =
        compiler.call(CobblemonFunctions.POKEMON_NAME, compiler.setting(POKEMON_SETTING, ""))

    override fun write(output: ValueOutput) {}

    override fun copy(): PokemonNameValue = copyExternals(PokemonNameValue(id))

    companion object {
        val POKEMON_SETTING: ExternalSetting<String> =
            ExternalSetting("pokemon", "npc_assembler_cobblemon.editor.pokemon_name.pokemon", PokemonValues.POKEMON)
        private val SETTINGS: List<ExternalSetting<*>> = listOf(POKEMON_SETTING)

        fun createDefault(): PokemonNameValue = PokemonNameValue(null)

        @Suppress("UNUSED_PARAMETER")
        fun read(id: String?, input: ValueInput): PokemonNameValue = PokemonNameValue(id)
    }
}
