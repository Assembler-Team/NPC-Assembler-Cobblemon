@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.pokemon.Species
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.client.impl.Theme
import java.util.Locale
import java.util.function.Consumer

class SpeciesPickerScreen(
    parent: Screen,
    onPick: Consumer<String>,
    onRebuild: Runnable
) : SearchListScreen<Species>(parent, onPick, onRebuild,
    Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_species"), ROW_H, 300, 10) {

    override fun entries(): List<Species> = PokemonSpecies.species.sortedBy { it.nationalPokedexNumber }

    override fun searchText(entry: Species): String =
        (entry.resourceIdentifier.toString() + " " + entry.name + " " + entry.nationalPokedexNumber).lowercase(Locale.ROOT)

    override fun value(entry: Species): String = entry.resourceIdentifier.toString()

    override fun drawRow(graphics: GuiGraphics, entry: Species, x: Int, y: Int, rowWidth: Int, partialTick: Float) {
        val theme = Theme.get()
        PokemonIcons.clipped(graphics, x, y, x + 38, y + ROW_H) {
            PokemonIcons.drawSpecies(graphics, entry.resourceIdentifier, x + 19, y - 4, 26f, partialTick)
        }
        graphics.drawString(font, PokemonIcons.speciesDisplayName(entry), x + 42, y + 14, theme.panelText, false)
        val number = Component.literal("#" + entry.nationalPokedexNumber.toString().padStart(4, '0'))
        graphics.drawString(font, number, x + rowWidth - 4 - font.width(number), y + 14, PokemonIcons.subtext(theme), false)
    }

    private companion object {
        const val ROW_H = 36
    }
}