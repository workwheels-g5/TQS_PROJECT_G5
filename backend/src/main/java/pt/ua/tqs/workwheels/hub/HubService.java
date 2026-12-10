package pt.ua.tqs.workwheels.hub;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@Service
public class HubService {

    private final HubRepository repository;
    private final DockedScooterCounter dockedScooters;

    public HubService(HubRepository repository, DockedScooterCounter dockedScooters) {
        this.repository = repository;
        this.dockedScooters = dockedScooters;
    }

    @Transactional(readOnly = true)
    public List<HubDto> listHubs() {
        return repository.findAllByOrderByNameAsc().stream().map(HubDto::from).toList();
    }

    @Transactional(readOnly = true)
    public HubDto getHub(Long id) {
        return HubDto.from(repository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional
    public HubDto registerHub(RegisterHubRequest request) {
        Hub hub = new Hub(request.code(), request.name(), request.capacity());
        if (repository.existsByCode(hub.getCode())) {
            throw new BusinessRuleException("a hub with code " + hub.getCode() + " already exists");
        }
        // A concurrent request with the same code is caught by the unique constraint (409 in ApiExceptionHandler).
        return HubDto.from(repository.saveAndFlush(hub));
    }

    /**
     * Locks the hub (the same lock the vehicle service takes when docking a scooter), so the count of
     * docked scooters cannot change between checking it and saving the new capacity.
     */
    @Transactional
    public HubDto updateHub(Long id, UpdateHubRequest request) {
        Hub hub = repository.findWithLockById(id).orElseThrow(() -> notFound(id));
        hub.update(request.name(), request.capacity(), dockedScooters.countDockedAt(hub));
        return HubDto.from(hub);
    }

    /**
     * Hubs other than {@code from} that still have a free slot, nearest first; hubs without coordinates come
     * last, by name. Used to tell where to go when a hub is full (R7).
     */
    @Transactional(readOnly = true)
    public List<NearbyHubDto> nearestWithFreeSpace(Hub from, int limit) {
        return repository.findAll().stream()
                .filter(hub -> !hub.getCode().equals(from.getCode()))
                .map(hub -> new Candidate(hub, hub.getCapacity() - dockedScooters.countDockedAt(hub),
                        from.distanceInMetresTo(hub)))
                .filter(candidate -> candidate.freeSlots() > 0)
                .sorted(Comparator.comparing(Candidate::sortDistance).thenComparing(c -> c.hub().getName()))
                .limit(limit)
                .map(Candidate::toDto)
                .toList();
    }

    private record Candidate(Hub hub, long freeSlots, OptionalDouble distance) {

        double sortDistance() {
            return distance.orElse(Double.MAX_VALUE);
        }

        NearbyHubDto toDto() {
            Long metres = distance.isPresent() ? Math.round(distance.getAsDouble()) : null;
            return new NearbyHubDto(hub.getId(), hub.getCode(), hub.getName(), (int) freeSlots, metres);
        }
    }

    private static NotFoundException notFound(Long id) {
        return new NotFoundException("hub " + id + " not found");
    }
}
