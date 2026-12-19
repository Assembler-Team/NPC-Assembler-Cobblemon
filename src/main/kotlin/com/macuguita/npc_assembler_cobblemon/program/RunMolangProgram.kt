@file:Suppress("UnstableApiUsage")

package com.macuguita.npc_assembler_cobblemon.program

import com.macuguita.npc_assembler_cobblemon.CobblemonBlocks
import com.macuguita.npc_assembler_cobblemon.CobblemonFunctions
import net.to0pa.npc_assembler.api.block.BlockCompiler
import net.to0pa.npc_assembler.api.block.BlockKind
import net.to0pa.npc_assembler.api.block.ExternalSetting
import net.to0pa.npc_assembler.api.block.Program
import net.to0pa.npc_assembler.api.value.ValueType
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput

class RunMolangProgram(id: String?, var expression: String) : Program(id) {

    override fun kind(): BlockKind = CobblemonBlocks.RUN_MOLANG

    override fun externalSettings(): List<ExternalSetting<*>> = SETTINGS

    override fun ownValue(setting: ExternalSetting<*>): Any? = if (setting == EXPRESSION_SETTING) expression else null

    override fun setOwnValue(setting: ExternalSetting<*>, value: Any) {
        if (setting == EXPRESSION_SETTING && value is String) expression = value
    }

    override fun compile(compiler: BlockCompiler) {
        compiler.call(CobblemonFunctions.RUN_MOLANG, compiler.setting(EXPRESSION_SETTING, expression))
    }

    override fun write(output: ValueOutput) {
        output.putString("expression", expression)
    }

    override fun copy(): RunMolangProgram = copyExternals(RunMolangProgram(id, expression))

    companion object {
        const val DEFAULT_EXPRESSION: String = "v.player.tell('Hello from molang!');"
        const val MAX_LENGTH: Int = 2048

        val EXPRESSION_SETTING: ExternalSetting<String> =
            ExternalSetting("expression", "npc_assembler_cobblemon.editor.run_molang.expression", ValueType.TEXT)
        private val SETTINGS: List<ExternalSetting<*>> = listOf(EXPRESSION_SETTING)

        fun createDefault(): RunMolangProgram = RunMolangProgram(null, DEFAULT_EXPRESSION)

        fun read(id: String?, input: ValueInput): RunMolangProgram =
            RunMolangProgram(id, input.getStringOr("expression", DEFAULT_EXPRESSION))
    }
}
