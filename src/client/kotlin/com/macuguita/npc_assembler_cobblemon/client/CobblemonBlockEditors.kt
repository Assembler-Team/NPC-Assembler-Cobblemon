@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.client

import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.macuguita.npc_assembler_cobblemon.BattleHelper
import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.client.team.PokemonEditorScreen
import com.macuguita.npc_assembler_cobblemon.client.team.SpeciesPickerScreen
import com.macuguita.npc_assembler_cobblemon.client.team.TeamRowWidget
import com.macuguita.npc_assembler_cobblemon.program.RunMolangProgram
import com.macuguita.npc_assembler_cobblemon.program.StartBattleProgram
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.api.NpcProgram
import net.to0pa.npc_assembler.client.api.BlockEditor
import net.to0pa.npc_assembler.client.api.BlockEditors
import net.to0pa.npc_assembler.client.api.BlockPanel
import net.to0pa.npc_assembler.client.impl.Theme
import net.to0pa.npc_assembler.client.impl.editor.EditorScreen
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin
import net.to0pa.npc_assembler.client.impl.editor.TextEditorScreen

object CobblemonBlockEditors {
    private const val ROW_H = 26
    private const val ICON = 16
    private const val FIELD_H = 16
    private const val GAP = 4

    private const val MAX_TEAM = 6
    private const val MOLANG_BOX_H = 70

    fun register() {
        BlockEditors.register(CobblemonBlocks.START_BATTLE, object : BlockEditor<StartBattleProgram> {
            override fun summary(block: StartBattleProgram, program: NpcProgram): String =
                Component.translatable("npc_assembler_cobblemon.editor.start_battle.summary", BattleHelper.splitTeam(block.team).size).string

            override fun warning(block: StartBattleProgram, program: NpcProgram): Boolean =
                BattleHelper.splitTeam(block.team).isEmpty()

            override fun buildPanel(panel: BlockPanel, block: StartBattleProgram) = buildBattlePanel(panel, block)
        })

        BlockEditors.register(CobblemonBlocks.RUN_MOLANG, object : BlockEditor<RunMolangProgram> {
            override fun summary(block: RunMolangProgram, program: NpcProgram): String {
                val text = block.expression.replace('\n', ' ')
                return if (text.length > 24) text.substring(0, 24) + "..." else text
            }

            override fun warning(block: RunMolangProgram, program: NpcProgram): Boolean = block.expression.isBlank()

            override fun buildPanel(panel: BlockPanel, block: RunMolangProgram) = buildMolangPanel(panel, block)
        })
    }

    private var editor: EditorScreen? = null

    private fun editorScreen(): EditorScreen {
        val current = Minecraft.getInstance().screen
        if (current is EditorScreen) editor = current
        return editor ?: throw IllegalStateException("start_battle panel built outside the editor")
    }

    private fun buildBattlePanel(panel: BlockPanel, block: StartBattleProgram) {
        val editor = editorScreen()
        val width = panel.contentWidth()

        fun reparse(): MutableList<PokemonProperties> = BattleHelper.teamEntries(block.team).toMutableList()
        fun save(entries: List<PokemonProperties>) {
            block.team = BattleHelper.entriesToTeam(entries)
            panel.changed()
        }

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
        panel.toggle(
            "npc_assembler_cobblemon.editor.start_battle.skip_confirmation",
            block.skipConfirmation
        ) { value ->
            panel.beforeChange()
            block.skipConfirmation = value
            panel.changed()
        }
        panel.space(GAP)

        val team = BattleHelper.teamEntries(block.team)
        panel.category("npc_assembler_cobblemon.editor.start_battle.team_title")
        if (team.isEmpty()) {
            panel.label(Component.translatable("npc_assembler_cobblemon.editor.start_battle.no_pokemon"))
        }
        team.forEachIndexed { index, entry ->
            val rowY = panel.cursorY()
            if (index > 0) {
                val lineY = rowY - 2
                panel.draw { graphics ->
                    graphics.fill(panel.left(), lineY, panel.left() + width, lineY + 1, (Theme.get().panelText and 0xFFFFFF) or 0x40000000)
                }
            }
            val buttonY = rowY + (ROW_H - ICON) / 2
            panel.widget(EditorSkin.IconButton("close", panel.left() + width - ICON, buttonY, ICON,
                Component.translatable("npc_assembler_cobblemon.editor.start_battle.remove")) {
                panel.beforeChange()
                val entries = reparse(); entries.removeAt(index); save(entries); panel.rebuild()
            }, 0)
            panel.widget(TeamRowWidget(panel.left(), rowY, width - ICON - 4, ROW_H, entry, {
                Minecraft.getInstance().setScreen(SpeciesPickerScreen(editor, { id ->
                    panel.beforeChange()
                    val entries = reparse(); entries[index].species = id; save(entries); panel.rebuild()
                }, { }))
            }, {
                Minecraft.getInstance().setScreen(PokemonEditorScreen(editor, PokemonProperties.parse(entry.asString()), { newProps ->
                    panel.beforeChange()
                    val entries = reparse(); entries[index] = newProps; save(entries); panel.rebuild()
                }, { }))
            }), ROW_H + GAP)
        }

        val add = EditorSkin.SkinnedButton("button_blue", panel.left(), panel.cursorY(), width, FIELD_H + 2,
            Component.translatable("npc_assembler_cobblemon.editor.start_battle.add_pokemon")) {
            panel.beforeChange()
            val entries = reparse()
            entries.add(PokemonProperties.parse(StartBattleProgram.DEFAULT_TEAM))
            save(entries)
            panel.rebuild()
        }
        add.active = team.size < MAX_TEAM
        panel.widget(add, FIELD_H + 2 + GAP)

        panel.category("npc_assembler_cobblemon.editor.start_battle.advanced")
        panel.button(Component.translatable("npc_assembler_cobblemon.editor.start_battle.edit_team_text")) {
            Minecraft.getInstance().setScreen(TextEditorScreen(editor, block.team, 4096) { value ->
                panel.beforeChange()
                block.team = value
                panel.changed()
                panel.rebuild()
            })
        }
    }

    private fun buildMolangPanel(panel: BlockPanel, block: RunMolangProgram) {
        panel.caption("npc_assembler_cobblemon.editor.run_molang.expression")
        val box = EditorSkin.Area(panel.font(), panel.left(), panel.cursorY(), panel.contentWidth(), MOLANG_BOX_H,
            Component.translatable("npc_assembler_cobblemon.editor.run_molang.hint"), Component.empty())
        box.setCharacterLimit(2048)
        box.value = block.expression
        box.setValueListener { value ->
            block.expression = value
            panel.changed()
        }
        panel.widget(box, MOLANG_BOX_H + GAP + 10)
        panel.label(Component.translatable("npc_assembler_cobblemon.editor.run_molang.help"))
    }
}