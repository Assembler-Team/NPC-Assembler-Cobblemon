package com.macuguita.npc_assembler_cobblemon.client.team

import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import java.util.function.Consumer

abstract class TeamPickerScreen<T>(
    private val parentScreen: Screen,
    private val onPick: Consumer<T>,
    private val onRebuild: Runnable,
    title: Component
) : Screen(title) {

    protected fun pick(value: T) {
        onPick.accept(value)
        minecraft?.setScreen(parentScreen)
        onRebuild.run()
    }

    override fun onClose() {
        minecraft?.setScreen(parentScreen)
    }

    override fun isPauseScreen(): Boolean = false

    protected var scroll: Int = 0

    protected fun clampScroll(shown: Int, rows: Int): Int {
        scroll = Mth.clamp(scroll, 0, maxScroll(shown, rows))
        return scroll
    }

    protected fun maxScroll(shown: Int, rows: Int): Int = maxOf(0, shown - rows)

    protected fun drawScrollbar(graphics: GuiGraphics, trackX: Int, listY: Int, trackH: Int, shown: Int, rows: Int) {
        val max = maxScroll(shown, rows)
        if (max > 0) {
            graphics.fill(trackX, listY, trackX + 4, listY + trackH, 0x40000000)
            val barH = maxOf(10, trackH * rows / (rows + max))
            val barY = listY + (trackH - barH) * scroll / max
            graphics.fill(trackX, barY, trackX + 4, barY + barH, 0xE0FFFFFF.toInt())
        }
    }

    protected fun scrollBy(amount: Double, shown: Int, rows: Int): Boolean {
        scroll = Mth.clamp(scroll - Math.signum(amount).toInt() * 3, 0, maxScroll(shown, rows))
        return true
    }
}