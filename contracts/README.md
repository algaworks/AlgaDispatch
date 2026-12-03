# Contratos do AlgaDispatch Lab

## HTTP

[Contrato OpenAPI 3.1](http.openapi.yaml). O Nginx expõe as rotas de entregas, áreas de atendimento, cotação e expedição em `http://localhost:8080`. As requisições de entregas e áreas de atendimento são distribuídas entre as réplicas da Delivery. A Delivery também chama o Route Quote pela rede interna do Compose.

| Fluxo | Operação | Sucesso |
| --- | --- | --- |
| Criar | `POST /deliveries` | `201` com rascunho, cotação e `Location` |
| Listar | `GET /deliveries?postalCode=01002&limit=20` | `200` com itens e `nextCursor`. O filtro por prefixo do CEP de destino é opcional e deve ser mantido ao paginar. |
| Consultar | `GET /deliveries/{deliveryId}` | `200` com a visão da API |
| Alterar destino | `PUT /deliveries/{deliveryId}/destination` | `200` em rascunho ou sem mudança; `202` para nova revisão publicada |
| Publicar | `POST /deliveries/{deliveryId}/publication` | `202` na primeira publicação; `200` na repetição |
| Cotar | `POST /quotes` | `200` com preço em centavos de real e prazo em minutos |
| Consultar expedição | `GET /dispatches/{deliveryId}` | `200` com `courierId`, `courierName`, revisão aplicada e destino. Retorna `404` até a atribuição. |
| Consultar expedições em lote | `GET /dispatches?deliveryIds=<uuid>&deliveryIds=<uuid>` | `200` com as atribuições encontradas para os IDs solicitados. Aceita de 1 a 20 IDs. |
| Área de atendimento | `GET /service-areas/{prefix}` | `200` com o nome da área. Para um prefixo válido sem cadastro, o nome é `Fora da área`. |

Campos obrigatórios ausentes ou inválidos retornam `400`. Operações de escrita podem retornar `409` em conflito de concorrência. Se a cotação falhar por indisponibilidade ou estourar o prazo da operação, a API devolve `503` ou `504`, respectivamente. Um endereço é um CEP com oito dígitos e uma linha sintética de endereço. Não envie dados pessoais reais.

## Kafka

[Contrato AsyncAPI 3.0](kafka.asyncapi.yaml), com headers, formatos dos três payloads, exemplos e DLT.

O `delivery` publica em `dispatch.deliveries.v1` via outbox. A chave Kafka é o `deliveryId`. O header `__TypeId__` é obrigatório e identifica o contrato da mensagem. O header `idempotency-key` contém o `eventId`, que se mantém em reentregas.

| Evento de domínio | `__TypeId__` | Efeito no `dispatch-worker` |
| --- | --- | --- |
| `DeliveryDraftedEvent` | `Delivery.DeliveryDraftedIntegrationEvent` | Confirma o rascunho recebido. A atribuição começa na publicação. |
| `DeliveryPublishedEvent` | `Delivery.DeliveryPublishedIntegrationEvent` | Cria a atribuição na revisão 1. |
| `DeliveryDestinationUpdatedEvent` | `Delivery.DeliveryDestinationUpdatedIntegrationEvent` | Aplica a revisão 2 ou maior, preservando o entregador. |

Os eventos são publicados em ordem por entrega. O worker deduplica a atribuição e as atualizações pelo `eventId` e ignora revisões anteriores à já aplicada. Uma atualização de destino recebida antes da publicação é uma falha de processamento. O `occurredAt` registra o instante do evento de domínio em UTC e permite medir o tempo até a aplicação na expedição.
