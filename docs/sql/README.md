# Consultas aos bancos do laboratório

As consultas recebem o UUID retornado na criação da entrega. Execute no PowerShell, na raiz do projeto.

```powershell
$id = '<UUID da entrega>'
Get-Content -Raw docs/sql/delivery_db.sql | docker compose -f docker-compose.apps.yml exec -T delivery-postgres psql -v ON_ERROR_STOP=1 -v "delivery_id=$id" -U delivery -d delivery_db
Get-Content -Raw docs/sql/dispatch_db.sql | docker compose -f docker-compose.apps.yml exec -T dispatch-postgres psql -v ON_ERROR_STOP=1 -v "delivery_id=$id" -U dispatch -d dispatch_db
```

A primeira consulta mostra a revisão da API e as mensagens ainda pendentes na outbox. A segunda mostra a atribuição, a última revisão aplicada e os eventos processados.
