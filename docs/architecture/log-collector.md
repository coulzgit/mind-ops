# Collecteur HTTP de logs

T08 fournit une première source HTTP JSON.

## Contrat

`POST /api/logs/collect`

Corps attendu :

```json
{
  "source": "server-01",
  "environment": "production",
  "occurredAt": "2026-12-04T12:00:00Z",
  "level": "ERROR",
  "service": "checkout-api",
  "correlationId": "trace-123",
  "message": "Connection refused",
  "stackTrace": "java.net.ConnectException",
  "metadata": {
    "host": "host-01"
  }
}
```

Réponses :

- `202 Accepted` : l'événement est validé et normalisé.
- `400 Bad Request` : champ obligatoire absent ou format invalide.
- `503 Service Unavailable` : collecteur désactivé.

## Configuration

La propriété `mindops.log.collector.enabled` active ou désactive la source.
Elle vaut `true` dans les exemples locaux. Aucun secret n'est requis.

Le collecteur ne persiste rien, ne crée aucun ticket et n'exécute aucune
classification métier. Il délègue l'événement normalisé au cas d'utilisation
`IngestLogEventUseCase` puis retourne son identifiant dans la réponse.
