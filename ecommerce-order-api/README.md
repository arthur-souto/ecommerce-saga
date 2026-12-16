# ecommerce-order-api

Serviço de pedidos do ecommerce-saga. Cria o pedido como `PENDING` e publica o evento `ORDER_CREATED` no Kafka usando o padrão transactional outbox.

Projeto gerado pelo [Archwright](https://github.com/arthur-souto/archwright), com a arquitetura montada desde o primeiro commit.

## Resumo

| | |
|---|---|
| Arquitetura | Hexagonal em camadas |
| Spring Boot | 4.1.3 |
| Java | 25 |
| Persistência | MongoDB |
| Mensageria | Kafka |
| Documentação da API | springdoc (Swagger UI) |
| Pacote base | `io.github.arthursouto.ecommerceorderapi` |

## Estrutura de pacotes

```
domain
├── exceptions            exceções de domínio
└── model                 OrderDomain, OrderItemDomain, OrderStatus, OrderEvent, TypeOperation, StockEvent, ProcessedEventDomain
application
├── command               CreateOrderCommand, CreateOrderItemCommand (com Bean Validation)
├── mapper                OrderMapper, OrderEventMapper
├── port.in               CreateOrderInputPort, QueryOrderInputPort, CancelOrderInputPort, OrderListenerInputPort
├── port.out              OrderRepositoryOutputPort, ProcessedEventRepositoryOutputPort, OrderEventOutputPort,
│                         TransactionalOutputPort
└── usecase               CreateOrderUseCase, QueryOrderUseCase, CancelOrderUseCase, OrderListenerUseCase
infrastructure
├── adapter.in.web        OrderApi, OrderController, DTOs, OrderWebMapper, GlobalExceptionHandler
├── adapter.in.listener   OrderListener (consumer do tópico stock-events)
├── adapter.messaging.outbox   OrderOutboxAdapter, OutboxPublisher, OutboxCleanupJob
├── adapter.out.persistence    documentos, mapper e repositórios Mongo
├── adapter.transaction   MongoTransactionAdapter
└── config                UseCaseConfig, KafkaConfig, KafkaTopicConfig, OutboxConfig, OpenApiConfig
```

## Como rodar

Suba o Mongo do serviço (porta `27019`) e, na raiz do repositório, o Kafka (porta `9092`):

```shell
docker compose up -d
(cd .. && docker compose up -d)
```

Depois inicie a aplicação:

```shell
./mvnw spring-boot:run
```

A aplicação sobe na porta `8082`.

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8082/swagger-ui.html |
| OpenAPI | http://localhost:8082/v3/api-docs |
| Health | http://localhost:8082/actuator/health |

Para compilar e testar:

```shell
./mvnw verify
```

## API

### `POST /api/v1/orders`

Cria um pedido `PENDING` e grava o evento `ORDER_CREATED` no outbox, na mesma transação.

```json
{
  "items": [
    { "productId": "7d1e4f2a-8c3b-4e6d-a5f9-1b2c3d4e5f60", "quantity": 10 }
  ]
}
```

| Status | Quando |
|---|---|
| 201 | Pedido criado |
| 400 | Corpo inválido: `items` vazio, `productId` ausente ou `quantity` menor que 1 |
| 409 | Conflito de escrita concorrente, repita a requisição |
| 422 | Regra de negócio violada, como payload de evento acima do limite |

As respostas de erro seguem `application/problem+json` (RFC 9457). Nas falhas de validação, a propriedade `errors` traz o campo e a mensagem de cada erro.

A validação fica na entrada: o request do controller e o command da aplicação. O use case não valida.

### `GET /api/v1/orders`

Lista os pedidos com paginação (`page`, `size`, `sort`). Sem parâmetros, traz 20 por página, do mais novo para o mais antigo.

### `GET /api/v1/orders/{orderId}`

Retorna o pedido. Responde 404 se ele não existe e 400 se o id não é um UUID.

### `POST /api/v1/orders/{orderId}/cancel`

Cancela um pedido `PENDING` e grava o `ORDER_CANCELED` no outbox. Cancelar um pedido já cancelado responde 200 sem publicar de novo. Um pedido `CONFIRMED` responde 409.

## Eventos

O evento é publicado no tópico `order-events`, com o id do pedido como chave da mensagem.

```json
{
  "eventId": "uuid",
  "orderId": "uuid",
  "occurredAt": "2026-12-15T18:06:19.661838Z",
  "typeOperation": "ORDER_CREATED",
  "items": [{ "productId": "uuid", "quantity": 10 }]
}
```

| `typeOperation` | Quando é emitido |
|---|---|
| `ORDER_CREATED` | Pedido criado |
| `ORDER_CONFIRMED` | Estoque reservado |
| `ORDER_CANCELED` | Estoque rejeitado ou cancelamento pelo cliente |

### Eventos consumidos

O serviço consome o tópico `stock-events` (grupo `order-listener`):

| `typeOperation` | Efeito em um pedido `PENDING` |
|---|---|
| `STOCK_RESERVED` | Passa para `CONFIRMED` e publica `ORDER_CONFIRMED` |
| `STOCK_REJECTED` | Passa para `CANCELLED` e publica `ORDER_CANCELED` |

Um pedido fora de `PENDING` não muda. O `eventId` é registrado em `processed_events` na mesma transação, e eventos repetidos são ignorados.

Uma falha no consumo é retentada 3 vezes, com 1 segundo de intervalo, e depois vai para `stock-events-dlq`. Mensagens ilegíveis vão direto.

### Outbox

1. O use case salva o pedido e o documento do outbox na mesma transação Mongo.
2. O `OutboxPublisher` roda a cada `OUTBOX_PUBLISH_DELAY` ms e envia até 100 eventos pendentes, em ordem de criação.
3. Se o envio falha, a tentativa é contada e o ciclo para para preservar a ordem.
4. Ao atingir `OUTBOX_MAX_ATTEMPTS`, o evento vai para `order-events-dlq`.
5. Se já existe um evento falho com a mesma chave, o novo é marcado como bloqueado para não furar a ordem do pedido.
6. O `OutboxCleanupJob` remove os eventos publicados depois de `OUTBOX_RETENTION`.

## Configuração

Todas as propriedades têm valor padrão e podem ser sobrescritas por variável de ambiente.

| Variável | Padrão |
|---|---|
| `SERVER_PORT` | `8082` |
| `MONGO_DB_URL_CONNECTION` | `mongodb://admin:1234@localhost:27019/order_db?authSource=admin&directConnection=true` |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` |
| `ORDER_EVENTS_TOPIC` | `order-events` |
| `ORDER_EVENTS_DLQ_TOPIC` | `order-events-dlq` |
| `ORDER_EVENTS_TOPIC_PARTITIONS` | `3` |
| `ORDER_EVENTS_TOPIC_REPLICATION_FACTOR` | `1` |
| `STOCK_EVENTS_TOPIC` | `stock-events` |
| `STOCK_EVENTS_DLQ_TOPIC` | `stock-events-dlq` |
| `ORDER_LISTENER_GROUP_ID` | `order-listener` |
| `OUTBOX_PUBLISH_DELAY` | `2000` (ms) |
| `OUTBOX_MAX_ATTEMPTS` | `10` |
| `OUTBOX_RETENTION` | `7d` |
| `OUTBOX_CLEANUP_DELAY` | `3600000` (ms) |

## Testes

| Comando | O que roda | Precisa de Docker |
|---|---|---|
| `./mvnw clean test` | Testes unitários, de camada web e de arquitetura | Não |
| `./mvnw clean verify` | Os anteriores e os testes de integração | Sim |

Os de integração (`*IT`, no pacote `integration`) sobem MongoDB e Kafka com Testcontainers, sem usar os containers nem os dados do `docker-compose.yml`. O `OrderSagaIT` cobre o consumo de `stock-events`, os eventos publicados, a DLQ e as consultas HTTP. O `OrderConcurrencyIT` cobre o cancelamento simultâneo à reserva e o rollback do pedido com o outbox.

## Fitness functions

Os testes de arquitetura ficam em `src/test/java/io/github/arthursouto/ecommerceorderapi/architecture` e rodam no `./mvnw verify`.
O build quebrar quando alguém viola a arquitetura é intencional: é isso que mantém a estrutura certa ao longo do tempo.

Regras ativas neste projeto:

- `FF-LAY-01` (HexagonalLayersTest): Dependências só no sentido adapter/infrastructure → application → domain.
- `FF-LAY-02` (HexagonalLayersTest): Sem ciclos entre pacotes de primeiro nível.
- `FF-DOM-01` (DomainPurityTest): O domínio não depende de Spring, JPA, Hibernate, Lombok nem Jackson.
- `FF-PRT-01` (PortsTest): Tipos diretamente em port.in e port.out são interfaces.
- `FF-PRT-02` (PortsTest): Só casos de uso implementam portas de entrada.
- `FF-ADP-01` (AdaptersTest): Adapters de entrada não dependem de adapters de saída.
- `FF-ADP-02` (AdaptersTest): Controllers só em adapter.in.
- `FF-ADP-03` (AdaptersTest): Controllers falam com port.in, não com casos de uso nem repositórios.
- `FF-COD-01` (CodingRulesTest): Sem @Autowired em campo; injeção por construtor.
- `FF-COD-02` (CodingRulesTest): Domínio e aplicação não têm @Service, @Component nem @Repository.
- `FF-COD-03` (CodingRulesTest): Sem uso de System.out nem System.err.

- Para aceitar as violações que já existem e barrar só as novas, envolva a regra com `FreezingArchRule.freeze(...)`.
- Para desligar um grupo de regras, remova a classe de teste correspondente.
