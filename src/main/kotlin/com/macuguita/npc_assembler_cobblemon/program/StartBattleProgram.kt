package com.macuguita.npc_assembler_cobblemon.program

import com.cobblemon.mod.common.api.battles.model.PokemonBattle
import com.macuguita.npc_assembler_cobblemon.BattleHelper
import com.macuguita.npc_assembler_cobblemon.BattleTracker
import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.NPCAssemblerCobblemonCommon
import net.minecraft.network.chat.Component
import net.to0pa.npc_assembler.api.BlockContext
import net.to0pa.npc_assembler.api.BlockKind
import net.to0pa.npc_assembler.api.BlockOutput
import net.to0pa.npc_assembler.api.BlockResult
import net.to0pa.npc_assembler.api.Program
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput

class StartBattleProgram(id: String?, team: String) : Program(id) {
    enum class Output : BlockOutput {
        WIN, LOSE;

        override fun index(): Int = ordinal
    }

    var team: String = team

    val branches: List<MutableList<Program>> = listOf(mutableListOf(), mutableListOf())

    override fun kind(): BlockKind = CobblemonBlocks.START_BATTLE

    override fun branchCount(): Int = 2

    override fun branch(index: Int): MutableList<Program> = branches[index]

    override fun branchKey(index: Int): String = KEYS[index]

    override fun branchLabel(index: Int): Component =
        Component.translatable("npc_assembler_cobblemon.editor.branch.${LABELS[index]}")

    override fun run(context: BlockContext): BlockResult {
        val state = context.data(BattleTracker.STATE_KEY) { BattleTracker.BattleState() }
        if (!state.started) {
            state.started = true
            context.server().execute {
                if (context.isFinished) return@execute
                val started = BattleHelper.startBattle(context, team)
                if (started != null) {
                    state.battle = started
                    BattleTracker.track(context.player(), started)
                } else {
                    NPCAssemblerCobblemonCommon.LOGGER.warn(
                        "Start battle block of {} could not start a battle; losing branch",
                        context.program().info.name
                    )
                    BattleTracker.answerPending(context.player())
                }
            }
        }
        return askOutcome(context, state)
    }

    private fun askOutcome(context: BlockContext, state: BattleTracker.BattleState): BlockResult =
        BlockResult.ask("", listOf("")) { _ ->
            val battle = state.battle ?: return@ask BlockResult.branch(Output.LOSE)
            if (!battle.ended) return@ask askOutcome(context, state)
            BlockResult.branch(if (BattleHelper.playerWon(battle, context.player())) Output.WIN else Output.LOSE)
        }

    override fun write(output: ValueOutput) {
        if (team.isNotEmpty()) {
            output.putString("team", team)
        }
        writeBranches(output)
    }

    override fun copy(): StartBattleProgram {
        val copy = StartBattleProgram(id, team)
        for (index in branches.indices) {
            copy.branches[index].addAll(copyList(branches[index]))
        }
        return copy
    }

    companion object {
        private val KEYS = arrayOf("win", "lose")
        private val LABELS = arrayOf("battle_won", "battle_lost")

        const val DEFAULT_TEAM: String = "pikachu level=50"

        fun createDefault(): StartBattleProgram = StartBattleProgram(null, DEFAULT_TEAM)

        fun read(id: String?, input: ValueInput): StartBattleProgram {
            val block = StartBattleProgram(id, input.getStringOr("team", DEFAULT_TEAM))
            block.readBranches(input)
            return block
        }
    }
}