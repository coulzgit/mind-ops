# T31 — Definir les gateways de modeles et d'outils

## Objectif
Isoler l'acces aux modeles et outils derriere des ports et rendre la
classification des donnees executable et fail-closed.

## Inclus
- Definir `ModelGateway` et `ToolGateway` et leurs contrats d'erreur, timeouts
  et evidence.
- Router les classifications selon ADR-001 : Confidential local uniquement,
  Internal vers cloud seulement apres masquage et accord contractuel, Public ou
  Synthetic selon la route approuvee.
- Imposer allowlists, permissions minimales et audit des appels d'outils.
- Ajouter un test prouvant qu'aucune donnee Confidential ne sort vers un
  adaptateur cloud, y compris apres un echec local.
- Reutiliser les ports/adaptateurs MCP existants seulement si le contrat et
  l'allowlist correspondent ; eviter un second chemin qui les contourne.

## Exclus
Choix ou activation d'un fournisseur cloud/local, secrets de production,
appel cloud reel, outil destructif et acces direct aux bases.

## Prerequis
T30 ; politique de masquage et conditions contractuelles approuvees avant
d'activer une route cloud pour des donnees Internal.

## Livrables
Ports, routeur de classification, adaptateurs factices/isolables, audit
redige et tests de non-divulgation.

## Criteres d'acceptation
- [ ] Classification absente ou invalide traite la tache comme Confidential.
- [ ] Les donnees derivees utilisent la classification la plus stricte de
  toutes leurs sources.
- [ ] Un appel Confidential ne sollicite jamais le cloud ; le fallback cloud
  est refuse meme si l'adaptateur local echoue.
- [ ] Une route cloud Internal est impossible sans masquage et autorisation
  explicite ; les decisions de routage sont testees avec des doubles.
- [ ] Les outils hors allowlist ou sans permission sont refuses et l'audit ne
  divulgue ni secret ni contenu sensible.
- [ ] Aucun appel externe reel n'est requis pour les tests.

## Decisions encore ouvertes
Modeles locaux, materiel, fournisseur cloud et adaptateurs concrets restent
ouverts selon ADR-001.
