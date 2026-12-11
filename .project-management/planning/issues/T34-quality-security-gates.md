# T34 — Ajouter les portes Tester et Security

## Objectif
Bloquer la progression quand les tests ou controles de securite echouent et
renvoyer des preuves exploitables au Developer.

## Inclus
- Agent Tester via `TestRunnerPort` et rapport de tests types.
- Agent Security via `ScannerPort` et findings classes avec evidence.
- Orchestration comme portes bloquantes apres l'implementation.
- Reprise controlee vers Developer et escalade apres trois tentatives ou
  depassement de budget/echeance.

## Exclus
Scanner des systemes reels sans autorisation, masquer des findings, seuils
non approuves, ou action automatique sur production.

## Prerequis
T33 ; outils et donnees de test synthétiques ; politique approuvee de severite
et de blocage des findings.

## Livrables
Contrats, agents/test doubles et tests d'integration des portes avec
l'orchestrateur.

## Criteres d'acceptation
- [ ] Un echec de tests ou finding bloquant empeche le succes du run et rend
  les preuves accessibles au Developer.
- [ ] Un retour au Developer incrémente correctement la tentative et respecte
  budget/echeance.
- [ ] A la limite de trois tentatives, ou si budget/echeance sont depasses,
  aucun nouvel appel agent n'est lance et un humain est sollicite.
- [ ] Les erreurs de scanner et d'execution sont visibles, sans succes de
  substitution ni divulgation de secrets.
- [ ] Les tests sont reproductibles et n'appellent aucun scanner distant ou
  depot de production.
