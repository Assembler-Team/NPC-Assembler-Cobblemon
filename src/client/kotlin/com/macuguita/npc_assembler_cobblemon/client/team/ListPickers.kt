package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.moves.Moves
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemStack
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import java.util.Locale
import java.util.function.Consumer

class MovePickerScreen(parent: Screen, onPick: Consumer<String>, onRebuild: Runnable) :
    TeamPickerScreen<String>(parent, onPick, onRebuild, Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_move")) {

    private val all: List<Pair<String, Component>> = Moves.all()
        .map { it.name to it.displayName }
        .sortedBy { it.first }
    private var shown = all
    private var search: EditBox? = null
    private var listX = 0; private var listY = 0; private var rows = 0
    private val rowH = 14; private val listW = 280; private val pad = 8
    private var left = 0; private var top = 0; private var panelW = 0; private var panelH = 0

    override fun init() {
        panelW = pad * 2 + listW + 6
        val fixed = pad + 12 + 16 + 6 + 6 + 18 + pad
        rows = Mth.clamp((height - 20 - fixed) / rowH, 4, 18)
        panelH = fixed + rows * rowH
        left = (width - panelW) / 2; top = (height - panelH) / 2
        val searchY = top + pad + 12; listX = left + pad; listY = searchY + 16 + 6
        val field = EditorSkin.Field(font, left + pad, searchY, panelW - pad * 2, 16, Component.translatable("npc_assembler_cobblemon.editor.picker.search"))
        field.setMaxLength(80)
        field.setValue(search?.value ?: "")
        field.setHint(Component.translatable("npc_assembler_cobblemon.editor.picker.search").withStyle(ChatFormatting.GRAY))
        field.setResponder { refresh() }
        search = field
        addRenderableWidget(field)
        setInitialFocus(field)
        addRenderableWidget(EditorSkin.SkinnedButton("button", left + panelW - pad - 56, listY + rows * rowH + 6, 56, 18, Component.translatable("gui.cancel"), { onClose() }))
        refresh()
    }

    private fun refresh() {
        val words = (search?.value ?: "").lowercase(Locale.ROOT).trim().split(Regex("\\s+"))
        shown = all.filter { (id, name) ->
            val text = "$id ${name.string}".lowercase(Locale.ROOT)
            words.all { it.isEmpty() || text.contains(it) }
        }
        clampScroll(shown.size, rows)
    }

    private fun rowAt(mx: Double, my: Double): Int {
        if (mx < listX || mx >= listX + listW || my < listY || my >= listY + rows * rowH) return -1
        val index = ((my - listY) / rowH).toInt() + scroll
        return if (index < shown.size) index else -1
    }

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        graphics.pose().pushPose(); graphics.pose().translate(0.0, 0.0, 300.0)
        graphics.fill(0, 0, width, height, theme.popupShade)
        net.to0pa.npc_assembler.client.impl.GuiUtil.slicedShadowed(graphics, EditorSkin.PANEL, left, top, panelW, panelH)
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), left + pad, top + pad, theme.panelText, false)
        graphics.fill(listX, listY, listX + listW, listY + rows * rowH, 0x30000000)
        val hovered = rowAt(mouseX.toDouble(), mouseY.toDouble())
        for (row in 0 until rows) {
            val index = row + scroll
            if (index >= shown.size) break
            val ry = listY + row * rowH
            if (index == hovered) graphics.fill(listX, ry, listX + listW, ry + rowH, 0x50FFFFFF)
            val (id, name) = shown[index]
            graphics.drawString(font, font.plainSubstrByWidth("$name  ($id)", listW - 8), listX + 4, ry + 3, theme.panelText, false)
        }
        drawScrollbar(graphics, listX + listW + 2, listY, rows * rowH, shown.size, rows)
        super.render(graphics, mouseX, mouseY, partialTick)
        graphics.pose().popPose()
    }

    override fun mouseClicked(mx: Double, my: Double, button: Int): Boolean {
        val index = rowAt(mx, my)
        if (index >= 0) { pick(shown[index].first); return true }
        return super.mouseClicked(mx, my, button)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean =
        scrollBy(scrollY, shown.size, rows)
}

