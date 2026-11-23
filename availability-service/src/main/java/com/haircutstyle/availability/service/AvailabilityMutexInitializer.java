package com.haircutstyle.availability.service;

import com.haircutstyle.availability.model.AvailabilityMutex;
import com.haircutstyle.availability.repository.AvailabilityMutexRepository;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AvailabilityMutexInitializer implements ApplicationRunner {

    private final AvailabilityMutexRepository mutexRepository;

    public AvailabilityMutexInitializer(
            AvailabilityMutexRepository mutexRepository) {
        this.mutexRepository = mutexRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!mutexRepository.existsById("GLOBAL")) {
            mutexRepository.saveAndFlush(
                new AvailabilityMutex("GLOBAL")
            );
        }
    }
}
