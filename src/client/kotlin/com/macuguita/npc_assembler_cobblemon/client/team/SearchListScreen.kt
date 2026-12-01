@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import java.util.Locale
import java.util.function.Consumer

abstract class SearchListScreen<E>(
    parent: Screen,
    onPick: Consumer<String>,
    onRebuild: Runnable,
    title: Component,
    private val rowH: Int,
    private val listW: Int,
    private val maxRows: Int
) : TeamPickerScreen<String>(parent, onPick, onRebuild, title) {

    protected abstract fun entries(): List<E>

    protected abstract fun searchText(entry: E): String

    protected abstract fun value(entry: E): String

    protected abstract fun drawRow(graphics: GuiGraphics, entry: E, x: Int, y: Int, rowWidth: Int, partialTick: Float)

    private var all: List<E> = emptyList()
    private var shown: List<E> = emptyList()
    private var search: EditBox? = null
    private var panelW = 0
    private var panelH = 0
    private var listX = 0
    private var listY = 0
    private var rows = 0

    override fun build() {
        if (all.isEmpty()) all = entries()
        panelW = PAD * 2 + listW + SCROLL_W
        val fixed = PAD + 12 + FIELD_H + 6 + 6 + BUTTON_H + PAD
        rows = Mth.clamp((height - 20 - fixed) / rowH, 4, maxRows)
        panelH = fixed + rows * rowH
        fitToScreen(panelW, panelH)
        left = centeredLeft(panelW)
        top = centeredTop(panelH)
        val searchY = top + PAD + 12
        listX = left + PAD
        listY = searchY + FIELD_H + 6

        val query = search?.value ?: ""
        val hint = Component.translatable("npc_assembler_cobblemon.editor.picker.search")
        val field = EditorSkin.Field(font, left + PAD, searchY, panelW - PAD * 2, FIELD_H, hint)
        field.setMaxLength(80)
        field.value = query
        field.setHint(hint.copy().withStyle(ChatFormatting.GRAY))
        field.setResponder { refresh() }
        search = field
        addRenderableWidget(field)
        setInitialFocus(field)
        addRenderableWidget(EditorSkin.SkinnedButton("button", left + panelW - PAD - 56, listY + rows * rowH + 6, 56, BUTTON_H,
            Component.translatable("gui.cancel")) { onClose() })
        refresh()
    }

    private fun refresh() {
        val words = (search?.value ?: "").lowercase(Locale.ROOT).trim().split(Regex("\\s+"))
        shown = all.filter { entry ->
            val text = searchText(entry)
            words.all { it.isEmpty() || text.contains(it) }
        }
        clampScroll(shown.size, rows)
    }

    private fun rowAt(mx: Double, my: Double): Int {
        if (mx < listX || mx >= listX + listW || my < listY || my >= listY + rows * rowH) return -1
        val index = ((my - listY) / rowH).toInt() + scroll
        return if (index < shown.size) index else -1
    }

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        val mx = toPanelX(mouseX.toDouble())
        val my = toPanelY(mouseY.toDouble())
        beginWindow(graphics, partialTick, left, top, panelW, panelH)
        val count = Component.literal(shown.size.toString())
        graphics.drawString(font, count, left + panelW - PAD - font.width(count), top + PAD, theme.panelText, false)

        drawListBackground(graphics, listX, listY, listW, rows * rowH)
        val hovered = rowAt(mx, my)
        for (row in 0 until rows) {
            val index = row + scroll
            if (index >= shown.size) break
            val rowY = listY + row * rowH
            if (index == hovered) drawHoveredRow(graphics, listX, rowY, listW, rowH)
            drawRow(graphics, shown[index], listX, rowY, listW, partialTick)
        }
        if (shown.isEmpty()) {
            graphics.drawString(font, Component.translatable("npc_assembler_cobblemon.editor.picker.nothing"), listX + 4, listY + 4, theme.panelText, false)
        }
        drawScrollbar(graphics, listX + listW + 2, listY, rows * rowH, shown.size, rows)
        super.render(graphics, mx.toInt(), my.toInt(), partialTick)
        endWindow(graphics)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val mx = toPanelX(mouseX)
        val my = toPanelY(mouseY)
        val index = rowAt(mx, my)
        if (index >= 0) {
            pick(value(shown[index]))
            return true
        }
        if (clickScrollbar(mx, my, listX + listW + 2, listY, rows * rowH, shown.size, rows)) return true
        return super.mouseClicked(mx, my, button)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean =
        scrollBy(scrollY, shown.size, rows)

    companion object {
        const val SCROLL_W = 6
    }
}