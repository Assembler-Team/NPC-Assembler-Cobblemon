@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.moves.categories.DamageCategories
import com.cobblemon.mod.common.api.moves.categories.DamageCategory
import com.cobblemon.mod.common.api.types.ElementalType
import com.cobblemon.mod.common.api.types.ElementalTypes
import com.cobblemon.mod.common.api.types.tera.TeraTypes
import com.cobblemon.mod.common.api.types.tera.elemental.ElementalTypeTeraType
import com.cobblemon.mod.common.util.cobblemonResource
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractButton
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.to0pa.npc_assembler.client.impl.GuiUtil
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin

/**
 * Type icons, cut from Cobblemon's own type sheets (textures/gui/types.png and types_small.png, one icon per type,
 * placed by [ElementalType.textureXMultiplier]).
 */
object TypeIcons {
    const val SIZE = 12

    private val SHEET = cobblemonResource("textures/gui/types.png")
    private val SMALL_SHEET = cobblemonResource("textures/gui/types_small.png")
    private const val SHEET_ICON = 36
    private const val SMALL_SHEET_ICON = 18
    private const val SHEET_COUNT = 18

    fun types(): List<ElementalType> = ElementalTypes.all()

    fun hasIcon(type: ElementalType): Boolean = type.textureXMultiplier in 0 until SHEET_COUNT

    /**
     * Draws the icon of [type], [size] pixels wide and high, top left at (x, y). Types without an icon (added by
     * data packs past the sheet) draw nothing.
     */
    fun draw(graphics: GuiGraphics, type: ElementalType, x: Int, y: Int, size: Int = SIZE, alpha: Float = 1f) {
        if (!hasIcon(type)) return
        val small = size <= SMALL_SHEET_ICON / 2
        val sheet = if (small) SMALL_SHEET else SHEET
        val icon = if (small) SMALL_SHEET_ICON else SHEET_ICON
        RenderSystem.enableBlend()
        RenderSystem.defaultBlendFunc()
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha)
        graphics.blit(sheet, x, y, size, size, (type.textureXMultiplier * icon).toFloat(), 0f, icon, icon, icon * SHEET_COUNT, icon)
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f)
        RenderSystem.disableBlend()
    }

    /**
     * Width and height of a damage category icon at full size: one 24x16 cell of Cobblemon's
     * textures/gui/categories.png (cells stacked downwards, placed by [DamageCategory.textureXMultiplier]).
     */
    const val CATEGORY_W = 24
    const val CATEGORY_H = 16
    private const val CATEGORY_SHEET_H = 48

    /**
     * The move filter's category tabs, in the order To0pa asked for: Status, Special, Physical.
     */
    fun categories(): List<DamageCategory> =
        listOf(DamageCategories.STATUS, DamageCategories.SPECIAL, DamageCategories.PHYSICAL)

    /**
     * Draws the icon of [category] at (x, y): 24x16, or 12x8 when [small].
     */
    fun drawCategory(graphics: GuiGraphics, category: DamageCategory, x: Int, y: Int, alpha: Float = 1f, small: Boolean = false) {
        val index = category.textureXMultiplier
        if (index < 0 || (index + 1) * CATEGORY_H > CATEGORY_SHEET_H) return
        val w = if (small) CATEGORY_W / 2 else CATEGORY_W
        val h = if (small) CATEGORY_H / 2 else CATEGORY_H
        RenderSystem.enableBlend()
        RenderSystem.defaultBlendFunc()
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha)
        graphics.blit(category.resourceLocation, x, y, w, h, 0f, (index * CATEGORY_H).toFloat(), CATEGORY_W, CATEGORY_H,
            CATEGORY_W, CATEGORY_SHEET_H)
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f)
        RenderSystem.disableBlend()
    }

    /**
     * The elemental type of a tera type id (e.g. "fire"), or null for none and for Stellar, which has no type icon.
     */
    fun teraElementalType(id: String?): ElementalType? {
        if (id.isNullOrEmpty()) return null
        return (TeraTypes.firstOrNull { it.id.path == id } as? ElementalTypeTeraType)?.type
    }
}

/**
 * A button.png button showing a type icon before its text (just the text when [type] is null).
 */
open class TypeIconButton(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    message: Component,
    var type: ElementalType?,
    private val onClick: () -> Unit = {}
) : AbstractButton(x, y, width, height, message) {

    override fun onPress() = onClick()

    override fun renderWidget(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val w = getWidth()
        val h = getHeight()
        val tex = if (!active) DISABLED else if (isHoveredOrFocused()) HIGHLIGHTED else NORMAL
        GuiUtil.slicedShadowed(graphics, tex, x, y, w, h)
        val font = Minecraft.getInstance().font
        val color = if (active) 0xFFFFFFFF.toInt() else 0xFFA0A0A0.toInt()
        val textY = y + (h - 8) / 2
        val iconY = y + (h - TypeIcons.SIZE) / 2
        val icon = type?.takeIf { TypeIcons.hasIcon(it) }
        val iconW = if (icon != null) TypeIcons.SIZE + 3 else 0
        val textW = font.width(message)
        if (iconW + textW <= w - 6) {
            // icon and text fit: centre them together
            val startX = x + (w - iconW - textW) / 2
            if (icon != null) TypeIcons.draw(graphics, icon, startX, iconY)
            graphics.drawString(font, message, startX + iconW, textY, color, true)
        } else {
            if (icon != null) TypeIcons.draw(graphics, icon, x + 3, iconY)
            val textX = x + 3 + iconW
            EditorSkin.drawScrolling(graphics, textX, y, x + w - 3 - textX, h, textW) { offset ->
                graphics.drawString(font, message, textX - offset, textY, color, true)
            }
        }
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) {
        defaultButtonNarrationText(output)
    }

    private companion object {
        val NORMAL = ui("button")
        val HIGHLIGHTED = ui("button_highlighted")
        val DISABLED = ui("button_disabled")

        fun ui(name: String): ResourceLocation =
            ResourceLocation.fromNamespaceAndPath("npc_assembler", "textures/gui/editor/ui/$name.png")
    }
}

/**
 * Like NPC Assembler's EditorSkin.Choice (cycles through [values] on click, backwards with shift), with the type icon
 * of the current value before its name.
 */
class TypeChoice<T>(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    private val values: List<T>,
    initial: T,
    private val name: (T) -> Component,
    private val typeOf: (T) -> ElementalType?,
    private val onChange: (T) -> Unit
) : TypeIconButton(x, y, width, height, Component.empty(), null) {

    private var index = maxOf(0, values.indexOf(initial))

    init {
        update()
    }

    override fun onPress() {
        val step = if (Screen.hasShiftDown()) values.size - 1 else 1
        index = (index + step) % values.size
        update()
        onChange(values[index])
    }

    private fun update() {
        val value = values[index]
        message = name(value)
        type = typeOf(value)
    }
}
