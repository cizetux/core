package com.github.rushyverse.core.data

import com.github.rushyverse.core.cache.AbstractCacheService
import com.github.rushyverse.core.cache.CacheClient
import com.github.rushyverse.core.supplier.database.DatabaseSupplierConfiguration
import com.github.rushyverse.core.supplier.database.IDatabaseEntitySupplier
import com.github.rushyverse.core.supplier.database.IDatabaseStrategizable
import org.komapper.annotation.*
import org.komapper.core.dsl.QueryDsl
import org.komapper.r2dbc.R2dbcDatabase
import java.time.LocalDateTime
import java.util.UUID

@KomapperEntity
@KomapperTable("sanction")
public data class Sanction(
    @KomapperId
    @KomapperAutoIncrement
    val id: Int = 0,
    val playerUuid: UUID,
    val type: String,
    val reason: String,
    val sanctionedBy: UUID,
    val duration: Long? = null,
    val expiresAt: LocalDateTime? = null,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val active: Boolean = true
)

public interface ISanctionService {
    public suspend fun addSanction(playerUuid: UUID, type: String, reason: String, sanctionedBy: UUID, duration: Long? = null): Boolean
    public suspend fun getSanctions(playerUuid: UUID): List<Sanction>
    public suspend fun getActiveSanction(playerUuid: UUID, type: String): Sanction?
    public suspend fun revokeSanction(playerUuid: UUID, type: String): Boolean
    public suspend fun isBanned(playerUuid: UUID): Boolean
    public suspend fun isMuted(playerUuid: UUID): Boolean
}

public interface ISanctionCacheService : ISanctionService

public interface ISanctionDatabaseService : ISanctionService

public class SanctionCacheService(
    client: CacheClient,
    prefixKey: String = "sanction:"
) : AbstractCacheService(client, prefixKey), ISanctionCacheService {
    override suspend fun addSanction(playerUuid: UUID, type: String, reason: String, sanctionedBy: UUID, duration: Long?): Boolean = false
    override suspend fun getSanctions(playerUuid: UUID): List<Sanction> = emptyList()
    override suspend fun getActiveSanction(playerUuid: UUID, type: String): Sanction? = null
    override suspend fun revokeSanction(playerUuid: UUID, type: String): Boolean = false
    override suspend fun isBanned(playerUuid: UUID): Boolean = false
    override suspend fun isMuted(playerUuid: UUID): Boolean = false
}

public class SanctionDatabaseService(
    public val database: R2dbcDatabase
) : ISanctionDatabaseService {

    override suspend fun addSanction(
        playerUuid: UUID,
        type: String,
        reason: String,
        sanctionedBy: UUID,
        duration: Long?
    ): Boolean {
        val meta = _Sanction.sanction
        val expiresAt = duration?.let { LocalDateTime.now().plusSeconds(it) }
        val sanction = Sanction(
            playerUuid = playerUuid,
            type = type,
            reason = reason,
            sanctionedBy = sanctionedBy,
            duration = duration,
            expiresAt = expiresAt
        )
        val query = QueryDsl.insert(meta).single(sanction)
        database.runQuery(query)
        return true
    }

    override suspend fun getSanctions(playerUuid: UUID): List<Sanction> {
        val meta = _Sanction.sanction
        val query = QueryDsl.from(meta).where {
            meta.playerUuid eq playerUuid
        }
        return database.runQuery(query)
    }

    override suspend fun getActiveSanction(playerUuid: UUID, type: String): Sanction? {
        val meta = _Sanction.sanction
        val query = QueryDsl.from(meta).where {
            meta.playerUuid eq playerUuid
            and { meta.type eq type }
            and { meta.active eq true }
        }.limit(1)
        return database.runQuery(query).firstOrNull()?.let { sanction ->
            if (sanction.expiresAt != null && sanction.expiresAt.isBefore(LocalDateTime.now())) {
                revokeSanction(playerUuid, type)
                null
            } else {
                sanction
            }
        }
    }

    override suspend fun revokeSanction(playerUuid: UUID, type: String): Boolean {
        val meta = _Sanction.sanction
        val query = QueryDsl.update(meta).set {
            meta.active eq false
        }.where {
            meta.playerUuid eq playerUuid
            and { meta.type eq type }
            and { meta.active eq true }
        }
        database.runQuery(query)
        return true
    }

    override suspend fun isBanned(playerUuid: UUID): Boolean = getActiveSanction(playerUuid, "BAN") != null

    override suspend fun isMuted(playerUuid: UUID): Boolean = getActiveSanction(playerUuid, "MUTE") != null
}

public class SanctionService(
    override val supplier: IDatabaseEntitySupplier
) : ISanctionService by supplier, IDatabaseStrategizable {
    override fun withStrategy(getStrategy: (DatabaseSupplierConfiguration) -> IDatabaseEntitySupplier): SanctionService {
        val newStrategy = getStrategy(supplier.configuration)
        return SanctionService(newStrategy)
    }
}