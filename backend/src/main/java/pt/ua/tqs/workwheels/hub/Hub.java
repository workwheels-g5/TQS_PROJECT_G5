package pt.ua.tqs.workwheels.hub;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pt.ua.tqs.workwheels.common.BusinessRuleException;

/** A fixed docking point where e-scooters are picked up and returned. */
@Entity
@Table(name = "hub")
public class Hub {


    static final int MAX_CODE_LENGTH = 32;
    static final int MAX_NAME_LENGTH = 255;
    static final int MIN_CAPACITY = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int capacity;

    protected Hub() {
        // required by JPA
    }

    public Hub(String code, String name, int capacity) {
        this.code = requireText(code, "code", MAX_CODE_LENGTH);
        this.name = requireText(name, "name", MAX_NAME_LENGTH);
        this.capacity = requireCapacity(capacity);
    }


    /**
     * Changes the editable data of the hub. The code identifies the hub and never changes.
     * The capacity cannot go below the scooters currently docked at the hub.
     */
    public void update(String newName, int newCapacity, long dockedScooters) {
        String validName = requireText(newName, "name", MAX_NAME_LENGTH);
        int validCapacity = requireCapacity(newCapacity);
        if (validCapacity < dockedScooters) {
            throw new BusinessRuleException("capacity " + validCapacity + " is lower than the "
                    + dockedScooters + " scooters docked at hub " + code);
        }
        this.name = validName;
        this.capacity = validCapacity;
    }

    // The request DTOs already reject these values with 422; these checks keep the entity valid
    // whoever creates it (seed data, tests, other services).
    private static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " must have at most " + maxLength + " characters");
        }
        return trimmed;
    }

    private static int requireCapacity(int capacity) {
        if (capacity < MIN_CAPACITY) {
            throw new IllegalArgumentException("capacity must be at least " + MIN_CAPACITY);
        }
        return capacity;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getCapacity() {
        return capacity;
    }
}
