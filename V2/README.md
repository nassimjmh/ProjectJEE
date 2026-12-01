# V2 - Superviseur naïf

N philosophes partagent N fourchettes gérées par un `supervisor-service`. Un philosophe demande sa fourchette gauche, puis sa droite, une à la fois. Le superviseur donne une fourchette si elle est libre, sans autre contrôle.

Version volontairement fragile :

- **Course** : « est-elle libre ? » puis « je la prends » sont deux étapes séparées. Deux philosophes peuvent obtenir la même fourchette. Une pause de 20 ms dans `takeFork` rend la faille visible.
- **Interblocage** : si chacun tient sa fourchette gauche, personne n'obtient sa droite.

## Lancement

Depuis `V2/` :

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -N 5
```

`run.ps1` a été généré par IA pour simplifier le lancement sous Windows. `-N` est le nombre de philosophes et de fourchettes, Ctrl+C arrête tout.

Tableau de bord : http://localhost:8080/

## Lancement avec IntelliJ

1. JDK `openjdk-21`.
2. Lancer la configuration **PhilosophesV2 x5** (moniteur, superviseur et 5 philosophes).
3. Ouvrir http://localhost:8080/

## Ports

Moniteur : 8080. Philosophe i : 8080 + i (id déduit du port). Superviseur : 9090.

## Changer le nombre de philosophes

```
java -jar supervisor-service/target/supervisor-serviceV2-0.0.1-SNAPSHOT.jar --supervisor.fork-count=6
java -jar philosophe/target/philosopheV2-0.0.1-SNAPSHOT.jar --server.port=8086 --philosopher.count=6
```

Dans IntelliJ : `--supervisor.fork-count=6` pour le superviseur, `--server.port=808X --philosopher.count=6` pour chaque philosophe.

## Tests

`SupervisorTests` montre les failles sans réseau :

- **course** : plusieurs philosophes demandent la fourchette 1 en même temps, et plus d'un l'obtient ;
- **interblocage** : chacun prend sa fourchette gauche, puis personne ne peut prendre sa droite.

Ces tests réussissent quand la faille existe : ils prouvent le défaut de cette version.
