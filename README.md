# Le dîner des philosophes en microservices

Projet JEE (Spring Boot) : N philosophes partagent N fourchettes, chacun est un microservice. Chaque dossier est une version autonome qui corrige la faille de la précédente. Le sujet est dans `projet.pdf`.

## Les versions

| Dossier | Ce qu'elle fait | Faille ou solution |
|---|---|---|
| `V1/` | Philosophes sans fourchettes, un moniteur affiche leurs états | Pas de partage, tout le monde mange |
| `V2/` | Un superviseur donne les fourchettes une par une | Course et interblocage, prouvés par des tests |
| `V3.1/` | Les deux fourchettes en une seule demande | Plus d'interblocage, mais la course reste |
| `V3.2/` | Superviseur avec `synchronized` | Plus de course, mais un superviseur central |
| `V3.3/` | Sans superviseur : protocole par jetons entre philosophes | Exclusion mutuelle, sans interblocage ni famine. Avec Docker, Kafka et Resilience4j |

Chaque dossier a son README : fonctionnement, lancement, ports et tests.

## Prérequis

- JDK 21 (`openjdk-21`)
- Docker Desktop, pour V3.3
- IntelliJ, facultatif : chaque version a ses configurations dans `.run/`

## Lancement

V1 à V3.2, depuis le dossier de la version :

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -N 5
```

V3.3, depuis `V3.3/` (Docker Desktop démarré) :

```powershell
cd monitor-service; .\mvnw.cmd clean package -DskipTests; cd ..
cd philosophe; .\mvnw.cmd clean package -DskipTests; cd ..
docker compose up -d --build
```

Tableau de bord : http://localhost:8080/

`run.ps1` a été généré par IA pour simplifier le lancement sous Windows.

## Démo (V3.3)

Depuis `V3.3/`, une fois tout lancé :

1. Tableau de bord : http://localhost:8080/ (états, fourchettes, repas, violations).
2. Voir les jetons circuler :
   ```powershell
   docker logs -f philosophe3
   ```
3. Kafka : lire le topic, puis arrêter le moniteur et le relancer, il reprend les événements manqués.
   ```powershell
   docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic philosopher-events --from-beginning
   docker stop monitor
   docker start monitor
   ```
4. Resilience4j : un philosophe tombe, les autres continuent.
   ```powershell
   docker stop philosophe3
   docker logs philosophe2
   ```
5. Le moniteur détecte une violation (deux faux philosophes sur la même fourchette) :
   ```powershell
   Invoke-RestMethod -Method Post http://localhost:8080/api/monitor/event -ContentType "application/json" -Body '{"philosopherId":98,"state":"EATING","logicalClock":1,"forks":[42,43]}'
   Invoke-RestMethod -Method Post http://localhost:8080/api/monitor/event -ContentType "application/json" -Body '{"philosopherId":99,"state":"EATING","logicalClock":1,"forks":[42,43]}'
   ```
6. Tout arrêter :
   ```powershell
   docker compose down
   ```

## Ports

Moniteur : 8080. Philosophe i : 8080 + i. Superviseur (V2 à V3.2) : 9090. Kafka (V3.3) : 9092.

## Tests

Dans chaque module, `.\mvnw.cmd test`.
