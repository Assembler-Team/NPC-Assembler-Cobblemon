package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.pokemon.Natures
import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.api.types.tera.TeraTypes
import com.cobblemon.mod.common.pokemon.EVs
import com.cobblemon.mod.common.pokemon.Gender
import com.cobblemon.mod.common.pokemon.IVs
import com.cobblemon.mod.common.util.asIdentifierDefaultingNamespace
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.client.impl.GuiUtil
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import java.util.Locale
import java.util.function.Consumer

class PokemonEditorScreen(
    parent: Screen,
    private val working: PokemonProperties,
    onPick: Consumer<PokemonProperties>,
    onRebuild: Runnable
) : TeamPickerScreen<PokemonProperties>(parent, onPick, onRebuild,
    Component.translatable("npc_assembler_cobblemon.editor.start_battle.edit_pokemon")) {

    private val pad = 8
    private val panelW = 300
    private var y = 0
    private var left = 0
    private var top = 0

    private val statLabels = listOf("HP", "Atk", "Def", "SpA", "SpD", "Spe")
    private val statKeys = listOf(Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED)

    override fun init() {
        left = (width - panelW) / 2
        top = 12
        y = top + pad + 12

        addRowLabel(Component.translatable("npc_assembler_cobblemon.editor.start_battle.nickname"))
        addField(working.nickname?.string ?: "") { working.nickname = if (it.isEmpty()) null else Component.literal(it) }

        row {
            addField(Component.translatable("npc_assembler_cobblemon.editor.start_battle.level"), working.level?.toString() ?: "50", 60) {
                working.level = it.toIntOrNull()?.coerceIn(1, 100)
            }
            addChoice(Component.translatable("npc_assembler_cobblemon.editor.start_battle.gender"),
                Gender.entries.toList(), working.gender ?: Gender.MALE, { g -> Component.literal(g.name.lowercase(Locale.ROOT)) }) {
                working.gender = it
            }
        }

        addChoiceRow(Component.translatable("npc_assembler_cobblemon.editor.start_battle.nature"),
            listOf("") + Natures.all().map { n -> n.name.path }.sorted(),
            working.nature ?: "", { Component.literal(it.ifEmpty { "—" }) }) {
            working.nature = it.ifEmpty { null }
        }

        val abilityOptions = listOf("") + formAbilities()
        addChoiceRow(Component.translatable("npc_assembler_cobblemon.editor.start_battle.ability"),
            abilityOptions, working.ability ?: "", { Component.literal(it.ifEmpty { "—" }) }) {
            working.ability = it.ifEmpty { null }
        }

        addChoiceRow(Component.translatable("npc_assembler_cobblemon.editor.start_battle.tera_type"),
            listOf("") + TeraTypes.map { t -> t.id.path }.sorted(),
            working.teraType ?: "", { Component.literal(it.ifEmpty { "—" }) }) {
            working.teraType = it.ifEmpty { null }
        }

        row {
            addToggle(Component.translatable("npc_assembler_cobblemon.editor.start_battle.shiny"), working.shiny ?: false) { working.shiny = it }
            addToggle(Component.translatable("npc_assembler_cobblemon.editor.start_battle.alpha"), working.isAlpha ?: false) { working.isAlpha = it }
        }

        addRowLabel(Component.translatable("npc_assembler_cobblemon.editor.start_battle.held_item"))
        row {
            addField(working.heldItem ?: "") { working.heldItem = it.ifEmpty { null } }
            addButton(Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick")) {
                minecraft?.setScreen(TeamItemPickerScreen(this, Consumer { id -> working.heldItem = id }, Runnable {}))
            }
        }

        addRowLabel(Component.translatable("npc_assembler_cobblemon.editor.start_battle.moves"))
        row {
            for (i in 0..3) {
                val current = working.moves?.getOrNull(i) ?: ""
                addButton(Component.literal(current.ifEmpty { "#${i + 1}" })) {
                    minecraft?.setScreen(MovePickerScreen(this, Consumer { moveId ->
                        val moves = (working.moves ?: emptyList()).toMutableList()
                        while (moves.size <= i) moves.add("")
                        moves[i] = moveId
                        working.moves = moves
                    }, Runnable {}))
                }
            }
        }

        addRowLabel(Component.translatable("npc_assembler_cobblemon.editor.start_battle.evs"))
        statGrid(working.evs ?: EVs().also { working.evs = it }, 0..252, 510) { stat, value -> (working.evs ?: EVs()).let { evs -> evs[stat] = value; working.evs = evs } }
        addRowLabel(Component.translatable("npc_assembler_cobblemon.editor.start_battle.ivs"))
        statGrid(working.ivs ?: IVs().also { working.ivs = it }, 0..31, 186) { stat, value -> (working.ivs ?: IVs()).let { ivs -> ivs[stat] = value; working.ivs = ivs } }

        addRenderableWidget(EditorSkin.SkinnedButton("button", left + panelW - pad - 64, y + 4, 64, 18,
            Component.translatable("gui.done"), { pick(working) }))
    }

    private fun formAbilities(): List<String> {
        val id = working.species?.asIdentifierDefaultingNamespace() ?: return emptyList()
        val species = PokemonSpecies.getByIdentifier(id) ?: return emptyList()
        return species.standardForm.abilities.map { it.template.name }.distinct().sorted()
    }

    private var rowY = 0
    private var rowX = 0

    private fun row(block: () -> Unit) {
        rowY = y
        rowX = left + pad
        y += 20
        block()
    }

    private fun addRowLabel(text: Component) {
        y += 2
        labels.add(text to y)
        y += 12
    }

    private val labels = mutableListOf<Pair<Component, Int>>()

    private fun addField(value: String, setter: (String) -> Unit): EditBox =
        addField(Component.empty(), value, panelW - pad * 2, setter)

    private fun addField(label: Component, value: String, width: Int, setter: (String) -> Unit): EditBox {
        val box = EditorSkin.Field(font, rowX, rowY, width, 16, label)
        box.setMaxLength(100)
        box.setValue(value)
        box.setResponder { setter(box.value) }
        addRenderableWidget(box)
        rowX += width + 4
        return box
    }

    private fun <T> addChoice(label: Component, values: List<T>, initial: T, name: (T) -> Component, onChange: (T) -> Unit) {
        val choice = EditorSkin.Choice<T>(rowX, rowY, 110, 16, label, values, initial,
            java.util.function.Function { name(it) }, Consumer { onChange(it) })
        addRenderableWidget(choice)
        rowX += 114
    }

    private fun addChoiceRow(label: Component, values: List<String>, initial: String, name: (String) -> Component, onChange: (String) -> Unit) {
        val choice = EditorSkin.Choice(rowX0(), y, panelW - pad * 2, 16, label, values, initial,
            java.util.function.Function { name(it) }, Consumer { onChange(it) })
        addRenderableWidget(choice)
        y += 20
    }

    private fun rowX0() = left + pad

    private fun addToggle(label: Component, value: Boolean, onChange: (Boolean) -> Unit) {
        addRenderableWidget(EditorSkin.Toggle(rowX, rowY, 110, label, value, Consumer { onChange(it) }))
        rowX += 114
    }

    private fun addButton(text: Component, onPress: () -> Unit) {
        addRenderableWidget(EditorSkin.SkinnedButton("button", rowX, rowY, 62, 16, text, { onPress() }))
        rowX += 66
    }

    private fun statGrid(stats: com.cobblemon.mod.common.pokemon.PokemonStats, range: IntRange, totalLimit: Int, setter: (com.cobblemon.mod.common.api.pokemon.stats.Stat, Int) -> Unit) {
        val cellW = (panelW - pad * 2 - 5 * 2) / 6
        var cx = left + pad
        val gridY = y
        for (i in statKeys.indices) {
            val stat = statKeys[i]
            val current = stats[stat] ?: 0
            val box = EditorSkin.Field(font, cx, gridY, cellW, 16, Component.literal(statLabels[i]))
            box.setMaxLength(3)
            box.setValue(current.toString())
            box.setResponder { text ->
                var value = text.toIntOrNull() ?: 0
                val others = statKeys.sumOf { if (it === stat) 0 else (stats[it] ?: 0) }
                value = value.coerceIn(range.first, minOf(range.last, totalLimit - others))
                stats[stat] = value
                setter(stat, value)
                if (box.value.toIntOrNull() != value) box.setValue(value.toString())
            }
            addRenderableWidget(box)
            cx += cellW + 2
        }
        y += 20
    }

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        graphics.pose().pushPose()
        graphics.pose().translate(0.0, 0.0, 300.0)
        graphics.fill(0, 0, width, height, theme.popupShade)
        val panelH = y + 30
        GuiUtil.slicedShadowed(graphics, EditorSkin.PANEL, left, top, panelW, panelH)
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), left + pad, top + pad, theme.panelText, false)
        for ((text, ly) in labels) {
            graphics.drawString(font, text, left + pad, ly, theme.panelText, false)
        }
        super.render(graphics, mouseX, mouseY, partialTick)
        graphics.pose().popPose()
    }
}