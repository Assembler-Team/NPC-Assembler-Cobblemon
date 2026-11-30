package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.client.gui.ProfileTransformType
import com.cobblemon.mod.common.client.gui.drawProfilePokemon
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState
import com.cobblemon.mod.common.pokemon.Species
import com.cobblemon.mod.common.util.math.fromEulerXYZDegrees
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import org.joml.Quaternionf
import org.joml.Vector3f
import java.util.Locale
import java.util.function.Consumer

class SpeciesPickerScreen(
    parent: Screen,
    onPick: Consumer<String>,
    onRebuild: Runnable
) : TeamPickerScreen<String>(parent, onPick, onRebuild, Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_species")) {

    private val all: List<Species> = PokemonSpecies.species.sortedBy { it.nationalPokedexNumber }
    private var shown: List<Species> = all
    private var search: EditBox? = null
    private var listX = 0
    private var listY = 0
    private var rows = 0
    private val rowH = 26
    private val listW = 300
    private val pad = 8
    private var panelW = 0
    private var panelH = 0
    private var left = 0
    private var top = 0

    override fun init() {
        panelW = pad * 2 + listW + 6
        val fixed = pad + 12 + 16 + 6 + 6 + 18 + pad
        rows = Mth.clamp((height - 20 - fixed) / rowH, 4, 14)
        panelH = fixed + rows * rowH
        left = (width - panelW) / 2
        top = (height - panelH) / 2
        val searchY = top + pad + 12
        listX = left + pad
        listY = searchY + 16 + 6
        val query = search?.value ?: ""
        val field = EditorSkin.Field(font, left + pad, searchY, panelW - pad * 2, 16,
            Component.translatable("npc_assembler_cobblemon.editor.picker.search"))
        field.setMaxLength(80)
        field.setValue(query)
        field.setHint(Component.translatable("npc_assembler_cobblemon.editor.picker.search").withStyle(ChatFormatting.GRAY))
        field.setResponder { refresh() }
        search = field
        addRenderableWidget(field)
        setInitialFocus(field)
        addRenderableWidget(EditorSkin.SkinnedButton("button", left + panelW - pad - 56, listY + rows * rowH + 6, 56, 18,
            Component.translatable("gui.cancel"), { onClose() }))
        refresh()
    }

    private fun refresh() {
        val words = (search?.value ?: "").lowercase(Locale.ROOT).trim().split(Regex("\\s+"))
        shown = all.filter { species ->
            val text = species.resourceIdentifier.toString() + " " + species.name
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
        graphics.pose().pushPose()
        graphics.pose().translate(0.0, 0.0, 300.0)
        graphics.fill(0, 0, width, height, theme.popupShade)
        net.to0pa.npc_assembler.client.impl.GuiUtil.slicedShadowed(graphics, EditorSkin.PANEL, left, top, panelW, panelH)
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), left + pad, top + pad, theme.panelText, false)
        val count = Component.literal(shown.size.toString())
        graphics.drawString(font, count, left + panelW - pad - font.width(count), top + pad, theme.panelText, false)
        graphics.fill(listX, listY, listX + listW, listY + rows * rowH, 0x30000000)
        val hovered = rowAt(mouseX.toDouble(), mouseY.toDouble())
        for (row in 0 until rows) {
            val index = row + scroll
            if (index >= shown.size) break
            val ry = listY + row * rowH
            if (index == hovered) graphics.fill(listX, ry, listX + listW, ry + rowH, 0x50FFFFFF)
            val species = shown[index]
            drawIcon(graphics, species, listX + 2, ry + 1, partialTick)
            graphics.drawString(font, pretty(species.name), listX + 28, ry + 9, theme.panelText, false)
        }
        if (shown.isEmpty()) {
            graphics.drawString(font, Component.translatable("npc_assembler_cobblemon.editor.picker.nothing"), listX + 4, listY + 4, theme.panelText, false)
        }
        drawScrollbar(graphics, listX + listW + 2, listY, rows * rowH, shown.size, rows)
        super.render(graphics, mouseX, mouseY, partialTick)
        graphics.pose().popPose()
    }

    private fun drawIcon(graphics: GuiGraphics, species: Species, x: Int, y: Int, partialTick: Float) {
        graphics.pose().pushPose()
        graphics.pose().translate(x + 11.0, y + 22.0, 50.0)
        try {
            drawProfilePokemon(
                species = species.resourceIdentifier,
                matrixStack = graphics.pose(),
                rotation = Quaternionf().fromEulerXYZDegrees(Vector3f(13f, 35f, 0f)),
                state = FloatingState(),
                partialTicks = partialTick,
                scale = 1.6f,
                profileTransformType = ProfileTransformType.SUMMARY
            )
        } catch (e: RuntimeException) {
        }
        graphics.pose().popPose()
    }

    override fun mouseClicked(mx: Double, my: Double, button: Int): Boolean {
        val index = rowAt(mx, my)
        if (index >= 0) {
            pick(shown[index].resourceIdentifier.toString())
            return true
        }
        val trackX = listX + listW + 2
        if (maxScroll(shown.size, rows) > 0 && mx >= trackX && mx < trackX + 4 && my >= listY && my < listY + rows * rowH) {
            scroll = Math.round((my - listY) / (rows * rowH) * maxScroll(shown.size, rows)).toInt()
            return true
        }
        return super.mouseClicked(mx, my, button)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean =
        scrollBy(scrollY, shown.size, rows)

    private fun pretty(name: String): String =
        name.split('_').joinToString(" ") { it.replaceFirstChar { c -> c.uppercase(Locale.ROOT) } }
}