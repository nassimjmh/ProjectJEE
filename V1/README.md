# V1 - Philosophes gâtés

N philosophes (un microservice Spring Boot chacun) pensent, ont faim et mangent en boucle. Il n'y a pas de fourchettes : tout le monde peut manger en même temps. Chaque philosophe envoie ses états au moniteur.

## Lancement

Depuis `V1/` :

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -N 5
```

`run.ps1` a été généré par IA pour simplifier le lancement sous Windows. `-N` est le nombre de philosophes, Ctrl+C arrête tout.

Tableau de bord : http://localhost:8080/

## Lancement avec IntelliJ

1. JDK `openjdk-21`.
2. Lancer la configuration **PhilosophesV1 x5**.
3. Ouvrir http://localhost:8080/

## Ports

Moniteur : 8080. Philosophe i : 8080 + i, son id est déduit du port.

## Changer le nombre de philosophes

```
java -jar monitor-service/target/monitor-serviceV1-0.0.1-SNAPSHOT.jar
java -jar philosophe/target/philosopheV1-0.0.1-SNAPSHOT.jar --server.port=8081
java -jar philosophe/target/philosopheV1-0.0.1-SNAPSHOT.jar --server.port=8082
```

Dans IntelliJ : dupliquer une configuration `PhilosopheApplicationV1 (x)` avec `--server.port=8086`.

## Événements

Chaque philosophe envoie `POST /api/monitor/event` avec `{ philosopherId, state, logicalClock }`. `state` vaut HUNGRY, EATING ou DONE. L'horloge logique est un compteur propre à chaque philosophe, augmenté à chaque événement.
