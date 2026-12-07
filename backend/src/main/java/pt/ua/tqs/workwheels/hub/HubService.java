package pt.ua.tqs.workwheels.hub;

import java.util.List;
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

    private static NotFoundException notFound(Long id) {
        return new NotFoundException("hub " + id + " not found");
    }
}
