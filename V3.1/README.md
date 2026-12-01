# V3.1 - Section critique sans verrou

Pour supprimer l'interblocage de V2, chaque philosophe demande ses **deux fourchettes en une seule requête** (« tout ou rien »). Le superviseur vérifie que les deux sont libres, puis les réserve. Personne ne garde une fourchette en attendant l'autre.

Défaut gardé volontairement : **la course**. Le serveur traite plusieurs requêtes en même temps, et « vérifier » puis « réserver » ne sont pas atomiques. Deux voisins peuvent recevoir la même fourchette. Une pause de 15 ms dans `takeBothForks` rend la faille visible. C'est corrigé en V3.2.

## Lancement

Depuis `V3.1/` :

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -N 5
```

`run.ps1` a été généré par IA pour simplifier le lancement sous Windows. Ctrl+C arrête tout.

Tableau de bord : http://localhost:8080/

## Lancement avec IntelliJ

1. JDK `openjdk-21`.
2. Lancer la configuration **PhilosophesV3.1 x5** (moniteur, superviseur et 5 philosophes).
3. Ouvrir http://localhost:8080/

## Ports

Moniteur : 8080. Philosophe i : 8080 + i (id déduit du port). Superviseur : 9090.

## Changer le nombre de philosophes

```
java -jar supervisor-service/target/supervisor-serviceV3.1-0.0.1-SNAPSHOT.jar --supervisor.fork-count=6
java -jar philosophe/target/philosopheV3.1-0.0.1-SNAPSHOT.jar --server.port=8086 --philosopher.count=6
```

Dans IntelliJ : `--supervisor.fork-count=6` pour le superviseur, `--server.port=808X --philosopher.count=6` pour chaque philosophe.

## Tests

`SupervisorTests` (sans réseau) : P1 (fourchettes 1 et 2) et P2 (fourchettes 2 et 3) demandent au même instant. Les deux obtiennent la fourchette 2 : le test réussit quand la faille existe.
