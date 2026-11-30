package com.macuguita.npc_assembler_cobblemon

import com.macuguita.npc_assembler_cobblemon.program.RunMolangProgram
import com.macuguita.npc_assembler_cobblemon.program.StartBattleProgram
import net.minecraft.core.Registry
import net.to0pa.npc_assembler.api.BlockCategory
import net.to0pa.npc_assembler.api.BlockKind
import net.to0pa.npc_assembler.api.NpcAssemblerRegistries

object CobblemonBlocks {
    val COBBLEMON: BlockCategory = Registry.register(
        NpcAssemblerRegistries.BLOCK_CATEGORIES,
        NPCAssemblerCobblemonCommon.id("cobblemon"),
        BlockCategory(5)
    )

    val START_BATTLE: BlockKind = Registry.register(
        NpcAssemblerRegistries.BLOCK_KINDS,
        NPCAssemblerCobblemonCommon.id("start_battle"),
        BlockKind.builder(StartBattleProgram::read, StartBattleProgram::createDefault)
            .category(COBBLEMON)
            .build()
    )

    val RUN_MOLANG: BlockKind = Registry.register(
        NpcAssemblerRegistries.BLOCK_KINDS,
        NPCAssemblerCobblemonCommon.id("run_molang"),
        BlockKind.builder(RunMolangProgram::read, RunMolangProgram::createDefault)
            .category(COBBLEMON)
            .build()
    )

    fun init() {}
}