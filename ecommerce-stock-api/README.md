# ecommerce-stock-api

Serviço de estoque do ecommerce-saga. Mantém o estoque a partir dos eventos de produto do catálogo, reserva estoque quando um pedido é criado e publica o resultado (`STOCK_RESERVED` ou `STOCK_REJECTED`) no Kafka usando o padrão transactional outbox.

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
| Pacote base | `io.github.arthursouto.ecommercestockapi` |

## Estrutura de pacotes

```
domain
├── exceptions            exceções de domínio, incluindo ConcurrentStockChangeException e InvalidEventException
└── model                 StockDomain, ReservationDomain, ReservationItemDomain, ReservationStatus,
                          ProductEventDomain, OrderEventDomain, StockEvent, StockEventType, StockRejectionReason, UnavailableItem
application
├── command               UpdateStockCommand
├── port.in               QueryStockInputPort, UpdateStockInputPort, StockListenerInputPort, ProcessOrderInputPort
├── port.out              StockRepositoryOutputPort, ReservationRepositoryOutputPort, ProcessedEventRepositoryOutputPort,
│                         StockEventOutputPort, TransactionalOutputPort
└── usecase               QueryStockUseCase, UpdateStockUseCase, StockListenerUseCase, ProcessOrderUseCase
infrastructure
├── adapter.in.web        StockApi, StockController, DTOs, StockWebMapper, GlobalExceptionHandler
├── adapter.in.listener   StockCatalogListener (product-events), StockOrderListener (order-events)
├── adapter.messaging.outbox   StockOutboxAdapter, OutboxPublisher, OutboxCleanupJob
├── adapter.out.persistence    documentos, mappers e repositórios Mongo, outbox e TransactionalAdapter
└── config                UseCaseConfig, KafkaConfig, KafkaTopicConfig, MongoTransactionConfig, OpenApiConfig
```

## Como rodar

Suba o Mongo do serviço (porta `27018`) e, na raiz do repositório, o Kafka (porta `9092`):

```shell
docker compose up -d
(cd .. && docker compose up -d)
```

O Mongo roda como replica set, por causa das transações. Ao conectar por um cliente como o Compass, use `directConnection=true`, senão o cliente tenta resolver o nome interno `stock-mongodb` e falha com `getaddrinfo ENOTFOUND`.

Depois inicie a aplicação:

```shell
./mvnw spring-boot:run
```

A aplicação sobe na porta `8081`.

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8081/swagger-ui.html |
| OpenAPI | http://localhost:8081/v3/api-docs |
| Health | http://localhost:8081/actuator/health |

Para compilar e testar:

```shell
./mvnw verify
```

## API

O estoque é criado e removido pelos eventos de produto, então a API só consulta e ajusta a quantidade disponível.

| Método | Caminho | Descrição |
|---|---|---|
| GET | `/api/v1/stocks` | Lista os estoques com paginação |
| GET | `/api/v1/stocks/{id}` | Busca um estoque pelo id do produto |
| PATCH | `/api/v1/stocks/{id}` | Altera a quantidade disponível |

### `PATCH /api/v1/stocks/{id}`

```json
{ "available": 100 }
```

`available` é obrigatório e não pode ser negativo. `reserved` não é editável pela API: ele só muda quando um pedido reserva estoque.

| Status | Quando |
|---|---|
| 200 | Estoque atualizado |
| 400 | Corpo inválido: `available` ausente ou negativo, ou id que não é UUID |
| 404 | Estoque não encontrado |
| 409 | Conflito de escrita concorrente, repita a requisição |

As respostas de erro seguem `application/problem+json` (RFC 9457). Nas falhas de validação, a propriedade `errors` traz o campo e a mensagem de cada erro.

## Eventos consumidos

### `product-events` (grupo `stock-listener`)

Publicados pelo catálogo, mantêm o estoque em sincronia com os produtos.

```json
{
  "eventId": "uuid",
  "productId": "uuid",
  "name": "Mechanical Keyboard",
  "sku": "KB-001",
  "eventType": "PRODUCT_CREATED"
}
```

| `eventType` | Efeito |
|---|---|
| `PRODUCT_CREATED` | Cria o estoque com `available = 0`, `reserved = 0` e `active = true` |
| `PRODUCT_UPDATED` | Troca só `name` e `sku`, preservando as quantidades |
| `PRODUCT_DELETED` | Remove o estoque |

### `order-events` (grupo `stock-order-listener`)

Publicados pelo order-api.

```json
{
  "eventId": "uuid",
  "orderId": "uuid",
  "occurredAt": "2026-12-15T18:15:46.670788Z",
  "typeOperation": "ORDER_CREATED",
  "items": [{ "productId": "uuid", "quantity": 10 }]
}
```

| `typeOperation` | Efeito |
|---|---|
| `ORDER_CREATED` | Reserva o estoque ou rejeita o pedido |
| `ORDER_CONFIRMED` | Marca a reserva como `CONFIRMED` e baixa `reserved` |
| `ORDER_CANCELED` | Marca a reserva como `CANCELED` e devolve a quantidade para `available`. Sem reserva, é ignorado |

No `ORDER_CREATED`, o serviço soma os itens repetidos do mesmo produto e decide:

