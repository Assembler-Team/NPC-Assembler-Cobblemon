@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarratedElementType
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.client.impl.Theme

class TeamRowWidget(
    x: Int, y: Int, width: Int, height: Int,
    private val entry: PokemonProperties,
    private val onPickSpecies: Runnable,
    private val onEditNickname: Runnable
) : AbstractWidget(x, y, width, height, Component.literal(PokemonIcons.displayName(entry))) {

    override fun renderWidget(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        val font = Minecraft.getInstance().font
        val hovered = isMouseOver(mouseX.toDouble(), mouseY.toDouble())
        val onIcon = hovered && mouseX < x + ICON_W

        graphics.fill(x, y, x + ICON_W, y + height, ICON_BACKGROUND)
        if (onIcon) graphics.fill(x, y, x + ICON_W, y + height, HOVER)
        var drawn = false
        PokemonIcons.clipped(graphics, x, y, x + ICON_W, y + height) {
            drawn = PokemonIcons.drawPokemon(graphics, entry, x + ICON_W / 2, y - 3, 18f, partialTick)
        }
        if (!drawn) {
            graphics.drawString(font, "?", x + (ICON_W - font.width("?")) / 2, y + (height - 8) / 2, theme.panelText, false)
        }

        if (hovered && !onIcon) graphics.fill(x + ICON_W, y, x + width, y + height, HOVER)
        val textX = x + ICON_W + 4
        val textW = width - ICON_W - 6
        graphics.drawString(font, font.plainSubstrByWidth(message.string, textW), textX, y + 4, theme.panelText, false)
        val level = Component.translatable("npc_assembler_cobblemon.editor.start_battle.level_short", entry.level ?: 50).string
        val details = if (entry.nickname?.string.isNullOrEmpty()) level else "$level  ${PokemonIcons.speciesName(entry)}"
        graphics.drawString(font, font.plainSubstrByWidth(details, textW), textX, y + 14, PokemonIcons.subtext(theme), false)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!active || !visible || !isMouseOver(mouseX, mouseY)) return false
        playDownSound(Minecraft.getInstance().soundManager)
        if (mouseX < x + ICON_W) onPickSpecies.run() else onEditNickname.run()
        return true
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) {
        output.add(NarratedElementType.TITLE, message)
    }

    companion object {
        const val ICON_W = 26
        private const val ICON_BACKGROUND = 0x40000000
        private const val HOVER = 0x30FFFFFF
    }
}