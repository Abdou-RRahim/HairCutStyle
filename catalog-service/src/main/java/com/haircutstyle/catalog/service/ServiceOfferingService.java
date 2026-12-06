
package com.haircutstyle.catalog.service;

import com.haircutstyle.catalog.dto.ServiceOfferingRequest;
import com.haircutstyle.catalog.dto.ServiceOfferingResponse;
import com.haircutstyle.catalog.exception.ResourceNotFoundException;
import com.haircutstyle.catalog.model.ServiceOffering;
import com.haircutstyle.catalog.repository.ServiceOfferingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ServiceOfferingService {

    private final ServiceOfferingRepository repository;

    public ServiceOfferingService(ServiceOfferingRepository repository) {
        this.repository = repository;
    }

    // Retourner toutes les prestations actives
    public List<ServiceOfferingResponse> getAllActiveServices() {
        return repository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Rechercher une prestation par son identifiant
    public ServiceOfferingResponse getServiceById(Long id) {
        return toResponse(findEntityById(id));
    }

    // Créer une prestation
    public ServiceOfferingResponse createService(
            ServiceOfferingRequest request) {

        ServiceOffering serviceOffering = new ServiceOffering();

        serviceOffering.setName(request.name());
        serviceOffering.setDescription(request.description());
        serviceOffering.setCategory(request.category());
        serviceOffering.setPrice(request.price());
        serviceOffering.setCurrency(request.currency());
        serviceOffering.setDurationMinutes(request.durationMinutes());
        serviceOffering.setImageUrl(request.imageUrl());

        // Si active n'est pas fourni, la prestation est active par défaut.
        serviceOffering.setActive(
                request.active() == null || request.active()
        );

        ServiceOffering saved = repository.save(serviceOffering);

        return toResponse(saved);
    }

    // Modifier une prestation existante
    public ServiceOfferingResponse updateService(
            Long id,
            ServiceOfferingRequest request) {

        ServiceOffering existing = findEntityById(id);

        existing.setName(request.name());
        existing.setDescription(request.description());
        existing.setCategory(request.category());
        existing.setPrice(request.price());
        existing.setCurrency(request.currency());
        existing.setDurationMinutes(request.durationMinutes());

        // Si active est absent, conserver la valeur actuelle.
        if (request.active() != null) {
            existing.setActive(request.active());
        }

        // Les clients existants peuvent ne pas encore envoyer imageUrl.
        if (request.imageUrl() != null) {
            existing.setImageUrl(request.imageUrl());
        }

        ServiceOffering updated = repository.save(existing);

        return toResponse(updated);
    }

    // Supprimer une prestation
    public void deleteService(Long id) {
        ServiceOffering existing = findEntityById(id);
        repository.delete(existing);
    }

    // Recherche interne : conserve notre gestion de l'erreur 404.
    private ServiceOffering findEntityById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Prestation introuvable avec l'identifiant : "
                                        + id
                        )
                );
    }

    // Convertir l'entité en réponse destinée au client REST.
    private ServiceOfferingResponse toResponse(
            ServiceOffering serviceOffering) {

        return new ServiceOfferingResponse(
                serviceOffering.getId(),
                serviceOffering.getName(),
                serviceOffering.getDescription(),
                serviceOffering.getCategory(),
                serviceOffering.getPrice(),
                serviceOffering.getCurrency(),
                serviceOffering.getDurationMinutes(),
                serviceOffering.isActive(),
                serviceOffering.getImageUrl()
        );
    }
}
