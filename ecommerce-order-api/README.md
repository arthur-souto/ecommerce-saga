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
└── model                 OrderDomain, OrderItemDomain, OrderStatus, OrderEvent, TypeOperation
application
├── command               CreateOrderCommand, CreateOrderItemCommand (com Bean Validation)
├── mapper                OrderMapper, OrderEventMapper
├── port.in               CreateOrderInputPort, OrderListenerInputPort
├── port.out              OrderRepositoryOutputPort, OrderEventOutputPort, TransactionalOutputPort
└── usecase               CreateOrderUseCase, OrderListenerUseCase
infrastructure
├── adapter.in.web        OrderApi, OrderController, DTOs, OrderWebMapper, GlobalExceptionHandler
├── adapter.in.listener   OrderListener (consumer do tópico stock-events)
├── adapter.messaging.outbox   OrderOutboxAdapter, OutboxPublisher, OutboxCleanupJob
├── adapter.out.persistence    documentos, mapper e repositórios Mongo
├── adapter.transaction   MongoTransactionAdapter
└── config                UseCaseConfig, KafkaTopicConfig, OutboxConfig, OpenApiConfig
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

`typeOperation` aceita `ORDER_CREATED`, `ORDER_CONFIRMED` e `ORDER_CANCELED`. Hoje só `ORDER_CREATED` é emitido.

O serviço também consome o tópico `stock-events` (grupo `order-listener`), mas o `OrderListenerUseCase` ainda é um stub.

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
| `ORDER_LISTENER_GROUP_ID` | `order-listener` |
| `OUTBOX_PUBLISH_DELAY` | `2000` (ms) |
| `OUTBOX_MAX_ATTEMPTS` | `10` |
| `OUTBOX_RETENTION` | `7d` |
| `OUTBOX_CLEANUP_DELAY` | `3600000` (ms) |

## Testes

Os testes unitários não precisam de Mongo nem de Kafka. Cobrem mappers, use case, validação dos commands, controller (`@WebMvcTest`), adapters de persistência e transação, outbox (publisher, cleanup e adapter) e configurações.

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
