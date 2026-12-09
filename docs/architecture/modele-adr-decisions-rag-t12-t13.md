# Modèle d'ADR — Socle RAG et préparation de l'ingestion

## Statut et utilisation

**Statut : proposition à compléter et à approuver.** Ce modèle rassemble les
décisions de [T12](../../.ia/planning/issues/T12-decisions-rag.md) et les
décisions préalables à [T13](../../.ia/planning/issues/T13-ingestion-rag.md).
Il ne remplace pas l'ADR-012 existant et ne prouve ni l'approbation des choix,
ni la réalisation des tâches.

- Responsable de la décision : **à renseigner**.
- Date et référence de l'approbation : **à renseigner après décision**.
- Périmètre proposé : POC local d'apprentissage avec données synthétiques.
- Hors périmètre : ingestion de données réelles, achat de services et
  implémentation dans le cadre de ce document. T13 exclut les embeddings,
  la recherche et la génération.

## Contexte et objectif

Comprendre les étapes d'un RAG observable : préparation de documents,
embeddings, recherche de fragments autorisés, génération avec citations et
évaluation. Les tâches ultérieures restent conditionnées à leurs propres
prérequis. T12 dépend de T03 ; T13 dépend de T12, de l'approbation des sources
initiales et de la politique de rédaction des données.

## Décisions T12 à instruire

Les propositions suivantes ne sont pas des décisions approuvées. Pour chaque
ligne, renseigner le choix effectif, ses conditions et la référence à son
approbation dans la matrice en fin de document.

| Axe | Proposition et bénéfice | Alternative et compromis | Questions ouvertes |
|---|---|---|---|
| Sources | Documents synthétiques explicitement autorisés ; simplicité et limitation de l'exposition. | Documents internes ou de production : plus représentatifs, mais autorisations, confidentialité et expurgation plus complexes. | Liste initiale, formats et validation des contenus. |
| Embeddings | Modèle local multilingue via Ollama : apprentissage sans envoi du texte à un fournisseur externe. | API cloud : moins de contraintes matérielles locales, mais coûts, données transmises et dépendance fournisseur. | Modèle, version, dimension, licence, ressources et qualité en français à évaluer. |
| Stockage | PostgreSQL avec pgvector : réutilisation d'un composant connu. | Moteur vectoriel dédié : fonctionnalités et dimensionnement distincts, mais infrastructure supplémentaire. | Version de l'extension, capacités locales, migration et contrôle d'accès. |
| Génération | Modèle local via Ollama : expérimentation sur la machine. | Fournisseur cloud : choix de modèles et ressources externes, avec coûts et flux à approuver. | Modèle, version, licence, ressources et limites de contexte. |
| Java / Python | Java 21 et Spring AI pour le module RAG et ses adaptateurs ; `core-service` reste dédié à l'assemblage. | Python seul ou architecture hybride : écosystème d'expérimentation plus large, mais contrats et exploitation supplémentaires. | Répartition, déclencheur et contrats d'un éventuel composant Python. |
| Accès | ACL issues d'une configuration de confiance, refus par défaut et filtrage avant constitution du contexte. | Confiance dans les métadonnées des documents ou filtrage après génération : plus simple, mais ne protège pas les contenus interdits. | Identités, rôles, révocation et autorité de configuration. |

Le fonctionnement local évite un transfert intentionnel du corpus vers une API
cloud, mais ne supprime pas les risques de fuite locale ni les coûts matériels.
Tout passage au cloud nécessite une nouvelle approbation des données, des
destinataires, des coûts et des mesures de protection.

### Flux et frontières proposés

- Source synthétique approuvée → extraction et contrôle → fragments avec
  provenance et ACL → indexation ultérieure.
- Question et identité autorisée → recherche filtrée → contexte autorisé →
  génération avec citations ou refus explicite si le contexte est insuffisant.
- Domaine et application restent indépendants de Spring, des SDK, de
  PostgreSQL et d'Ollama ; les intégrations passent par des ports et adaptateurs.
  Java est proposé pour les cas d'utilisation ; Python pourrait être proposé
  séparément pour une évaluation ou expérimentation justifiée, avec contrat
  explicite et sans accès implicite aux données.
- Pour chaque flux, consigner le destinataire, les données transmises, les
  droits, la durée de conservation et l'approbation : **à compléter**.

## Décisions préalables à T13

### Sources et formats

Proposition : une liste explicite de fichiers synthétiques, sans données réelles
ni secrets, placés sous `ai/rag/sources/` ; les identifiants, versions, formats
et droits sont déclarés dans une configuration de confiance non secrète.

| Format | Statut initial à décider | Points à valider avant support |
|---|---|---|
| Markdown | Proposé pour le premier parcours pédagogique. | Encodage, chemins, taille et limites du découpage. |
| PDF | Envisagé, non déclaré pris en charge. | Extraction, fichiers chiffrés ou malformés, limites de pages et de ressources. |
| DOCX / DOC | Envisagés, non déclarés pris en charge. | Choix d'extracteurs, fichiers malformés, contenu embarqué et limites de ressources. |
| XML | Envisagé, non déclaré pris en charge. | Désactivation des entités externes et accès réseau, limites de profondeur et de taille. |
| CSV et autres textes | Envisagés, non déclarés pris en charge. | Encodage, séparateurs, taille et sensibilité des cellules ou métadonnées. |

