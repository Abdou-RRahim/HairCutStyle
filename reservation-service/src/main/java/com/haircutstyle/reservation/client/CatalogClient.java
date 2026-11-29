package com.haircutstyle.reservation.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class CatalogClient {

    private final RestClient restClient;

    public CatalogClient(RestClient catalogRestClient) {
        this.restClient = catalogRestClient;
    }

    public CatalogServiceResponse getService(Long serviceId) {
        try {
            CatalogServiceResponse response = restClient.get()
                    .uri("/api/v1/services/{id}", serviceId)
                    .retrieve()
                    .body(CatalogServiceResponse.class);

            if (response == null) {
                throw new CatalogIntegrationException(
                        "Catalog a renvoyé une réponse vide."
                );
            }

            return response;
        } catch (RestClientException exception) {
            throw new CatalogIntegrationException(
                    "Impossible de récupérer la prestation depuis Catalog.",
                    exception
            );
        }
    }
}