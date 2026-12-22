@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client

import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.macuguita.assembler_core.client.api.ImGuiScaling
import com.macuguita.assembler_core.client.api.render.ImGuiCanvas
import com.macuguita.assembler_core.client.api.render.ImGuiText
import com.macuguita.assembler_core.client.api.widget.ImGuiIcon
import com.macuguita.assembler_core.client.api.widget.ImGuiWidgets
import com.macuguita.imgui.ImGui
import com.macuguita.npc_assembler_cobblemon.BattleHelper
import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.CobblemonFunctions
import com.macuguita.npc_assembler_cobblemon.NPCAssemblerCobblemonCommon
import com.macuguita.npc_assembler_cobblemon.PokemonValues
import com.macuguita.npc_assembler_cobblemon.client.team.PokemonIcons
import com.macuguita.npc_assembler_cobblemon.client.team.PokemonScreen
import com.macuguita.npc_assembler_cobblemon.program.GrabPokemonValue
import com.macuguita.npc_assembler_cobblemon.program.PokemonHasValue
import com.macuguita.npc_assembler_cobblemon.program.PokemonLevelValue
import com.macuguita.npc_assembler_cobblemon.program.PokemonNameValue
import com.macuguita.npc_assembler_cobblemon.program.PokemonValue
import com.macuguita.npc_assembler_cobblemon.program.RunMolangProgram
import com.macuguita.npc_assembler_cobblemon.program.StartBattleProgram
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.to0pa.npc_assembler.api.block.BlockKind
import net.to0pa.npc_assembler.api.block.ExternalSetting
import net.to0pa.npc_assembler.api.block.NpcProgram
import net.to0pa.npc_assembler.client.api.BlockEditor
import net.to0pa.npc_assembler.client.api.BlockEditors
import net.to0pa.npc_assembler.client.api.BlockPanel
import net.to0pa.npc_assembler.client.impl.editor.EditorScreen
import net.to0pa.npc_assembler.client.impl.editor.Inspector
import net.to0pa.npc_assembler.client.impl.editor.NpcImGui
import net.to0pa.npc_assembler.client.impl.editor.TextEditorScreen
import net.to0pa.npc_assembler.impl.theme.Theme

object CobblemonBlockEditors {
    private const val ROW_H = 26f
    private const val PORTRAIT_W = 26f
    private const val ICON = 16f
    private const val COIN_ROOM = 14f
    private const val GAP = 4f

    private val VALUE_TEXTURE: ResourceLocation = NPCAssemblerCobblemonCommon.id("textures/gui/editor/block_pokemon_value.png")

    // NPC Assembler's own skins in the colour of the value type each block returns: Number (red), Text (green), Logic (blue)
    private val LEVEL_TEXTURE: ResourceLocation = ResourceLocation.fromNamespaceAndPath("npc_assembler", "textures/gui/editor/block_calculation_value.png")
    private val NAME_TEXTURE: ResourceLocation = ResourceLocation.fromNamespaceAndPath("npc_assembler", "textures/gui/editor/block_convert_text_value.png")
    private val HAS_TEXTURE: ResourceLocation = ResourceLocation.fromNamespaceAndPath("npc_assembler", "textures/gui/editor/block_is_empty_value.png")

