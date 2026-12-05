@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.pokemon.Natures
import com.cobblemon.mod.common.api.pokemon.stats.Stat
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.pokemon.Nature
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import java.util.function.Consumer

/**
 * The nature table: one row per raised stat (+), one column per lowered stat (−), the neutral natures on the
 * diagonal. Clicking a nature picks its id (e.g. "adamant").
 */
class NaturePickerScreen(
    parent: Screen,
    private val current: String?,
    onPick: Consumer<String>,
    onRebuild: Runnable
) : TeamPickerScreen<String>(parent, onPick, onRebuild,
    Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_nature")) {

    private val stats: List<Stat> = listOf(Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED)
    private val statKeys = listOf("attack", "defence", "special_attack", "special_defence", "speed")
    private val statColors = intArrayOf(0xFFD03434.toInt(), 0xFFB38600.toInt(), 0xFF2F62D8.toInt(), 0xFF2E8B3A.toInt(), 0xFFB032B0.toInt())

    /**
     * grid[row][column]: the nature raising stats[row] and lowering stats[column].
     */
    private val grid: Array<Array<Nature?>> = Array(stats.size) { arrayOfNulls(stats.size) }

    private var panelW = 0
    private var panelH = 0
    private var labelW = 0
    private var cellW = 0
    private var tableX = 0
    private var tableY = 0

    init {
        for (nature in Natures.all()) {
            val raised = nature.increasedStat
            val lowered = nature.decreasedStat
            val row: Int
            val column: Int
            if (raised != null && lowered != null) {
                row = stats.indexOf(raised)
                column = stats.indexOf(lowered)
            } else {
                row = NEUTRAL.indexOf(nature.name.path)
                column = row
            }
            if (row >= 0 && column >= 0 && grid[row][column] == null) grid[row][column] = nature
        }
    }

    private fun statName(i: Int): Component = Component.translatable("cobblemon.stat.${statKeys[i]}.name")

    private fun rowLabel(i: Int): Component = Component.literal("+").append(statName(i))

    private fun columnLabel(i: Int): Component = Component.literal("−").append(statName(i))

    private fun natureName(nature: Nature): Component = Component.translatable(nature.displayName)

    override fun build() {
        labelW = stats.indices.maxOf { font.width(rowLabel(it)) } + 8
        cellW = maxOf(
            stats.indices.maxOf { font.width(columnLabel(it)) },
            grid.flatten().filterNotNull().maxOfOrNull { font.width(natureName(it)) } ?: 0
        ) + 10
        panelW = PAD * 2 + labelW + cellW * stats.size
        panelH = PAD + 12 + 6 + HEADER_H + CELL_H * stats.size + 8 + BUTTON_H + PAD
        fitToScreen(panelW, panelH)
        left = centeredLeft(panelW)
        top = centeredTop(panelH)
        tableX = left + PAD + labelW
        tableY = top + PAD + 12 + 6 + HEADER_H

        val buttonY = top + panelH - PAD - BUTTON_H
        val cancelX = left + panelW - PAD - 56
        addRenderableWidget(EditorSkin.SkinnedButton("button", cancelX, buttonY, 56, BUTTON_H,
            Component.translatable("gui.cancel")) { onClose() })
    }

    private fun cellAt(mx: Double, my: Double): Pair<Int, Int>? {
        if (mx < tableX || my < tableY) return null
        val column = ((mx - tableX) / cellW).toInt()
        val row = ((my - tableY) / CELL_H).toInt()
        if (row >= stats.size || column >= stats.size) return null
        return row to column
    }

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        val mx = toPanelX(mouseX.toDouble())
        val my = toPanelY(mouseY.toDouble())
        beginWindow(graphics, partialTick, left, top, panelW, panelH)

        drawListBackground(graphics, tableX, tableY, cellW * stats.size, CELL_H * stats.size)
        for (i in stats.indices) {
            val header = columnLabel(i)
            graphics.drawString(font, header, tableX + i * cellW + (cellW - font.width(header)) / 2, tableY - HEADER_H + 2,
                statColors[i], false)
            graphics.drawString(font, rowLabel(i), left + PAD, tableY + i * CELL_H + (CELL_H - 8) / 2, statColors[i], false)
        }

        val hovered = cellAt(mx, my)
        for (row in stats.indices) {
            for (column in stats.indices) {
                val nature = grid[row][column] ?: continue
                val x = tableX + column * cellW
                val y = tableY + row * CELL_H
                val selected = nature.name.path.equals(current?.substringAfter(':'), true)
                when {
                    selected -> graphics.fill(x, y, x + cellW, y + CELL_H, CELL_SELECTED)
                    hovered == row to column -> graphics.fill(x, y, x + cellW, y + CELL_H, ROW_HOVER)
                }
                val name = natureName(nature)
                graphics.drawString(font, name, x + (cellW - font.width(name)) / 2, y + (CELL_H - 8) / 2, theme.panelText, false)
            }
        }

        super.render(graphics, mx.toInt(), my.toInt(), partialTick)
        endWindow(graphics)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val mx = toPanelX(mouseX)
        val my = toPanelY(mouseY)
        val cell = cellAt(mx, my)
        val nature = cell?.let { grid[it.first][it.second] }
        if (nature != null) {
            pick(nature.name.path)
            return true
        }
        return super.mouseClicked(mx, my, button)
    }

    private companion object {
        const val HEADER_H = 12
        const val CELL_H = 16
        const val CELL_SELECTED = 0x90FFFFFF.toInt()

        /**
         * Where the neutral natures go when Cobblemon gives them no stats: on the diagonal, in stat order.
         */
        val NEUTRAL = listOf("hardy", "docile", "bashful", "quirky", "serious")
    }
}
