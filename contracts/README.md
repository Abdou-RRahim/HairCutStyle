# HairCutStyle — Contrats d'API

Ce dossier regroupe les contrats de communication utilisés par les microservices HairCutStyle.

## Organisation

```text
contracts/
├── README.md
├── rest/
│   ├── catalog-openapi.json
│   └── reservation-openapi.yaml
├── grpc/
│   └── availability.proto
└── soap/
    └── payment.xsd
```

## Contrats et services propriétaires

| Contrat centralisé | Service propriétaire | Source de référence dans le service |
|---|---|---|
| `rest/catalog-openapi.json` | Catalog Service | Documentation générée par `/v3/api-docs` |
| `rest/reservation-openapi.yaml` | Reservation Service | `reservation-service/src/main/java` et endpoints REST |
| `grpc/availability.proto` | Availability Service | `availability-service/src/main/proto/availability.proto` |
| `soap/payment.xsd` | Payment Service | `payment-service/src/main/resources/xsd/payment.xsd` |

## Règles de maintenance

1. Le contrat d'un service est maintenu en cohérence avec son implémentation et ses tests.
2. `availability.proto` a pour source propriétaire le dossier `availability-service`.
3. `payment.xsd` a pour source propriétaire le dossier `payment-service`.
4. Les copies de ces contrats présentes dans `reservation-service` servent à générer ses clients ; elles doivent rester identiques aux fichiers propriétaires.
5. Les fichiers de ce dossier sont des copies de référence destinées à faciliter la découverte, la revue et la documentation. Lorsqu'un contrat source change, sa copie centrale doit être mise à jour dans le même changement Git.
6. Le contrat Reservation reste provisoire jusqu'à l'intégration de la branche du collaborateur et la vérification des endpoints et réponses sur le service final.
7. Ne jamais documenter un endpoint, un champ ou un code d'erreur qui n'est pas supporté par l'implémentation ou un changement approuvé.

## Protocoles

- **REST / OpenAPI** : Catalog et Reservation.
- **gRPC / Protocol Buffers** : Availability.
- **SOAP / XSD** : Payment.

## Vérification

- JSON OpenAPI : valider la syntaxe JSON et vérifier `openapi`, `info` et `paths`.
- YAML OpenAPI : valider la syntaxe YAML et vérifier `openapi`, `info` et `paths`.
- Protobuf : compiler le contrat avec le plugin Maven du service Availability.
- XSD : lancer la génération JAXB et les tests Maven du service Payment.

Les URL et ports locaux ne sont pas considérés comme des valeurs de production. Ils doivent être configurés par variables d'environnement dans les déploiements.
