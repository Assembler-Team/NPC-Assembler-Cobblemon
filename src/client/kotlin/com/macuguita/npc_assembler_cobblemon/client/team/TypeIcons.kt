@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.moves.categories.DamageCategories
import com.cobblemon.mod.common.api.moves.categories.DamageCategory
import com.cobblemon.mod.common.api.types.ElementalType
import com.cobblemon.mod.common.api.types.ElementalTypes
import com.cobblemon.mod.common.api.types.tera.TeraTypes
import com.cobblemon.mod.common.api.types.tera.elemental.ElementalTypeTeraType
import com.cobblemon.mod.common.util.cobblemonResource
import com.macuguita.assembler_core.client.api.render.ImGuiTextures
import com.macuguita.imgui.ImDrawList

/**
 * Type and damage category icons, cut from Cobblemon's own sheets (textures/gui/types.png, one 36px icon per type
 * placed by [ElementalType.textureXMultiplier], and textures/gui/categories.png, three 24x16 cells stacked).
 * Drawing needs an ImGui frame.
 */
object TypeIcons {
    const val SIZE = 12
    const val CATEGORY_W = 24
    const val CATEGORY_H = 16

    private val SHEET = cobblemonResource("textures/gui/types.png")
    private const val SHEET_COUNT = 18
    private const val CATEGORY_CELLS = 3

    fun types(): List<ElementalType> = ElementalTypes.all()

    fun hasIcon(type: ElementalType): Boolean = type.textureXMultiplier in 0 until SHEET_COUNT

    /** Draws [type] at (x, y), [size] ImGui units wide and high. Types past the sheet (data packs) draw nothing. */
    fun draw(drawList: ImDrawList, type: ElementalType, x: Float, y: Float, size: Float, alpha: Float = 1f) {
        if (!hasIcon(type)) return
        val i = type.textureXMultiplier
        ImGuiTextures.region(SHEET, i / SHEET_COUNT.toFloat(), 0f, (i + 1) / SHEET_COUNT.toFloat(), 1f)
            .draw(drawList, x, y, size, size, tint(alpha))
    }

    /** The move filter's category tabs, in To0pa's order: Status, Special, Physical. */
    fun categories(): List<DamageCategory> =
        listOf(DamageCategories.STATUS, DamageCategories.SPECIAL, DamageCategories.PHYSICAL)

    fun drawCategory(drawList: ImDrawList, category: DamageCategory, x: Float, y: Float, width: Float, height: Float, alpha: Float = 1f) {
        val i = category.textureXMultiplier
        if (i < 0 || i >= CATEGORY_CELLS) return
        ImGuiTextures.region(category.resourceLocation, 0f, i / CATEGORY_CELLS.toFloat(), 1f, (i + 1) / CATEGORY_CELLS.toFloat())
            .draw(drawList, x, y, width, height, tint(alpha))
    }

    /** The elemental type of a tera type id (e.g. "fire"), or null for none and for Stellar (no icon). */
    fun teraElementalType(id: String?): ElementalType? {
        if (id.isNullOrEmpty()) return null
        return (TeraTypes.firstOrNull { it.id.path == id } as? ElementalTypeTeraType)?.type
    }

    private fun tint(alpha: Float): Int = ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24) or 0xFFFFFF
}
