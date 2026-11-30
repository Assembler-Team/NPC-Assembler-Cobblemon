package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.client.gui.ProfileTransformType
import com.cobblemon.mod.common.client.gui.drawProfilePokemon
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState
import com.cobblemon.mod.common.pokemon.RenderablePokemon
import com.cobblemon.mod.common.util.asIdentifierDefaultingNamespace
import com.cobblemon.mod.common.util.math.fromEulerXYZDegrees
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.client.gui.narration.NarratedElementType
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.client.impl.Theme
import org.joml.Quaternionf
import org.joml.Vector3f
import java.util.Locale

class TeamRowWidget(
    x: Int, y: Int, width: Int, height: Int,
    private val entry: com.cobblemon.mod.common.api.pokemon.PokemonProperties,
    private val actions: Actions
) : AbstractWidget(x, y, width, height, Component.empty()) {

    interface Actions {
        fun onPickSpecies()
        fun onEditNickname()
        fun onEdit()
        fun onRemove()
    }

    private val iconW = 26
    private val editW = 34
    private val removeW = 20

    override fun renderWidget(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        val font = Minecraft.getInstance().font
        val hovered = isMouseOver(mouseX.toDouble(), mouseY.toDouble())
        if (hovered) graphics.fill(x, y, x + width, y + height, 0x30FFFFFF)
        graphics.fill(x, y, x + width, y + 1, theme.panelText and 0xFFFFFF or 0x40000000)

        drawIcon(graphics, x + 1, y + 1, partialTick)

        val name = entry.nickname?.string?.ifEmpty { null } ?: speciesName()
        graphics.drawString(font, name, x + iconW + 2, y + (height - 8) / 2, theme.panelText, false)

        val editX = x + width - editW - removeW
        val removeX = x + width - removeW
        if (hovered && mouseX >= editX && mouseX < editX + editW) graphics.fill(editX, y, editX + editW, y + height, 0x40FFFFFF)
        if (hovered && mouseX >= removeX) graphics.fill(removeX, y, x + width, y + height, 0x60FF4040)
        graphics.drawString(font, Component.translatable("npc_assembler_cobblemon.editor.start_battle.edit").string,
            editX + 3, y + (height - 8) / 2, theme.panelText, false)
        graphics.drawString(font, "x", removeX + 7, y + (height - 8) / 2, 0xFFFF8080.toInt(), false)
    }

    private fun drawIcon(graphics: GuiGraphics, px: Int, py: Int, partialTick: Float) {
        val id = entry.species?.asIdentifierDefaultingNamespace()
        if (id == null) {
            graphics.drawString(Minecraft.getInstance().font, "?", px + 8, py + 8, 0xFF808080.toInt(), false)
            return
        }
        graphics.pose().pushPose()
        graphics.pose().translate(px + 12.0, py + 24.0, 50.0)
        try {
            val renderable = entry.asRenderablePokemon()
            drawProfilePokemon(
                renderablePokemon = renderable,
                matrixStack = graphics.pose(),
                rotation = Quaternionf().fromEulerXYZDegrees(Vector3f(13f, 35f, 0f)),
                state = FloatingState(),
                partialTicks = partialTick,
                scale = 1.4f,
                profileTransformType = ProfileTransformType.SUMMARY
            )
        } catch (e: RuntimeException) {
        }
        graphics.pose().popPose()
    }

    private fun speciesName(): String {
        val id = entry.species?.asIdentifierDefaultingNamespace() ?: return "?"
        val species = PokemonSpecies.getByIdentifier(id) ?: return id.path
        return species.name.split('_').joinToString(" ") { it.replaceFirstChar { c -> c.uppercase(Locale.ROOT) } }
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isMouseOver(mouseX, mouseY)) return false
        val editX = x + width - editW - removeW
        val removeX = x + width - removeW
        when {
            mouseX < x + iconW -> actions.onPickSpecies()
            mouseX >= removeX -> actions.onRemove()
            mouseX >= editX -> actions.onEdit()
            else -> actions.onEditNickname()
        }
        return true
    }

    override fun onClick(mouseX: Double, mouseY: Double) {}

    override fun updateWidgetNarration(output: NarrationElementOutput) {
        output.add(NarratedElementType.TITLE, Component.literal("pokemon"))
    }
}