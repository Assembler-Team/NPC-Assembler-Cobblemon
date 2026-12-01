package com.macuguita.npc_assembler_cobblemon.datagen

//? if fabric {
import dev.kikugie.fletching_table.fabric.Entrypoint
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator

@Entrypoint
object NPCAssemblerCobblemonDataGenerator : DataGeneratorEntrypoint {
    override fun onInitializeDataGenerator(generator: FabricDataGenerator) {
        val pack = generator.createPack()
    }
}
//?}