    fun register() {
        BlockEditors.register(CobblemonBlocks.START_BATTLE, object : BlockEditor<StartBattleProgram> {
            override fun summary(block: StartBattleProgram, program: NpcProgram?): String =
                Component.translatable("npc_assembler_cobblemon.editor.start_battle.summary", block.members().size).string

            override fun warning(block: StartBattleProgram, program: NpcProgram?): Boolean =
                block.members().isEmpty() && (0 until CobblemonFunctions.MAX_TEAM).none { block.isExternal(StartBattleProgram.pokemonSetting(it).key()) }

            override fun buildPanel(panel: BlockPanel, block: StartBattleProgram) = buildBattlePanel(panel, block)
        })

        BlockEditors.register(CobblemonBlocks.RUN_MOLANG, object : BlockEditor<RunMolangProgram> {
            override fun summary(block: RunMolangProgram, program: NpcProgram?): String {
                val text = block.expression.replace('\n', ' ')
                return if (text.length > 24) text.substring(0, 24) + "..." else text
            }

            override fun warning(block: RunMolangProgram, program: NpcProgram?): Boolean =
                block.expression.isBlank() && !block.isExternal(RunMolangProgram.EXPRESSION_SETTING.key())

            override fun buildPanel(panel: BlockPanel, block: RunMolangProgram) = buildMolangPanel(panel, block)
        })

        BlockEditors.register(CobblemonBlocks.POKEMON_VALUE, object : BlockEditor<PokemonValue> {
            override fun texture(kind: BlockKind): ResourceLocation = VALUE_TEXTURE

            override fun summary(block: PokemonValue, program: NpcProgram?): String = describe(block.properties)

            override fun buildPanel(panel: BlockPanel, block: PokemonValue) = buildPokemonValuePanel(panel, block)
        })

        BlockEditors.register(CobblemonBlocks.GRAB_POKEMON_VALUE, object : BlockEditor<GrabPokemonValue> {
            override fun texture(kind: BlockKind): ResourceLocation = VALUE_TEXTURE

            override fun summary(block: GrabPokemonValue, program: NpcProgram?): String =
                Component.translatable("npc_assembler_cobblemon.editor.grab_pokemon.summary", block.slot).string

            override fun buildPanel(panel: BlockPanel, block: GrabPokemonValue) = buildGrabPanel(panel, block)
        })

        BlockEditors.register(CobblemonBlocks.POKEMON_LEVEL_VALUE, object : BlockEditor<PokemonLevelValue> {
            override fun texture(kind: BlockKind): ResourceLocation = LEVEL_TEXTURE

            override fun buildPanel(panel: BlockPanel, block: PokemonLevelValue) {
                panel.label(Component.translatable("npc_assembler_cobblemon.editor.pokemon_level.help"))
            }
        })

        BlockEditors.register(CobblemonBlocks.POKEMON_NAME_VALUE, object : BlockEditor<PokemonNameValue> {
            override fun texture(kind: BlockKind): ResourceLocation = NAME_TEXTURE

            override fun buildPanel(panel: BlockPanel, block: PokemonNameValue) {
                panel.label(Component.translatable("npc_assembler_cobblemon.editor.pokemon_name.help"))
            }
        })

        BlockEditors.register(CobblemonBlocks.POKEMON_HAS_VALUE, object : BlockEditor<PokemonHasValue> {
            override fun texture(kind: BlockKind): ResourceLocation = HAS_TEXTURE

            override fun buildPanel(panel: BlockPanel, block: PokemonHasValue) {
                panel.toggle("npc_assembler_cobblemon.editor.pokemon_has.include_properties", block.includeProperties) { value ->
                    panel.beforeChange()
                    block.includeProperties = value
                    panel.changed()
                }
                panel.label(Component.translatable(
                    if (block.includeProperties) "npc_assembler_cobblemon.editor.pokemon_has.help_properties"
                    else "npc_assembler_cobblemon.editor.pokemon_has.help"
                ))
            }
        })
    }

    private fun describe(properties: String): String {
        val parsed = PokemonValues.parse(properties) ?: return "?"
        return Component.translatable("npc_assembler_cobblemon.editor.pokemon_value.summary",
            PokemonIcons.displayName(parsed), parsed.level ?: 50).string
    }

    // ---- the external coin of a custom row: Inspector draws it itself for its own fields, but keeps it private ----

    private val coinMethod by lazy {
        Inspector::class.java.getDeclaredMethod("drawExternalCoin", ExternalSetting::class.java, java.lang.Float.TYPE)
            .apply { isAccessible = true }
    }

    private fun coin(panel: BlockPanel, setting: ExternalSetting<*>, height: Float) {
        if (panel is Inspector) {
            try {
                coinMethod.invoke(panel, setting, height)
            } catch (e: ReflectiveOperationException) {
                NPCAssemblerCobblemonCommon.LOGGER.warn("Cannot draw the external coin", e)
            }
        }
    }

