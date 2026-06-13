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
@KomapperTable("report")
public data class Report(
    @KomapperId
    @KomapperAutoIncrement
    val id: Int = 0,
    val reporterUuid: UUID,
    val reportedUuid: UUID,
    val reason: String,
    val handled: Boolean = false,
    val handledBy: UUID? = null,
    val createdAt: LocalDateTime = LocalDateTime.now()
)

public interface IReportService {
    public suspend fun addReport(reporterUuid: UUID, reportedUuid: UUID, reason: String): Boolean
    public suspend fun getReports(reportedUuid: UUID): List<Report>
    public suspend fun getReportCount(reportedUuid: UUID): Int
}

public interface IReportCacheService : IReportService

public interface IReportDatabaseService : IReportService {
    // méthodes spécifiques database uniquement
    public suspend fun getActiveReports(): List<Report>
    public suspend fun handleReport(id: Int, handledBy: UUID): Boolean
}

public class ReportCacheService(
    client: CacheClient,
    prefixKey: String = "report:"
) : AbstractCacheService(client, prefixKey), IReportCacheService {
    override suspend fun addReport(reporterUuid: UUID, reportedUuid: UUID, reason: String): Boolean = false
    override suspend fun getReports(reportedUuid: UUID): List<Report> = emptyList()
    override suspend fun getReportCount(reportedUuid: UUID): Int = 0
}

public class ReportDatabaseService(
    public val database: R2dbcDatabase
) : IReportDatabaseService {

    override suspend fun addReport(reporterUuid: UUID, reportedUuid: UUID, reason: String): Boolean {
        val meta = _Report.report
        val report = Report(
            reporterUuid = reporterUuid,
            reportedUuid = reportedUuid,
            reason = reason
        )
        val query = QueryDsl.insert(meta).single(report)
        database.runQuery(query)
        return true
    }

    override suspend fun getReports(reportedUuid: UUID): List<Report> {
        val meta = _Report.report
        val query = QueryDsl.from(meta).where {
            meta.reportedUuid eq reportedUuid
        }
        return database.runQuery(query)
    }

    override suspend fun getReportCount(reportedUuid: UUID): Int {
        val meta = _Report.report
        val query = QueryDsl.from(meta).where {
            meta.reportedUuid eq reportedUuid
        }
        return database.runQuery(query).size
    }

    override suspend fun getActiveReports(): List<Report> {
        val meta = _Report.report
        val query = QueryDsl.from(meta).where {
            meta.handled eq false
        }
        return database.runQuery(query)
    }

    override suspend fun handleReport(id: Int, handledBy: UUID): Boolean {
        val meta = _Report.report
        val exists = QueryDsl.from(meta).where {
            meta.id eq id
        }.limit(1).let { database.runQuery(it).firstOrNull() }

        if (exists == null) return false

        val query = QueryDsl.update(meta).set {
            meta.handled eq true
            meta.handledBy eq handledBy
        }.where {
            meta.id eq id
        }
        database.runQuery(query)
        return true
    }
}

public class ReportService(
    override val supplier: IDatabaseEntitySupplier
) : IReportService by supplier, IDatabaseStrategizable {
    override fun withStrategy(getStrategy: (DatabaseSupplierConfiguration) -> IDatabaseEntitySupplier): ReportService {
        val newStrategy = getStrategy(supplier.configuration)
        return ReportService(newStrategy)
    }
}