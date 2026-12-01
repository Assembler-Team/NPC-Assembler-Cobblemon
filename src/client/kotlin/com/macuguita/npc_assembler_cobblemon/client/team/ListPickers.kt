@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.moves.MoveTemplate
import com.cobblemon.mod.common.api.moves.Moves
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import java.util.Locale
import java.util.function.Consumer

class MovePickerScreen(parent: Screen, onPick: Consumer<String>, onRebuild: Runnable) :
    SearchListScreen<MoveTemplate>(parent, onPick, onRebuild,
        Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_move"), 14, 280, 18) {

    override fun entries(): List<MoveTemplate> = Moves.all().sortedBy { it.name }

    override fun searchText(entry: MoveTemplate): String =
        "${entry.name} ${entry.displayName.string} ${entry.elementalType.displayName.string}".lowercase(Locale.ROOT)

    override fun value(entry: MoveTemplate): String = entry.name

    override fun drawRow(graphics: GuiGraphics, entry: MoveTemplate, x: Int, y: Int, rowWidth: Int, partialTick: Float) {
        val theme = Theme.get()
        val type = entry.elementalType.displayName
        val typeW = font.width(type)
        graphics.drawString(font, font.plainSubstrByWidth(entry.displayName.string, rowWidth - typeW - 14), x + 4, y + 3, theme.panelText, false)
        graphics.drawString(font, type, x + rowWidth - 4 - typeW, y + 3, PokemonIcons.subtext(theme), false)
    }
}

class TeamItemPickerScreen(parent: Screen, onPick: Consumer<String>, onRebuild: Runnable) :
    SearchListScreen<Pair<String, Item>>(parent, onPick, onRebuild,
        Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_item"), 20, 280, 16) {

    override fun entries(): List<Pair<String, Item>> = BuiltInRegistries.ITEM
        .map { BuiltInRegistries.ITEM.getKey(it).toString() to it }
        .sortedBy { it.first }

    override fun searchText(entry: Pair<String, Item>): String =
        "${entry.first} ${entry.second.description.string} ${entry.first.substringAfter(':').replace('_', ' ')}".lowercase(Locale.ROOT)

    override fun value(entry: Pair<String, Item>): String = entry.first

    override fun drawRow(graphics: GuiGraphics, entry: Pair<String, Item>, x: Int, y: Int, rowWidth: Int, partialTick: Float) {
        val theme = Theme.get()
        EditorSkin.drawSlot(graphics, x + 1, y + 1)
        graphics.renderItem(ItemStack(entry.second), x + 2, y + 2)
        val id = Component.literal(entry.first)
        val idW = minOf(font.width(id), rowWidth / 2)
        graphics.drawString(font, font.plainSubstrByWidth(entry.second.description.string, rowWidth - idW - 34), x + 24, y + 6, theme.panelText, false)
        graphics.drawString(font, font.plainSubstrByWidth(entry.first, idW), x + rowWidth - 4 - idW, y + 6, PokemonIcons.subtext(theme), false)
    }
}
