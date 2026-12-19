package com.macuguita.npc_assembler_cobblemon

import net.minecraft.resources.ResourceLocation
import org.slf4j.Logger
import org.slf4j.LoggerFactory

object NPCAssemblerCobblemonCommon {
    const val MOD_ID: String = "npc_assembler_cobblemon"

    val LOGGER: Logger = LoggerFactory.getLogger(MOD_ID)
    const val VERSION: String = /*$ mod_version*/"0.1.2";
    const val MINECRAFT: String = /*$ minecraft*/"1.21.1";

    fun id(path: String): ResourceLocation = ResourceLocation.fromNamespaceAndPath(MOD_ID, path)

    fun init() {
        CobblemonFunctions.register()
        CobblemonBlocks.init()
        LOGGER.info("NPC Assembler: Cobblemon initialized")
    }
}