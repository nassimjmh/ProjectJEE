# V3.3 - Protocole distribué par jetons

Il n'y a plus de superviseur. N philosophes (un microservice Spring Boot chacun) se partagent N fourchettes en s'envoyant des messages HTTP. Le philosophe Pi gère la fourchette Fi : au départ, il détient son **jeton**, qui est le droit exclusif de l'utiliser. Un jeton est unique, donc une fourchette ne peut pas servir à deux philosophes en même temps. Le moniteur ne fait qu'observer.

## Protocole (`TokenService`)

- **Choix des fourchettes** : pour chaque repas, Pi demande sa fourchette Fi et une autre fourchette tirée au hasard. Il n'y a pas de contrainte de voisinage.
- **Demande** : Pi incrémente son horloge de Lamport et envoie `REQUEST(id, horloge, fourchettes)` à tous les autres. Chacun la mémorise.
- **Priorité** : la demande la plus ancienne passe en premier, c'est-à-dire la plus petite horloge. À horloge égale, le plus petit id gagne.
- **Transfert** : un philosophe qui détient un jeton et ne mange pas avec cette fourchette l'envoie à la demande la plus ancienne qui la veut, la sienne comprise. Si c'est la sienne, il le garde. La règle est appliquée à chaque message reçu et à chaque fin de repas.
- **Repas** : Pi mange quand il a les deux jetons. À la fin, il envoie `DONE` à tous, et ses jetons partent vers les demandes en attente.
- **Horloge de Lamport** : à chaque demande reçue, `horloge = max(locale, reçue) + 1`. Une nouvelle demande est donc datée après toutes celles déjà vues.

## Interblocage et famine

- **Pas d'interblocage** : la demande la plus ancienne est prioritaire chez tous les détenteurs de ses deux jetons. Ils les lui envoient tous, au pire après la fin d'un repas en cours. Personne ne garde un jeton en attendant l'autre face à une demande plus ancienne : il n'y a pas d'attente circulaire.
- **Pas de famine** : la date d'une demande ne change pas, et les nouvelles demandes sont datées après elle. Il n'y a donc qu'un nombre fini de demandes à servir avant elle : chaque philosophe finit par manger.

## Délais et retransmission

- `RestTemplate` a un délai de connexion de 1 s et un délai de lecture de 3 s.
- Chaque message (REQUEST, DONE, jeton) est envoyé dans un thread à part, et renvoyé toutes les 500 ms tant que le destinataire n'a pas répondu. Un philosophe pas encore démarré reçoit donc les demandes dès qu'il démarre.
- Un message peut arriver deux fois sans conséquence :
  - une demande reçue deux fois remplace la même demande ;
  - une demande qui arrive après son DONE est ignorée ;
  - chaque jeton porte un **numéro de version**, augmenté à chaque transfert : un jeton reçu avec une version déjà vue est ignoré. Sans ce numéro, un jeton renvoyé après un délai dépassé pourrait exister en double.

## Concurrence

Le serveur web traite plusieurs messages en même temps (un thread par requête). Comme en V3.2, toutes les méthodes qui lisent ou modifient l'état (jetons, demandes, horloge) sont `synchronized`. Les appels HTTP partent dans d'autres threads, hors du verrou. Le philosophe affamé attend ses jetons avec `wait()`, et `notifyAll()` le réveille quand un jeton arrive.

## Événements vers le moniteur : Kafka

Le protocole entre philosophes reste en HTTP, comme le sujet l'impose. Les **événements** (HUNGRY, EATING, DONE) passent eux par Kafka, comme au TP3 :

- le philosophe les publie en JSON dans le topic `philosopher-events` (`EventPublisher`, `KafkaTemplate<String, String>`, clé = id du philosophe) ;
- le moniteur les lit avec `@KafkaListener` (`KafkaEventListener`, groupe `monitor`).

Ce que ça change :

- **Moniteur arrêté** : les événements attendent dans le topic. Au redémarrage, le moniteur reprend là où il s'était arrêté (offset du groupe `monitor`). Avant, avec un `POST`, ils étaient perdus.
- **Philosophe découplé** : il n'a plus besoin de connaître l'adresse du moniteur, seulement celle de Kafka.
- **Ordre** : le topic n'a qu'une partition, donc le moniteur lit les événements dans l'ordre où Kafka les a reçus. Le philosophe attend l'accusé de réception de son DONE (`send(...).get()`) avant de rendre ses jetons. Le DONE est donc toujours dans le topic avant le EATING du philosophe suivant, et le moniteur ne voit pas de fausse violation.
- Si Kafka est injoignable, l'événement est abandonné au bout de 3 s et un message d'erreur s'affiche. Le protocole, lui, continue.

Kafka tourne dans Docker. Il est joignable sur `localhost:9092` depuis le PC (IntelliJ, `run.ps1`) et sur `kafka:19092` depuis les autres conteneurs.

Essai réalisé avec `docker compose` : 64 événements en 40 s, 0 violation. Le moniteur est ensuite arrêté 15 s (`docker stop monitor`) puis relancé : il reprend la lecture du topic là où il s'était arrêté et reçoit aussi les événements publiés pendant son arrêt (92 événements en 25 s), toujours 0 violation et aucune erreur côté philosophes.

## Limites