    private fun openLater(screen: net.minecraft.client.gui.screens.Screen) {
        Minecraft.getInstance().tell { Minecraft.getInstance().setScreen(screen) }
    }

    private fun editorScreen(): EditorScreen? = Minecraft.getInstance().screen as? EditorScreen

    private fun openPokemon(properties: String, quickSpecies: Boolean, onDone: (String) -> Unit) {
        val editor = editorScreen() ?: return
        val parsed = PokemonValues.parse(properties) ?: PokemonProperties.parse(StartBattleProgram.DEFAULT_TEAM)
        openLater(PokemonScreen(editor, parsed, quickSpecies) { onDone(BattleHelper.entriesToTeam(listOf(it))) })
    }

    // ---- Start battle ----

    private fun buildBattlePanel(panel: BlockPanel, block: StartBattleProgram) {
        panel.external(StartBattleProgram.FORMAT_SETTING.key())
        panel.choice(
            "npc_assembler_cobblemon.editor.start_battle.format_label",
            BattleHelper.BATTLE_FORMATS,
            block.format,
            { Component.translatable("npc_assembler_cobblemon.editor.start_battle.formats." + it) },
            { value ->
                panel.beforeChange()
                block.format = value
                panel.changed()
            }
        )
        panel.space(GAP)
        panel.external(StartBattleProgram.SKIP_SETTING.key())
        panel.toggle("npc_assembler_cobblemon.editor.start_battle.skip_confirmation", block.skipConfirmation) { value ->
            panel.beforeChange()
            block.skipConfirmation = value
            panel.changed()
        }
        panel.space(GAP)

        panel.category("npc_assembler_cobblemon.editor.start_battle.team_title")
        val members = block.members()
        if (members.isEmpty()) {
            panel.label(Component.translatable("npc_assembler_cobblemon.editor.start_battle.no_pokemon"))
        }
        // the slots of the team that are external, even past the members the block has
        val shownRows = maxOf(members.size, (0 until CobblemonFunctions.MAX_TEAM).filter { block.isExternal(StartBattleProgram.pokemonSetting(it).key()) }.maxOfOrNull { it + 1 } ?: 0)
        for (index in 0 until shownRows) {
            panel.custom { memberRow(panel, block, index, members.getOrNull(index)) }
        }
        if (shownRows < CobblemonFunctions.MAX_TEAM) {
            panel.button(Component.translatable("npc_assembler_cobblemon.editor.start_battle.add_pokemon")) {
                panel.beforeChange()
                block.addMember(StartBattleProgram.DEFAULT_TEAM)
                panel.changed()
                panel.rebuild()
            }
        }

        panel.category("npc_assembler_cobblemon.editor.start_battle.advanced")
        panel.button(Component.translatable("npc_assembler_cobblemon.editor.start_battle.edit_team_text")) {
            val editor = editorScreen() ?: return@button
            openLater(TextEditorScreen(editor, block.team, 4096) { value ->
                panel.beforeChange()
                block.team = value
                panel.changed()
                panel.rebuild()
            })
        }
    }

