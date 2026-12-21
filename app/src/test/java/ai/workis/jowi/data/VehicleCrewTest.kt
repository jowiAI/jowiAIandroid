package ai.workis.jowi.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Ledger 199: a vehicle lists its drivers, a driver its plates — matched by account number, nothing made up. */
class VehicleCrewTest {
    private val drivers = listOf(
        CargoDriver(id = "1", name = "Ali", userId = "7", state = "available"),
        CargoDriver(id = "2", name = "Veli", userId = "9", state = "busy"),
        CargoDriver(id = "3", name = "Can", userId = null, state = "invited"),
    )
    private val vehicles = listOf(
        CargoVehicle(id = "a", plate = "07 ABC 123", driverUserIds = listOf("9", "42", "7")),
        CargoVehicle(id = "b", plate = "07 XYZ 9", driverUserIds = listOf("7")),
        CargoVehicle(id = "c", plate = "", driverUserIds = listOf("7")),
    )

    @Test fun theVehiclesOwnOrderAndNoMadeUpName() {
        assertEquals(listOf("Veli", "Ali"), VehicleCrew.of(vehicles[0], drivers).map { it.name })
        assertEquals(emptyList<CargoDriver>(), VehicleCrew.of(CargoVehicle(id = "d"), drivers))
    }

    @Test fun aDriversPlatesInTheVehiclesOrder() {
        assertEquals(listOf("07 ABC 123", "07 XYZ 9"), VehicleCrew.plates(drivers[0], vehicles))
        assertEquals(listOf("07 ABC 123"), VehicleCrew.plates(drivers[1], vehicles))
        assertEquals(emptyList<String>(), VehicleCrew.plates(drivers[2], vehicles))
    }
}