- **Panne franche** : si un philosophe s'arrête, les jetons qu'il détient disparaissent avec lui. Les demandes qui portent sur ces fourchettes restent bloquées, et les autres philosophes réessaient sans fin de lui envoyer leurs messages.
- **Redémarrage** : un philosophe qui redémarre recrée son jeton. S'il ne l'avait plus, le jeton existe alors en double. Il faut donc relancer tout le monde ensemble.
- Ces deux points relèvent de la gestion des pannes (Resilience4j, partie DevOps).

## Lancement en une commande (un seul terminal)

Depuis le dossier `V3.3/`, dans PowerShell, copier-coller :

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -N 5
```

`run.ps1` a été généré par IA pour faciliter le lancement du programme sur Windows (il n'est pas nécessaire au projet, IntelliJ suffit).

`-N` est le nombre de philosophes et de fourchettes (5 par défaut). Le script démarre Kafka dans Docker (Docker Desktop doit être lancé), compile les deux modules, lance le moniteur et les N philosophes, puis attend. **Ctrl+C arrête tout.** Tableau de bord : http://localhost:8080/

Les sorties de chaque service sont écrites dans `V3.3/logs/` (dossier généré par le script, non versionné).

## Lancement avec IntelliJ

1. Utiliser le JDK `openjdk-21`.
2. Démarrer Kafka : `docker compose up -d kafka` depuis `V3.3/`.
3. Lancer la configuration **PhilosophesV3.3 x5** : elle démarre le moniteur et 5 philosophes.
4. Ouvrir le tableau de bord : http://localhost:8080/

## Lancement avec Docker

Chaque service a un `Dockerfile` (image `eclipse-temurin:21-jre`, comme au TP1) qui copie le jar construit par Maven. Le `docker-compose.yml` lance Kafka, le moniteur et 5 philosophes, chacun dans son conteneur. Le moniteur et les philosophes attendent que Kafka soit prêt (`healthcheck`).

Depuis le dossier `V3.3/`, Docker Desktop démarré :

```powershell
cd monitor-service; .\mvnw.cmd clean package -DskipTests; cd ..
cd philosophe; .\mvnw.cmd clean package -DskipTests; cd ..
docker compose up -d --build
```

Tableau de bord : http://localhost:8080/. Pour suivre un philosophe : `docker logs -f philosophe3`. Pour tout arrêter : `docker compose down`.

Dans Docker, `localhost` désigne le conteneur lui-même. Les philosophes s'appellent donc par le nom de leur conteneur : `PHILOSOPHER_PEER_HOST=philosophe{id}` donne `philosophe1`, `philosophe2`, etc. Kafka est joint par `SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:19092`. Hors Docker, `philosopher.peer-host` vaut `localhost`. Chaque philosophe garde son propre port (`SERVER_PORT=808i`), donc son id est toujours déduit du port.


## Ports

| Service | Port |
|---|---|
| Moniteur | 8080 |
| Philosophe i | 8080 + i (8081, 8082, ...) |
| Kafka | 9092 (depuis le PC), 19092 (entre conteneurs) |

L'identifiant d'un philosophe est déduit de son port. `--philosopher.id=X` reste possible pour le forcer.

## Changer le nombre de philosophes

Chaque philosophe doit connaître N, pour savoir à qui envoyer ses demandes : `--philosopher.count=N --server.port=808X`.

Dans IntelliJ : dupliquer une configuration `PhilosopheApplicationV3.3 (x)`, mettre `--server.port=8086 --philosopher.count=6` dans *Program arguments*, et ajouter `--philosopher.count=6` aux cinq autres. Pour que tout démarre ensemble, ajouter la nouvelle configuration à **PhilosophesV3.3 x5**.

## API d'un philosophe (`/api/philosopher`)

- `POST /request` : recevoir une demande `{ philosopherId, timestamp, forks }`
- `POST /done` : recevoir la fin d'un repas (même corps que la demande)
- `POST /token` : recevoir un jeton `{ fork, version }`
- `GET /state` : horloge, jetons détenus, demandes mémorisées

## API du moniteur (`/api/monitor`)

- `GET /` : tableau de bord
- `GET /state` : état de chaque philosophe, derniers événements, violations
- `GET /history` : tous les événements reçus
- `GET /violations` : fourchettes utilisées par deux philosophes à la fois (doit rester vide)

Le moniteur reçoit les événements par Kafka. `POST /api/monitor/event` existe toujours, pour en envoyer un à la main. Chaque événement EATING et DONE contient les fourchettes. S'il voit un EATING sur une fourchette qu'un autre n'a pas encore rendue (DONE), il enregistre une violation.

## Traces

Chaque philosophe écrit ses étapes dans sa console : `P3 demande [3, 5] (horloge 5)`, `P3 reçoit le jeton F5`, `P3 a les jetons [3, 5] et mange`, `P3 donne le jeton F5 à P5`.

Essai réalisé avec 5 philosophes pendant environ 45 s, tous démarrés presque en même temps : **0 violation**, 5 à 6 repas par philosophe.

## Tests

`TokenServiceTests` (sans réseau) vérifie la règle de transfert. P1 a faim, et donc une demande en cours :

- une demande plus récente de P3 sur F1 arrive : P1 garde F1 ;
- une demande plus ancienne de P2 sur F1 arrive : P1 cède F1.
