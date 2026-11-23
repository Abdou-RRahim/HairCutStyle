
package com.haircutstyle.catalog.repository;

import com.haircutstyle.catalog.model.ServiceOffering;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceOfferingRepository
        extends JpaRepository<ServiceOffering, Long> {

    List<ServiceOffering> findByActiveTrue();

    List<ServiceOffering> findByCategoryIgnoreCase(String category);

    List<ServiceOffering> findByActiveTrueAndCategoryIgnoreCase(
            String category
    );
}
