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
import net.to0pa.npc_assembler.impl.block.EntityUuidValue
import net.to0pa.npc_assembler.impl.block.InlineValue

/**
 * The value block "Pokemon from [player] team": the pokemon in a slot of the party of any player. The player is a hole
 * that is always there and takes a text: a UUID (a new block comes with a Player UUID block in it) or a player name.
 * An empty hole means the player in the dialog. Offline players work if they have played on the server. The slot can
 * be turned external too. An empty slot or an unknown player gives nothing, so the setting the block is in keeps its
 * own pokemon. Saved as before ("slot"), so blocks made with "Grab pokemon from deck" load as this block.
 */
class GrabPokemonValue(id: String?, var slot: Int) : InlineValue<String>(id) {
    init {
        setExternal(PLAYER_SETTING.key(), true)
    }

    override fun valueType(): ValueType<String> = PokemonValues.POKEMON

    override fun kind(): BlockKind = CobblemonBlocks.GRAB_POKEMON_VALUE

    override fun externalSettings(): List<ExternalSetting<*>> = SETTINGS

    // always inline: Pokemon from [player] team, slot [slot]
    override fun holes(): List<ExternalSetting<*>> = SETTINGS

    override fun inlineText(setting: ExternalSetting<*>): String? = if (setting == SLOT_SETTING) slot.toString() else null

    override fun prefixKey(): String = "npc_assembler_cobblemon.editor.grab_pokemon.inline"

    override fun symbolText(index: Int): Component =
        Component.translatable("npc_assembler_cobblemon.editor.grab_pokemon.inline_slot")

    override fun ownValue(setting: ExternalSetting<*>): Any? = when (setting) {
        SLOT_SETTING -> slot.toDouble()
        PLAYER_SETTING -> ""
        else -> null
    }

    override fun setOwnValue(setting: ExternalSetting<*>, value: Any) {
        if (setting == SLOT_SETTING && value is Double) slot = clampSlot(Math.round(value).toInt())
    }

    override fun compileValue(compiler: BlockCompiler): ProgramValue =
        compiler.call(
            CobblemonFunctions.GRAB_POKEMON_OF,
            compiler.setting(PLAYER_SETTING, ""),
            compiler.setting(SLOT_SETTING, slot.toDouble())
        )

    override fun write(output: ValueOutput) {
        output.putInt("slot", slot)
    }

    override fun copy(): GrabPokemonValue = copyExternals(GrabPokemonValue(id, slot))

    companion object {
        val PLAYER_SETTING: ExternalSetting<String> =
            ExternalSetting("player", "npc_assembler_cobblemon.editor.grab_pokemon.player", ValueType.TEXT)
        val SLOT_SETTING: ExternalSetting<Double> =
            ExternalSetting("slot", "npc_assembler_cobblemon.editor.grab_pokemon.slot", ValueType.NUMBER)
        private val SETTINGS: List<ExternalSetting<*>> = listOf(PLAYER_SETTING, SLOT_SETTING)

        fun clampSlot(slot: Int): Int = slot.coerceIn(1, CobblemonFunctions.MAX_TEAM)

        // a new block reads the team of the player in the dialog, shown with a Player UUID block in its hole
        fun createDefault(): GrabPokemonValue = GrabPokemonValue(null, 1).apply {
            setInput(PLAYER_SETTING.key(), EntityUuidValue.createPlayer())
        }

        fun read(id: String?, input: ValueInput): GrabPokemonValue =
            GrabPokemonValue(id, clampSlot(input.getIntOr("slot", 1)))
    }
}
