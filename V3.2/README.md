# V3.2 - Section critique avec verrou

Même architecture que V3.1 : N philosophes (un microservice Spring Boot chacun), N fourchettes gérées par un `supervisor-service`, et chaque philosophe demande ses **deux fourchettes en une seule requête** (« tout ou rien »).

Seul changement : les méthodes du superviseur qui lisent ou modifient l'état des fourchettes sont `synchronized`. « Vérifier que F_i et F_i+1 sont libres, puis les réserver toutes les deux » devient une **section critique** : un seul thread de requête à la fois peut l'exécuter. Deux voisins qui arrivent en même temps passent l'un après l'autre : le premier réserve, le second voit la fourchette prise et est refusé. La course de V3.1 disparaît. La pause de 15 ms dans `takeBothForks` est conservée pour montrer que le verrou suffit, même avec une large fenêtre de course.

`getState` renvoie une **copie** des fourchettes : Spring transforme le résultat en JSON après la sortie de la méthode, donc hors du verrou. Renvoyer la `HashMap` interne laisserait un autre thread la modifier pendant cette lecture.

## Limites

- **Superviseur central** : tout passe par un seul service. S'il tombe, plus personne ne mange.
- **Un verrou `synchronized` ne protège qu'une JVM** : avec deux instances du superviseur, il ne sert plus à rien. C'est ce qui motive V3.3 (protocole distribué, sans superviseur).
- **Pas d'équité** : un philosophe refusé réessaie toutes les 100 ms. Rien n'empêche ses deux voisins de reprendre les fourchettes avant lui à chaque fois. En pratique les durées aléatoires le font manger, mais aucune attente maximale n'est garantie.

## Lancement en une commande (un seul terminal)

Depuis le dossier `V3.2/`, dans PowerShell, copier-coller :

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -N 5
```

`run.ps1` a été généré par IA pour faciliter le lancement du programme sur Windows (il n'est pas nécessaire au projet, IntelliJ suffit).

`-N` est le nombre de philosophes et de fourchettes (5 par défaut). Le script compile les trois modules, lance le moniteur, le superviseur et les N philosophes, puis attend. **Ctrl+C arrête tout.** Tableau de bord : http://localhost:8080/

Les sorties de chaque service sont écrites dans `V3.2/logs/` (dossier généré par le script, non versionné).

## Lancement avec IntelliJ

1. Utiliser le JDK `openjdk-21`.
2. Lancer la configuration **PhilosophesV3.2 x5** : elle démarre le moniteur, le superviseur et 5 philosophes.
3. Ouvrir le tableau de bord : http://localhost:8080/

## Ports

| Service | Port |
|---|---|
| Moniteur | 8080 |
| Philosophe i | 8080 + i (8081, 8082, ...) |
| Superviseur | 9090 |

L'identifiant d'un philosophe est déduit de son port. `--philosopher.id=X` reste possible pour le forcer.

## Changer le nombre de philosophes

Il faut donner le même N au superviseur et aux philosophes :

- superviseur : `--supervisor.fork-count=N`
- chaque philosophe : `--philosopher.count=N --server.port=808X`

Dans IntelliJ : dupliquer une configuration `PhilosopheApplicationV3.2 (x)`, mettre `--server.port=8086 --philosopher.count=6` dans *Program arguments*, et ajouter `--supervisor.fork-count=6` à la configuration du superviseur. Pour que tout démarre ensemble, ajouter la nouvelle configuration à **PhilosophesV3.2 x5**.

## API du superviseur (`/api/supervisor`)

- `POST /forks/take?leftFork=X&rightFork=Y&philosopherId=Z` : prendre les deux fourchettes (tout ou rien)
- `POST /forks/release?leftFork=X&rightFork=Y&philosopherId=Z` : rendre les deux fourchettes
- `POST /reset` : libérer toutes les fourchettes
- `GET /state` : propriétaire de chaque fourchette (`-1` = libre)

## Tests

`SupervisorTests` (sans réseau) reprend le scénario de V3.1 : deux voisins, P1 (fourchettes 1 et 2) et P2 (fourchettes 2 et 3), demandent au même instant. Cette fois, **un seul** obtient la fourchette 2 : le verrou supprime la course.
