# Modèle métier des événements de log

Le modèle `com.logops.logservice.domain.LogEvent` représente un événement
normalisé. Il ne dépend ni de Spring, ni de JPA, ni d'un collecteur, ni d'une
base de données.

## Champs obligatoires

- `id` : identifiant UUID domaine.
- `source` : origine normalisée, par exemple un serveur ou une application.
- `environment` : environnement d'exécution normalisé.
- `occurredAt` : horodatage UTC `Instant` où l'événement est survenu.
- `level` : niveau `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR` ou `FATAL`.
- `service` : nom non vide du service émetteur.
- `message` : contenu descriptif non vide.

`source`, `environment`, `service` et `message` sont nettoyés par suppression
des espaces périphériques. Un UUID absent ou une valeur non nulle attendue mais
absente produit une `IllegalArgumentException`.

## Champs optionnels

- `correlationId` : identifiant de corrélation de la trace.
- `stackTrace` : trace technique disponible avec le log.
- `metadata` : informations extensibles du serveur ou de l'application.

Une valeur optionnelle vide ou composée uniquement d'espaces est normalisée
vers `Optional.empty()`. Les métadonnées sont copiées dans une map immuable :
une clé vide est rejetée et une valeur `null` est rejetée.

Les métadonnées sont destinées aux données structurées supplémentaires. Elles
ne remplacent pas les champs obligatoires ni les identifiants de corrélation.
