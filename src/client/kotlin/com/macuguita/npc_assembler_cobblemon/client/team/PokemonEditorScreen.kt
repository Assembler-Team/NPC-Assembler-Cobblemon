@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.moves.Moves
import com.cobblemon.mod.common.api.pokemon.Natures
import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.api.pokemon.stats.Stat
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.api.types.tera.TeraTypes
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState
import com.cobblemon.mod.common.pokemon.EVs
import com.cobblemon.mod.common.pokemon.FormData
import com.cobblemon.mod.common.pokemon.Gender
import com.cobblemon.mod.common.pokemon.IVs
import com.cobblemon.mod.common.pokemon.PokemonStats
import com.cobblemon.mod.common.pokemon.Species
import com.cobblemon.mod.common.util.asIdentifierDefaultingNamespace
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractButton
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.resources.language.I18n
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorScreen
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import net.to0pa.npc_assembler.client.impl.editor.ItemPickerScreen
import java.util.*
import java.util.function.Consumer

class PokemonEditorScreen(
    private val backScreen: Screen,
    private val working: PokemonProperties,
    onPick: Consumer<PokemonProperties>,
    onRebuild: Runnable
) : TeamPickerScreen<PokemonProperties>(backScreen, onPick, onRebuild,
    Component.translatable("npc_assembler_cobblemon.editor.start_battle.edit_pokemon")) {

    private val statLabels = listOf(
        "cobblemon.ui.stats.hp", "cobblemon.ui.stats.atk", "cobblemon.ui.stats.def",
        "cobblemon.ui.stats.sp_atk", "cobblemon.ui.stats.sp_def", "cobblemon.ui.stats.speed"
    )
    private val statKeys: List<Stat> = listOf(Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED)

    private val captions = mutableListOf<Triple<() -> Component, Int, Int>>()
    private val floating = FloatingState()

    private var contentTop = 0
    private var previewX = 0
    private var previewBottom = 0

    override fun build() {
        captions.clear()
        fitToScreen(PANEL_W, PANEL_H)
        left = centeredLeft(PANEL_W)
        top = centeredTop(PANEL_H)
        contentTop = top + PAD + 12 + 4
        buildPreviewColumn(left + PAD)
        buildIdentityColumn(left + PAD + PREVIEW_W + PAD)
        buildBattleColumn(left + PAD + PREVIEW_W + PAD + COL_W + PAD)
        buildMoves(left + PAD, contentTop + MOVES_TOP)

        val buttonY = top + PANEL_H - PAD - BUTTON_H
        addRenderableWidget(EditorSkin.SkinnedButton("button", left + PANEL_W - PAD - 60, buttonY, 60, BUTTON_H,
            Component.translatable("gui.done")) { pick(working) })
        addRenderableWidget(EditorSkin.SkinnedButton("button", left + PANEL_W - PAD - 60 - 4 - 60, buttonY, 60, BUTTON_H,
            Component.translatable("gui.cancel")) { onClose() })
    }

    private fun buildPreviewColumn(x: Int) {
        previewX = x
        previewBottom = contentTop + PREVIEW_H
        var y = previewBottom + 4
        addRenderableWidget(EditorSkin.SkinnedButton("button_blue", x, y, PREVIEW_W, BUTTON_H,
            Component.translatable("npc_assembler_cobblemon.editor.start_battle.change_species")) { openSpeciesPicker() })
        y += BUTTON_H + 4
        addRenderableWidget(EditorSkin.Toggle(x, y, PREVIEW_W, Component.translatable("npc_assembler_cobblemon.editor.start_battle.shiny"),
            working.shiny ?: false
        ) { working.shiny = it })
        y += EditorSkin.Toggle.HEIGHT + 2
        addRenderableWidget(EditorSkin.Toggle(x, y, PREVIEW_W, Component.translatable("npc_assembler_cobblemon.editor.start_battle.alpha"),
            working.isAlpha ?: false
        ) { working.isAlpha = it })
    }

    private fun openSpeciesPicker() {
        minecraft?.setScreen(SpeciesPickerScreen(this, { id ->
            working.species = id
            val species = PokemonSpecies.getByIdentifier(id.asIdentifierDefaultingNamespace())
            if (species != null && working.form != null && species.forms.none { it.formOnlyShowdownId().equals(working.form, true) }) working.form = null
            if (working.ability != null && working.ability !in formAbilities()) working.ability = null
        }, {}))
    }

    private fun buildIdentityColumn(x: Int) {
        var y = contentTop
        caption("npc_assembler_cobblemon.editor.start_battle.nickname", x, y)
        field(x, y + CAPTION_H, COL_W, 32, working.nickname?.string ?: "") {
            working.nickname = if (it.isEmpty()) null else Component.literal(it)
        }
        y += ROW

        val half = (COL_W - 4) / 2
        caption("npc_assembler_cobblemon.editor.start_battle.level", x, y)
        field(x, y + CAPTION_H, half, 3, working.level?.toString() ?: "50") {
            working.level = it.toIntOrNull()?.coerceIn(1, 100)
        }
        caption("cobblemon.ui.info.gender", x + half + 4, y)
        choice(x + half + 4, y + CAPTION_H, half, Gender.entries.toList(), working.gender ?: Gender.MALE,
            { Component.translatable("cobblemon.gender." + it.name.lowercase(Locale.ROOT)) }) { working.gender = it }
        y += ROW

        caption("cobblemon.ui.pokedex.info.form", x, y)
        val formButton = EditorSkin.SkinnedButton("button", x, y + CAPTION_H, COL_W, FIELD_H, formLabel()) { openFormPicker() }
        // greyed out when the species has nothing to choose from
        formButton.active = currentSpecies()?.let { FormPickerScreen.forms(it).size > 1 } ?: false
        addRenderableWidget(formButton)
        y += ROW

        caption("cobblemon.ui.info.nature", x, y)
        addRenderableWidget(EditorSkin.SkinnedButton("button", x, y + CAPTION_H, COL_W, FIELD_H, natureLabel()) {
            minecraft?.setScreen(NaturePickerScreen(this, working.nature, { working.nature = it.ifEmpty { null } }, {}))
        })
        y += ROW

        caption("cobblemon.ui.info.ability", x, y)
        choice(
            x,
            y + CAPTION_H,
            COL_W,
            listOf("") + formAbilities(),
            working.ability ?: "",
            { cobblemonOption("cobblemon.ability", it) }) {
            working.ability = it.ifEmpty { null }
        }
        y += ROW

        caption("npc_assembler_cobblemon.editor.start_battle.tera_type", x, y)
        addRenderableWidget(TypeChoice(
            x,
            y + CAPTION_H,
            COL_W,
            FIELD_H,
            listOf("") + TeraTypes.map { it.id.path }.sorted(),
            working.teraType ?: "",
            { cobblemonOption("cobblemon.type", it) },
            { TypeIcons.teraElementalType(it) }) {
            working.teraType = it.ifEmpty { null }
        })
    }

    private fun currentSpecies(): Species? =
        working.species?.asIdentifierDefaultingNamespace()?.let { PokemonSpecies.getByIdentifier(it) }

    /**
     * The form button's text: the chosen form's name, the standard form's name when none is chosen.
     */
    private fun formLabel(): Component {
        val species = currentSpecies() ?: return Component.literal("—")
        val form = currentForm() ?: species.standardForm
        return FormPickerScreen.formName(species, form)
    }

    private fun openFormPicker() {
        val species = currentSpecies() ?: return
        minecraft?.setScreen(FormPickerScreen(this, species, { value ->
            working.form = value.ifEmpty { null }
            if (working.ability != null && working.ability !in formAbilities()) working.ability = null
        }, {}))
    }

    private fun buildBattleColumn(x: Int) {
        var y = contentTop
        caption("npc_assembler_cobblemon.editor.start_battle.held_item", x, y)
        addRenderableWidget(HeldItemSlot(x, y + CAPTION_H))
        field(x + 22, y + CAPTION_H + 1, COL_W - 22, 100, working.heldItem ?: "") { working.heldItem = it.ifEmpty { null } }
        y += CAPTION_H + 18 + GAP

        val evs = working.evs ?: EVs().also { working.evs = it }
        statCaption("cobblemon.ui.stats.evs", evs, EV_TOTAL, x, y)
        statGrid(evs, x, y + CAPTION_H, 0..252, EV_TOTAL) { working.evs = evs }
        y += CAPTION_H + STAT_ROW * 3 + GAP

        val ivs = working.ivs ?: IVs().also { working.ivs = it }
        statCaption("cobblemon.ui.stats.ivs", ivs, x, y)
        statGrid(ivs, x, y + CAPTION_H, 0..31, IV_TOTAL) { working.ivs = ivs }
    }

    /**
     * The 4 move buttons, 2 by 2, across the whole window under the three columns.
     */
    private fun buildMoves(x: Int, y: Int) {
        captions.add(Triple({ Component.translatable("cobblemon.ui.moves").withStyle(ChatFormatting.BOLD) }, x, y))
        val moveW = (MOVES_W - MOVE_GAP) / 2
        for (i in 0..3) {
            val bx = x + (i % 2) * (moveW + MOVE_GAP)
            val by = y + CAPTION_H + (i / 2) * (BUTTON_H + 2)
            val current = working.moves?.getOrNull(i) ?: ""
            val move = if (current.isEmpty()) null else Moves.getByName(current)
            val name = if (current.isEmpty()) Component.literal("—") else move?.displayName ?: Component.literal(current)
            addRenderableWidget(TypeIconButton(bx, by, moveW, BUTTON_H, name, move?.elementalType) { openMovePicker(i) })
        }
    }

    private fun openMovePicker(slot: Int) {
        val hasMove = !working.moves?.getOrNull(slot).isNullOrEmpty()
        minecraft?.setScreen(MovePickerScreen(this, { moveId ->
            val moves = (working.moves ?: emptyList()).toMutableList()
            while (moves.size <= slot) moves.add("")
            moves[slot] = moveId
            working.moves = moves
        }, {}, if (hasMove) Runnable { removeMove(slot) } else null))
    }

    /**
     * Empties a move slot. A pokemon may know 1 to 4 moves; with none left, Cobblemon gives it its default level-up moves.
     */
    private fun removeMove(slot: Int) {
        val moves = (working.moves ?: return).toMutableList()
        if (slot < moves.size) moves[slot] = ""
        // the moves after it slide up, so the list never has gaps
        working.moves = moves.filter { it.isNotEmpty() }.ifEmpty { null }
    }

    private fun statGrid(stats: PokemonStats, x: Int, y: Int, range: IntRange, totalLimit: Int, store: () -> Unit) {
        val cellW = (COL_W - 2) / 2
        val labelW = statLabels.maxOf { font.width(Component.translatable(it)) } + 2
        for (i in statKeys.indices) {
            val stat = statKeys[i]
            val cx = x + (i % 2) * (cellW + 2)
            val cy = y + (i / 2) * STAT_ROW
            captions.add(Triple({ Component.translatable(statLabels[i]) }, cx, cy + 4))
            val box = EditorSkin.Field(
                font,
                cx + labelW,
                cy,
                cellW - labelW,
                FIELD_H,
                Component.translatable(statLabels[i])
            )
            box.setMaxLength(3)
            box.value = (stats[stat] ?: 0).toString()
            box.setResponder { text ->
                val others = statKeys.sumOf { if (it === stat) 0 else (stats[it] ?: 0) }
                val value = (text.toIntOrNull() ?: 0).coerceIn(range.first, maxOf(range.first, minOf(range.last, totalLimit - others)))
                stats[stat] = value
                store()
                if (text.isNotEmpty() && text.toIntOrNull() != value) box.value = value.toString()
            }
            addRenderableWidget(box)
        }
    }

        private fun currentForm(): FormData? {
        val id = working.species?.asIdentifierDefaultingNamespace() ?: return null
        val species = PokemonSpecies.getByIdentifier(id) ?: return null
        return working.form?.let { form -> species.forms.firstOrNull { it.formOnlyShowdownId().equals(form, true) } } ?: species.standardForm
    }

    private fun formAbilities(): List<String> =
        currentForm()?.abilities?.map { it.template.name }?.distinct()?.sorted() ?: emptyList()

    /**
     * The nature button's text: the nature's name.
     */
    private fun natureLabel(): Component {
        val id = working.nature ?: return Component.literal("—")
        val nature = Natures.all().firstOrNull { it.name.path.equals(id.substringAfter(':'), true) }
            ?: return cobblemonOption("cobblemon.nature", id)
        return Component.translatable(nature.displayName)
    }

    private fun cobblemonOption(prefix: String, value: String): Component =
        if (value.isEmpty()) Component.literal("—")
        else if (I18n.exists("$prefix.$value")) Component.translatable("$prefix.$value")
        else Component.literal(PokemonIcons.prettyName(value))

    private fun caption(key: String, x: Int, y: Int) {
        val text = Component.translatable(key)
        captions.add(Triple({ text }, x, y))
    }

    private fun statCaption(key: String, stats: PokemonStats, x: Int, y: Int) =
        statCaption(key, stats, null, x, y)

    private fun statCaption(key: String, stats: PokemonStats, total: Int?, x: Int, y: Int) {
        captions.add(Triple({
            val sum = statKeys.sumOf { stats[it] ?: 0 }
            val comp = Component.empty().append(Component.translatable(key).withStyle(ChatFormatting.BOLD))
            total?.let { comp.append(Component.literal("  $sum/$total")) }
            comp
        }, x, y))
    }

    private fun field(x: Int, y: Int, w: Int, maxLength: Int, value: String, setter: (String) -> Unit) {
        val box = EditorSkin.Field(font, x, y, w, FIELD_H, Component.empty())
        box.setMaxLength(maxLength)
        box.value = value
        box.setResponder { setter(it) }
        addRenderableWidget(box)
    }

    private fun <T> choice(x: Int, y: Int, w: Int, values: List<T>, initial: T, name: (T) -> Component, onChange: (T) -> Unit) {
        addRenderableWidget(EditorSkin.Choice(x, y, w, FIELD_H, Component.empty(), values, initial,
            { name(it) }, { onChange(it) }))
    }

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val theme = Theme.get()
        val mx = toPanelX(mouseX.toDouble())
        val my = toPanelY(mouseY.toDouble())
        beginWindow(graphics, partialTick, left, top, PANEL_W, PANEL_H)
        drawPreview(graphics, mx, my, partialTick)
        for ((text, x, y) in captions) {
            graphics.drawString(font, text(), x, y, theme.panelText, false)
        }
        super.render(graphics, mx.toInt(), my.toInt(), partialTick)
        children().filterIsInstance<HeldItemSlot>().firstOrNull { it.isMouseOver(mx, my) }?.renderTooltip(graphics, mx.toInt(), my.toInt())
        endWindow(graphics)
    }

    private fun drawPreview(graphics: GuiGraphics, mouseX: Double, mouseY: Double, partialTick: Float) {
        val theme = Theme.get()
        val x2 = previewX + PREVIEW_W
        graphics.fill(previewX, contentTop, x2, previewBottom, PREVIEW_BACKGROUND)
        if (onPreview(mouseX, mouseY)) {
            graphics.fill(previewX, contentTop, x2, previewBottom, 0x20FFFFFF)
        }
        val name = PokemonIcons.displayName(working)
        graphics.drawString(font, font.plainSubstrByWidth(name, PREVIEW_W - 8), previewX + 4, contentTop + 4, 0xFFFFFFFF.toInt(), true)
        val level = Component.translatable("cobblemon.label.lv", working.level ?: 50)
        graphics.drawString(font, level, previewX + 4, contentTop + 14, 0xFFDDDDDD.toInt(), true)
        if (minecraft?.screen !== this) return
        graphics.enableScissor(previewX, contentTop, x2, previewBottom)
        val drawn = PokemonIcons.drawPokemon(graphics, working, previewX + PREVIEW_W / 2, contentTop + PREVIEW_TOP, PREVIEW_SCALE, partialTick, floating)
        graphics.disableScissor()
        if (!drawn) {
            val none = Component.translatable("npc_assembler_cobblemon.editor.start_battle.no_species")
            var textY = (contentTop + previewBottom) / 2 - 4
            for (line in font.split(none, PREVIEW_W - 8)) {
                graphics.drawString(font, line, previewX + (PREVIEW_W - font.width(line)) / 2, textY, theme.popupText, true)
                textY += 10
            }
        }
    }

    private fun onPreview(mx: Double, my: Double): Boolean =
        mx >= previewX && mx < previewX + PREVIEW_W && my >= contentTop && my < previewBottom

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val mx = toPanelX(mouseX)
        val my = toPanelY(mouseY)
        if (onPreview(mx, my)) {
            openSpeciesPicker()
            return true
        }
        return super.mouseClicked(mx, my, button)
    }

    private inner class HeldItemSlot(x: Int, y: Int) :
        AbstractButton(x, y, 18, 18, Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_item")) {

        private fun stack(): ItemStack {
            val id = working.heldItem?.let { ResourceLocation.tryParse(it.trim().lowercase(Locale.ROOT)) } ?: return ItemStack.EMPTY
            return BuiltInRegistries.ITEM.getOptional(id).map { ItemStack(it) }.orElse(ItemStack.EMPTY)!!
        }

        override fun onPress() {
            val screen = this@PokemonEditorScreen
            val editor = backScreen as? EditorScreen
            if (editor == null) {
                minecraft?.setScreen(TeamItemPickerScreen(screen, { id -> working.heldItem = id }, {}))
                return
            }
            minecraft?.setScreen(ItemPickerScreen(editor) { stack ->
                if (!stack.isEmpty) working.heldItem = BuiltInRegistries.ITEM.getKey(stack.item).toString()
                minecraft?.setScreen(screen)
            })
        }

        override fun renderWidget(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
            EditorSkin.drawSlot(graphics, x, y)
            val item = stack()
            if (!item.isEmpty) graphics.renderItem(item, x + 1, y + 1)
            if (isHovered()) graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x60FFFFFF)
        }

        fun renderTooltip(graphics: GuiGraphics, mouseX: Int, mouseY: Int) {
            graphics.flush()
            graphics.pose().pushPose()
            graphics.pose().translate(0f, 0f, 100f)
            val item = stack()
            if (item.isEmpty) graphics.renderTooltip(font, message, mouseX, mouseY)
            else graphics.renderTooltip(font, item, mouseX, mouseY)
            graphics.pose().popPose()
        }

        override fun updateWidgetNarration(output: NarrationElementOutput) {
            defaultButtonNarrationText(output)
        }
    }

    private companion object {
        const val PREVIEW_W = 84
        const val PREVIEW_H = 128
        const val PREVIEW_SCALE = 55f
        const val PREVIEW_TOP = 12
        const val PREVIEW_BACKGROUND = 0x40000000
        const val COL_W = 140
        const val CAPTION_H = 11
        const val GAP = 4
        const val ROW = CAPTION_H + FIELD_H + GAP
        const val STAT_ROW = 18
        const val EV_TOTAL = 510
        const val IV_TOTAL = 186
        const val PANEL_W = PAD * 4 + PREVIEW_W + COL_W * 2
        const val MOVES_W = PANEL_W - PAD * 2
        const val MOVE_GAP = 4

        /**
         * Space between the moves and what is above and below them.
         */
        const val SECTION_GAP = 8

        /**
         * Bottom of the three columns, from contentTop: identity column (6 rows) and battle column (held item, EVs, IVs).
         */
        const val COLUMNS_H_LEFT = ROW * 6 - GAP
        const val COLUMNS_H_RIGHT = (CAPTION_H + 18 + GAP) + (CAPTION_H + STAT_ROW * 3 + GAP) * 2 - GAP
        val MOVES_TOP = maxOf(COLUMNS_H_LEFT, COLUMNS_H_RIGHT) + SECTION_GAP
        val PANEL_H = PAD + 12 + 4 + MOVES_TOP + CAPTION_H + BUTTON_H * 2 + 2 + SECTION_GAP + BUTTON_H + PAD
    }
}