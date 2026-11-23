package com.haircutstyle.availability.repository;

import com.haircutstyle.availability.model.AvailabilityMutex;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AvailabilityMutexRepository
        extends JpaRepository<AvailabilityMutex, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM AvailabilityMutex m WHERE m.id = :id")
    Optional<AvailabilityMutex> lockById(@Param("id") String id);
}
