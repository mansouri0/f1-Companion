package isetb.tp4.f1companion

import com.google.gson.annotations.SerializedName

data class StandingsResponse(
    @field:SerializedName("MRData") val mrData: MRData
)

data class MRData(
    @field:SerializedName("StandingsTable") val standingsTable: StandingsTable
)

data class StandingsTable(
    @field:SerializedName("StandingsLists") val standingsLists: List<StandingsList>
)

data class StandingsList(
    @field:SerializedName("DriverStandings") val driverStandings: List<DriverStanding>
)

data class DriverStanding(
    val position: String,
    val points: String,
    @field:SerializedName("Driver") val driver: Driver,
    @field:SerializedName("Constructors") val constructors: List<Constructor>
)

data class Driver(
    val givenName: String,
    val familyName: String
)

data class Constructor(
    val name: String
)