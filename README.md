# ecommerce-saga

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.3-6DB33F?logo=springboot&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-4.3.1-231F20?logo=apachekafka&logoColor=white)
![MongoDB](https://img.shields.io/badge/MongoDB-8-47A248?logo=mongodb&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Wrapper-C71A36?logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![OpenAPI](https://img.shields.io/badge/OpenAPI-springdoc_3.2.0-85EA2D?logo=swagger&logoColor=black)
![Lombok](https://img.shields.io/badge/Lombok-1.18.48-BC4521)
![JUnit](https://img.shields.io/badge/JUnit-Jupiter-25A162?logo=junit5&logoColor=white)
![Mockito](https://img.shields.io/badge/Mockito-mocks-78A641)
![Testcontainers](https://img.shields.io/badge/Testcontainers-integração-291A3F)
![ArchUnit](https://img.shields.io/badge/ArchUnit-1.5.1-4B5563)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue)](LICENSE)

Estudo de sistemas distribuídos: saga coreografada, idempotência e transactional outbox com Java, Kafka e MongoDB.

## Serviços

| Serviço | Porta | MongoDB | Responsabilidade |
|---|---|---|---|
| [ecommerce-catalog-api](ecommerce-catalog-api/README.md) | `8080` | `27017` / `catalog_db` | Cadastro de produtos |
| [ecommerce-stock-api](ecommerce-stock-api/README.md) | `8081` | `27018` / `stock_db` | Estoque e reservas |
| [ecommerce-order-api](ecommerce-order-api/README.md) | `8082` | `27019` / `order_db` | Pedidos |

Cada serviço tem o próprio banco e conversa com os outros só pelo Kafka. Todos usam arquitetura hexagonal, Spring Boot 4.1.3 e Java 25.

## Arquitetura

![Fluxo de pedidos com Kafka e saga](docs/images/fluxo-tecnico.svg)

O diagrama mostra o pedido passando por `STOCK_RESERVED` antes de `CONFIRMED`. Hoje o pedido vai de `PENDING` direto para `CONFIRMED` quando o estoque é reservado.

## Padrões usados

### Arquitetura

| Padrão | Como aparece no projeto |
|---|---|
| Microsserviços | Catálogo, estoque e pedidos são aplicações independentes |
| Monorepo | Os três serviços no mesmo repositório |
| Database per Service | Cada serviço tem o próprio MongoDB |
| Arquitetura Hexagonal (Ports and Adapters) | Pacotes `domain`, `application` e `infrastructure`, com portas de entrada e de saída |
| Inversão de Dependência | Os casos de uso dependem de portas, e os adapters as implementam |
| Fitness Functions | Testes ArchUnit verificam as regras de dependência entre as camadas |

### Mensageria e consistência

| Padrão | Como aparece no projeto |
|---|---|
| Arquitetura orientada a eventos (Publish/Subscribe) | Os serviços se comunicam por tópicos do Kafka |
| Saga coreografada | Pedido e estoque reagem aos eventos um do outro, sem orquestrador |
| Transação compensatória | `ORDER_CANCELED` devolve o estoque reservado |
| Reserva de recurso (Semantic Lock) | O estoque fica em `reserved` até o pedido ser confirmado ou cancelado |
| Transactional Outbox | Dado e evento gravados na mesma transação |
| Polling Publisher | O `OutboxPublisher` lê o outbox periodicamente e publica no Kafka |
| Limpeza do outbox | O `OutboxCleanupJob` apaga os eventos publicados antigos |
| Idempotent Consumer | `eventId` registrado em `processed_events` |
| Ordenação por chave | Eventos do mesmo pedido, ou SKU, vão para a mesma partição |
| Retry com intervalo fixo | 3 retentativas antes de desistir da mensagem |
| Dead Letter Queue | Tópicos `-dlq` para o que não pôde ser consumido ou publicado |

### Concorrência

| Padrão | Como aparece no projeto |
|---|---|
| Controle de concorrência otimista | O conflito de escrita da transação do MongoDB vira `ConflictException` |
| Atualização condicional atômica | O estoque só é reservado se houver quantidade disponível |
| Transição de estado condicional | A reserva só é confirmada ou cancelada se estiver `RESERVED` |

### Código e API

| Padrão | Como aparece no projeto |
|---|---|
| Use Case | Casos de uso na camada de aplicação, expostos por portas de entrada |
| Repository | Portas de persistência implementadas sobre o Spring Data MongoDB |
| Command | Objetos como `CreateOrderCommand` carregam os dados de entrada |
| DTO e Mapper | Modelos separados para web, domínio, documentos e eventos |
| Tratamento global de erros | Respostas de erro em `ProblemDetail` |

## Como rodar

Pré-requisitos: Java 25 e Docker.

Na raiz do repositório, suba o Kafka e o MongoDB de cada serviço:

```shell
docker compose up -d
docker compose -f ecommerce-catalog-api/docker-compose.yml up -d
docker compose -f ecommerce-stock-api/docker-compose.yml up -d
docker compose -f ecommerce-order-api/docker-compose.yml up -d
```

Espere os containers do MongoDB ficarem `healthy` (`docker ps`) e inicie cada aplicação em um terminal:

```shell
(cd ecommerce-catalog-api && ./mvnw spring-boot:run)
(cd ecommerce-stock-api && ./mvnw spring-boot:run)
(cd ecommerce-order-api && ./mvnw spring-boot:run)
```

O Swagger de cada serviço fica em `http://localhost:<porta>/swagger-ui.html`.

## Fluxo de ponta a ponta

1. Crie um produto. O estoque dele nasce com `available = 0`.

```shell
curl -i -X POST http://localhost:8080/api/v1/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"KB-001","name":"Mechanical Keyboard","description":"Tenkeyless","price":349.90}'
```

2. Use o `id` retornado para abastecer o estoque. O id do estoque é o id do produto.

```shell
curl -i -X PATCH http://localhost:8081/api/v1/stocks/<productId> \
  -H 'Content-Type: application/json' \
  -d '{"available":10}'
```

3. Crie o pedido. A resposta vem com `status = PENDING`.

```shell
curl -i -X POST http://localhost:8082/api/v1/orders \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"productId":"<productId>","quantity":4}]}'
```

4. Depois de alguns segundos, consulte o pedido e o estoque.

```shell
curl http://localhost:8082/api/v1/orders/<orderId>
curl http://localhost:8081/api/v1/stocks/<productId>
```

O pedido fica `CONFIRMED` e o estoque fica com `available = 6` e `reserved = 0`. Se a quantidade pedida for maior que o disponível, o pedido fica `CANCELLED` e o estoque não muda.

## A saga

```
order-api                      stock-api
PENDING ── ORDER_CREATED ────▶ reserva o estoque
                               │
CONFIRMED ◀── STOCK_RESERVED ──┤
   └──────── ORDER_CONFIRMED ─▶ baixa a reserva
                               │
CANCELLED ◀── STOCK_REJECTED ──┘
   └──────── ORDER_CANCELED ──▶ sem reserva, ignora
```

O cliente também pode cancelar um pedido `PENDING` em `POST /api/v1/orders/{orderId}/cancel`. O `ORDER_CANCELED` libera a reserva, se ela já existir.

| Pedido | Significado |
|---|---|
| `PENDING` | Criado, aguardando o estoque |
| `CONFIRMED` | Estoque reservado |
| `CANCELLED` | Estoque rejeitado ou cancelado pelo cliente |

O enum também tem `STOCK_RESERVED`, que ainda não é usado.

| Reserva | Significado | Efeito no estoque |
|---|---|---|
| `RESERVED` | Aguardando a decisão do pedido | Sai de `available` e entra em `reserved` |
| `CONFIRMED` | Pedido confirmado | Sai de `reserved` |
| `CANCELED` | Pedido cancelado | Sai de `reserved` e volta para `available` |

## API de pedidos

| Método | Rota | Descrição | Respostas |
|---|---|---|---|
| `POST` | `/api/v1/orders` | Cria um pedido | 201, 400, 409, 422 |
| `GET` | `/api/v1/orders?page=0&size=20` | Lista paginada, do mais novo para o mais antigo | 200 |
| `GET` | `/api/v1/orders/{orderId}` | Busca por id | 200, 400, 404 |
| `POST` | `/api/v1/orders/{orderId}/cancel` | Cancela um pedido `PENDING` | 200, 400, 404, 409 |

As rotas de produtos e de estoque estão no README de cada serviço.

## Tópicos

| Tópico | Publica | Consome (grupo) | Chave | Eventos |
|---|---|---|---|---|
| `product-events` | catalog | stock (`stock-listener`) | SKU | `PRODUCT_CREATED`, `PRODUCT_UPDATED`, `PRODUCT_DELETED` |
| `order-events` | order | stock (`stock-order-listener`) | `orderId` | `ORDER_CREATED`, `ORDER_CONFIRMED`, `ORDER_CANCELED` |
| `stock-events` | stock | order (`order-listener`) | `orderId` | `STOCK_RESERVED`, `STOCK_REJECTED` |

Cada tópico tem uma DLQ com o sufixo `-dlq`.

## Confiabilidade

- **Outbox:** o dado e o evento são gravados na mesma transação do MongoDB. O `OutboxPublisher` publica depois.
- **Idempotência:** a entrega é pelo menos uma vez. Os consumers registram o `eventId` em `processed_events`, na mesma transação da mudança, e ignoram repetidos.
- **Ordem:** a chave da mensagem mantém os eventos do mesmo pedido, ou SKU, na mesma partição.
- **Retry no consumo:** 3 retentativas com 1 segundo de intervalo. Depois a mensagem vai para a DLQ do tópico de origem. Mensagens ilegíveis vão direto.
- **Falha na publicação:** ao atingir `OUTBOX_MAX_ATTEMPTS`, o evento vai para a DLQ, e os próximos com a mesma chave ficam retidos.
- **Primeira subida:** os consumers usam `auto-offset-reset: earliest`, então um grupo novo lê os eventos publicados antes dele.

Para ver o que caiu em uma DLQ:

```shell
docker exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic order-events-dlq --from-beginning
```

## Rastreabilidade

Busque pelo `orderId` nos logs do order-api e do stock-api. O `eventId` que aparece em `saved to outbox` é o mesmo de `Event published` e do consumo no outro serviço.

## Testes

Em cada serviço:

```shell
./mvnw test
./mvnw verify
```

O `test` roda os testes unitários e de arquitetura. O `verify` roda também os de integração, que sobem MongoDB e Kafka com Testcontainers e precisam do Docker.

## Limitações conhecidas

- Não há alerta nem reprocessamento automático para as DLQs. Um pedido cujo evento caiu nelas fica parado até alguém agir.
- O pedido é confirmado assim que o estoque é reservado, então a janela para o cliente cancelar é curta.
- Excluir um produto com reserva pendente faz a confirmação e o cancelamento desse pedido falharem.
- O order-api não valida se o produto existe. O stock-api rejeita o pedido depois.
