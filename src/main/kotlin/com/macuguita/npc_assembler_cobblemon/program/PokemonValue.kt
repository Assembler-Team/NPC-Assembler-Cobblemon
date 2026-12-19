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
import net.to0pa.npc_assembler.impl.block.InlineValue
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput

/**
 * The value block "Pokemon": one pokemon, as its properties text. Its species, level, nickname and shininess can be
 * turned external, to take them from other value blocks.
 */
class PokemonValue(id: String?, var properties: String) : InlineValue<String>(id) {
    override fun valueType(): ValueType<String> = PokemonValues.POKEMON

    override fun kind(): BlockKind = CobblemonBlocks.POKEMON_VALUE

    override fun preview(): String = properties

    override fun externalSettings(): List<ExternalSetting<*>> = SETTINGS

    // inline once a setting is external; otherwise a plain block showing its summary
    override fun holes(): List<ExternalSetting<*>> = if (hasExternal()) SETTINGS else emptyList()

    override fun inlineText(setting: ExternalSetting<*>): String? {
        val parsed = PokemonValues.parse(properties)
        return when (setting) {
            SPECIES_SETTING -> parsed?.species?.substringAfter(':') ?: "?"
            LEVEL_SETTING -> (parsed?.level ?: DEFAULT_LEVEL).toString()
            NICKNAME_SETTING -> parsed?.nickname?.string?.ifEmpty { null } ?: "-"
            SHINY_SETTING -> Component.translatable(if (parsed?.shiny == true) "gui.yes" else "gui.no").string
            else -> null
        }
    }

    override fun symbolText(index: Int): Component = when (index) {
        1 -> Component.translatable("npc_assembler_cobblemon.editor.pokemon_value.inline_level")
        2 -> Component.translatable("npc_assembler_cobblemon.editor.pokemon_value.inline_nickname")
        3 -> Component.translatable("npc_assembler_cobblemon.editor.pokemon_value.inline_shiny")
        else -> Component.empty()
    }

    override fun ownValue(setting: ExternalSetting<*>): Any? {
        val parsed = PokemonValues.parse(properties)
        return when (setting) {
            SPECIES_SETTING -> parsed?.species ?: ""
            LEVEL_SETTING -> (parsed?.level ?: DEFAULT_LEVEL).toDouble()
            NICKNAME_SETTING -> parsed?.nickname?.string ?: ""
            SHINY_SETTING -> parsed?.shiny ?: false
            else -> null
        }
    }

    override fun setOwnValue(setting: ExternalSetting<*>, value: Any) {
        val parsed = PokemonValues.parse(properties) ?: return
        when {
            setting == SPECIES_SETTING && value is String -> if (value.isNotBlank()) parsed.species = value.trim()
            setting == LEVEL_SETTING && value is Double -> parsed.level = Math.round(value).toInt().coerceIn(1, 100)
            setting == NICKNAME_SETTING && value is String -> parsed.nickname = if (value.isEmpty()) null else Component.literal(value)
            setting == SHINY_SETTING && value is Boolean -> parsed.shiny = value
            else -> return
        }
        properties = parsed.asString()
    }

    override fun compileValue(compiler: BlockCompiler): ProgramValue {
        if (!hasExternal()) {
            return compiler.setting(WHOLE_SETTING, properties)
        }
        val parsed = PokemonValues.parse(properties)
        return compiler.call(
            CobblemonFunctions.EDIT_POKEMON,
            compiler.setting(WHOLE_SETTING, properties),
            compiler.setting(SPECIES_SETTING, parsed?.species ?: ""),
            compiler.setting(LEVEL_SETTING, (parsed?.level ?: DEFAULT_LEVEL).toDouble()),
            compiler.setting(NICKNAME_SETTING, parsed?.nickname?.string ?: ""),
            compiler.setting(SHINY_SETTING, parsed?.shiny ?: false)
        )
    }

    override fun write(output: ValueOutput) {
        output.putString("pokemon", properties)
    }

    override fun copy(): PokemonValue = copyExternals(PokemonValue(id, properties))

    companion object {
        const val DEFAULT_POKEMON: String = "pikachu level=50"
        private const val DEFAULT_LEVEL = 50

        // never external: only how the block's own text becomes a value
        private val WHOLE_SETTING: ExternalSetting<String> =
            ExternalSetting("pokemon", "npc_assembler_cobblemon.editor.pokemon_value.pokemon", PokemonValues.POKEMON)

        val SPECIES_SETTING: ExternalSetting<String> =
            ExternalSetting("species", "npc_assembler_cobblemon.editor.pokemon_value.species", ValueType.TEXT)
        val LEVEL_SETTING: ExternalSetting<Double> =
            ExternalSetting("level", "npc_assembler_cobblemon.editor.pokemon_value.level", ValueType.NUMBER)
        val NICKNAME_SETTING: ExternalSetting<String> =
            ExternalSetting("nickname", "npc_assembler_cobblemon.editor.pokemon_value.nickname", ValueType.TEXT)
        val SHINY_SETTING: ExternalSetting<Boolean> =
            ExternalSetting("shiny", "npc_assembler_cobblemon.editor.pokemon_value.shiny", ValueType.BOOLEAN)
        private val SETTINGS: List<ExternalSetting<*>> = listOf(SPECIES_SETTING, LEVEL_SETTING, NICKNAME_SETTING, SHINY_SETTING)

        fun createDefault(): PokemonValue = PokemonValue(null, DEFAULT_POKEMON)

        fun read(id: String?, input: ValueInput): PokemonValue =
            PokemonValue(id, input.getStringOr("pokemon", DEFAULT_POKEMON))
    }
}
