@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client.team

import com.cobblemon.mod.common.api.moves.MoveTemplate
import com.cobblemon.mod.common.api.moves.Moves
import com.cobblemon.mod.common.api.moves.categories.DamageCategory
import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.api.pokemon.stats.Stat
import com.cobblemon.mod.common.api.pokemon.stats.Stats
import com.cobblemon.mod.common.api.types.ElementalType
import com.cobblemon.mod.common.api.types.tera.TeraTypes
import com.cobblemon.mod.common.pokemon.EVs
import com.cobblemon.mod.common.pokemon.Gender
import com.cobblemon.mod.common.pokemon.IVs
import com.cobblemon.mod.common.pokemon.Species
import com.cobblemon.mod.common.pokemon.PokemonStats
import com.cobblemon.mod.common.api.pokemon.Natures
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState
import com.cobblemon.mod.common.util.asIdentifierDefaultingNamespace
import com.macuguita.assembler_core.client.api.ImGuiScaling
import com.macuguita.assembler_core.client.api.ImGuiScreen
import com.macuguita.npc_assembler_cobblemon.NPCAssemblerCobblemonCommon
import com.macuguita.assembler_core.client.api.anim.SmoothScroll
import com.macuguita.assembler_core.client.api.render.ImGuiCanvas
import com.macuguita.assembler_core.client.api.render.ImGuiText
import com.macuguita.assembler_core.client.api.theme.ImGuiTheme
import com.macuguita.assembler_core.client.api.widget.ImGuiButton
import com.macuguita.assembler_core.client.api.widget.ImGuiButtonStyle
import com.macuguita.assembler_core.client.api.widget.ImGuiPanel
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets
import com.macuguita.imgui.ImDrawList
import com.macuguita.imgui.ImGui
import com.macuguita.imgui.ImGuiListClipper
import com.macuguita.imgui.callback.ImListClipperCallback
import com.macuguita.imgui.flag.ImGuiCol
import com.macuguita.imgui.flag.ImGuiCond
import com.macuguita.imgui.flag.ImGuiStyleVar
import com.macuguita.imgui.flag.ImGuiTableColumnFlags
import com.macuguita.imgui.flag.ImGuiTableFlags
import com.macuguita.imgui.flag.ImGuiWindowFlags
import com.macuguita.imgui.type.ImBoolean
import com.macuguita.imgui.type.ImString
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.resources.language.I18n
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.to0pa.npc_assembler.client.impl.editor.EditorScreen
import net.to0pa.npc_assembler.client.impl.editor.ItemPickerScreen
import net.to0pa.npc_assembler.client.impl.editor.NpcImGui
import net.to0pa.npc_assembler.impl.theme.Theme
import java.util.Locale

/**
 * The window that edits one pokemon, and the lists it picks from (species, form, move, nature), as pages of one
 * ImGui screen so nothing stacks. With [quickSpecies] it opens straight on the species list and closes on the pick.
 * [onDone] gets the edited properties.
 */
