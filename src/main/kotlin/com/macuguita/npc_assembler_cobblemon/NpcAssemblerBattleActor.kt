package com.macuguita.npc_assembler_cobblemon

import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor
import com.cobblemon.mod.common.api.battles.model.actor.ActorType
import com.cobblemon.mod.common.api.battles.model.actor.EntityBackedBattleActor
import com.cobblemon.mod.common.api.battles.model.ai.BattleAI
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon
import com.cobblemon.mod.common.util.battleLang
import com.cobblemon.mod.common.util.effectiveName
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.Vec3

class NpcAssemblerBattleActor(
    private val backingEntity: LivingEntity,
    pokemon: List<BattlePokemon>,
    ai: BattleAI
) : AIBattleActor(backingEntity.uuid, pokemon, ai), EntityBackedBattleActor<LivingEntity> {
    override val entity: LivingEntity
        get() = backingEntity

    override val initialPos: Vec3
        get() = backingEntity.position()

    override val type: ActorType
        get() = ActorType.NPC

    override fun getName(): MutableComponent = backingEntity.effectiveName().copy()

    override fun nameOwned(name: String): MutableComponent = battleLang("owned_pokemon", getName())
}