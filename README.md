# AlgaDispatch

A central cadastra entregas, calcula preço e prazo por HTTP e envia eventos à expedição pelo Kafka.

## Subir o projeto

É necessário Docker com Compose. Deixe livres as portas 5173, 8080, 8083, 5433, 5434, 6379 e 9092. O primeiro build baixa as dependências e pode demorar alguns minutos.

```powershell
docker compose -f docker-compose.apps.yml up --build -d --wait --wait-timeout 300
```

Abra [a central de expedição](http://localhost:5173/entregas). Crie um rascunho, confira a cotação, publique, aguarde a atribuição e corrija o destino. A expedição aplica a nova revisão e mantém o entregador.

A lista filtra entregas pelo prefixo do CEP de destino e exibe o nome do entregador atribuído. O Compose carrega 50 mil entregas de exemplo e 40 mil atribuições. Para iniciar com volumes vazios e sem os exemplos, defina `LAB_FLYWAY_LOCATIONS=classpath:db/migration` no `.env` antes de subir o ambiente.

[Contratos HTTP e Kafka](contracts/README.md)

[Diagrama de arquitetura](.archify/architecture-algadispatch-20261203-delivery/algadispatch.html)

O Nginx é o ponto de entrada HTTP dos três microsserviços em `http://localhost:8080`. Ele distribui `/deliveries` e `/service-areas` entre as duas réplicas da Delivery, encaminha `/quotes` ao Route Quote e `/dispatches` ao Dispatch Worker. A central web encaminha as chamadas sob `/api/` ao mesmo Nginx.

A Delivery chama o Route Quote pela rede interna do Compose. O provedor simulado está disponível na porta 8083 para diagnóstico. PostgreSQL, Kafka e Redis sobem com o ambiente. As duas réplicas compartilham no Redis o cache de consultas de áreas de atendimento.

```powershell
docker compose -f docker-compose.apps.yml ps
docker compose -f docker-compose.apps.yml logs -f delivery route-quote dispatch-worker
docker compose -f docker-compose.apps.yml down
```

## Desenvolvimento

Java 25 e o Gradle Wrapper executam as verificações locais. Os testes de integração usam Docker.

```powershell
.\gradlew.bat spotlessApply
.\gradlew.bat check
```

