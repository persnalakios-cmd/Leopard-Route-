package com.example.data

import kotlinx.coroutines.flow.Flow

class Repository(private val db: AppDatabase) {
    private val logDao = db.dispatchLogDao()
    private val routeDao = db.courierRouteDao()
    private val riderDao = db.riderDao()

    val allLogs: Flow<List<DispatchLog>> = logDao.getAllLogs()

    val allRoutes: Flow<List<DbCourierRoute>> = routeDao.getAllRoutes()
    val allRiders: Flow<List<DbRider>> = riderDao.getAllRiders()

    suspend fun getAllRoutesSnapshot(): List<DbCourierRoute> = routeDao.getAllRoutesSnapshot()
    suspend fun getAllRidersSnapshot(): List<DbRider> = riderDao.getAllRidersSnapshot()

    suspend fun insertRoute(route: DbCourierRoute) {
        routeDao.insertRoute(route)
    }

    suspend fun updateRoute(route: DbCourierRoute) {
        routeDao.updateRoute(route)
    }

    suspend fun deleteRouteById(id: Int) {
        routeDao.deleteRouteById(id)
    }

    suspend fun clearAllRoutes() {
        routeDao.clearAllRoutes()
    }

    suspend fun insertRider(rider: DbRider) {
        riderDao.insertRider(rider)
    }

    suspend fun updateRider(rider: DbRider) {
        riderDao.updateRider(rider)
    }

    suspend fun deleteRiderByName(name: String) {
        riderDao.deleteRiderByName(name)
    }

    suspend fun clearAllRiders() {
        riderDao.clearAllRiders()
    }

    suspend fun insertLog(log: DispatchLog) {
        logDao.insertLog(log)
    }

    suspend fun deleteLogById(id: Int) {
        logDao.deleteLogById(id)
    }

    suspend fun clearAllLogs() {
        logDao.clearAllLogs()
    }
}
