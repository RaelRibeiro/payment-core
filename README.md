# Payment Core

Atomic transfers with Spring Boot, PostgreSQL, Kafka and Redis.

```mermaid
flowchart LR
A["Transfer request"] --> B["Ordered account locks"] --> C["Balance and receipt transaction"] --> D["Pending dispatch"] --> E["Kafka"]
```

## Run and verify

Run `mvn spring-boot:run -Dspring-boot.run.profiles=demo` with Java 21. Submit after startup:

```sh
curl -H 'Content-Type: application/json' -H 'Idempotency-Key: demo-1' -d '{"debit":"buyer","credit":"merchant","cents":250}' http://127.0.0.1:8082/transfers
curl http://127.0.0.1:8082/reconciliation
```

The demo profile seeds H2 with 10,000 cents. The test races 32 requests on eight workers, then checks replay, conflicting keys, insufficient funds and conservation of funds. For PostgreSQL, set PAYMENT_DB to the JDBC URL plus SPRING_DATASOURCE_USERNAME and SPRING_DATASOURCE_PASSWORD. Provision accounts separately. For delivery set DISPATCH_ENABLED=true, SPRING_KAFKA_BOOTSTRAP_SERVERS and SPRING_DATA_REDIS_HOST. Consumers must deduplicate by receipt ID because a crash after publish can repeat delivery. Redis leases expire and never determine balances. Run only with test accounts on loopback. This lab omits customer authentication and regulatory controls.

```sh
mvn -B test
```

## Local measurements

| Scenario | p50 ms | p95 ms | p99 ms |
|---|---:|---:|---:|
| GET /reconciliation | 2.1178 | 3.5854 | 4.2434 |

Run `python benchmarks/http_load.py --port 8082` against the local service. The script warms up with 16 requests, runs 240 validated loopback requests with eight clients and measures 3267.6 requests/s in this run. The [sample log](benchmarks/local.json) records one local run with synthetic data. These numbers describe the measured workload only. Production capacity depends on traffic patterns, external calls and deployment resources.
