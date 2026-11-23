
package com.haircutstyle.catalog.controller;

import com.haircutstyle.catalog.dto.ServiceOfferingRequest;
import com.haircutstyle.catalog.dto.ServiceOfferingResponse;
import com.haircutstyle.catalog.service.ServiceOfferingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/services")
public class ServiceOfferingController {

    private final ServiceOfferingService service;

    public ServiceOfferingController(ServiceOfferingService service) {
        this.service = service;
    }

    // GET : récupérer toutes les prestations actives
    @GetMapping
    public List<ServiceOfferingResponse> getAllServices() {
        return service.getAllActiveServices();
    }

    // GET : récupérer une prestation par son identifiant
    @GetMapping("/{id}")
    public ServiceOfferingResponse getServiceById(
            @PathVariable Long id) {
        return service.getServiceById(id);
    }

    // POST : créer une nouvelle prestation
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceOfferingResponse createService(
            @Valid @RequestBody ServiceOfferingRequest request) {
        return service.createService(request);
    }

    // PUT : modifier une prestation existante
    @PutMapping("/{id}")
    public ServiceOfferingResponse updateService(
            @PathVariable Long id,
            @Valid @RequestBody ServiceOfferingRequest request) {
        return service.updateService(id, request);
    }

    // DELETE : supprimer une prestation
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteService(@PathVariable Long id) {
        service.deleteService(id);
    }
}
