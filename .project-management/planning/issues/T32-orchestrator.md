# T32 — Implementer l'orchestrateur deterministe persistant

## Objectif
Coordonner les agents par leurs contrats, persister l'etat des runs et
appliquer les budgets, echeances, portes et escalades.

## Inclus
- Machine a etats deterministe qui est seule a dispatcher les `TaskEnvelope`
  vers les ports entrants des agents.
- Persistance PostgreSQL de l'etat, des transitions, tentatives, decisions et
  references de preuve.
- Reprise apres panne, correlation, timeouts/annulation et audit explicite.
- Portes humaines pour approbation du plan, merge et mise en production.
- Escalade humaine apres trois tentatives, depassement budget ou echeance.
- Configuration de stockage dediee, sans modifier les deux configurations
  PostgreSQL existantes.

## Exclus
Appels directs entre agents, execution non deterministe par prompt, choix du
fournisseur de modele, merge ou deploiement automatique sans approbation.

## Prerequis
T30 et T31 ; mode de persistance et budget approuves ; contrat de reprise
apres panne documente.

## Livrables
`orchestrator-service`, stockage isole, transitions typees et tests de
reprise/concurrence sur une base de test dediee.

## Criteres d'acceptation
- [ ] Chaque transition validee est persistee et un redemarrage reprend un
  run sans perdre son etat ni inventer un succes.
- [ ] Seul l'orchestrateur invoque les agents via `agent-sdk` ; ArchUnit
  interdit l'import des implementations agent.
- [ ] Les portes humaines du plan, merge et production ne peuvent etre
  franchies sans approbation tracee.
- [ ] Un echec de porte retourne les preuves au Developer ; apres trois
  tentatives, ou budget/echeance depasse, le run est escalade a un humain.
- [ ] La semantique de comptage des tentatives est definie dans le contrat
  avant implementation ; aucun appel externe n'est fait par les tests.
- [ ] La nouvelle configuration PostgreSQL ne modifie ni ne reutilise
  implicitement les configurations LogService et RAG existantes.
