# HairCutStyle — Architecture globale

> Version de travail — 2 décembre 2026
> Ce document décrit les services et contrats identifiés dans le dépôt. Les ports du Reservation Service et de l'API Gateway, ainsi que les routes exactes du Gateway, restent à confirmer après les dernières modifications de l'équipe.

## 1. Objectif

HairCutStyle est une application de réservation de prestations de coiffure. L'architecture sépare le catalogue, la disponibilité, le paiement et l'orchestration des réservations en services métier indépendants. Les communications utilisent plusieurs styles de services web : REST, gRPC et SOAP.

## 2. Vue d'ensemble

```mermaid
flowchart TB
    U[Client / Navigateur] --> FE[Frontend Next.js — à réaliser]
    FE -->|HTTP REST| GW[API Gateway — en cours]
    GW -->|REST| CAT[Catalog Service]
    GW -->|REST| RES[Reservation Service]
    RES -->|REST| CAT
    RES -->|gRPC| AV[Availability Service]
    RES -->|SOAP 1.1| PAY[Payment Service]
    CAT --> DB1[(Stockage Catalog)]
    RES --> DB2[(Stockage Reservation)]
    AV --> DB3[(Stockage Availability)]
    PAY --> DB4[(Stockage Payment)]
```

**État de lecture du schéma :** les services et les appels sortants de Reservation sont présents dans le code examiné. Le routage exact du Gateway et l'intégration de bout en bout doivent encore être vérifiés lorsque le Gateway sera livré.

## 3. Responsabilités des services

| Composant | Responsabilité | Interface identifiée |
|---|---|---|
| Catalog Service | Gérer les prestations, leurs descriptions, catégories, prix, devises, durées et disponibilités d'activation | REST `/api/v1/services` et `/api/v1/services/{id}` |
| Availability Service | Vérifier les disponibilités et gérer les holds de créneaux | gRPC : `CheckAvailability`, `StreamAvailableSlots`, `HoldSlot`, `ConfirmHold`, `ReleaseHold` |
| Payment Service | Initier un paiement simulé, consulter son statut et délivrer un reçu | SOAP : `InitiatePayment`, `GetPaymentStatus`, `GetReceipt` |
| Reservation Service | Orchestrer la réservation en interrogeant Catalog, en bloquant le créneau avec Availability et en demandant le paiement à Payment | REST `/api/v1/reservations` |
| API Gateway | Point d'entrée HTTP prévu pour le frontend et routage vers les services | Configuration et routes à confirmer |
| Frontend Next.js | Interface utilisateur de consultation des prestations et de création/consultation des réservations | À développer |

## 4. Contrats et protocoles

Les copies de référence des contrats sont regroupées dans `contracts/` :

- `contracts/rest/catalog-openapi.json` : document OpenAPI généré depuis Catalog.
- `contracts/rest/reservation-openapi.yaml` : contrat préparé à partir des DTO et contrôleurs inspectés ; à reconfirmer après les modifications du service.
- `contracts/grpc/availability.proto` : contrat Protobuf identique au fichier source d'Availability.
- `contracts/soap/payment.xsd` : contrat XSD identique au fichier source de Payment.

Les fichiers Protobuf et XSD présents dans Reservation sont des copies utilisées pour générer ses clients ; les fichiers centraux servent à la consultation et à la documentation. Les sources d'exécution restent dans les services propriétaires.

## 5. Parcours métier : création d'une réservation

1. Le client choisit une prestation, un styliste et une date/heure.
2. Reservation récupère depuis Catalog les informations de la prestation. Le prix et la durée proviennent de Catalog ; ils ne sont pas fournis comme valeurs fiables par le navigateur.
3. Reservation calcule l'heure de fin à partir de la durée renvoyée par Catalog.
4. Reservation demande à Availability de bloquer le créneau (`HoldSlot`).
5. Reservation demande à Payment d'initier le paiement en ligne via SOAP.
6. Si Payment renvoie `SUCCEEDED`, Reservation demande à Availability de confirmer le hold (`ConfirmHold`).
7. Si la confirmation est positive, la réservation passe à `CONFIRMED`.
8. Si le paiement échoue (`FAILED`), le hold est libéré et la réservation passe à `PAYMENT_FAILED`.
9. Si le résultat du paiement ou la confirmation du hold est incertain, la réservation passe à `PAYMENT_UNKNOWN` et nécessite une réconciliation avant toute nouvelle tentative de paiement.

L'état `PAYMENT_UNKNOWN` ne doit jamais être présenté au frontend comme un paiement confirmé. Le frontend doit afficher un message indiquant que le résultat est en cours de vérification et ne doit pas proposer une nouvelle tentative de paiement automatique.

## 6. API Reservation identifiée

Préfixe : `/api/v1/reservations`

| Méthode | Route | Description |
|---|---|---|
| GET | `/{reservationId}` | Consulter une réservation |
| GET | `/customer/{customerId}` | Lister les réservations d'un client |
| POST | `/` | Créer une réservation ; header `Idempotency-Key` obligatoire ; réponse `201 Created` |

États métier présents dans le modèle : `PENDING_PAYMENT`, `CONFIRMED`, `PAYMENT_FAILED`, `PAYMENT_UNKNOWN`, `CANCELLED`.

## 7. Principes de fiabilité et de sécurité

- Chaque service conserve la responsabilité de ses données ; un service ne doit pas accéder directement à la base d'un autre.
- Le prix et la durée d'une prestation sont lus depuis Catalog.
- La création d'une réservation utilise une clé d'idempotence afin d'éviter la création répétée d'une même demande.
- Le client gRPC Availability utilise un deadline de trois secondes dans le code examiné.
- Le client REST Catalog configure un timeout de connexion de deux secondes et un timeout de lecture de trois secondes.
- Le client SOAP Payment configure les timeouts depuis `application.properties` (valeurs locales examinées : deux secondes de connexion et trois secondes de lecture).
- Les URL interservices doivent être configurables par variables d'environnement ; ne pas coder de secrets dans le frontend ou dans le dépôt.
- L'authentification, l'autorisation et la protection des routes restent à confirmer ou à implémenter selon le périmètre retenu.

## 8. Ports et configuration locale

Valeurs locales repérées dans les configurations examinées :

| Service | Adresse/port de développement identifié |
|---|---|
| Catalog | `http://localhost:8080` |
| Availability gRPC | `localhost:9090` |
| Payment SOAP | `http://localhost:8084/services` |
| Reservation | À confirmer après correction de configuration par l'équipe |
| API Gateway | À confirmer après livraison |
| Frontend Next.js | `http://localhost:3000` (valeur de développement prévue) |

Ces valeurs sont des configurations locales de développement, pas des adresses de production.

## 9. Travaux restant à valider

- Vérifier les routes et le port finaux de l'API Gateway.
- Vérifier les ports et URL du Reservation Service après les modifications de l'équipe.
- Tester les appels de bout en bout Frontend → Gateway → Reservation → Catalog/Availability/Payment.
- Vérifier que les SOAP Faults métier renvoyées par Payment sont distinguées des erreurs de transport dans Reservation.
- Définir la stratégie de réconciliation des paiements `UNKNOWN`.
- Finaliser Docker Compose, health checks, logs, timeouts et tests d'intégration.
- Ajouter les décisions finales d'authentification et d'autorisation si elles font partie du périmètre de livraison.
