# T40 — Securiser la chaine d'approvisionnement des modeles

Origine : ecart « Chaine d'approvisionnement des modeles » de `docs/security/secure-agentic-systems.md`, section 4.

## Objectif
Traiter les modeles comme des dependances critiques : versions figees,
provenance tracee et validation avant toute mise a jour.

## Inclus
- Registre des modeles autorises : identifiant, version effective, fournisseur,
  classification de donnees acceptee et route (locale ou cloud approuvee).
- Interdiction des alias mobiles (par exemple `*-latest`) pour les executions
  d'evaluation et d'agents ; la version effective est enregistree.
- Procedure de validation avant mise a jour : rejeu des evaluations T17 et T39.
- Trace de la version de modele utilisee dans chaque run et rapport.

## Exclus
Choix d'un fournisseur ou d'un modele, activation d'une route cloud, appel reel
sans autorisation, telechargement de modeles non approuves.

## Prerequis
T31 ; T17 ; fournisseurs et modeles approuves.

## Livrables
Registre versionne, verification a l'execution, procedure de mise a jour et
tests.

## Criteres d'acceptation
- [ ] Un modele absent du registre ou une version non figee est refuse.
- [ ] La version effective figure dans les resultats et l'audit.
- [ ] Une mise a jour exige la reussite des evaluations definies.
- [ ] La classification acceptee par modele est imposee par la gateway.
- [ ] Les tests n'appellent aucun fournisseur reel.

## Decisions encore ouvertes
Fournisseurs, modeles, emplacement du registre et politique de mise a jour :
a decider ; aucun choix RAG existant ne vaut approbation.
