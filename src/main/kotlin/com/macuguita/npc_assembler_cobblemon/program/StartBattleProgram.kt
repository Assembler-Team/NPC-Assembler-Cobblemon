@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.program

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

class StartBattleProgram(
    id: String?,
    var team: String,
    var format: String = DEFAULT_FORMAT,
    var skipConfirmation: Boolean = false
) : Program(id) {
    enum class Output : BlockOutput {
        WIN, LOSE, NOT_ENOUGH;

        override fun index(): Int = ordinal
    }

    val branches: List<MutableList<Program>> = listOf(mutableListOf(), mutableListOf(), mutableListOf())

    override fun kind(): BlockKind = CobblemonBlocks.START_BATTLE

    override fun branchCount(): Int = 3

    override fun branch(index: Int): MutableList<Program> = branches[index]

    override fun branchKey(index: Int): String = KEYS[index]

    override fun branchLabel(index: Int): Component =
        Component.translatable("npc_assembler_cobblemon.editor.branch.${LABELS[index]}")

    override fun run(context: BlockContext): BlockResult {
        val state = context.data(BattleTracker.STATE_KEY) { BattleTracker.BattleState() }
        if (!state.started) {
            val needed = BattleHelper.minPokemonFor(format)
            if (BattleHelper.playerBattlePokemon(context) < needed) {
                context.player().sendSystemMessage(
                    Component.translatable("npc_assembler_cobblemon.battle.not_enough_pokemon", needed)
                )
                return BlockResult.branch(Output.NOT_ENOUGH)
            }
            if (!skipConfirmation && !state.confirmed) {
                return BlockResult.ask(
                    context.fill(CONFIRM_QUESTION),
                    listOf(context.fill(CONFIRM_YES), context.fill(CONFIRM_NO))
                ) { answer ->
                    if (answer == 0 && !context.isFinished) {
                        state.confirmed = true
                        run(context)
                    } else {
                        BlockResult.end()
                    }
                }
            }
            state.started = true
            context.server().execute {
                if (context.isFinished) return@execute
                val started = BattleHelper.startBattle(context, team, format)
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
        output.putString("team", team)
        output.putString("format", format)
        output.putBoolean("skip_confirmation", skipConfirmation)
        writeBranches(output)
    }

    override fun copy(): StartBattleProgram {
        val copy = StartBattleProgram(id, team, format, skipConfirmation)
        for (index in branches.indices) {
            copy.branches[index].addAll(copyList(branches[index]))
        }
        return copy
    }

    companion object {
        private val KEYS = arrayOf("win", "lose", "not_enough")
        private val LABELS = arrayOf("battle_won", "battle_lost", "not_enough")

        const val DEFAULT_TEAM: String = "pikachu level=50"
        const val DEFAULT_FORMAT: String = "singles"
        const val CONFIRM_QUESTION: String = "$<npc_assembler_cobblemon.dialog.battle.confirm>"
        const val CONFIRM_YES: String = "$<npc_assembler_cobblemon.dialog.battle.confirm_yes>"
        const val CONFIRM_NO: String = "$<npc_assembler_cobblemon.dialog.battle.confirm_no>"

        fun createDefault(): StartBattleProgram = StartBattleProgram(null, DEFAULT_TEAM, DEFAULT_FORMAT, false)

        fun read(id: String?, input: ValueInput): StartBattleProgram {
            val block = StartBattleProgram(
                id,
                input.getStringOr("team", DEFAULT_TEAM),
                input.getStringOr("format", DEFAULT_FORMAT),
                input.getBooleanOr("skip_confirmation", false)
            )
            block.readBranches(input)
            return block
        }
    }
}