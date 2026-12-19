package com.macuguita.npc_assembler_cobblemon

import com.cobblemon.mod.common.Cobblemon
import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.cobblemon.mod.common.api.pokemon.PokemonPropertyExtractor
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.api.storage.party.PartyStore
import com.cobblemon.mod.common.pokemon.Pokemon
import com.mojang.serialization.Codec
import java.nio.file.Files
import java.util.UUID
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.storage.LevelResource
import net.to0pa.npc_assembler.api.value.ValueType

/**
 * The "Pokemon" value type: one pokemon as its Cobblemon properties text (e.g. `pikachu level=50 shiny=true`), the
 * same text the team of the Start battle block is made of. It is saved in programs as that text.
 */
object PokemonValues {
    const val MAX_LENGTH: Int = 1024

    val POKEMON: ValueType<String> = ValueType.saved(NPCAssemblerCobblemonCommon.id("pokemon").toString(), Codec.STRING)

    /**
     * The properties of [raw] (a properties text as typed by a person: `;` and line breaks count as spaces), or null
     * when it is not a pokemon.
     */
    fun parse(raw: String): PokemonProperties? {
        val text = BattleHelper.toPropertiesString(raw)
        if (text.isEmpty()) return null
        return try {
            PokemonProperties.parse(text)
        } catch (_: RuntimeException) {
            null
        }
    }

    /**
     * The party slot [slot] (1 to 6) of [player] as properties text, or null for an empty slot.
     */
    fun fromParty(player: ServerPlayer, slot: Int): String? = fromParty(Cobblemon.storage.getParty(player), slot)

    /**
     * The party slot [slot] (1 to 6) of [party] as properties text, or null for an empty slot.
     */
    fun fromParty(party: PartyStore, slot: Int): String? {
        val pokemon = party.get(slot - 1) ?: return null
        return describe(pokemon).asString()
    }

    /**
     * The party of the player [who] names: a UUID or a player name, or [fallback] (the player in the dialog) when it is
     * empty. Works for offline players too, as long as they have played on this server; null for anyone else.
     */
    fun partyOf(server: MinecraftServer, fallback: ServerPlayer, who: String): PartyStore? {
        val text = who.trim()
        if (text.isEmpty()) return Cobblemon.storage.getParty(fallback)
        val uuid = try {
            UUID.fromString(text)
        } catch (_: IllegalArgumentException) {
            return server.playerList.getPlayerByName(text)?.let { Cobblemon.storage.getParty(it) }
        }
        server.playerList.getPlayer(uuid)?.let { return Cobblemon.storage.getParty(it) }
        // offline: only someone who has played here, so a stray UUID (a mob's, a typo) makes no empty party file
        val saved = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve("$uuid.dat")
        if (!Files.exists(saved)) return null
        return Cobblemon.storage.getParty(uuid, server.registryAccess())
    }

    /**
     * Whether [pokemon] is [wanted]: the same species when [withProperties] is false, else everything written in
     * [wanted] (level, shiny, nature, moves...) matches too. Both are properties texts; anything unreadable is false.
     */
    fun has(pokemon: String, wanted: String, withProperties: Boolean): Boolean {
        val actual = parse(pokemon) ?: return false
        val target = parse(wanted) ?: return false
        if (withProperties) return target.matches(actual)
        val want = target.species?.substringAfter(':')?.lowercase() ?: return true
        return actual.species?.substringAfter(':')?.lowercase() == want
    }

    /**
     * The name of [pokemon] (a properties text): its nickname, else its species name ("Pikachu"); null when it is not
     * a pokemon.
     */
    fun name(pokemon: String): String? {
        val parsed = parse(pokemon) ?: return null
        parsed.nickname?.string?.takeIf { it.isNotBlank() }?.let { return it }
        val id = parsed.species ?: return null
        val species = if (id.contains(':')) PokemonSpecies.getByIdentifier(net.minecraft.resources.ResourceLocation.parse(id.lowercase()))
            else PokemonSpecies.getByName(id.lowercase())
        return species?.name ?: id.substringAfter(':').replaceFirstChar { it.uppercase() }
    }

    /** The level of [pokemon] (a properties text), [default] when it has none written, null when it is not a pokemon. */
    fun level(pokemon: String, default: Int): Int? = parse(pokemon)?.let { it.level ?: default }

    private val EXTRACTORS: MutableList<PokemonPropertyExtractor> = mutableListOf(
        PokemonPropertyExtractor.SPECIES, PokemonPropertyExtractor.FORM, PokemonPropertyExtractor.SHINY,
        PokemonPropertyExtractor.LEVEL, PokemonPropertyExtractor.GENDER, PokemonPropertyExtractor.NATURE,
        PokemonPropertyExtractor.ABILITY, PokemonPropertyExtractor.NICKNAME, PokemonPropertyExtractor.IVS,
        PokemonPropertyExtractor.EVS
    )

    /**
     * What makes [pokemon] itself (not its health, status or friendship), so a copy of it can be made from the text.
     */
    fun describe(pokemon: Pokemon): PokemonProperties {
        val properties = pokemon.createPokemonProperties(EXTRACTORS)
        val moves = pokemon.moveSet.getMoves().map { it.name }
        if (moves.isNotEmpty()) properties.moves = moves
        val held = pokemon.heldItem()
        if (!held.isEmpty) properties.heldItem = BuiltInRegistries.ITEM.getKey(held.item).toString()
        properties.teraType = pokemon.teraType.id.path
        return properties
    }
}
