@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.program

import com.bedrockk.molang.MoLang
import com.cobblemon.mod.common.api.molang.MoLangFunctions
import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.NPCAssemblerCobblemonCommon
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.LivingEntity
import net.to0pa.npc_assembler.api.BlockContext
import net.to0pa.npc_assembler.api.BlockKind
import net.to0pa.npc_assembler.api.BlockResult
import net.to0pa.npc_assembler.api.Program
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput

class RunMolangProgram(id: String?, var expression: String) : Program(id) {

    override fun kind(): BlockKind = CobblemonBlocks.RUN_MOLANG

    override fun run(context: BlockContext): BlockResult {
        val filled = context.fill(expression)
        try {
            val expressions = MoLang.parse(filled)
            val source = context.source()
            val runtime = with(MoLangFunctions) { MoLang.createRuntime().setup() }
            with(MoLangFunctions) {
                val query = runtime.environment.query
                query.addEntityFunctions(source)
                if (source is LivingEntity) {
                    query.addLivingEntityFunctions(source)
                }
                runtime.environment.setSimpleVariable("player", context.player().asMoLangValue())
            }
            val result = runtime.execute(expressions)
            NPCAssemblerCobblemonCommon.LOGGER.debug("MoLang block ran, result: {}", result)
        } catch (e: RuntimeException) {
            NPCAssemblerCobblemonCommon.LOGGER.warn(
                "MoLang expression of NPC program {} failed: {}", context.program().info.name, filled, e
            )
            context.player().sendSystemMessage(
                Component.literal("MoLang error: ${e.message}").withStyle(ChatFormatting.RED)
            )
        }
        return BlockResult.next()
    }

    override fun write(output: ValueOutput) {
        if (expression.isNotEmpty()) {
            output.putString("expression", expression)
        }
    }

    override fun copy(): RunMolangProgram = RunMolangProgram(id, expression)

    companion object {
        const val DEFAULT_EXPRESSION: String = "v.player.tell('Hello from molang!');"

        fun createDefault(): RunMolangProgram = RunMolangProgram(null, DEFAULT_EXPRESSION)

        fun read(id: String?, input: ValueInput): RunMolangProgram =
            RunMolangProgram(id, input.getStringOr("expression", DEFAULT_EXPRESSION))
    }
}