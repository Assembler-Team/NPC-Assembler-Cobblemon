@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.moves.MoveTemplate
import com.cobblemon.mod.common.api.moves.Moves
import com.cobblemon.mod.common.api.moves.categories.DamageCategory
import com.cobblemon.mod.common.api.types.ElementalType
import com.cobblemon.mod.common.api.types.ElementalTypes
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import java.util.Locale
import java.util.function.Consumer

/**
 * [onRemove] (null for none) adds a red Remove button next to Cancel, to empty the move slot being edited.
 */
class MovePickerScreen(parent: Screen, onPick: Consumer<String>, onRebuild: Runnable, private val onRemove: Runnable? = null) :
    SearchListScreen<MoveTemplate>(parent, onPick, onRebuild,
        Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_move"), 14, listWidth(), 18) {

    private val types = TypeIcons.types()
    private val categories = TypeIcons.categories()

    /**
     * The type tab that is open, null for "All".
     */
    private var selectedType: ElementalType? = null

    /**
     * The damage category tab that is open (second row), null for "All".
     */
    private var selectedCategory: DamageCategory? = null

    override fun entries(): List<MoveTemplate> = Moves.all().sortedBy { it.name }

    override fun searchText(entry: MoveTemplate): String =
        "${entry.name} ${entry.displayName.string} ${entry.elementalType.displayName.string} ${entry.damageCategory.displayName.string}"
            .lowercase(Locale.ROOT)

    override fun value(entry: MoveTemplate): String = entry.name

    override fun matches(entry: MoveTemplate): Boolean =
        (selectedType.let { it == null || entry.elementalType == it }) &&
            (selectedCategory.let { it == null || entry.damageCategory.name == it.name })

    override fun headerHeight(): Int = TAB_H * 2 + ROW_GAP

    override fun buildButtons(cancelX: Int, buttonY: Int) {
        val remove = onRemove ?: return
        addRenderableWidget(EditorSkin.SkinnedButton("button_danger", cancelX - 4 - 56, buttonY, 56, BUTTON_H,
            Component.translatable("npc_assembler_cobblemon.editor.start_battle.remove_move")) {
            remove.run()
            onClose()
        })
    }

    private fun typeTabWidth(width: Int): Int = maxOf(8, minOf(TAB_W, (width - ALL_TAB_W) / maxOf(1, types.size) - TAB_GAP))

    /**
     * The tab under (mx, my) in a row of tabs at (x, y): -1 for none, 0 for "All", i + 1 for the i-th other tab.
     */
    private fun tabAt(x: Int, y: Int, tabW: Int, count: Int, mx: Double, my: Double): Int {
        if (my < y || my >= y + TAB_H || mx < x) return -1
        if (mx < x + ALL_TAB_W) return 0
        val offset = (mx - x - ALL_TAB_W - TAB_GAP).toInt()
        if (offset < 0) return -1
        val index = offset / (tabW + TAB_GAP)
        if (index >= count || offset % (tabW + TAB_GAP) >= tabW) return -1
        return index + 1
    }

    override fun renderHeader(graphics: GuiGraphics, x: Int, y: Int, width: Int, mouseX: Double, mouseY: Double) {
        val typeW = typeTabWidth(width)
        val hoveredType = tabAt(x, y, typeW, types.size, mouseX, mouseY)
        drawAllTab(graphics, x, y, selectedType == null, hoveredType == 0)
        var tabX = x + ALL_TAB_W + TAB_GAP
        for ((i, type) in types.withIndex()) {
            val selected = selectedType == type
            val hovered = hoveredType == i + 1
            drawTab(graphics, tabX, y, typeW, selected, hovered)
            val size = minOf(TypeIcons.SIZE, typeW - 2)
            TypeIcons.draw(graphics, type, tabX + (typeW - size) / 2, y + (TAB_H - size) / 2, size, if (selected || hovered) 1f else 0.6f)
            tabX += typeW + TAB_GAP
        }

        val categoryY = y + TAB_H + ROW_GAP
        val hoveredCategory = tabAt(x, categoryY, CATEGORY_TAB_W, categories.size, mouseX, mouseY)
        drawAllTab(graphics, x, categoryY, selectedCategory == null, hoveredCategory == 0)
        tabX = x + ALL_TAB_W + TAB_GAP
        for ((i, category) in categories.withIndex()) {
            val selected = selectedCategory?.name == category.name
            val hovered = hoveredCategory == i + 1
            drawTab(graphics, tabX, categoryY, CATEGORY_TAB_W, selected, hovered)
            TypeIcons.drawCategory(graphics, category, tabX + (CATEGORY_TAB_W - TypeIcons.CATEGORY_W / 2) / 2,
                categoryY + (TAB_H - TypeIcons.CATEGORY_H / 2) / 2, if (selected || hovered) 1f else 0.6f, small = true)
            tabX += CATEGORY_TAB_W + TAB_GAP
        }

        val tooltip = when {
            hoveredType > 0 -> types[hoveredType - 1].displayName
            hoveredCategory > 0 -> categories[hoveredCategory - 1].displayName
            else -> null
        }
        if (tooltip != null) {
            graphics.flush()
            graphics.pose().pushPose()
            graphics.pose().translate(0f, 0f, 100f)
            graphics.renderTooltip(font, tooltip, mouseX.toInt(), mouseY.toInt())
            graphics.pose().popPose()
        }
    }

    private fun drawAllTab(graphics: GuiGraphics, x: Int, y: Int, selected: Boolean, hovered: Boolean) {
        drawTab(graphics, x, y, ALL_TAB_W, selected, hovered)
        val all = Component.translatable("npc_assembler_cobblemon.editor.picker.all")
        graphics.drawString(font, all, x + (ALL_TAB_W - font.width(all)) / 2, y + (TAB_H - 8) / 2, Theme.get().panelText, false)
    }

    private fun drawTab(graphics: GuiGraphics, x: Int, y: Int, w: Int, selected: Boolean, hovered: Boolean) {
        when {
            selected -> graphics.fill(x, y, x + w, y + TAB_H, TAB_SELECTED)
            hovered -> graphics.fill(x, y, x + w, y + TAB_H, ROW_HOVER)
            else -> graphics.fill(x, y, x + w, y + TAB_H, LIST_BACKGROUND)
        }
    }

    override fun clickHeader(x: Int, y: Int, width: Int, mouseX: Double, mouseY: Double): Boolean {
        val typeTab = tabAt(x, y, typeTabWidth(width), types.size, mouseX, mouseY)
        val categoryTab = tabAt(x, y + TAB_H + ROW_GAP, CATEGORY_TAB_W, categories.size, mouseX, mouseY)
        when {
            typeTab >= 0 -> selectedType = if (typeTab == 0) null else types[typeTab - 1]
            categoryTab >= 0 -> selectedCategory = if (categoryTab == 0) null else categories[categoryTab - 1]
            else -> return false
        }
        scroll = 0
        refresh()
        Minecraft.getInstance().soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f))
        return true
    }

    override fun drawRow(graphics: GuiGraphics, entry: MoveTemplate, x: Int, y: Int, rowWidth: Int, partialTick: Float) {
        val theme = Theme.get()
        val type = entry.elementalType.displayName
        val typeW = font.width(type)
        TypeIcons.draw(graphics, entry.elementalType, x + 2, y + 1)
        val categoryX = x + 2 + TypeIcons.SIZE + 2
        TypeIcons.drawCategory(graphics, entry.damageCategory, categoryX, y + 3, 1f, small = true)
        val nameX = categoryX + TypeIcons.CATEGORY_W / 2 + 4
        val typeX = x + rowWidth - 4 - typeW
        graphics.drawString(font, font.plainSubstrByWidth(entry.displayName.string, typeX - 6 - nameX), nameX, y + 3, theme.panelText, false)
        graphics.drawString(font, type, typeX, y + 3, PokemonIcons.subtext(theme), false)
    }

    private companion object {
        const val TAB_H = 16
        const val TAB_W = 16
        const val TAB_GAP = 1
        const val ROW_GAP = 2
        const val ALL_TAB_W = 26
        const val CATEGORY_TAB_W = TAB_W
        const val TAB_SELECTED = 0x90FFFFFF.toInt()

        /**
         * Wide enough for the "All" tab and one tab per type above the list and its scroll bar.
         */
        fun listWidth(): Int = maxOf(280, ALL_TAB_W + ElementalTypes.count() * (TAB_W + TAB_GAP) - SearchListScreen.SCROLL_W)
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
