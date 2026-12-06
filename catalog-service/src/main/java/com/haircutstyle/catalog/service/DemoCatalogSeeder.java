package com.haircutstyle.catalog.service;

import com.haircutstyle.catalog.model.ServiceOffering;
import com.haircutstyle.catalog.repository.ServiceOfferingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Adds the demo catalog and image paths without replacing existing service data. */
@Component
public class DemoCatalogSeeder implements ApplicationRunner {

    private final ServiceOfferingRepository repository;
    private final boolean enabled;

    public DemoCatalogSeeder(
            ServiceOfferingRepository repository,
            @Value("${haircutstyle.catalog.seed-demo-data:true}") boolean enabled
    ) {
        this.repository = repository;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }

        Map<String, ServiceOffering> existingByName = new HashMap<>();
        List<ServiceOffering> changed = new ArrayList<>();
        repository.findAll().forEach(service ->
                existingByName.put(normalize(service.getName()), service)
        );

        for (CatalogEntry entry : catalog()) {
            ServiceOffering existing = existingByName.get(normalize(entry.name()));
            if (existing != null) {
                // Keep the salon's current description, price, duration and status.
                if (!Objects.equals(existing.getImageUrl(), entry.imageUrl())) {
                    existing.setImageUrl(entry.imageUrl());
                    changed.add(existing);
                }
                continue;
            }

            ServiceOffering service = new ServiceOffering();
            service.setName(entry.name());
            service.setDescription(entry.description());
            service.setCategory(entry.category());
            service.setPrice(new BigDecimal(entry.price()));
            service.setCurrency("TND");
            service.setDurationMinutes(entry.durationMinutes());
            service.setActive(true);
            service.setImageUrl(entry.imageUrl());
            changed.add(service);
            existingByName.put(normalize(entry.name()), service);
        }

        repository.saveAll(changed);
    }

    private static String normalize(String name) {
        return name == null ? "" : name.strip().toLowerCase(Locale.ROOT);
    }

    private static List<CatalogEntry> catalog() {
        return List.of(
                new CatalogEntry("Coupe et barbe", "Une coupe soignée associée à une taille de barbe précise.", "Coupe et barbe", "30.00", 60, "/images/services/coupe-et-barbe.jpg"),
                new CatalogEntry("Soin capillaire", "Un soin nourrissant pour des cheveux plus souples et faciles à coiffer.", "Soins", "35.00", 60, "/images/services/soin-capillaire.jpg"),
                new CatalogEntry("Coupe classique", "Une coupe nette et intemporelle adaptée à votre style.", "Coupe", "15.00", 30, "/images/services/coupe-classique.jpg"),
                new CatalogEntry("Coupe premium", "Une coupe personnalisée avec finitions et coiffage soigné.", "Coupe", "25.00", 45, "/images/services/coupe-premium.jpg"),
                new CatalogEntry("Taille de barbe", "Mise en forme de la barbe et finitions précises au rasoir.", "Barbe", "12.00", 20, "/images/services/beard-trim.jpg"),
                new CatalogEntry("Dégradé bas", "Un dégradé discret qui fond progressivement les côtés.", "Dégradé", "18.00", 35, "/images/services/degrade-bas.jpg"),
                new CatalogEntry("Dégradé moyen", "Un dégradé équilibré, travaillé à mi-hauteur.", "Dégradé", "18.00", 35, "/images/services/degrade-moyen.jpg"),
                new CatalogEntry("Dégradé haut", "Un dégradé marqué avec côtés très courts et contours nets.", "Dégradé", "20.00", 40, "/images/services/degrade-haut.jpg"),
                new CatalogEntry("Taper fade", "Un fondu précis autour des tempes et de la nuque.", "Dégradé", "20.00", 40, "/images/services/taper-fade.jpg"),
                new CatalogEntry("Coupe texturée", "Une coupe en couches qui donne du mouvement et du relief.", "Coupe", "20.00", 40, "/images/services/coupe-texturee.jpg"),
                new CatalogEntry("Buzz cut", "Une coupe courte uniforme réalisée à la tondeuse.", "Coupe", "12.00", 20, "/images/services/buzz-cut.jpg"),
                new CatalogEntry("Coupe aux ciseaux", "Une coupe entièrement travaillée aux ciseaux pour des lignes naturelles.", "Coupe", "18.00", 35, "/images/services/coupe-ciseaux.jpg"),
                new CatalogEntry("Coupe enfant", "Une coupe confortable et soignée, adaptée aux enfants.", "Coupe", "12.00", 25, "/images/services/coupe-enfant.jpg"),
                new CatalogEntry("Rasage traditionnel", "Un rasage de près avec serviette chaude et gestes traditionnels.", "Barbe", "15.00", 30, "/images/services/rasage-traditionnel.jpg"),
                new CatalogEntry("Contour de barbe", "Des contours redessinés avec précision pour une barbe nette.", "Barbe", "8.00", 15, "/images/services/contour-barbe.jpg"),
                new CatalogEntry("Shampoing et brushing", "Lavage suivi d'un séchage et d'un coiffage adaptés.", "Soins", "15.00", 30, "/images/services/shampooing-brushing.jpg"),
                new CatalogEntry("Soin du cuir chevelu", "Un lavage relaxant et un soin ciblé du cuir chevelu.", "Soins", "20.00", 35, "/images/services/soin-cuir-chevelu.jpg"),
                new CatalogEntry("Coloration complète", "Une coloration uniforme avec application professionnelle.", "Coloration", "45.00", 90, "/images/services/coloration.jpg"),
                new CatalogEntry("Mèches et balayage", "Des mèches lumineuses pour apporter relief et nuances.", "Coloration", "55.00", 100, "/images/services/meches-balayage.jpg"),
                new CatalogEntry("Définition des boucles", "Un coiffage qui définit les boucles et maîtrise les frisottis.", "Coiffage", "22.00", 40, "/images/services/boucles.jpg")
        );
    }

    private record CatalogEntry(
            String name,
            String description,
            String category,
            String price,
            int durationMinutes,
            String imageUrl
    ) {
    }
}
