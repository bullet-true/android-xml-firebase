package com.example.mapwithmarkers.repository

import android.util.Log
import com.example.mapwithmarkers.api.OpenTripMapService
import com.example.mapwithmarkers.database.LandmarkDao
import com.example.mapwithmarkers.database.LandmarkEntity
import com.example.mapwithmarkers.model.Info
import com.example.mapwithmarkers.model.LandmarkDetails
import com.example.mapwithmarkers.model.Point
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map


class Repository(
    private val apiService: OpenTripMapService,
    private val landmarkDao: LandmarkDao
) {

    fun getLandmarks(
        lonMin: Double,
        lonMax: Double,
        latMin: Double,
        latMax: Double,
    ): Flow<List<LandmarkDetails>> = flow {

        val result = apiService.getLandmarks(
            lang = LANG,
            lonMin = lonMin,
            lonMax = lonMax,
            latMin = latMin,
            latMax = latMax,
            format = FORMAT,
            apiKey = API_KEY
        )

        // сохраняем маркеры в БД
        landmarkDao.insertAllLandmarks(result.map { landmark ->
            LandmarkEntity(
                xid = landmark.xid,
                name = landmark.name,
                lat = landmark.point.lat,
                lon = landmark.point.lon,
                description = null
            )
        })

        val landmarksWithoutDescription = landmarkDao.getLandmarksWithoutDescription()

        // фильтруем записи которые не имеют описания
        val filteredResult = result.filter { landmark ->
            landmarksWithoutDescription.contains(landmark.xid)
        }

        // загружаем описания и обновляем БД
        filteredResult.forEach { landmark ->
            try {
                val details = apiService.getLandmarkDetails(
                    lang = LANG,
                    xid = landmark.xid,
                    apiKey = API_KEY
                )

                landmarkDao.updateDescription(
                    landmark.xid,
                    details.info?.description ?: "Описание отсутствует"
                )
            } catch (e: Exception) {
                Log.e(
                    "LandmarkRepository",
                    "Ошибка загрузки описания для ${landmark.xid}: ${e.message}",
                    e
                )
            }
        }

        // подписываемся на БД
        emitAll(landmarkDao.getAllLandmarks()
            .map { entities ->
                entities.map { entity ->
                    LandmarkDetails(
                        name = entity.name,
                        xid = entity.xid,
                        point = Point(lon = entity.lon, lat = entity.lat),
                        info = Info(description = entity.description ?: "Описание отсутствует")
                    )
                }
            }
            .distinctUntilChanged()
        )
    }
        .catch { e ->
            Log.e("LandmarkRepository", "Ошибка загрузки: ${e.message}", e)
            emit(emptyList())
        }
        .flowOn(Dispatchers.IO)


    suspend fun clearDatabase() {
        landmarkDao.deleteAllLandmarks()
    }


    companion object {
        private const val LANG = "ru"
        private const val API_KEY = ""
        private const val FORMAT = "json"
    }
}