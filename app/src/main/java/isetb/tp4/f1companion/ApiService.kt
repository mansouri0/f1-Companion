package isetb.tp4.f1companion
import retrofit2.http.GET
import retrofit2.http.Path

interface ApiService {

    @GET("{season}/driverstandings/")
    suspend fun getDriverStandings(
        @Path("season") season: String
    ): StandingsResponse
}