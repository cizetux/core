package com.github.rushyverse.core.data

import com.github.rushyverse.core.cache.AbstractCacheService
import com.github.rushyverse.core.cache.CacheClient
import com.github.rushyverse.core.supplier.database.DatabaseSupplierConfiguration
import com.github.rushyverse.core.supplier.database.IDatabaseEntitySupplier
import com.github.rushyverse.core.supplier.database.IDatabaseStrategizable
import kotlinx.serialization.builtins.serializer
import org.komapper.annotation.KomapperId
import org.komapper.annotation.KomapperEntity
import org.komapper.annotation.KomapperTable
import org.komapper.core.dsl.QueryDsl
import org.komapper.r2dbc.R2dbcDatabase
import java.util.UUID

@KomapperEntity
@KomapperTable("player")
public data class Player(
    @KomapperId
    val uuid: UUID,
    val rank: String = "PLAYER",
    val firstJoin: java.time.LocalDateTime = java.time.LocalDateTime.now()
)

public class PlayerDatabaseService(
    public val database: R2dbcDatabase
) : IPlayerDatabaseService {

    override suspend fun getRank(uuid: UUID): String? {
        val meta = _Player.player
        val query = QueryDsl.from(meta).where {
            meta.uuid eq uuid
        }.limit(1)
        return database.runQuery(query).firstOrNull()?.rank
    }

    override suspend fun setRank(uuid: UUID, rank: String): Boolean {
        val meta = _Player.player
        val player = Player(uuid, rank)
        val query = QueryDsl.insert(meta)
            .onDuplicateKeyUpdate()
            .set { meta.rank eq rank }
            .single(player)
        return database.runQuery(query) > 0
    }

    override suspend fun getPlayer(uuid: UUID): Player? {
        val meta = _Player.player
        val query = QueryDsl.from(meta).where {
            meta.uuid eq uuid
        }.limit(1)
        return database.runQuery(query).firstOrNull()
    }
}

public class PlayerCacheService(
    client: CacheClient,
    prefixKey: String = DEFAULT_PREFIX_KEY_USER_CACHE
) : AbstractCacheService(client, prefixKey), IPlayerCacheService {

    override suspend fun getRank(uuid: UUID): String? {
        val key = encodeFormattedKeyWithPrefix("rank", uuid.toString())
        return cacheClient.connect { connection ->
            connection.get(key)?.let { decodeFromByteArrayOrNull(String.serializer(), it) }
        }
    }

    override suspend fun setRank(uuid: UUID, rank: String): Boolean {
        val key = encodeFormattedKeyWithPrefix("rank", uuid.toString())
        return cacheClient.connect { connection ->
            val value = encodeToByteArray(String.serializer(), rank)
            connection.set(key, value) != null
        }
    }

    override suspend fun getPlayer(uuid: UUID): Player? = null
}

public interface IPlayerService {

    public suspend fun getRank(uuid: UUID): String?
    public suspend fun setRank(uuid: UUID, rank: String): Boolean
    public suspend fun getPlayer(uuid: UUID): Player?
}


public interface IPlayerCacheService : IPlayerService

public interface IPlayerDatabaseService : IPlayerService

public class PlayerService(
    override val supplier: IDatabaseEntitySupplier
) : IPlayerService by supplier, IDatabaseStrategizable {

    override fun withStrategy(
        getStrategy: (DatabaseSupplierConfiguration) -> IDatabaseEntitySupplier
    ): PlayerService {
        val newStrategy = getStrategy(supplier.configuration)
        return PlayerService(newStrategy)
    }
}