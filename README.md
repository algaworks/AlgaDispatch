# AlgaDispatch — projeto inicial

A central cadastra entregas, calcula preço e prazo por HTTP e envia eventos à expedição pelo Kafka.

## Subir o projeto

É necessário Docker com Compose. Deixe livres as portas 5173, 8080 a 8083, 5433, 5434, 6379 e 9092. O primeiro build baixa as dependências e pode demorar alguns minutos.

```powershell
docker compose -f docker-compose.apps.yml up --build -d --wait --wait-timeout 300
```

Abra [a central de expedição](http://localhost:5173/entregas). Crie um rascunho, confira a cotação, publique, aguarde a atribuição e corrija o destino. A expedição aplica a nova revisão e mantém o entregador.

A lista filtra entregas pelo prefixo do CEP de destino e exibe o nome do entregador atribuído. O Compose carrega 50 mil entregas de exemplo e 40 mil atribuições. Para iniciar com volumes vazios e sem os exemplos, defina `LAB_FLYWAY_LOCATIONS=classpath:db/migration` no `.env` antes de subir o ambiente.

[Contratos HTTP e Kafka](contracts/README.md)

O Nginx atende na porta 8080 e distribui requisições entre duas réplicas da API. As portas 8081, 8082 e 8083 atendem o serviço de cotação, o worker de expedição e o provedor simulado. PostgreSQL, Kafka e Redis sobem com o ambiente. As duas réplicas compartilham no Redis o cache de consultas de áreas de atendimento.

```powershell
docker compose -f docker-compose.apps.yml ps
docker compose -f docker-compose.apps.yml logs -f delivery-api route-quote dispatch-worker
docker compose -f docker-compose.apps.yml down
```

## Desenvolvimento

Java 25 e o Gradle Wrapper executam as verificações locais. Os testes de integração usam Docker.

```powershell
.\gradlew.bat spotlessApply
.\gradlew.bat check
```