    private fun memberRow(panel: BlockPanel, block: StartBattleProgram, index: Int, member: String?) {
        val unit = ImGuiScaling.guiPixel()
        val setting = StartBattleProgram.pokemonSetting(index)
        val locked = block.input(setting.key()) != null
        val dl = ImGui.getWindowDrawList()
        val rowH = ROW_H * unit
        // a narrow inspector must not give negative widths: ImGui asserts (and kills the game) on them
        val bodyW = maxOf(ImGui.getContentRegionAvailX() - (COIN_ROOM + ICON + GAP) * unit, (PORTRAIT_W + 8) * unit)
        val x = ImGui.getCursorScreenPosX()
        val y = ImGui.getCursorScreenPosY()
        val parsed = member?.let { PokemonValues.parse(it) }

        if (index > 0) {
            dl.addRectFilled(x, y - 2 * unit, x + bodyW + (ICON + GAP) * unit, y - 2 * unit + 1, NpcImGui.colorU32(Theme.get().panelText and 0xFFFFFF, 0.25f))
        }
        ImGui.pushID("member$index")
        val portraitClicked = ImGui.invisibleButton("##portrait", PORTRAIT_W * unit, rowH)
        val portraitHover = ImGui.isItemHovered()
        ImGui.sameLine(0f, 0f)
        val bodyClicked = ImGui.invisibleButton("##body", bodyW - PORTRAIT_W * unit, rowH)
        val bodyHover = ImGui.isItemHovered()

        dl.addRectFilled(x, y, x + PORTRAIT_W * unit, y + rowH, NpcImGui.colorU32(0x40000000))
        if (!locked && portraitHover) dl.addRectFilled(x, y, x + PORTRAIT_W * unit, y + rowH, NpcImGui.colorU32(0x30FFFFFF))
        if (!locked && bodyHover) dl.addRectFilled(x + PORTRAIT_W * unit, y, x + bodyW, y + rowH, NpcImGui.colorU32(0x30FFFFFF))
        val textColor = Theme.get().panelText and 0xFFFFFF
        val textX = x + (PORTRAIT_W + 4) * unit
        if (locked) {
            ImGuiText.of(Component.translatable("npc_assembler_cobblemon.editor.start_battle.from_value"))
                .withColor(textColor).withAlpha(0.6f).draw(dl, textX, y + (ROW_H - 8) / 2f * unit)
        } else if (parsed != null) {
            ImGuiCanvas.draw(dl, x, y, PORTRAIT_W * unit, rowH) { g, _, _ ->
                PokemonIcons.drawPokemon(g, parsed, 13, -3, 18f, 0f)
            }
            ImGuiText.of(Component.literal(PokemonIcons.displayName(parsed))).withColor(textColor)
                .scrolling(maxOf(bodyW - (PORTRAIT_W + 6) * unit, 1f)).draw(dl, textX, y + 4 * unit)
            val level = Component.translatable("cobblemon.label.lv", parsed.level ?: 50).string
            val details = if (parsed.nickname?.string.isNullOrEmpty()) level else "$level  ${PokemonIcons.speciesName(parsed)}"
            ImGuiText.of(Component.literal(details)).withColor(textColor).withAlpha(0.6f).draw(dl, textX, y + 14 * unit)
        } else {
            ImGuiText.of(Component.literal("?")).withColor(textColor).draw(dl, textX, y + (ROW_H - 8) / 2f * unit)
        }

        if (!locked && portraitClicked && member != null) {
            openPokemon(member, true) { edited -> replaceMember(panel, block, index, edited) }
        } else if (!locked && bodyClicked && member != null) {
            openPokemon(member, false) { edited -> replaceMember(panel, block, index, edited) }
        }

        ImGui.sameLine(0f, GAP * unit)
        ImGui.setCursorPosY(ImGui.getCursorPosY() + (ROW_H - ICON) / 2f * unit)
        if (ImGuiWidgets.iconButton(ImGuiIcon.CLOSE, Component.translatable("npc_assembler_cobblemon.editor.start_battle.remove"))) {
            panel.beforeChange()
            block.removeMember(index)
            panel.changed()
            panel.rebuild()
        }
        ImGui.sameLine(0f, GAP * unit)
        coin(panel, setting, ICON * unit)
        ImGui.popID()
    }

    private fun replaceMember(panel: BlockPanel, block: StartBattleProgram, index: Int, edited: String) {
        panel.beforeChange()
        val members = block.members().toMutableList()
        if (index < members.size) members[index] = edited else members.add(edited)
        block.setMembers(members)
        panel.changed()
        panel.rebuild()
    }

    // ---- Run MoLang ----

    private fun buildMolangPanel(panel: BlockPanel, block: RunMolangProgram) {
        panel.external(RunMolangProgram.EXPRESSION_SETTING.key())
        panel.textField("npc_assembler_cobblemon.editor.run_molang.expression", block.expression, RunMolangProgram.MAX_LENGTH) { value ->
            block.expression = value
            panel.changed()
        }
        panel.button(Component.translatable("npc_assembler_cobblemon.editor.run_molang.open_editor")) {
            val editor = editorScreen() ?: return@button
            openLater(TextEditorScreen(editor, block.expression, RunMolangProgram.MAX_LENGTH) { value ->
                panel.beforeChange()
                block.expression = value
                panel.changed()
                panel.rebuild()
            })
        }
        panel.label(Component.translatable("npc_assembler_cobblemon.editor.run_molang.help"))
    }

