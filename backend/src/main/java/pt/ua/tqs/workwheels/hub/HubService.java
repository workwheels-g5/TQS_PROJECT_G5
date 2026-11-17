package pt.ua.tqs.workwheels.hub;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HubService {

    private final HubRepository repository;

    public HubService(HubRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<HubDto> listHubs() {
        return repository.findAllByOrderByNameAsc().stream().map(HubDto::from).toList();
    }
}