class TeamItemPickerScreen(parent: Screen, onPick: Consumer<String>, onRebuild: Runnable) :
    TeamPickerScreen<String>(parent, onPick, onRebuild, Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_item")) {

    private val all: List<Pair<String, net.minecraft.world.item.Item>> = BuiltInRegistries.ITEM
        .sortedBy { it.toString() }
        .map { BuiltInRegistries.ITEM.getKey(it).toString() to it }
    private var shown = all
    private var search: EditBox? = null
    private var listX = 0; private var listY = 0; private var rows = 0
    private val rowH = 18; private val listW = 280; private val pad = 8
    private var left = 0; private var top = 0; private var panelW = 0; private var panelH = 0

    override fun init() {
        panelW = pad * 2 + listW + 6
        val fixed = pad + 12 + 16 + 6 + 6 + 18 + pad
        rows = Mth.clamp((height - 20 - fixed) / rowH, 4, 16)
        panelH = fixed + rows * rowH
        left = (width - panelW) / 2; top = (height - panelH) / 2
        val searchY = top + pad + 12; listX = left + pad; listY = searchY + 16 + 6
        val field = EditorSkin.Field(font, left + pad, searchY, panelW - pad * 2, 16, Component.translatable("npc_assembler_cobblemon.editor.picker.search"))
        field.setMaxLength(80)
        field.setValue(search?.value ?: "")
        field.setHint(Component.translatable("npc_assembler_cobblemon.editor.picker.search").withStyle(ChatFormatting.GRAY))
        field.setResponder { refresh() }
        search = field
        addRenderableWidget(field)
        setInitialFocus(field)
        addRenderableWidget(EditorSkin.SkinnedButton("button", left + panelW - pad - 56, listY + rows * rowH + 6, 56, 18, Component.translatable("gui.cancel"), { onClose() }))
        refresh()
    }

    private fun refresh() {
        val words = (search?.value ?: "").lowercase(Locale.ROOT).trim().split(Regex("\\s+"))
        shown = all.filter { (id, item) ->
            val text = "$id ${id.substringAfter(':').replace('_',' ')}".lowercase(Locale.ROOT)
            words.all { it.isEmpty() || text.contains(it) }
        }
        clampScroll(shown.size, rows)
    }

    private fun rowAt(mx: Double, my: Double): Int {
        if (mx < listX || mx >= listX + listW || my < listY || my >= listY + rows * rowH) return -1
        val index = ((my - listY) / rowH).toInt() + scroll
        return if (index < shown.size) index else -1
    }

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        graphics.pose().pushPose(); graphics.pose().translate(0.0, 0.0, 300.0)
        graphics.fill(0, 0, width, height, theme.popupShade)
        net.to0pa.npc_assembler.client.impl.GuiUtil.slicedShadowed(graphics, EditorSkin.PANEL, left, top, panelW, panelH)
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), left + pad, top + pad, theme.panelText, false)
        graphics.fill(listX, listY, listX + listW, listY + rows * rowH, 0x30000000)
        val hovered = rowAt(mouseX.toDouble(), mouseY.toDouble())
        for (row in 0 until rows) {
            val index = row + scroll
            if (index >= shown.size) break
            val ry = listY + row * rowH
            if (index == hovered) graphics.fill(listX, ry, listX + listW, ry + rowH, 0x50FFFFFF)
            val (id, item) = shown[index]
            graphics.renderItem(ItemStack(item), listX + 3, ry + 1)
            graphics.drawString(font, font.plainSubstrByWidth("${id.substringAfter(':').replace('_',' ')}  ($id)", listW - 24), listX + 22, ry + 5, theme.panelText, false)
        }
        drawScrollbar(graphics, listX + listW + 2, listY, rows * rowH, shown.size, rows)
        super.render(graphics, mouseX, mouseY, partialTick)
        graphics.pose().popPose()
    }

    override fun mouseClicked(mx: Double, my: Double, button: Int): Boolean {
        val index = rowAt(mx, my)
        if (index >= 0) { pick(shown[index].first); return true }
        return super.mouseClicked(mx, my, button)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean =
        scrollBy(scrollY, shown.size, rows)
}

class NicknamePickerScreen(parent: Screen, private val initialText: String, onPick: Consumer<String>, onRebuild: Runnable) :
    TeamPickerScreen<String>(parent, onPick, onRebuild, Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_nickname")) {

    private var field: EditBox? = null

    override fun init() {
        val panelW = 260; val panelH = 70
        val left = (width - panelW) / 2; val top = (height - panelH) / 2
        val f = EditorSkin.Field(font, left + 8, top + 24, panelW - 16, 16, title)
        f.setMaxLength(32)
        f.setValue(field?.value ?: initialText)
        field = f
        addRenderableWidget(f)
        setInitialFocus(f)
        addRenderableWidget(EditorSkin.SkinnedButton("button", left + panelW - 64, top + 46, 56, 18, Component.translatable("gui.done"), { pick(f.value) }))
        addRenderableWidget(EditorSkin.SkinnedButton("button", left + 8, top + 46, 56, 18, Component.translatable("gui.cancel"), { onClose() }))
    }

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        graphics.pose().pushPose(); graphics.pose().translate(0.0, 0.0, 300.0)
        graphics.fill(0, 0, width, height, theme.popupShade)
        net.to0pa.npc_assembler.client.impl.GuiUtil.slicedShadowed(graphics, EditorSkin.PANEL, (width - 260) / 2, (height - 70) / 2, 260, 70)
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), (width - 260) / 2 + 8, (height - 70) / 2 + 8, theme.panelText, false)
        super.render(graphics, mouseX, mouseY, partialTick)
        graphics.pose().popPose()
    }
}