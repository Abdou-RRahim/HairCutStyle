package com.haircutstyle.availability.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "availability_mutex")
public class AvailabilityMutex {

    @Id
    private String id;

    protected AvailabilityMutex() {
    }

    public AvailabilityMutex(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
