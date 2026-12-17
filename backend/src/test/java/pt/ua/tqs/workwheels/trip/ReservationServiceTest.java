package pt.ua.tqs.workwheels.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.auth.EmployeeDirectory;
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.ForbiddenException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;
import pt.ua.tqs.workwheels.vehicle.VehicleStatus;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    private static final String INES = "ines@altamar.example";
    private static final String LOGISTICS = "Logística";
    private static final Instant NOW = MutableClock.DEFAULT_NOW;

    @Mock
    private ReservationRepository reservations;

    @Mock
    private TripRepository trips;

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private DepartmentQuotaRepository quotas;

    @Mock
    private EmployeeDirectory employees;

    private final MutableClock clock = new MutableClock();
    private final Hub gate = new Hub("GATE", "Portaria", 10);
    private final Vehicle scooter = Vehicle.registerAt("SC-001", gate);

    private ReservationService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(scooter, "id", 1L);
        lenient().when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));
        lenient().when(reservations.save(any(Reservation.class))).thenAnswer(call -> call.getArgument(0));
        service = new ReservationService(reservations, trips, vehicles, quotas, employees, clock);
    }

    @Test
    void reservingHoldsTheScooterAtItsHubForTenMinutes() {
        ReservationDto reservation = service.reserve(INES, 1L);

        assertThat(reservation.status()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(reservation.vehicleCode()).isEqualTo("SC-001");
        assertThat(reservation.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(10)));
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.RESERVED);
        assertThat(scooter.getHub()).isSameAs(gate);
    }

    @Test
    void theEmployeeEmailIsStoredWithoutCaseOrSpaces() {
        assertThat(service.reserve("  Ines@Altamar.example ", 1L).employeeEmail()).isEqualTo(INES);
    }

    @Test
    void aScooterWithExactlyTwentyPercentCanBeReserved() {
        scooter.recordTelemetry(NOW, 20, true, null, null, 0);

        service.reserve(INES, 1L);

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.RESERVED);
    }

    @Test
    void aScooterWithNineteenPercentCannotBeReserved() {
        scooter.recordTelemetry(NOW, 19, true, null, null, 0);

        assertRefused("battery below 20 %");
    }

    @Test
    void aScooterReservedBySomeoneElseCannotBeReserved() {
        scooter.reserve();

        assertRefused("scooter not available");
    }

    @Test
    void anEmployeeWithAnActiveTripCannotReserve() {
        when(trips.existsByEmployeeEmailAndStatus(INES, TripStatus.ACTIVE)).thenReturn(true);

        assertRefused("employee already has an active trip");
    }

    @Test
    void anEmployeeWithAnActiveReservationCannotReserveAnother() {
        Vehicle other = Vehicle.registerAt("SC-002", gate);
        when(reservations.findByEmployeeEmailAndStatus(INES, ReservationStatus.ACTIVE))
                .thenReturn(Optional.of(Reservation.hold(other, INES, NOW)));

        assertRefused("employee already has an active reservation");
    }

    @Test
    void outsideOperatingHoursNothingIsReserved() {
        clock.setInstant(Instant.parse("2026-12-01T20:00:00Z"));

        assertRefused("outside operating hours (07:00-20:00)");
        verifyNoInteractions(vehicles, trips);
    }

    @Test
    void atQuarterPastSevenAScooterCanStillBeReserved() {
        clock.setInstant(Instant.parse("2026-12-01T19:15:00Z"));

        assertThatCode(() -> service.reserve(INES, 1L)).doesNotThrowAnyException();
    }

    @Test
    void afterQuarterPastSevenNothingIsReserved() {
        clock.setInstant(Instant.parse("2026-12-01T19:15:01Z"));

        assertRefused("reservations only until 19:15");
        verifyNoInteractions(vehicles, trips);
    }

    @Test
    void anUnknownScooterIsNotFound() {
        when(vehicles.findWithLockById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reserve(INES, 99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void oneBelowTheQuotaTheDepartmentCanStillReserve() {
        departmentUses(3, 1, 5);

        assertThatCode(() -> service.reserve(INES, 1L)).doesNotThrowAnyException();
    }

    @Test
    void atTheQuotaCountingTripsAndReservationsTheDepartmentCannotReserve() {
        departmentUses(3, 2, 5);

        assertRefused("department quota");
    }

    @Test
    void aDepartmentWithoutQuotaHasNoLimit() {
        when(employees.lockAndGetDepartment(INES)).thenReturn(Optional.of(LOGISTICS));
        when(quotas.findWithLockByDepartmentIgnoreCase(LOGISTICS)).thenReturn(Optional.empty());

        assertThatCode(() -> service.reserve(INES, 1L)).doesNotThrowAnyException();
    }

    @Test
    void startingATripUsesTheReservationWithoutCheckingTheQuotaAgain() {
        Reservation reservation = inesReserves(scooter);

        service.claimForTrip(scooter, INES, Optional.of(LOGISTICS), NOW.plusSeconds(60));

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.FULFILLED);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verifyNoInteractions(quotas);
    }

    @Test
    void startingATripOnAnotherScooterIsRefusedWhileAReservationIsActive() {
        Vehicle other = Vehicle.registerAt("SC-002", gate);
        ReflectionTestUtils.setField(other, "id", 2L);
        inesReserves(scooter);

        assertThatThrownBy(() -> service.claimForTrip(other, INES, Optional.empty(), NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("employee already has an active reservation");
    }

    @Test
    void startingATripWithoutReservationNeedsAFreePlaceInTheQuota() {
        when(quotas.findWithLockByDepartmentIgnoreCase(LOGISTICS))
                .thenReturn(Optional.of(new DepartmentQuota(LOGISTICS, 1)));
        when(trips.countActiveByDepartment(LOGISTICS)).thenReturn(1L);

        assertThatThrownBy(() -> service.claimForTrip(scooter, INES, Optional.of(LOGISTICS), NOW))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("department quota");
    }

    @Test
    void anOverdueReservationExpiresAndTheScooterIsAvailableAgain() {
        Reservation reservation = activeOnScooter();
        clock.setInstant(NOW.plus(Duration.ofMinutes(10)).plusSeconds(1));

        service.expireReservationOf(1L);

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void aReservationInsideTheTenMinutesDoesNotExpire() {
        Reservation reservation = activeOnScooter();
        clock.setInstant(NOW.plus(Duration.ofMinutes(10)));

        service.expireReservationOf(1L);

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.RESERVED);
    }

    @Test
    void aScooterSentToMaintenanceStaysThereWhenTheReservationExpires() {
        Reservation reservation = activeOnScooter();
        scooter.markForMaintenance();
        clock.setInstant(NOW.plus(Duration.ofMinutes(11)));

        service.expireReservationOf(1L);

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }

    @Test
    void readingAnUnknownReservationIsNotFound() {
        when(reservations.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L, INES, Role.EMPLOYEE)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void theOwnerCanReadTheReservationWhateverTheCaseOfTheEmail() {
        inesReservationWithId(5L);

        assertThat(service.get(5L, " Ines@Altamar.example ", Role.EMPLOYEE).employeeEmail()).isEqualTo(INES);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"EMPLOYEE", "CLIENT_MANAGER"})
    void aReservationOfAnotherEmployeeCannotBeRead(Role role) {
        inesReservationWithId(5L);

        assertThatThrownBy(() -> service.get(5L, "rui@altamar.example", role))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("not your reservation");
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OPERATOR", "ADMIN"})
    void operatorsAndAdminsCanReadAReservationOfAnotherEmployee(Role role) {
        inesReservationWithId(5L);

        assertThat(service.get(5L, "op@altamar.example", role).employeeEmail()).isEqualTo(INES);
    }

    @Test
    void theActiveReservationOfTheCallerIsReturned() {
        when(reservations.findByEmployeeEmailAndStatus(INES, ReservationStatus.ACTIVE))
                .thenReturn(Optional.of(Reservation.hold(scooter, INES, NOW)));

        assertThat(service.active(" Ines@Altamar.example ")).hasValueSatisfying(reservation -> {
            assertThat(reservation.status()).isEqualTo(ReservationStatus.ACTIVE);
            assertThat(reservation.vehicleCode()).isEqualTo("SC-001");
        });
    }

    @Test
    void withoutAnActiveReservationNothingIsReturned() {
        when(reservations.findByEmployeeEmailAndStatus(INES, ReservationStatus.ACTIVE)).thenReturn(Optional.empty());

        assertThat(service.active(INES)).isEmpty();
    }

    @Test
    void cancellingFreesTheScooter() {
        Reservation reservation = activeReservationWithId(5L);

        ReservationDto cancelled = service.cancel(5L, " Ines@Altamar.example ");

        assertThat(cancelled.status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void aReservationOfAnotherEmployeeCannotBeCancelled() {
        Reservation reservation = reservationWithId(5L);

        assertThatThrownBy(() -> service.cancel(5L, "rui@altamar.example"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("not your reservation");
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.RESERVED);
    }

    @Test
    void aReservationThatEndedWhileWaitingForTheLockCannotBeCancelled() {
        reservationWithId(5L);
        when(reservations.findByVehicleIdAndStatus(1L, ReservationStatus.ACTIVE)).thenReturn(Optional.empty());

        assertNotActive();
    }

    @Test
    void cancellingAnOldReservationLeavesTheNewOneOfTheSameScooterAlone() {
        reservationWithId(5L);
        Reservation newer = Reservation.hold(scooter, "rui@altamar.example", NOW);
        ReflectionTestUtils.setField(newer, "id", 6L);
        when(reservations.findByVehicleIdAndStatus(1L, ReservationStatus.ACTIVE)).thenReturn(Optional.of(newer));

        assertNotActive();
        assertThat(newer.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
    }

    @Test
    void cancellingAnUnknownReservationIsNotFound() {
        when(reservations.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel(99L, INES)).isInstanceOf(NotFoundException.class);
    }

    private void assertNotActive() {
        assertThatThrownBy(() -> service.cancel(5L, INES))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("reservation not active");
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.RESERVED);
    }

    private Reservation reservationWithId(Long id) {
        scooter.reserve();
        Reservation reservation = Reservation.hold(scooter, INES, NOW);
        ReflectionTestUtils.setField(reservation, "id", id);
        when(reservations.findById(id)).thenReturn(Optional.of(reservation));
        return reservation;
    }

    private Reservation activeReservationWithId(Long id) {
        Reservation reservation = reservationWithId(id);
        when(reservations.findByVehicleIdAndStatus(1L, ReservationStatus.ACTIVE)).thenReturn(Optional.of(reservation));
        return reservation;
    }

    private void inesReservationWithId(Long id) {
        when(reservations.findById(id)).thenReturn(Optional.of(Reservation.hold(scooter, INES, NOW)));
    }

    private void assertRefused(String reason) {
        assertThatThrownBy(() -> service.reserve(INES, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage(reason);
        verify(reservations, never()).save(any());
    }

    private void departmentUses(long activeTrips, long activeReservations, int max) {
        when(employees.lockAndGetDepartment(INES)).thenReturn(Optional.of(LOGISTICS));
        when(quotas.findWithLockByDepartmentIgnoreCase(LOGISTICS))
                .thenReturn(Optional.of(new DepartmentQuota(LOGISTICS, max)));
        when(trips.countActiveByDepartment(LOGISTICS)).thenReturn(activeTrips);
        when(reservations.countActiveByDepartment(LOGISTICS)).thenReturn(activeReservations);
    }

    private Reservation inesReserves(Vehicle vehicle) {
        vehicle.reserve();
        Reservation reservation = Reservation.hold(vehicle, INES, NOW);
        when(reservations.findByEmployeeEmailAndStatus(INES, ReservationStatus.ACTIVE))
                .thenReturn(Optional.of(reservation));
        return reservation;
    }

    private Reservation activeOnScooter() {
        scooter.reserve();
        Reservation reservation = Reservation.hold(scooter, INES, NOW);
        when(reservations.findByVehicleIdAndStatus(1L, ReservationStatus.ACTIVE)).thenReturn(Optional.of(reservation));
        return reservation;
    }
}