**Liste initiale approuvée et référence : à compléter.** Les formats, sources
et extracteurs effectivement retenus nécessitent une décision explicite ; une
extension de fichier seule ne prouve ni le format ni l'autorisation.

### Droits d'accès et provenance

Proposition : un responsable désigné maintient une configuration versionnée et
protégée associant chaque source à un identifiant stable et à ses rôles ou
périmètres. Les rôles proviennent d'une autorité de confiance, jamais du
contenu du document ou d'une valeur non vérifiée fournie par le demandeur.

- Rôles, autorité d'attribution, responsable de configuration et procédure
  d'approbation : **à définir**.
- Source absente, identification ambiguë ou ACL absente/invalide : refus
  explicite et traçable, sans ingestion.
- Chaque fragment conserve l'identifiant et la référence de sa source, sa
  version, sa date et les droits issus de la configuration de confiance.
- Révocation ou modification des ACL : définir avant exploitation comment
  retirer ou réviser les fragments existants et empêcher leur utilisation
  pendant la mise à jour ; ne pas supposer que les droits copiés restent valides.

### Politique de rédaction et traitement des secrets

Proposition soumise à approbation : seules des données synthétiques sont
admises ; si un secret ou une donnée non autorisée est détecté, rejeter le
document plutôt que le publier ou l'expurger automatiquement. Ne pas recopier
le contenu détecté dans les fragments, les erreurs, les logs ou les métadonnées.
Journaliser uniquement une référence sûre et un motif non sensible.

Définir les contrôles, leur périmètre et leur gestion d'erreur : **à compléter**.
Une détection automatique peut manquer des secrets ; une source synthétique
n'est pas en soi une garantie d'absence de données sensibles. Les exemples et
tests de détection utilisent uniquement des valeurs fictives.

### Extraction, découpage et erreurs

- Découpage proposé par section, avec limites configurables et chevauchement
  éventuel : unité de mesure, algorithme, taille maximale, chevauchement et
  comportement sur contenu trop long **à approuver et tester**.
- Définir les limites de taille des fichiers et des sorties, d'exécution et de
  ressources ; refuser les formats non reconnus, documents invalides ou
  extraction incomplète selon une politique approuvée.
- Retourner une erreur explicite et traçable sans exposer de contenu ou de
  secrets ; ne pas traiter un échec comme une ingestion réussie.
- Contrat envisagé d'un fragment : identifiant, contenu autorisé, identifiant
  et référence de source, section ou localisation, version, date et ACL.
  Aucun vecteur n'est produit par T13.

## Configuration et versions — exemples non validés

Exemple conceptuel non secret, à adapter après décision ; il ne constitue pas
une configuration exécutable ni une validation :

```yaml
mindops:
  rag:
    enabled: false
    sources-config: a-definir
    chunking:
      strategy: a-definir
      max-size: a-definir
      overlap: a-definir
    embeddings:
      model: a-definir
      version: a-definir
      dimension: a-definir
```

Le modèle d'ADR-012 propose Java 21, Spring Boot 4.1.1 et Spring AI 2.0.3.
La résolution Maven de ces dépendances a été obtenue lors de la préparation
du socle ; elle ne prouve pas leur compatibilité fonctionnelle à l'exécution.
Avant de retenir une combinaison, renseigner les versions exactes, les sources
officielles, les commandes, les résultats et les limites des vérifications.
La version et la dimension d'un modèle ne doivent pas être inventées.

## Matrice de décisions et d'approbations

Renseigner uniquement des approbations effectives et leurs références ; une
case vide ou un statut « à valider » ne vaut pas accord.

| Décision à approuver | Choix final | Responsable, date et référence | Statut |
|---|---|---|---|
| Sources initiales et formats | À définir | À renseigner | À valider |
| Rôles, ACL et autorité de configuration | À définir | À renseigner | À valider |
| Politique de rédaction et rejet des secrets | À définir | À renseigner | À valider |
| Embeddings et génération : modèles et versions | À définir | À renseigner | À valider |
| Stockage, flux, coûts et données autorisées | À définir | À renseigner | À valider |
| Frontières Java/Python et versions compatibles | À définir | À renseigner | À valider |
| Extraction et limites de découpage T13 | À définir | À renseigner | À valider |

## Traçabilité des critères

| Critère | Preuve attendue avant validation |
|---|---|
| T12 — choix, alternatives, conséquences et limites | Tableau complété avec options retenues, compromis et limites. |
| T12 — sources, droits, stockage et flux approuvés | Références aux approbations explicites du responsable et coûts associés. |
| T12 — versions et responsabilités vérifiées | Sources et résultats vérifiables pour le couple de versions retenu et frontières Java/Python explicites. |
| T12 — livrables | Décision versionnée, contrats envisagés et configuration non secrète. |
| T13 — prérequis | T12 validée, liste initiale des sources et politique de rédaction approuvées. |
| T13 — provenance et droits | Test d'un document synthétique produisant des fragments associés à sa source et à ses droits. |
| T13 — refus explicite | Tests de document invalide ou non autorisé avec erreur traçable sans contenu sensible. |
| T13 — limites et secrets | Tests des limites approuvées de découpage et de l'absence des valeurs secrètes fictives utilisées dans les sorties, sans prétendre détecter tous les secrets. |

Les éléments de preuve de T13 seront produits lors de son implémentation ; ce
modèle ne constitue ni un pipeline ni une validation de ses tests.
