# V3.3 - Protocole distribué par jetons

Il n'y a plus de superviseur : les philosophes s'échangent des messages HTTP. Le philosophe Pi gère la fourchette Fi et possède au départ son **jeton**, le droit exclusif de l'utiliser. Un jeton est unique, donc une fourchette ne peut pas servir à deux philosophes en même temps. Le moniteur ne fait qu'observer.

## Le protocole (`protocol/TokenService`)

1. Pi veut Fi et une autre fourchette au hasard. Il envoie sa demande datée à tous.
2. Un jeton libre va à la demande la plus ancienne.
3. Pi mange avec ses deux jetons, puis les rend (`DONE`).

Horloge logique : à chaque demande reçue, `horloge = max(locale, reçue) + 1`.

- **Pas d'interblocage** : la demande la plus ancienne obtient forcément ses deux jetons.
- **Pas de famine** : la date d'une demande ne change pas et les nouvelles passent après elle.
- Chaque jeton porte un **numéro de version** : un jeton reçu deux fois est ignoré.
- Les méthodes qui touchent à l'état sont `synchronized`, comme en V3.2.

## Kafka (`kafka/`)

Les événements (HUNGRY, EATING, DONE) passent par le topic `philosopher-events`. Les philosophes y écrivent (`EventPublisher`), le moniteur le lit (`KafkaEventListener`). Si le moniteur s'arrête, rien n'est perdu : il reprend là où il en était. Les jetons, eux, restent en HTTP.

## Pannes : Resilience4j (`resilience/PeerClient`)

- **Retry** (10 essais, 1 s d'écart) et **CircuitBreaker**, un par philosophe destinataire.
- Si un philosophe reste injoignable, les autres oublient sa demande et ne lui donnent plus de jetons.
- Un philosophe qui attend ses jetons plus de 15 s abandonne sa demande (`GAVE_UP`) et réessaie plus tard.

Essai : `docker stop philosophe3` ; les 4 autres continuent de manger, sans violation.

Limites : les jetons que le philosophe en panne avait en main sont perdus, et un philosophe qui redémarre seul peut dupliquer son jeton.

## Lancement

Avec Docker, depuis `V3.3/`, Docker Desktop démarré :

```powershell
cd monitor-service; .\mvnw.cmd clean package -DskipTests; cd ..
cd philosophe; .\mvnw.cmd clean package -DskipTests; cd ..
docker compose up -d --build
```

Tableau de bord : http://localhost:8080/. Pour suivre un philosophe : `docker logs -f philosophe3`. Pour tout arrêter : `docker compose down`. Dans Docker, les philosophes sont ralentis (3 à 6 s pour penser ou manger) pour qu'on puisse suivre le tableau de bord.

Sans Docker pour les services, avec `run.ps1` (généré par IA, il démarre Kafka dans Docker puis compile et lance tout) :

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -N 5
```

## Lancement avec IntelliJ

1. JDK `openjdk-21`.
2. Démarrer Kafka depuis `V3.3/` : `docker compose up -d kafka`.
3. Lancer la configuration **PhilosophesV3.3 x5** (moniteur et 5 philosophes).
4. Ouvrir http://localhost:8080/

## Ports

Moniteur : 8080. Philosophe i : 8080 + i (id déduit du port). Kafka : 9092.

## Changer le nombre de philosophes

```
java -jar monitor-service/target/monitor-serviceV3.3-0.0.1-SNAPSHOT.jar
java -jar philosophe/target/philosopheV3.3-0.0.1-SNAPSHOT.jar --server.port=8081 --philosopher.count=6
java -jar philosophe/target/philosopheV3.3-0.0.1-SNAPSHOT.jar --server.port=8086 --philosopher.count=6
```

Dans IntelliJ : `--server.port=808X --philosopher.count=6` pour chaque philosophe.

## Test

`TokenServiceTests` vérifie la règle de transfert : P1 a faim. Il garde F1 face à une demande plus récente, et la cède à une demande plus ancienne.
