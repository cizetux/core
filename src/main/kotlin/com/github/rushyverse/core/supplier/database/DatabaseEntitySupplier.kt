package com.github.rushyverse.core.supplier.database

import com.github.rushyverse.core.data.IFriendDatabaseService
import com.github.rushyverse.core.data.IGuildDatabaseService
import com.github.rushyverse.core.data.IPlayerCacheService
import com.github.rushyverse.core.data.IPlayerDatabaseService
import com.github.rushyverse.core.data.IReportDatabaseService
import com.github.rushyverse.core.data.ISanctionService

/**
 * [IDatabaseEntitySupplier] that uses database to manage entities.
 */
public class DatabaseEntitySupplier(public override val configuration: DatabaseSupplierConfiguration) :
    IDatabaseEntitySupplier,
    IFriendDatabaseService by configuration.friendServices.second,
    IGuildDatabaseService by configuration.guildServices.second,
    IPlayerDatabaseService by configuration.playerServices.second,
    IReportDatabaseService by configuration.reportServices.second,
    ISanctionService by configuration.sanctionServices.second

