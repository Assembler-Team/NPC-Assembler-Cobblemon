package com.macuguita.npc_assembler_cobblemon.client

import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.macuguita.npc_assembler_cobblemon.BattleHelper
import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.client.team.MovePickerScreen
import com.macuguita.npc_assembler_cobblemon.client.team.NicknamePickerScreen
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
import net.to0pa.npc_assembler.client.impl.editor.EditorScreen

object CobblemonBlockEditors {
    private const val ROW_W = 198
    private const val ROW_H = 26

    fun register() {
        BlockEditors.register(CobblemonBlocks.START_BATTLE, object : BlockEditor<StartBattleProgram> {
            override fun summary(block: StartBattleProgram, program: NpcProgram): String =
                "${BattleHelper.splitTeam(block.team).size} pokemon"

            override fun warning(block: StartBattleProgram, program: NpcProgram): Boolean =
                BattleHelper.splitTeam(block.team).isEmpty()

            override fun buildPanel(panel: BlockPanel, block: StartBattleProgram) {
                val editor = Minecraft.getInstance().screen as EditorScreen

                fun reparse(): MutableList<PokemonProperties> = BattleHelper.teamEntries(block.team).toMutableList()
                fun save(entries: List<PokemonProperties>) {
                    block.team = BattleHelper.entriesToTeam(entries)
                    panel.changed()
                }

                BattleHelper.teamEntries(block.team).forEachIndexed { index, entry ->
                    val row = TeamRowWidget(panel.left(), panel.cursorY(), ROW_W, ROW_H, entry, object : TeamRowWidget.Actions {
                        override fun onPickSpecies() {
                            Minecraft.getInstance().setScreen(SpeciesPickerScreen(editor, { id ->
                                val entries = reparse(); entries[index].species = id; save(entries); panel.rebuild()
                            }, { }))
                        }
                        override fun onEditNickname() {
                            Minecraft.getInstance().setScreen(NicknamePickerScreen(editor, entry.nickname?.string ?: "", { nick ->
                                val entries = reparse()
                                entries[index].nickname = if (nick.isEmpty()) null else Component.literal(nick)
                                save(entries); panel.rebuild()
                            }, { }))
                        }
                        override fun onEdit() {
                            Minecraft.getInstance().setScreen(PokemonEditorScreen(editor, PokemonProperties.parse(entry.asString()), { newProps ->
                                val entries = reparse(); entries[index] = newProps; save(entries); panel.rebuild()
                            }, { }))
                        }
                        override fun onRemove() {
                            panel.beforeChange()
                            val entries = reparse(); entries.removeAt(index); save(entries); panel.rebuild()
                        }
                    })
                    panel.widget(row, ROW_H)
                    panel.space(2)
                }

                panel.button(Component.translatable("npc_assembler_cobblemon.editor.start_battle.add_pokemon")) {
                    panel.beforeChange()
                    val entries = reparse()
                    entries.add(PokemonProperties.parse(StartBattleProgram.DEFAULT_TEAM))
                    save(entries)
                    panel.rebuild()
                }

                panel.space(4)
                panel.displayTextField("npc_assembler_cobblemon.editor.start_battle.team", block.team, 4096) { value ->
                    block.team = value
                    panel.changed()
                }
            }
        })

        BlockEditors.register(CobblemonBlocks.RUN_MOLANG, object : BlockEditor<RunMolangProgram> {
            override fun summary(block: RunMolangProgram, program: NpcProgram): String {
                val text = block.expression.replace('\n', ' ')
                return if (text.length > 24) text.substring(0, 24) + "..." else text
            }

            override fun buildPanel(panel: BlockPanel, block: RunMolangProgram) {
                panel.textField("npc_assembler_cobblemon.editor.run_molang.expression", block.expression, 2048) { value ->
                    block.expression = value
                }
            }
        })
    }
}