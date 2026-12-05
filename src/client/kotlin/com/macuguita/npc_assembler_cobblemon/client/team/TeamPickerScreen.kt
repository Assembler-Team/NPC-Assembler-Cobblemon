@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import net.to0pa.npc_assembler.client.impl.GuiUtil
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import java.util.function.Consumer
import kotlin.math.roundToInt

abstract class TeamPickerScreen<T>(
    private val parentScreen: Screen,
    private val onPick: Consumer<T>,
    private val onRebuild: Runnable,
    title: Component
) : Screen(title) { // TODO restore ", EditorSkinScreen" once the NPC Assembler build that has it is published

    protected val layer: Float
        get() = if (parentScreen is TeamPickerScreen<*>) parentScreen.layer + 200f else 300f

    protected var left = 0
    protected var top = 0
    protected var uiScale = 1f
        private set

    protected fun fitToScreen(panelW: Int, panelH: Int) {
        uiScale = minOf(1f, (width - 16f) / panelW, (height - 16f) / panelH)
    }

    protected fun centeredLeft(panelW: Int): Int = ((width - panelW * uiScale) / 2).toInt()

    protected fun centeredTop(panelH: Int): Int = maxOf(4, ((height - panelH * uiScale) / 2).toInt())

    protected fun toPanelX(mouseX: Double): Double = left + (mouseX - left) / uiScale

    protected fun toPanelY(mouseY: Double): Double = top + (mouseY - top) / uiScale

    final override fun init() {
        minecraft?.let { parentScreen.init(it, width, height) }
        build()
    }

    protected abstract fun build()

    protected fun pick(value: T) {
        onPick.accept(value)
        minecraft?.setScreen(parentScreen)
        onRebuild.run()
    }

    override fun onClose() {
        minecraft?.setScreen(parentScreen)
    }

    override fun isPauseScreen(): Boolean = false

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean =
        super.mouseDragged(toPanelX(mouseX), toPanelY(mouseY), button, dragX / uiScale, dragY / uiScale)

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
    }

    protected fun beginWindow(graphics: GuiGraphics, partialTick: Float, left: Int, top: Int, panelW: Int, panelH: Int) {
        this.left = left
        this.top = top
        parentScreen.render(graphics, -1000, -1000, partialTick)
        graphics.flush()
        val theme = Theme.get()
        graphics.pose().pushPose()
        graphics.pose().translate(0f, 0f, layer)
        graphics.fill(0, 0, width, height, theme.popupShade)
        graphics.flush()
        GuiUtil.setShadowFloorHere(graphics, 0.5f)
        graphics.pose().translate(0f, 0f, 1f)
        graphics.pose().translate(left.toFloat(), top.toFloat(), 0f)
        graphics.pose().scale(uiScale, uiScale, 1f)
        graphics.pose().translate(-left.toFloat(), -top.toFloat(), 0f)
        GuiUtil.slicedShadowed(graphics, EditorSkin.PANEL, left, top, panelW, panelH)
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), left + PAD, top + PAD, theme.panelText, false)
    }

    protected fun endWindow(graphics: GuiGraphics) {
        graphics.flush()
        graphics.pose().popPose()
    }

    protected var scroll: Int = 0

    protected fun clampScroll(shown: Int, rows: Int): Int {
        scroll = Mth.clamp(scroll, 0, maxScroll(shown, rows))
        return scroll
    }

    protected fun maxScroll(shown: Int, rows: Int): Int = maxOf(0, shown - rows)

    protected fun drawListBackground(graphics: GuiGraphics, listX: Int, listY: Int, listW: Int, listH: Int) {
        graphics.fill(listX, listY, listX + listW, listY + listH, LIST_BACKGROUND)
    }

    protected fun drawHoveredRow(graphics: GuiGraphics, listX: Int, rowY: Int, listW: Int, rowH: Int) {
        graphics.fill(listX, rowY, listX + listW, rowY + rowH, ROW_HOVER)
    }

    protected fun drawScrollbar(graphics: GuiGraphics, trackX: Int, listY: Int, trackH: Int, shown: Int, rows: Int) {
        val max = maxScroll(shown, rows)
        if (max > 0) {
            graphics.fill(trackX, listY, trackX + 4, listY + trackH, 0x40000000)
            val barH = maxOf(10, trackH * rows / (rows + max))
            val barY = listY + (trackH - barH) * scroll / max
            graphics.fill(trackX, barY, trackX + 4, barY + barH, (Theme.get().panelText and 0xFFFFFF) or 0xE0000000.toInt())
        }
    }

    protected fun clickScrollbar(mx: Double, my: Double, trackX: Int, listY: Int, trackH: Int, shown: Int, rows: Int): Boolean {
        val max = maxScroll(shown, rows)
        if (max > 0 && mx >= trackX && mx < trackX + 4 && my >= listY && my < listY + trackH) {
            scroll = ((my - listY) / trackH * max).roundToInt()
            return true
        }
        return false
    }

    protected fun scrollBy(amount: Double, shown: Int, rows: Int): Boolean {
        scroll = Mth.clamp(scroll - Math.signum(amount).toInt() * 3, 0, maxScroll(shown, rows))
        return true
    }

    companion object {
        const val PAD = 8
        const val FIELD_H = 16
        const val BUTTON_H = 18
        const val LIST_BACKGROUND = 0x30000000
        const val ROW_HOVER = 0x50FFFFFF
    }
}