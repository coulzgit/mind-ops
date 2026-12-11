# T33 — Piloter Planner, Developer et Reviewer

## Objectif
Executer un premier workflow agentique sur un depot synthétique/isole avec
des entrees et resultats types.

## Inclus
- Agents Planner, Developer et Reviewer raccordes par `agent-sdk`.
- Depot et outils simules/isoles ; livrables et preuves references dans
  `AgentResult`.
- Build et regles ArchUnit comme portes sur les changements du Developer.
- Jusqu'a l'agent Architect de T35, exiger un ADR/contrat d'architecture
  approuve par un humain avant toute tache Developer.

## Exclus
Appel direct entre agents, depots ou credentials de production, merge
automatique et activation d'un Deployer en production.

## Prerequis
T32 ; contrat d'entree/sortie de chaque role valide ; depot pilote synthetique
approuve.

## Livrables
Parcours de bout en bout deterministe sur doubles et rapport avec artefacts,
preuves, statut et decisions humaines.

## Criteres d'acceptation
- [ ] Le Planner produit une tache avec criteres d'acceptation et passe par la
  porte d'approbation humaine avant execution.
- [ ] Le Developer ne peut agir que dans le workspace autorise et retourne
  les artefacts et preuves de build.
- [ ] Le Reviewer evalue le diff via son port et produit un verdict motive ;
  il ne modifie pas le workspace.
- [ ] Un echec retourne des preuves au Developer ; aucune etape ne rend un
  succes si un port ou une verification echoue.
- [ ] Aucun agent n'appelle directement un autre et aucun service externe
  reel n'est utilise.
