# T28 — Configurer la sécurité HTTP

## Objectif
Encadrer l'exposition réseau et les origines autorisées.

## Inclus
Configuration TLS, CORS et paramètres externes nécessaires ; tests des politiques applicables.

## Exclus
Provisionnement de certificat ou déploiement réel non autorisé.

## Prérequis
T23 ; faire approuver les domaines et origines autorisés et le point de terminaison TLS.

## Livrables
Configuration non secrète et tests HTTP isolés.

## Critères d'acceptation
- [ ] Les tests couvrent une origine autorisée et une origine refusée selon la politique approuvée.
- [ ] Le guide identifie où TLS est terminé et comment vérifier la connexion chiffrée.
- [ ] Aucun certificat privé ou secret n'est versionné.
