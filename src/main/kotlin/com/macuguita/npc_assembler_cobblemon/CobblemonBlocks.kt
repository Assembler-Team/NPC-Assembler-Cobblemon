package com.macuguita.npc_assembler_cobblemon

import com.macuguita.npc_assembler_cobblemon.program.GrabPokemonValue
import com.macuguita.npc_assembler_cobblemon.program.PokemonHasValue
import com.macuguita.npc_assembler_cobblemon.program.PokemonLevelValue
import com.macuguita.npc_assembler_cobblemon.program.PokemonNameValue
import com.macuguita.npc_assembler_cobblemon.program.PokemonValue
import com.macuguita.npc_assembler_cobblemon.program.RunMolangProgram
import com.macuguita.npc_assembler_cobblemon.program.StartBattleProgram
import net.minecraft.core.Registry
import net.to0pa.npc_assembler.api.NpcAssemblerRegistries
import net.to0pa.npc_assembler.api.block.BlockCategory
import net.to0pa.npc_assembler.api.block.BlockKind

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
            .needsEntity()
            .build()
    )

    val RUN_MOLANG: BlockKind = Registry.register(
        NpcAssemblerRegistries.BLOCK_KINDS,
        NPCAssemblerCobblemonCommon.id("run_molang"),
        BlockKind.builder(RunMolangProgram::read, RunMolangProgram::createDefault)
            .category(COBBLEMON)
            .build()
    )

    val POKEMON_VALUE: BlockKind = Registry.register(
        NpcAssemblerRegistries.BLOCK_KINDS,
        NPCAssemblerCobblemonCommon.id("pokemon_value"),
        BlockKind.builder(PokemonValue::read, PokemonValue::createDefault)
            .category(COBBLEMON)
            .build()
    )

    val GRAB_POKEMON_VALUE: BlockKind = Registry.register(
        NpcAssemblerRegistries.BLOCK_KINDS,
        NPCAssemblerCobblemonCommon.id("grab_pokemon_value"),
        BlockKind.builder(GrabPokemonValue::read, GrabPokemonValue::createDefault)
            .category(COBBLEMON)
            .build()
    )

    val POKEMON_LEVEL_VALUE: BlockKind = Registry.register(
        NpcAssemblerRegistries.BLOCK_KINDS,
        NPCAssemblerCobblemonCommon.id("pokemon_level_value"),
        BlockKind.builder(PokemonLevelValue::read, PokemonLevelValue::createDefault)
            .category(COBBLEMON)
            .build()
    )

    val POKEMON_NAME_VALUE: BlockKind = Registry.register(
        NpcAssemblerRegistries.BLOCK_KINDS,
        NPCAssemblerCobblemonCommon.id("pokemon_name_value"),
        BlockKind.builder(PokemonNameValue::read, PokemonNameValue::createDefault)
            .category(COBBLEMON)
            .build()
    )

    val POKEMON_HAS_VALUE: BlockKind = Registry.register(
        NpcAssemblerRegistries.BLOCK_KINDS,
        NPCAssemblerCobblemonCommon.id("pokemon_has_value"),
        BlockKind.builder(PokemonHasValue::read, PokemonHasValue::createDefault)
            .category(COBBLEMON)
            .build()
    )

    fun init() {
        // turning a pokemon hole external puts a Pokemon block with the pokemon's text in it
        PokemonValues.POKEMON.setValueBlock(POKEMON_VALUE) { PokemonValue(null, it) }
    }
}
