package com.github.rushyverse.core.supplier.database

import com.github.rushyverse.core.data.IFriendCacheService
import com.github.rushyverse.core.data.IFriendDatabaseService
import com.github.rushyverse.core.data.IGuildCacheService
import com.github.rushyverse.core.data.IGuildDatabaseService
import com.github.rushyverse.core.data.IPlayerCacheService
import com.github.rushyverse.core.data.IPlayerDatabaseService
import com.github.rushyverse.core.data.IReportCacheService
import com.github.rushyverse.core.data.IReportDatabaseService
import com.github.rushyverse.core.data.ISanctionCacheService
import com.github.rushyverse.core.data.ISanctionDatabaseService

/**
 * Contains all necessary services to manage entities linked to the database and cache.
 * @property friendServices Friends services.
 * @property guildServices Guild services.
 */
public data class DatabaseSupplierConfiguration(
    val friendServices: Pair<IFriendCacheService, IFriendDatabaseService>,
    val guildServices: Pair<IGuildCacheService, IGuildDatabaseService>,
    val playerServices: Pair<IPlayerCacheService, IPlayerDatabaseService>,
    val reportServices: Pair<IReportCacheService, IReportDatabaseService>,
    val sanctionServices: Pair<ISanctionCacheService, ISanctionDatabaseService>
)
