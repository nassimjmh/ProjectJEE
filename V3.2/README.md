# V3.2 - Section critique avec verrou

Même fonctionnement que V3.1, mais les méthodes du superviseur sont `synchronized`. « Vérifier puis réserver » devient une **section critique** : un seul thread à la fois. Deux voisins qui arrivent ensemble passent l'un après l'autre, et le second est refusé. La course de V3.1 disparaît. La pause de 15 ms est gardée, pour montrer que le verrou suffit.

`getState` renvoie une copie des fourchettes : Spring les transforme en JSON après la sortie de la méthode, donc hors du verrou.

## Limites

Tout passe par un superviseur central : s'il tombe, plus personne ne mange. `synchronized` ne protège qu'une JVM, donc avec deux superviseurs il ne sert plus à rien. Enfin, il n'y a pas d'équité : un philosophe peut être refusé plusieurs fois de suite. C'est ce qui motive V3.3.

## Lancement

Depuis `V3.2/` :

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -N 5
```

`run.ps1` a été généré par IA pour simplifier le lancement sous Windows. Ctrl+C arrête tout.

Tableau de bord : http://localhost:8080/

## Lancement avec IntelliJ

1. JDK `openjdk-21`.
2. Lancer la configuration **PhilosophesV3.2 x5** (moniteur, superviseur et 5 philosophes).
3. Ouvrir http://localhost:8080/

## Ports

Moniteur : 8080. Philosophe i : 8080 + i (id déduit du port). Superviseur : 9090.

## Changer le nombre de philosophes

```
java -jar supervisor-service/target/supervisor-serviceV3.2-0.0.1-SNAPSHOT.jar --supervisor.fork-count=6
java -jar philosophe/target/philosopheV3.2-0.0.1-SNAPSHOT.jar --server.port=8086 --philosopher.count=6
```

Dans IntelliJ : `--supervisor.fork-count=6` pour le superviseur, `--server.port=808X --philosopher.count=6` pour chaque philosophe.

## Tests

`SupervisorTests` (sans réseau) reprend le scénario de V3.1 : P1 et P2 demandent la fourchette 2 au même instant. Cette fois, un seul des deux l'obtient.
