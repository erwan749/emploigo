package com.example.emploigo.data

import com.example.emploigo.AppGraph
import com.example.emploigo.data.model.EstablishmentName
import com.example.emploigo.data.model.EstablishmentPoint
import com.example.emploigo.data.remote.EstablishmentApi
import kotlinx.coroutines.CancellationException
import org.maplibre.spatialk.geojson.BoundingBox

class EstablishmentRepository(private val api: EstablishmentApi = EstablishmentApi(AppGraph.session)) {
    suspend fun points(box: BoundingBox): Result<List<EstablishmentPoint>> {
        return try{
             Result.success(api.points(box).items.map { it.toModel() })
        }
        catch (e : CancellationException){
            throw e
        }
        catch (e : Exception){
            Result.failure(e)
        }
    }
    suspend fun names(sirets: List<String>): Result<List<EstablishmentName>> {
        if (sirets.isEmpty()) return Result.success(emptyList())
        return try {
            Result.success(api.summaries(sirets.take(50)).items.map { it.toModel() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}