class PokemonScreen(
    private val parent: Screen,
    private val working: PokemonProperties,
    private val quickSpecies: Boolean,
    private val onDone: (PokemonProperties) -> Unit
) : ImGuiScreen(Component.translatable("npc_assembler_cobblemon.editor.start_battle.edit_pokemon")) {

    private enum class Page { EDITOR, SPECIES, FORM, MOVE, NATURE }

    private var page = if (quickSpecies) Page.SPECIES else Page.EDITOR
    private var moveSlot = 0
    private var pendingAction: Runnable? = null

    private val floating = FloatingState()
    private val search = ImString(80)
    private val scroll = SmoothScroll.create()
    private val searchCache = HashMap<Any, String>()

    private var moveType: ElementalType? = null
    private var moveCategory: DamageCategory? = null

    private val nickname = ImString(working.nickname?.string ?: "", 32)
    private val level = ImString((working.level ?: 50).toString(), 3)
    private val heldItem = ImString(working.heldItem ?: "", 100)
    private val statBuffers = HashMap<String, ImString>()

    override fun theme(): ImGuiTheme = NpcImGui.THEME

    override fun drawsBackground(): Boolean = false

    override fun isPauseScreen(): Boolean = false

    // ---- frame ----

    override fun renderImGui() {
        NpcImGui.renderBackdrop(parent)
        val unit = ImGuiScaling.guiPixel()
        val io = ImGui.getIO()
        NpcImGui.pushPickerStyle(unit)
        ImGui.setNextWindowPos(io.displaySizeX / 2f, io.displaySizeY / 2f, ImGuiCond.Always, 0.5f, 0.5f)
        try {
            if (ImGuiPanel.LIGHT.begin("##pokemon_screen", ImGuiWindowFlags.AlwaysAutoResize or ImGuiWindowFlags.NoMove)) {
                when (page) {
                    Page.EDITOR -> editorPage(unit)
                    Page.SPECIES -> speciesPage(unit)
                    Page.FORM -> formPage(unit)
                    Page.MOVE -> movePage(unit)
                    Page.NATURE -> naturePage(unit)
                }
            }
        } catch (e: RuntimeException) {
            // an error half way through a page can leave a table or group open, and Dear ImGui then stops the game
            // natively before the error is logged: log it first, and go back to the editor
            NPCAssemblerCobblemonCommon.LOGGER.error("The pokemon editor failed on page {}", page, e)
            pendingAction = Runnable { onClose() }
        } finally {
            ImGuiPanel.LIGHT.end()
            NpcImGui.popPickerStyle()
        }
        pendingAction?.let {
            pendingAction = null
            it.run()
        }
    }

    override fun onClose() {
        minecraft?.setScreen(parent)
    }

    private fun finish() {
        onClose()
        onDone(working)
    }

    private fun goTo(target: Page) {
        page = target
        search.set("")
        scroll.reset()
        moveType = null
        moveCategory = null
    }

    /** Back from a list: to the editor, or out of the window for the quick species pick. */
    private fun back() {
        if (quickSpecies && page == Page.SPECIES) onClose() else goTo(Page.EDITOR)
    }

    private fun text(c: Component, color: Int = panelText()): ImGuiText = ImGuiText.of(c).withColor(color)

    private fun panelText(): Int = Theme.get().panelText and 0xFFFFFF

    private fun subText(): Int = panelText()

    private fun caption(key: String) = text(Component.translatable(key).withStyle(ChatFormatting.BOLD)).submit()

    private fun button(label: Component, width: Float, id: String, style: ImGuiButtonStyle = ImGuiButtonStyle.NORMAL, enabled: Boolean = true): Boolean {
        val unit = ImGuiScaling.guiPixel()
        if (!enabled) ImGui.beginDisabled()
        val clicked = ImGuiButton.of(label).withStyle(style).withSize(width, FIELD_H * unit).withId(id).submit()
        if (!enabled) ImGui.endDisabled()
        return clicked && enabled
    }

    /** A button that cycles through [values] on click (backwards with shift), like the editor's choices. */
    private fun <T> cycle(id: String, values: List<T>, current: T, width: Float, name: (T) -> Component, icon: ((T) -> ElementalType?)? = null, set: (T) -> Unit) {
        val unit = ImGuiScaling.guiPixel()
        val index = values.indexOf(current).coerceAtLeast(0)
        val type = icon?.invoke(values[index])
        val label = if (type != null && TypeIcons.hasIcon(type)) Component.literal("   ").append(name(values[index])) else name(values[index])
        if (ImGuiButton.of(label).withSize(width, FIELD_H * unit).withId(id).submit()) {
            val step = if (ImGui.getIO().keyShift) values.size - 1 else 1
            set(values[(index + step) % values.size])
        }
        if (type != null) {
            val x = ImGui.getItemRectMinX() + 3f * unit
            val y = ImGui.getItemRectMinY() + (FIELD_H - TypeIcons.SIZE) / 2f * unit
            TypeIcons.draw(ImGui.getWindowDrawList(), type, x, y, TypeIcons.SIZE * unit)
        }
    }

    // ---- editor page ----

    private fun currentSpecies(): Species? =
        working.species?.asIdentifierDefaultingNamespace()?.let { PokemonSpecies.getByIdentifier(it) }

    private fun currentForm() = currentSpecies()?.let { species ->
        working.form?.let { form -> species.forms.firstOrNull { it.formOnlyShowdownId().equals(form, true) } } ?: species.standardForm
    }

    private fun formAbilities(): List<String> =
        currentForm()?.abilities?.map { it.template.name }?.distinct()?.sorted() ?: emptyList()

    private fun option(prefix: String, value: String): Component =
        if (value.isEmpty()) Component.literal("—")
        else if (I18n.exists("$prefix.$value")) Component.translatable("$prefix.$value")
        else Component.literal(PokemonIcons.prettyName(value))

    private fun editorPage(unit: Float) {
        text(title.copy().withStyle(ChatFormatting.BOLD)).submit()
        ImGui.dummy(0f, 2f * unit)

        // column 1: preview
        // the width is given, not measured: in the first frame of an auto-sized window the space left is 0, and the
        // move and Done buttons sized from it were 0 or less wide, which throws
        val tableW = (PREVIEW_W + 2 * COL_W + 2 * COLUMN_GAP) * unit
        val tableFlags = ImGuiTableFlags.SizingFixedFit or ImGuiTableFlags.NoPadOuterX
        ImGui.pushStyleVar(ImGuiStyleVar.CellPadding, COLUMN_GAP / 2f * unit, 0f)
        if (!ImGui.beginTable("##pokemon_columns", 3, tableFlags, tableW, 0f)) {
            ImGui.popStyleVar()
            return
        }
        ImGui.tableSetupColumn("##preview", ImGuiTableColumnFlags.WidthFixed, PREVIEW_W * unit)
        ImGui.tableSetupColumn("##identity", ImGuiTableColumnFlags.WidthFixed, COL_W * unit)
        ImGui.tableSetupColumn("##battle", ImGuiTableColumnFlags.WidthFixed, COL_W * unit)
        ImGui.tableNextRow()
        ImGui.tableNextColumn()
        val previewX = ImGui.getCursorScreenPosX()
        val previewY = ImGui.getCursorScreenPosY()
        ImGui.invisibleButton("##preview", PREVIEW_W * unit, PREVIEW_H * unit)
        val onPreview = ImGui.isItemHovered()
        if (ImGui.isItemClicked()) goTo(Page.SPECIES)
        val dl = ImGui.getWindowDrawList()
        dl.addRectFilled(previewX, previewY, previewX + PREVIEW_W * unit, previewY + PREVIEW_H * unit,
            NpcImGui.colorU32(if (onPreview) 0x60000000 else 0x40000000))
        val drawn = ImGuiCanvasHelper.pokemon(dl, previewX, previewY, PREVIEW_W * unit, PREVIEW_H * unit,
            working, PREVIEW_W / 2f, PREVIEW_TOP, PREVIEW_SCALE, floating)
        if (!drawn) {
            text(Component.translatable("npc_assembler_cobblemon.editor.start_battle.no_species"), 0xFFFFFF)
                .wrapped((PREVIEW_W - 8) * unit).draw(dl, previewX + 4 * unit, previewY + PREVIEW_H * unit / 2f - 8 * unit)
        }
        text(Component.literal(PokemonIcons.displayName(working)), 0xFFFFFF).draw(dl, previewX + 4 * unit, previewY + 4 * unit)
        text(Component.translatable("cobblemon.label.lv", working.level ?: 50), 0xDDDDDD).draw(dl, previewX + 4 * unit, previewY + 14 * unit)
        if (button(Component.translatable("npc_assembler_cobblemon.editor.start_battle.change_species"), PREVIEW_W * unit, "##species", ImGuiButtonStyle.PRIMARY)) {
            goTo(Page.SPECIES)
        }
        val shiny = ImBoolean(working.shiny ?: false)
        if (ImGuiWidgets.toggle(Component.translatable("npc_assembler_cobblemon.editor.start_battle.shiny"), shiny)) working.shiny = shiny.get()
        val alpha = ImBoolean(working.isAlpha ?: false)
        if (ImGuiWidgets.toggle(Component.translatable("npc_assembler_cobblemon.editor.start_battle.alpha"), alpha)) working.isAlpha = alpha.get()

        // column 2: identity
        ImGui.tableNextColumn()
        val colW = COL_W * unit
        caption("npc_assembler_cobblemon.editor.start_battle.nickname")
        ImGui.setNextItemWidth(colW)
        if (ImGuiWidgets.textField("##nickname", nickname)) {
            working.nickname = if (nickname.get().isEmpty()) null else Component.literal(nickname.get())
        }
        val half = (colW - 4 * unit) / 2f
        caption("npc_assembler_cobblemon.editor.start_battle.level")
        ImGui.sameLine(half + 4 * unit)
        caption("cobblemon.ui.info.gender")
        ImGui.setNextItemWidth(half)
        if (ImGuiWidgets.textField("##level", level)) {
            working.level = level.get().toIntOrNull()?.coerceIn(1, 100)
        }
        ImGui.sameLine(0f, 4f * unit)
        cycle("##gender", Gender.entries.toList(), working.gender ?: Gender.MALE, half,
            { Component.translatable("cobblemon.gender." + it.name.lowercase(Locale.ROOT)) }) { working.gender = it }

        caption("cobblemon.ui.pokedex.info.form")
        val species = currentSpecies()
        val formLabel = species?.let { s -> PokemonIcons.formName(s, currentForm() ?: s.standardForm) } ?: Component.literal("—")
        if (button(formLabel, colW, "##form", enabled = species != null && PokemonIcons.forms(species).size > 1)) goTo(Page.FORM)

        caption("cobblemon.ui.info.nature")
        val nature = working.nature?.let { id -> Natures.all().firstOrNull { it.name.path.equals(id.substringAfter(':'), true) } }
        val natureLabel = when {
            working.nature == null -> Component.literal("—")
            nature != null -> Component.translatable(nature.displayName)
            else -> option("cobblemon.nature", working.nature!!)
        }
        if (button(natureLabel, colW, "##nature")) goTo(Page.NATURE)

        caption("cobblemon.ui.info.ability")
        cycle("##ability", listOf("") + formAbilities(), working.ability ?: "", colW, { option("cobblemon.ability", it) }) {
            working.ability = it.ifEmpty { null }
        }

        caption("npc_assembler_cobblemon.editor.start_battle.tera_type")
        cycle("##tera", listOf("") + TeraTypes.map { it.id.path }.sorted(), working.teraType ?: "", colW,
            { option("cobblemon.type", it) }, { TypeIcons.teraElementalType(it) }) { working.teraType = it.ifEmpty { null } }

        // column 3: battle
        ImGui.tableNextColumn()
        caption("npc_assembler_cobblemon.editor.start_battle.held_item")
        val held = working.heldItem?.let { ResourceLocation.tryParse(it.trim().lowercase(Locale.ROOT)) }
            ?.let { id -> BuiltInRegistries.ITEM.getOptional(id).map { ItemStack(it) }.orElse(ItemStack.EMPTY) } ?: ItemStack.EMPTY
        if (ImGuiWidgets.itemSlot("##held_slot", held)) {
            val editor = parent as? EditorScreen
            if (editor != null) pendingAction = Runnable {
                minecraft?.setScreen(ItemPickerScreen(editor) { stack ->
                    if (!stack.isEmpty) {
                        working.heldItem = BuiltInRegistries.ITEM.getKey(stack.item).toString()
                        heldItem.set(working.heldItem ?: "")
                    }
                    minecraft?.setScreen(this)
                })
            }
        }
        ImGui.sameLine(0f, 4f * unit)
        ImGui.setNextItemWidth(colW - 22 * unit)
        if (ImGuiWidgets.textField("##held_text", heldItem)) working.heldItem = heldItem.get().ifEmpty { null }

        val evs = working.evs ?: EVs().also { working.evs = it }
        statGrid("evs", evs, 0..252, EV_TOTAL, colW, unit)
        val ivs = working.ivs ?: IVs().also { working.ivs = it }
        statGrid("ivs", ivs, 0..31, IV_TOTAL, colW, unit)
        ImGui.endTable()
        ImGui.popStyleVar()

        // moves, across the window
        ImGui.dummy(0f, 2f * unit)
        text(Component.translatable("cobblemon.ui.moves").withStyle(ChatFormatting.BOLD)).submit()
        val moveW = (tableW - 4f * unit) / 2f
        for (i in 0..3) {
            val current = working.moves?.getOrNull(i) ?: ""
            val move = if (current.isEmpty()) null else Moves.getByName(current)
            val label = if (current.isEmpty()) Component.literal("—") else move?.displayName ?: Component.literal(current)
            if (i % 2 == 1) ImGui.sameLine(0f, 4f * unit)
            cycleLike("##move$i", label, move?.elementalType, moveW) {
                moveSlot = i
                goTo(Page.MOVE)
            }
        }

        ImGui.dummy(0f, 4f * unit)
        val buttonW = 60f * unit
        val total = tableW
        ImGui.setCursorPosX(ImGui.getCursorPosX() + total - buttonW * 2 - 4 * unit)
        if (button(Component.translatable("gui.cancel"), buttonW, "##cancel")) pendingAction = Runnable { onClose() }
        ImGui.sameLine(0f, 4f * unit)
        if (button(Component.translatable("gui.done"), buttonW, "##done", ImGuiButtonStyle.PRIMARY)) pendingAction = Runnable { finish() }
    }

    /** A plain button with the type icon of a move drawn over its left side. */
    private fun cycleLike(id: String, label: Component, type: ElementalType?, width: Float, onClick: () -> Unit) {
        val unit = ImGuiScaling.guiPixel()
        val shown = if (type != null && TypeIcons.hasIcon(type)) Component.literal("   ").append(label) else label
        if (ImGuiButton.of(shown).withSize(width, FIELD_H * unit).withId(id).submit()) onClick()
        if (type != null) {
            TypeIcons.draw(ImGui.getWindowDrawList(), type, ImGui.getItemRectMinX() + 3f * unit,
                ImGui.getItemRectMinY() + (FIELD_H - TypeIcons.SIZE) / 2f * unit, TypeIcons.SIZE * unit)
        }
    }

    private val statKeys: List<Stat> = listOf(Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED)
    private val statLabels = listOf(
        "cobblemon.ui.stats.hp", "cobblemon.ui.stats.atk", "cobblemon.ui.stats.def",
        "cobblemon.ui.stats.sp_atk", "cobblemon.ui.stats.sp_def", "cobblemon.ui.stats.speed"
    )

    private fun statGrid(kind: String, stats: PokemonStats, range: IntRange, totalLimit: Int, width: Float, unit: Float) {
        val sum = statKeys.sumOf { stats[it] ?: 0 }
        val title = Component.empty().append(Component.translatable("cobblemon.ui.stats.$kind").withStyle(ChatFormatting.BOLD))
        if (kind == "evs") title.append(Component.literal("  $sum/$totalLimit"))
        text(title).submit()
        val cellW = (width - 4 * unit) / 2f
        val labelW = 30f * unit
        for (i in statKeys.indices) {
            val stat = statKeys[i]
            if (i % 2 == 1) ImGui.sameLine(0f, 4f * unit)
            ImGui.beginGroup()
            val top = ImGui.getCursorPosY()
            ImGui.setCursorPosY(top + 4f * unit)
            text(Component.translatable(statLabels[i])).submit()
            ImGui.sameLine(labelW)
            ImGui.setCursorPosY(top)
            ImGui.setNextItemWidth(cellW - labelW)
            val buffer = statBuffers.getOrPut("$kind$i") { ImString((stats[stat] ?: 0).toString(), 3) }
            if (ImGuiWidgets.textField("##$kind$i", buffer)) {
                val others = statKeys.sumOf { if (it === stat) 0 else (stats[it] ?: 0) }
                val value = (buffer.get().toIntOrNull() ?: 0).coerceIn(range.first, maxOf(range.first, minOf(range.last, totalLimit - others)))
                stats[stat] = value
                if (buffer.get().isNotEmpty() && buffer.get().toIntOrNull() != value) buffer.set(value.toString())
            }
            ImGui.endGroup()
        }
    }

    // ---- list pages ----

    private fun words(): List<String> = search.get().lowercase(Locale.ROOT).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

    /**
     * Title, search box, a scrolling list of [entries] and a Cancel button. [row] draws one entry in the box at
     * (x, y) of [width]; clicking an entry calls [pick]. [header] draws filters above the list.
     */
    private fun <T : Any> listPage(
        titleKey: String,
        entries: List<T>,
        rowH: Float,
        searchOf: (T) -> String,
        isSelected: (T) -> Boolean,
        row: (ImDrawList, T, Float, Float, Float) -> Unit,
        pick: (T) -> Unit,
        header: (() -> Unit)? = null,
        filter: (T) -> Boolean = { true },
        extraButton: (() -> Unit)? = null
    ) {
        val unit = ImGuiScaling.guiPixel()
        val listW = LIST_W * unit
        val rowPx = rowH * unit
        text(Component.translatable(titleKey).withStyle(ChatFormatting.BOLD)).submit()
        val words = words()
        val shown = entries.filter { entry ->
            filter(entry) && words.all { w -> searchCache.getOrPut(entry) { searchOf(entry).lowercase(Locale.ROOT) }.contains(w) }
        }
        val count = text(Component.literal(shown.size.toString()))
        ImGui.sameLine(maxOf(0f, listW - count.width()))
        count.submit()

        ImGui.setNextItemWidth(listW)
        if (ImGuiWidgets.textField("##search", Component.translatable("npc_assembler.picker.search").string, search)) scroll.reset()
        header?.invoke()
        NpcImGui.gap(unit, 2f)

        val visibleRows = ((minecraft?.window?.guiScaledHeight ?: 240) - 130 - (if (header != null) 40 else 0)).let { (it / rowH).toInt().coerceIn(4, 12) }
        ImGui.pushStyleColor(ImGuiCol.ChildBg, NpcImGui.colorU32(0x30000000))
        if (ImGui.beginChild("##list", listW, visibleRows * rowPx, false, ImGuiWindowFlags.NoScrollWithMouse)) {
            scroll.apply()
            if (shown.isEmpty()) {
                text(Component.translatable("npc_assembler.sound_picker.nothing")).submit()
            } else {
                val availW = ImGui.getContentRegionAvailX()
                val drawList = ImGui.getWindowDrawList()
                ImGuiListClipper.forEach(shown.size, Math.round(rowPx), object : ImListClipperCallback() {
                    override fun accept(index: Int) {
                        val entry = shown[index]
                        val rx = ImGui.getCursorScreenPosX()
                        val ry = ImGui.getCursorScreenPosY()
                        ImGui.pushID(index)
                        val clicked = ImGui.invisibleButton("##row", availW, rowPx)
                        val hovered = ImGui.isItemHovered()
                        if (isSelected(entry)) drawList.addRectFilled(rx, ry, rx + availW, ry + rowPx, NpcImGui.colorU32(0x40FFFFFF))
                        if (hovered) drawList.addRectFilled(rx, ry, rx + availW, ry + rowPx, NpcImGui.colorU32(0x50FFFFFF))
                        row(drawList, entry, rx, ry, availW)
                        if (clicked) pendingAction = Runnable { pick(entry) }
                        ImGui.popID()
                    }
                })
            }
        }
        ImGui.endChild()
        ImGui.popStyleColor()
        NpcImGui.gap(unit, 2f)

        val cancelW = 56f * unit
        extraButton?.invoke()
        ImGui.setCursorPosX(ImGui.getCursorPosX() + maxOf(0f, listW - cancelW))
        if (button(Component.translatable("gui.cancel"), cancelW, "##list_cancel")) pendingAction = Runnable { back() }
    }

    private fun speciesPage(unit: Float) {
        val species = PokemonSpecies.species.sortedBy { it.nationalPokedexNumber }
        listPage(
            "npc_assembler_cobblemon.editor.start_battle.pick_species", species, SPECIES_ROW_H,
            { it.resourceIdentifier.toString() + " " + it.name + " " + it.nationalPokedexNumber },
            { it.resourceIdentifier.toString() == working.species || it.resourceIdentifier.path == working.species },
            { dl, entry, x, y, w ->
                ImGuiCanvas.draw(dl, x, y, 38f * unit, SPECIES_ROW_H * unit) { g, _, _ ->
                    PokemonIcons.drawSpecies(g, entry.resourceIdentifier, 19, -4, 26f, 0f)
                }
                text(Component.literal(PokemonIcons.speciesDisplayName(entry))).draw(dl, x + 42 * unit, y + 14 * unit)
                val number = text(Component.literal("#" + entry.nationalPokedexNumber.toString().padStart(4, '0')), subText())
                number.draw(dl, x + w - 4 * unit - number.width(), y + 14 * unit)
            },
            { entry ->
                working.species = entry.resourceIdentifier.toString()
                if (working.form != null && entry.forms.none { it.formOnlyShowdownId().equals(working.form, true) }) working.form = null
                if (working.ability != null && working.ability !in formAbilities()) working.ability = null
                if (quickSpecies) finish() else goTo(Page.EDITOR)
            }
        )
    }

    private fun formPage(unit: Float) {
        val species = currentSpecies() ?: return goTo(Page.EDITOR)
        listPage(
            "npc_assembler_cobblemon.editor.start_battle.pick_form", PokemonIcons.forms(species), SPECIES_ROW_H,
            { "${it.name} ${it.formOnlyShowdownId()} ${PokemonIcons.formName(species, it).string}" },
            { PokemonIcons.formValue(species, it) == (working.form ?: "") },
            { dl, entry, x, y, _ ->
                ImGuiCanvas.draw(dl, x, y, 38f * unit, SPECIES_ROW_H * unit) { g, _, _ ->
                    PokemonIcons.drawForm(g, species, entry, 19, -4, 26f, 0f)
                }
                text(PokemonIcons.formName(species, entry)).draw(dl, x + 42 * unit, y + 14 * unit)
            },
            { entry ->
                working.form = PokemonIcons.formValue(species, entry).ifEmpty { null }
                if (working.ability != null && working.ability !in formAbilities()) working.ability = null
                goTo(Page.EDITOR)
            }
        )
    }

    private fun movePage(unit: Float) {
        val types = TypeIcons.types()
        val categories = TypeIcons.categories()
        val hasMove = !working.moves?.getOrNull(moveSlot).isNullOrEmpty()
        listPage(
            "npc_assembler_cobblemon.editor.start_battle.pick_move", Moves.all().sortedBy { it.name }, MOVE_ROW_H,
            { "${it.name} ${it.displayName.string} ${it.elementalType.displayName.string} ${it.damageCategory.displayName.string}" },
            { it.name == working.moves?.getOrNull(moveSlot) },
            { dl, entry: MoveTemplate, x, y, w ->
                TypeIcons.draw(dl, entry.elementalType, x + 2 * unit, y + 1 * unit, TypeIcons.SIZE * unit)
                val categoryX = x + (2 + TypeIcons.SIZE + 2) * unit
                TypeIcons.drawCategory(dl, entry.damageCategory, categoryX, y + 3 * unit, 12 * unit, 8 * unit)
                val nameX = categoryX + 16 * unit
                val type = text(entry.elementalType.displayName, subText())
                val typeX = x + w - 4 * unit - type.width()
                text(entry.displayName).scrolling(maxOf(10f * unit, typeX - 6 * unit - nameX)).draw(dl, nameX, y + 3 * unit)
                type.draw(dl, typeX, y + 3 * unit)
            },
            { entry ->
                val moves = (working.moves ?: emptyList()).toMutableList()
                while (moves.size <= moveSlot) moves.add("")
                moves[moveSlot] = entry.name
                working.moves = moves
                goTo(Page.EDITOR)
            },
            header = {
                tabRow("types", unit, types.size, { i -> TabInfo(types[i].displayName, moveType == types[i]) },
                    { dl, i, x, y, size, alpha -> TypeIcons.draw(dl, types[i], x, y, size, alpha) }) { i -> moveType = if (i < 0) null else types[i] }
                tabRow("categories", unit, categories.size, { i -> TabInfo(categories[i].displayName, moveCategory?.name == categories[i].name) },
                    { dl, i, x, y, size, alpha -> TypeIcons.drawCategory(dl, categories[i], x, y + size / 4f, size, size / 2f, alpha) }) { i ->
                    moveCategory = if (i < 0) null else categories[i]
                }
            },
            filter = { (moveType == null || it.elementalType == moveType) && (moveCategory == null || it.damageCategory.name == moveCategory!!.name) },
            extraButton = if (hasMove) ({
                if (button(Component.translatable("npc_assembler_cobblemon.editor.start_battle.remove_move"), 56f * unit, "##remove_move", ImGuiButtonStyle.DANGER)) {
                    pendingAction = Runnable {
                        val moves = (working.moves ?: emptyList()).toMutableList()
                        if (moveSlot < moves.size) moves[moveSlot] = ""
                        working.moves = moves.filter { it.isNotEmpty() }.ifEmpty { null }
                        goTo(Page.EDITOR)
                    }
                }
                ImGui.sameLine(0f, 4f * unit)
            }) else null
        )
    }

    private class TabInfo(val name: Component, val selected: Boolean)

    /** One row of tabs: "All" (index -1) and one icon tab per entry. */
    private fun tabRow(
        id: String, unit: Float, count: Int, info: (Int) -> TabInfo,
        icon: (ImDrawList, Int, Float, Float, Float, Float) -> Unit, select: (Int) -> Unit
    ) {
        val dl = ImGui.getWindowDrawList()
        val h = TAB_H * unit
        var anySelected = false
        for (i in 0 until count) if (info(i).selected) anySelected = true
        // each row has its own ID scope: with the same tab IDs, the category tabs were the type tabs' first buttons
        ImGui.pushID(id)
        for (i in -1 until count) {
            val w = (if (i < 0) ALL_TAB_W else TAB_W) * unit
            if (i >= 0) ImGui.sameLine(0f, 1f * unit)
            val x = ImGui.getCursorScreenPosX()
            val y = ImGui.getCursorScreenPosY()
            ImGui.pushID(i + 1)
            val clicked = ImGui.invisibleButton("##tab", w, h)
            val hovered = ImGui.isItemHovered()
            ImGui.popID()
            val selected = if (i < 0) !anySelected else info(i).selected
            dl.addRectFilled(x, y, x + w, y + h, NpcImGui.colorU32(if (selected) 0x90FFFFFF.toInt() else if (hovered) 0x50FFFFFF else 0x30000000))
            val alpha = if (selected || hovered) 1f else 0.6f
            if (i < 0) {
                val all = text(Component.translatable("npc_assembler_cobblemon.editor.picker.all"))
                all.draw(dl, x + (w - all.width()) / 2f, y + (h - all.height()) / 2f)
                if (hovered) ImGuiWidgets.tooltip(Component.translatable("npc_assembler_cobblemon.editor.picker.all"))
            } else {
                val size = minOf(TypeIcons.SIZE.toFloat(), TAB_W - 2) * unit
                icon(dl, i, x + (w - size) / 2f, y + (h - size) / 2f, size, alpha)
                if (hovered) ImGuiWidgets.tooltip(info(i).name)
            }
            if (clicked) {
                select(i)
                scroll.reset()
            }
        }
        ImGui.popID()
    }

    // ---- nature table ----

    private val natureStats: List<Stat> = listOf(Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED)
    private val natureKeys = listOf("attack", "defence", "special_attack", "special_defence", "speed")
    private val natureColors = intArrayOf(0xD03434, 0xB38600, 0x2F62D8, 0x2E8B3A, 0xB032B0)

    private val natureGrid: Array<Array<com.cobblemon.mod.common.pokemon.Nature?>> by lazy {
        val grid = Array(natureStats.size) { arrayOfNulls<com.cobblemon.mod.common.pokemon.Nature>(natureStats.size) }
        for (nature in Natures.all()) {
            val raised = nature.increasedStat
            val lowered = nature.decreasedStat
            val row: Int
            val column: Int
            if (raised != null && lowered != null) {
                row = natureStats.indexOf(raised)
                column = natureStats.indexOf(lowered)
            } else {
                row = NEUTRAL.indexOf(nature.name.path)
                column = row
            }
            if (row >= 0 && column >= 0 && grid[row][column] == null) grid[row][column] = nature
        }
        grid
    }

    private fun statName(i: Int): Component = Component.translatable("cobblemon.stat.${natureKeys[i]}.name")

    private fun naturePage(unit: Float) {
        text(Component.translatable("npc_assembler_cobblemon.editor.start_battle.pick_nature").withStyle(ChatFormatting.BOLD)).submit()
        val dl = ImGui.getWindowDrawList()
        val labelW = (0 until 5).maxOf { text(Component.literal("+").append(statName(it))).width() } + 8 * unit
        val cellW = maxOf(
            (0 until 5).maxOf { text(Component.literal("−").append(statName(it))).width() },
            natureGrid.flatten().filterNotNull().maxOfOrNull { text(Component.translatable(it.displayName)).width() } ?: 0f
        ) + 10 * unit
        val cellH = 16f * unit
        val originX = ImGui.getCursorScreenPosX()
        // column headers
        for (i in 0 until 5) {
            val header = text(Component.literal("−").append(statName(i)), natureColors[i])
            ImGui.setCursorScreenPos(originX + labelW + i * cellW + (cellW - header.width()) / 2f, ImGui.getCursorScreenPosY())
            header.submit()
            if (i < 4) ImGui.sameLine()
        }
        val current = working.nature?.substringAfter(':')
        for (row in 0 until 5) {
            val y = ImGui.getCursorScreenPosY()
            val label = text(Component.literal("+").append(statName(row)), natureColors[row])
            ImGui.setCursorScreenPos(originX, y + (cellH - label.height()) / 2f)
            label.submit()
            for (column in 0 until 5) {
                val nature = natureGrid[row][column]
                val x = originX + labelW + column * cellW
                ImGui.setCursorScreenPos(x, y)
                ImGui.pushID(row * 5 + column)
                val clicked = ImGui.invisibleButton("##nature", cellW, cellH)
                val hovered = ImGui.isItemHovered()
                ImGui.popID()
                if (nature == null) continue
                if (nature.name.path.equals(current, true)) dl.addRectFilled(x, y, x + cellW, y + cellH, NpcImGui.colorU32(0x90FFFFFF.toInt()))
                else if (hovered) dl.addRectFilled(x, y, x + cellW, y + cellH, NpcImGui.colorU32(0x50FFFFFF))
                val name = text(Component.translatable(nature.displayName))
                name.draw(dl, x + (cellW - name.width()) / 2f, y + (cellH - name.height()) / 2f)
                if (clicked) pendingAction = Runnable {
                    working.nature = nature.name.path
                    goTo(Page.EDITOR)
                }
            }
        }
        ImGui.dummy(0f, 4f * unit)
        if (button(Component.translatable("npc_assembler_cobblemon.editor.start_battle.random_nature"), 80f * unit, "##nature_none")) {
            pendingAction = Runnable {
                working.nature = null
                goTo(Page.EDITOR)
            }
        }
        ImGui.sameLine(0f, 4f * unit)
        if (button(Component.translatable("gui.cancel"), 56f * unit, "##nature_cancel")) pendingAction = Runnable { goTo(Page.EDITOR) }
    }

    private companion object {
        const val FIELD_H = 18
        const val PREVIEW_W = 84f
        const val PREVIEW_H = 128f
        const val PREVIEW_SCALE = 55f
        const val PREVIEW_TOP = 12
        const val COL_W = 140f
        const val COLUMN_GAP = 8f
        const val EV_TOTAL = 510
        const val IV_TOTAL = 186
        const val LIST_W = 340f
        const val SPECIES_ROW_H = 36f
        const val MOVE_ROW_H = 14f
        const val TAB_H = 16f
        const val TAB_W = 16f
        const val ALL_TAB_W = 26f
        val NEUTRAL = listOf("hardy", "docile", "bashful", "quirky", "serious")
    }
}

/** Draws pokemon models into ImGui through a canvas. */
object ImGuiCanvasHelper {
    /** The pokemon in [properties] in the box at (x, y), true when it had a species to draw. */
    fun pokemon(
        dl: ImDrawList, x: Float, y: Float, w: Float, h: Float, properties: PokemonProperties,
        centerX: Float, topY: Int, scale: Float, state: FloatingState = FloatingState()
    ): Boolean {
        var drawn = false
        ImGuiCanvas.draw(dl, x, y, w, h) { graphics, _, _ ->
            drawn = PokemonIcons.drawPokemon(graphics, properties, centerX.toInt(), topY, scale, 0f, state)
        }
        return drawn
    }
}