    // ---- Pokemon value ----

    private fun buildPokemonValuePanel(panel: BlockPanel, block: PokemonValue) {
        panel.custom {
            val unit = ImGuiScaling.guiPixel()
            val parsed = PokemonValues.parse(block.properties)
            val dl = ImGui.getWindowDrawList()
            val rowH = ROW_H * unit
            val x = ImGui.getCursorScreenPosX()
            val y = ImGui.getCursorScreenPosY()
            val width = maxOf(ImGui.getContentRegionAvailX(), (PORTRAIT_W + 8) * unit)
            val clicked = ImGui.invisibleButton("##pokemon_value", width, rowH)
            val hovered = ImGui.isItemHovered()
            dl.addRectFilled(x, y, x + width, y + rowH, NpcImGui.colorU32(if (hovered) 0x50000000 else 0x40000000))
            val textColor = Theme.get().panelText and 0xFFFFFF
            if (parsed != null) {
                ImGuiCanvas.draw(dl, x, y, PORTRAIT_W * unit, rowH) { g, _, _ ->
                    PokemonIcons.drawPokemon(g, parsed, 13, -3, 18f, 0f)
                }
            }
            ImGuiText.of(Component.literal(describe(block.properties))).withColor(textColor)
                .scrolling(maxOf(width - (PORTRAIT_W + 6) * unit, 1f)).draw(dl, x + (PORTRAIT_W + 4) * unit, y + (ROW_H - 8) / 2f * unit)
            if (hovered) ImGuiWidgets.tooltip(Component.translatable("npc_assembler_cobblemon.editor.pokemon_value.edit"))
            if (clicked) {
                openPokemon(block.properties, false) { edited ->
                    panel.beforeChange()
                    block.properties = edited
                    panel.changed()
                    panel.rebuild()
                }
            }
        }
        panel.space(GAP)
        val parsed = PokemonValues.parse(block.properties)
        panel.external(PokemonValue.SPECIES_SETTING.key())
        panel.textField("npc_assembler_cobblemon.editor.pokemon_value.species", parsed?.species ?: "", 100) { value ->
            panel.beforeChange()
            block.setOwnValue(PokemonValue.SPECIES_SETTING, value)
            panel.changed()
        }
        panel.external(PokemonValue.LEVEL_SETTING.key())
        panel.intField("npc_assembler_cobblemon.editor.pokemon_value.level", parsed?.level ?: 50) { value ->
            panel.beforeChange()
            block.setOwnValue(PokemonValue.LEVEL_SETTING, value.toDouble())
            panel.changed()
        }
        panel.external(PokemonValue.NICKNAME_SETTING.key())
        panel.textField("npc_assembler_cobblemon.editor.pokemon_value.nickname", parsed?.nickname?.string ?: "", 32) { value ->
            panel.beforeChange()
            block.setOwnValue(PokemonValue.NICKNAME_SETTING, value)
            panel.changed()
        }
        panel.external(PokemonValue.SHINY_SETTING.key())
        panel.toggle("npc_assembler_cobblemon.editor.pokemon_value.shiny", parsed?.shiny ?: false) { value ->
            panel.beforeChange()
            block.setOwnValue(PokemonValue.SHINY_SETTING, value)
            panel.changed()
        }
    }

    // ---- Grab pokemon ----

    private fun buildGrabPanel(panel: BlockPanel, block: GrabPokemonValue) {
        panel.label(Component.translatable("npc_assembler_cobblemon.editor.grab_pokemon.player_help"))
        panel.space(GAP)
        panel.external(GrabPokemonValue.SLOT_SETTING.key())
        panel.intField("npc_assembler_cobblemon.editor.grab_pokemon.slot", block.slot) { value ->
            panel.beforeChange()
            block.slot = GrabPokemonValue.clampSlot(value)
            panel.changed()
        }
        panel.label(Component.translatable("npc_assembler_cobblemon.editor.grab_pokemon.help"))
    }
}