1. Produto sem estoque cadastrado: publica `STOCK_REJECTED` com `PRODUCT_NOT_FOUND`.
2. Estoque inativo ou com `available` menor que o pedido: publica `STOCK_REJECTED` com `INSUFFICIENT_STOCK` e a lista de itens indisponíveis.
3. Caso contrário, reserva cada produto com uma atualização condicional atômica no Mongo (`active`, `available >= quantidade`, baixa `available` e soma em `reserved`), em ordem crescente de id. Depois salva a reserva `RESERVED` e publica `STOCK_RESERVED`.

Se uma reserva falha porque o estoque mudou entre a leitura e a escrita, a transação inteira é desfeita e `ConcurrentStockChangeException` (409) sobe para o retry do Kafka.

### Idempotência

Cada evento consumido é registrado por `eventId` na mesma transação Mongo que aplica a mudança. Um evento já registrado é ignorado, e uma violação de unicidade por entrega concorrente é tratada como evento já processado.

### Retry e dead letter

O `KafkaConfig` configura um `DefaultErrorHandler` com 3 retentativas, 1 segundo entre elas, e publica o que continua falhando na DLQ do tópico de origem (`order-events-dlq` ou `product-events-dlq`). `InvalidEventException`, de mensagens que não são JSON válido, não é retentada e vai direto para a DLQ.

Um `PRODUCT_UPDATED` ou `PRODUCT_DELETED` para um produto que ainda não tem estoque lança `ResourceNotFoundException` e é retentado, o que cobre o caso de o evento chegar antes do `PRODUCT_CREATED`.

## Eventos publicados

O evento é publicado no tópico `stock-events`, com o id do pedido como chave da mensagem.

```json
{
  "eventId": "uuid",
  "orderId": "uuid",
  "occurredAt": "2026-12-15T18:15:47.120Z",
  "typeOperation": "STOCK_REJECTED",
  "reason": "INSUFFICIENT_STOCK",
  "unavailableItems": [{ "productId": "uuid", "request": 10, "available": 3 }]
}
```

`typeOperation` aceita `STOCK_RESERVED` e `STOCK_REJECTED`. Em `STOCK_RESERVED`, `reason` é nulo e `unavailableItems` é vazio. `reason` aceita `PRODUCT_NOT_FOUND` e `INSUFFICIENT_STOCK`. Para `PRODUCT_NOT_FOUND`, `available` vem `0`.

### Outbox

1. O use case grava o documento do outbox na mesma transação Mongo que reserva o estoque e registra o evento processado.
2. O `OutboxPublisher` roda a cada `OUTBOX_PUBLISH_DELAY` ms e envia até 100 eventos pendentes, em ordem de criação.
3. Se o envio falha, a tentativa é contada e o ciclo para para preservar a ordem.
4. Ao atingir `OUTBOX_MAX_ATTEMPTS`, o evento vai para `stock-events-dlq`.
5. Se já existe um evento falho com a mesma chave, o novo é marcado como bloqueado para não furar a ordem do pedido.
6. O `OutboxCleanupJob` remove os eventos publicados depois de `OUTBOX_RETENTION`.

## Configuração

Todas as propriedades têm valor padrão e podem ser sobrescritas por variável de ambiente.

| Variável | Padrão |
|---|---|
| `SERVER_PORT` | `8081` |
| `MONGO_DB_URL_CONNECTION` | `mongodb://admin:1234@localhost:27018/stock_db?authSource=admin&directConnection=true` |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` |
| `PRODUCT_EVENTS_TOPIC` | `product-events` |
| `PRODUCT_EVENTS_DLQ_TOPIC` | `product-events-dlq` |
| `ORDER_EVENTS_TOPIC` | `order-events` |
| `ORDER_EVENTS_DLQ_TOPIC` | `order-events-dlq` |
| `STOCK_EVENTS_TOPIC` | `stock-events` |
| `STOCK_EVENTS_DLQ_TOPIC` | `stock-events-dlq` |
| `STOCK_EVENTS_TOPIC_PARTITIONS` | `3` |
| `STOCK_EVENTS_TOPIC_REPLICATION_FACTOR` | `1` |
| `STOCK_LISTENER_GROUP_ID` | `stock-listener` |
| `STOCK_ORDER_LISTENER_GROUP_ID` | `stock-order-listener` |
| `OUTBOX_PUBLISH_DELAY` | `2000` (ms) |
| `OUTBOX_MAX_ATTEMPTS` | `10` |
| `OUTBOX_RETENTION` | `7d` |
| `OUTBOX_CLEANUP_DELAY` | `3600000` (ms) |

## Testes

| Comando | O que roda | Precisa de Docker |
|---|---|---|
| `./mvnw clean test` | Testes unitários, de camada web e de arquitetura | Não |
| `./mvnw clean verify` | Os anteriores e os testes de integração | Sim |

Os de integração (`*IT`, no pacote `integration`) sobem MongoDB e Kafka com Testcontainers, sem usar os containers nem os dados do `docker-compose.yml`. O `StockSagaIT` cobre os eventos consumidos e publicados e as DLQs. O `StockConcurrencyIT` cobre a disputa pelo mesmo estoque e a entrega repetida em paralelo.

## Fitness functions

Os testes de arquitetura ficam em `src/test/java/io/github/arthursouto/ecommercestockapi/architecture` e rodam no `./mvnw verify`.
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
