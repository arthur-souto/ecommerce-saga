# ecommerce-catalog-api

Serviço de catálogo do estudo `ecommerce-saga`. Mantém os produtos no MongoDB e publica no Kafka os eventos de criação, atualização e exclusão, usando o padrão transactional outbox.

Projeto gerado pelo [Archwright](https://github.com/arthur-souto/archwright), com a arquitetura montada desde o primeiro commit.

## Resumo

| | |
|---|---|
| Arquitetura | Hexagonal em camadas |
| Spring Boot | 4.1.3 |
| Java | 25 |
| Banco | MongoDB 8 (replica set) |
| Mensageria | Apache Kafka 4.3.1 |
| Documentação da API | Swagger (springdoc) |
| Pacote base | `io.github.arthursouto.ecommercecatalogapi` |

## Como rodar

Pré-requisitos: Java 25 e Docker.

O Kafka é compartilhado entre os serviços e fica no `docker-compose.yml` da raiz do repositório; o MongoDB fica no compose deste serviço.

```shell
docker compose -f ../docker-compose.yml up -d
docker compose up -d
./mvnw spring-boot:run
```

Espere o container `catalog-mongodb` ficar `healthy` (`docker ps`) antes de subir a aplicação.

| Recurso | Endereço |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI (JSON) | http://localhost:8080/v3/api-docs |
| Health | http://localhost:8080/actuator/health |

As credenciais do `docker-compose.yml` servem apenas para desenvolvimento local.

## Configuração

| Variável | Padrão | Descrição |
|---|---|---|
| `SERVER_PORT` | `8080` | Porta HTTP |
| `MONGO_DB_URL_CONNECTION` | `mongodb://admin:1234@localhost:27017/catalog_db?authSource=admin&directConnection=true` | URI do MongoDB |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Brokers do Kafka |
| `PRODUCT_EVENTS_TOPIC` | `product-events` | Tópico dos eventos de produto |
| `PRODUCT_EVENTS_DLQ_TOPIC` | `product-events-dlq` | Tópico dos eventos que esgotaram as tentativas |
| `PRODUCT_EVENTS_TOPIC_PARTITIONS` | `3` | Partições dos dois tópicos |
| `PRODUCT_EVENTS_TOPIC_REPLICATION_FACTOR` | `1` | Réplicas dos dois tópicos |
| `OUTBOX_PUBLISH_DELAY` | `2000` | Intervalo em milissegundos entre as publicações da outbox |
| `OUTBOX_MAX_ATTEMPTS` | `10` | Tentativas de publicação antes de enviar o evento para a DLQ |
| `OUTBOX_RETENTION` | `7d` | Por quanto tempo um evento publicado fica na outbox |
| `OUTBOX_CLEANUP_DELAY` | `3600000` | Intervalo em milissegundos entre as limpezas da outbox |

O MongoDB precisa rodar como replica set, porque o serviço usa transações.

## API

Base: `/api/v1/products`

| Método | Rota | Descrição | Respostas |
|---|---|---|---|
| `POST` | `/` | Cria um produto | 201, 400, 409 |
| `GET` | `/?page=0&size=20&sort=name` | Lista paginada | 200 |
| `GET` | `/{id}` | Busca por id | 200, 404 |
| `GET` | `/sku/{sku}` | Busca por SKU | 200, 404 |
| `PATCH` | `/sku/{sku}` | Atualiza só os campos enviados | 200, 400, 404, 409 |
| `DELETE` | `/{id}` | Exclui por id | 204, 404, 409 |
| `DELETE` | `/sku/{sku}` | Exclui por SKU | 204, 404, 409 |

Exemplo de criação:

```shell
curl -i -X POST http://localhost:8080/api/v1/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"KB-001","name":"Mechanical Keyboard","description":"Tenkeyless","price":349.90}'
```

`sku`, `name` e `price` são obrigatórios na criação, o SKU é único e o preço não pode ser negativo. O `sku` aceita até 64 caracteres e o `name`, até 200. Os erros são retornados como `application/problem+json`.

O 409 também aparece quando duas requisições alteram o mesmo produto ao mesmo tempo. Nesse caso, quem recebeu o erro pode tentar de novo.

## Eventos e outbox

1. O caso de uso grava o produto e o evento (coleção `outbox`) na mesma transação.
2. O `OutboxPublisher` busca os pendentes, até 100 por vez, do mais antigo para o mais novo.
3. Cada evento é enviado ao Kafka e só recebe `publishedAt` depois da confirmação.
4. Se um envio falha, a tentativa é contada, a causa raiz do erro é gravada em `lastError`, o lote para e é retomado na próxima execução.
5. Ao atingir `OUTBOX_MAX_ATTEMPTS`, o evento vai para a DLQ, recebe `failedAt` e a fila segue. Se o envio para a DLQ também falhar, ele continua pendente.
6. Se a DLQ recusar a mensagem pelo conteúdo (grande demais ou inválida), o evento recebe `failedAt` só no MongoDB e a fila segue.
7. Enquanto um SKU tiver um evento com `failedAt`, os próximos eventos dele são retidos, também com `failedAt`, para o consumidor não recebê-los fora de ordem. Os outros SKUs seguem normalmente.

O `OutboxCleanupJob` apaga os eventos publicados há mais tempo que `OUTBOX_RETENTION`. Pendentes e falhados não são apagados.

Para reprocessar, corrija a causa e libere de uma vez todos os eventos do SKU. Eles saem na ordem em que foram criados.

```shell
docker exec catalog-mongodb mongosh \
  'mongodb://admin:1234@localhost:27017/catalog_db?authSource=admin&directConnection=true' \
  --eval 'db.outbox.updateMany({key: "KB-001", failedAt: {$ne: null}}, {$set: {failedAt: null, attempts: 0}})'
```

Os eventos retidos e os recusados pelo conteúdo não estão no tópico da DLQ. Para encontrá-los, procure na coleção `outbox` por `failedAt` preenchido e veja o `lastError`, que traz a causa raiz (por exemplo, `RecordTooLargeException`) ou, nos retidos, o aviso de bloqueio.

Tipos: `PRODUCT_CREATED`, `PRODUCT_UPDATED` e `PRODUCT_DELETED`. A chave da mensagem é o SKU.

```json
{
  "eventId": "0b6f2c9e-5a3d-4a1b-9c1e-2f7d8a4b6c10",
  "productId": "7d1e4f2a-8c3b-4e6d-a5f9-1b2c3d4e5f60",
  "name": "Mechanical Keyboard",
  "sku": "KB-001",
  "eventType": "PRODUCT_CREATED"
}
```

A entrega é **pelo menos uma vez**: o mesmo evento pode chegar repetido. O consumidor deve usar o `eventId` para ignorar duplicados.

Para acompanhar o tópico:

```shell
docker exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic product-events --from-beginning
```

## Estrutura de pacotes

```
domain
├── model                 produto
└── exceptions            exceções de negócio
application
├── command               dados de entrada dos casos de uso
├── event                 eventos de produto
├── mapper                produto para evento
├── port/in               portas de entrada
├── port/out              repositório, eventos e transação
└── usecase               casos de uso
infrastructure
├── adapter/in/web        controller, contrato OpenAPI, DTOs e erros
├── adapter/messaging     outbox e publicação no Kafka
├── adapter/out           persistência no MongoDB
├── adapter/transaction   transação do MongoDB
└── config                beans do Spring
```

## Testes

| Comando | O que roda | Precisa de Docker |
|---|---|---|
| `./mvnw clean test` | Testes unitários, de camada web e de arquitetura | Não |
| `./mvnw clean verify` | Os anteriores e os testes de integração | Sim |

Os testes ficam em pacotes que espelham os de `src/main`. Os de integração (`*IT`, no pacote `integration`) sobem MongoDB e Kafka com Testcontainers, sem usar os containers nem os dados do `docker-compose.yml`.

O `ProductOutboxIT` cobre publicação, DLQ, retenção e reprocessamento por SKU, SKU duplicado, rollback da transação e limpeza da outbox. Para rodar só ele:

```shell
./mvnw clean verify -Dtest='!*Test' -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=ProductOutboxIT
```

Se mover ou renomear classes e a aplicação acusar bean duplicado, rode `./mvnw clean` para remover as classes compiladas antigas.

## Limitações conhecidas

- Uma falha que não depende do conteúdo e atinge os dois tópicos, como o Kafka fora do ar ou falta de permissão, segura a fila até ser corrigida. Nenhum evento se perde.
- Um SKU com evento falhado fica sem publicar até alguém liberar manualmente, e não há alerta para isso.
- Com mais de uma instância, o mesmo evento pode ser publicado mais de uma vez.
- O domínio não valida os dados. A validação está apenas na API.

## Fitness functions

Os testes de arquitetura ficam em `src/test/java/io/github/arthursouto/ecommercecatalogapi/architecture` e rodam no `./mvnw verify`.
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

Como ajustar:

- Para aceitar as violações que já existem e barrar só as novas, envolva a regra com `FreezingArchRule.freeze(...)`.
- Para desligar um grupo de regras, remova a classe de teste correspondente.
