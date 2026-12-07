Auditer le diff de la PR courante par rapport à sa base sous l'angle sécurité,
sans modifier les fichiers, l'index ou l'historique.

- Examiner les secrets, les données sensibles, la validation des entrées,
  l'authentification, les autorisations, les dépendances et les failles
  pertinentes. Ne pas recopier de secret dans le rapport.
- Examiner les risques de fuite mémoire, de croissance non bornée du heap,
  d'OOM et d'épuisement des ressources : collections, caches, flux, buffers,
  requêtes paginées, connexions, threads et files d'attente. Vérifier les
  limites, leur application effective et la libération des ressources.
- Examiner les accès concurrents : états partagés, conditions de course,
  atomicité des contrôles d'accès, isolation des transactions, interblocages,
  annulations et timeouts. Identifier les scénarios nécessaires à l'impact.
- Privilégier les preuves ciblées et les tests non destructifs en environnement
  isolé ; ne pas lancer de charge ou de test intrusif contre un système réel.
  Ne pas inventer de seuil ni affirmer une fuite, un OOM ou une exploitation
  sans preuve ; distinguer risque plausible, reproduction et point non vérifié.
- Rapporter les constats classés par sévérité avec fichier, lignes, scénario,
  impact, preuve, correction proposée et limites. Mentionner les commandes et
  leurs résultats ainsi que les vérifications impossibles ou non exécutées.
- Appliquer `.github/agents/security.agent.md` : publier sur la PR un verdict
  motivé `PASS` ou `BLOCK`, sans exposer de secrets. Si la PR ou les droits ne
  sont pas disponibles, signaler le blocage sans prétendre avoir publié.
