@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.pokemon.FormData
import com.cobblemon.mod.common.pokemon.RenderablePokemon
import com.cobblemon.mod.common.pokemon.Species
import com.cobblemon.mod.common.client.gui.ProfileTransformType
import com.cobblemon.mod.common.client.gui.drawProfilePokemon
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState
import com.cobblemon.mod.common.util.asIdentifierDefaultingNamespace
import com.cobblemon.mod.common.util.math.fromEulerXYZDegrees
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.resources.language.I18n
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.to0pa.npc_assembler.client.impl.Theme
import org.joml.Quaternionf
import org.joml.Vector3f
import java.util.Locale
import kotlin.math.roundToInt

object PokemonIcons {
    private val ROTATION: Quaternionf get() = Quaternionf().fromEulerXYZDegrees(Vector3f(13f, 35f, 0f))

    fun subtext(theme: Theme): Int = (theme.panelText and 0xFFFFFF) or 0x99000000.toInt()

    fun drawSpecies(graphics: GuiGraphics, species: ResourceLocation, centerX: Int, topY: Int, scale: Float, partialTick: Float,
                    state: FloatingState = FloatingState()) {
        graphics.pose().pushPose()
        graphics.pose().translate(centerX.toDouble(), topY.toDouble(), 50.0)
        graphics.pose().scale(1f, 1f, 1f / scale)
        try {
            drawProfilePokemon(
                species = species,
                matrixStack = graphics.pose(),
                rotation = ROTATION,
                state = state,
                partialTicks = partialTick,
                scale = scale,
                profileTransformType = ProfileTransformType.SUMMARY
            )
        } catch (_: RuntimeException) {
        }
        graphics.pose().popPose()
    }

    fun drawPokemon(graphics: GuiGraphics, properties: PokemonProperties, centerX: Int, topY: Int, scale: Float, partialTick: Float,
                    state: FloatingState = FloatingState()): Boolean {
        val id = properties.species?.asIdentifierDefaultingNamespace() ?: return false
        val species = PokemonSpecies.getByIdentifier(id) ?: return false
        properties.updateAspects()
        val form = properties.form?.let { species.getFormByShowdownId(it) } ?: species.standardForm
        val renderable = RenderablePokemon(species, properties.aspects + form.aspects)
        graphics.pose().pushPose()
        graphics.pose().translate(centerX.toDouble(), topY.toDouble(), 50.0)
        graphics.pose().scale(1f, 1f, 1f / scale)
        try {
            drawProfilePokemon(
                renderablePokemon = renderable,
                matrixStack = graphics.pose(),
                rotation = ROTATION,
                state = state,
                partialTicks = partialTick,
                scale = scale,
                profileTransformType = ProfileTransformType.SUMMARY
            )
        } catch (_: RuntimeException) {
        }
        graphics.pose().popPose()
        return true
    }

    /**
     * Draws [form] of [species] (its aspects only, no shiny or gender), like [drawSpecies].
     */
    fun drawForm(graphics: GuiGraphics, species: Species, form: FormData, centerX: Int, topY: Int, scale: Float, partialTick: Float,
                 state: FloatingState = FloatingState()) {
        graphics.pose().pushPose()
        graphics.pose().translate(centerX.toDouble(), topY.toDouble(), 50.0)
        graphics.pose().scale(1f, 1f, 1f / scale)
        try {
            drawProfilePokemon(
                renderablePokemon = RenderablePokemon(species, form.aspects.toSet()),
                matrixStack = graphics.pose(),
                rotation = ROTATION,
                state = state,
                partialTicks = partialTick,
                scale = scale,
                profileTransformType = ProfileTransformType.SUMMARY
            )
        } catch (_: RuntimeException) {
        }
        graphics.pose().popPose()
    }

    fun clipped(graphics: GuiGraphics, x1: Int, y1: Int, x2: Int, y2: Int, draw: () -> Unit) {
        val pose = graphics.pose().last().pose()
        val topLeft = pose.transformPosition(Vector3f(x1.toFloat(), y1.toFloat(), 0f))
        val bottomRight = pose.transformPosition(Vector3f(x2.toFloat(), y2.toFloat(), 0f))
        graphics.flush()
        graphics.enableScissor(topLeft.x().roundToInt(), topLeft.y().roundToInt(), bottomRight.x().roundToInt(),
            bottomRight.y().roundToInt()
        )
        try {
            draw()
        } finally {
            graphics.flush()
            graphics.disableScissor()
        }
    }

    fun prettyName(name: String): String =
        name.split('_').joinToString(" ") { it.replaceFirstChar { c -> c.uppercase(Locale.ROOT) } }

    fun speciesName(properties: PokemonProperties): String {
        val id = properties.species?.asIdentifierDefaultingNamespace() ?: return "?"
        return speciesDisplayName(id)
    }

    fun speciesDisplayName(id: ResourceLocation): String {
        val key = "cobblemon.species.${id.path}.name"
        if (I18n.exists(key)) return Component.translatable(key).string
        val species = PokemonSpecies.getByIdentifier(id) ?: return id.path
        return prettyName(species.name)
    }

    fun speciesDisplayName(species: Species): String = speciesDisplayName(species.resourceIdentifier)

    fun displayName(properties: PokemonProperties): String =
        properties.nickname?.string?.ifEmpty { null } ?: speciesName(properties)
}