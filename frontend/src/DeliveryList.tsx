import { ChevronLeft, ChevronRight, ClipboardList, Plus, Search } from 'lucide-react'
import { useState, type SubmitEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { isUuid, listDeliveries, listDispatches, type DeliveryPage, type Dispatch } from './api'
import { ProgressBadge, RefreshButton } from './components'
import { cepDigits, formatCep, formatPrice, formatTime, type DispatchReading } from './deliveryView'
import { usePolling } from './usePolling'

interface ListSnapshot {
  page: DeliveryPage
  dispatches: Map<string, DispatchReading>
  updatedAt: Date
}

interface Props {
  postalCode: string
  filterByPostalCode: (value: string) => void
  cursor: string | null
  pageNumber: number
  previous: () => void
  next: (cursor: string) => void
}

export function DeliveryList({ cursor, postalCode, filterByPostalCode, pageNumber, previous, next }: Props) {
  const navigate = useNavigate()
  const [postalInput, setPostalInput] = useState(postalCode)
  const [id, setId] = useState('')
  const [searchError, setSearchError] = useState(false)
  const [snapshot, setSnapshot] = useState<ListSnapshot>()
  const [error, setError] = useState(false)

  const { refresh, refreshing } = usePolling(async (signal) => {
    let page: DeliveryPage
    try {
      page = await listDeliveries(cursor, postalCode, signal)
    } catch {
      if (!signal.aborted) setError(true)
      return
    }
    if (signal.aborted || document.hidden) return

    const ids = page.items
      .filter((delivery) => delivery.status === 'PUBLISHED')
      .map((delivery) => delivery.deliveryId)
    let assignments: Map<string, Dispatch> | undefined
    try {
      const found = ids.length ? await listDispatches(ids, signal) : []
      assignments = new Map(found.map((dispatch) => [dispatch.deliveryId, dispatch]))
    } catch {
      // Keep the last successful result for each published delivery when the batch fails.
    }
    if (signal.aborted) return

    const updatedAt = new Date()
    setError(false)
    setSnapshot((previous) => ({
      page,
      updatedAt,
      dispatches: new Map(
        ids.map((id): [string, DispatchReading] => [
          id,
          assignments
            ? { state: 'current', value: assignments.get(id) ?? null }
            : { state: 'unavailable', value: previous?.dispatches.get(id)?.value },
        ]),
      ),
    }))

    if (
      page.items.some(
        (delivery) =>
          (assignments?.get(delivery.deliveryId)?.appliedRevision ?? 0) > delivery.revision,
      )
    )
      return 'retry'
  })

  function search(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    const deliveryId = id.trim().toLowerCase()
    if (!isUuid(deliveryId)) {
      setSearchError(true)
      return
    }
    navigate(`/entregas/${deliveryId}`)
  }

  const page = snapshot?.page

  return (
    <>
      <header className="page-heading">
        <div>
          <h1>Entregas</h1>
          <p>Acompanhe cotações, atribuições e revisões de destino.</p>
        </div>
        <div className="actions">
          <RefreshButton refresh={refresh} refreshing={refreshing} />
          <Link className="button button--primary" to="/entregas/nova">
            <Plus size={18} aria-hidden="true" /> Nova entrega
          </Link>
        </div>
      </header>

      <div className="delivery-searches">
        <form className="search" onSubmit={search}>
          <label htmlFor="delivery-search">Buscar pelo ID da entrega</label>
          <div className="search__control">
            <Search size={18} aria-hidden="true" />
            <input
              id="delivery-search"
              value={id}
              onChange={(event) => {
                setId(event.target.value)
                setSearchError(false)
              }}
              placeholder="Cole o UUID completo"
              autoComplete="off"
              spellCheck={false}
              aria-invalid={searchError}
              aria-describedby={searchError ? 'delivery-search-error' : undefined}
            />
            <button className="button button--quiet" type="submit">
              Buscar
            </button>
          </div>
          {searchError && (
            <p id="delivery-search-error" className="field-error" role="alert">
              Informe o UUID completo da entrega.
            </p>
          )}
        </form>
        <form
          className="search"
          onSubmit={(event) => {
            event.preventDefault()
            filterByPostalCode(postalInput)
          }}
        >
          <label htmlFor="postal-filter">Filtrar pelo CEP de destino</label>
          <div className="search__control">
            <input
              id="postal-filter"
              value={formatCep(postalInput)}
              onChange={(event) => setPostalInput(cepDigits(event.target.value))}
              placeholder="00000-000"
              inputMode="numeric"
              autoComplete="off"
              required
              title="Informe de um a oito dígitos a partir do início do CEP."
            />
            <button className="button button--quiet" type="submit">Filtrar</button>
            {postalCode && (
              <button className="button button--quiet" type="button" onClick={() => filterByPostalCode('')}>
                Limpar
              </button>
            )}
          </div>
        </form>
      </div>

      <section className="panel list-panel" aria-labelledby="recent-heading">
        <div className="panel-heading">
          <h2 id="recent-heading">{postalCode ? `Entregas para ${postalCode.length === 8 ? 'o CEP' : 'o prefixo'} ${formatCep(postalCode)}` : 'Entregas recentes'}</h2>
          {snapshot && (
            <span className="last-update">Atualizada às {formatTime(snapshot.updatedAt)}</span>
          )}
        </div>
        {error && (
          <p className="list-error" role="alert">
            {page && 'Lista desatualizada. '}Não foi possível consultar as entregas. Use Atualizar
            para tentar novamente.
          </p>
        )}
        {page?.items.length ? (
          <table className="manifest" role="table" aria-labelledby="recent-heading">
            <thead role="rowgroup">
              <tr role="row">
                <th scope="col" role="columnheader">
                  Destino
                </th>
                <th scope="col" role="columnheader">
                  Cotação
                </th>
                <th scope="col" role="columnheader">
                  Andamento
                </th>
              </tr>
            </thead>
            <tbody role="rowgroup">
              {page.items.map((delivery) => {
                const reading = snapshot?.dispatches.get(delivery.deliveryId)
                const assignment = reading?.value
                return (
                  <tr key={delivery.deliveryId} role="row">
                    <td role="cell">
                      <Link className="destination-link" to={`/entregas/${delivery.deliveryId}`}>
                        {delivery.destination.addressLine}
                        <ChevronRight size={15} aria-hidden="true" />
                      </Link>
                      <small>CEP {formatCep(delivery.destination.postalCode)}</small>
                    </td>
                    <td role="cell">
                      <strong>{formatPrice(delivery.quote.priceCents)}</strong>
                      <small>{delivery.quote.estimatedMinutes} min</small>
                    </td>
                    <td role="cell">
                      <ProgressBadge delivery={delivery} reading={reading} />
                      {delivery.status === 'PUBLISHED' && (
                        <small>
                          {assignment && assignment.appliedRevision !== delivery.revision
                            ? `Revisão ${delivery.revision} cadastrada / ${assignment.appliedRevision} aplicada`
                            : assignment
                              ? `Revisão ${assignment.appliedRevision} aplicada`
                              : `Revisão ${delivery.revision} publicada`}
                        </small>
                      )}
                      {assignment && <small>Entregador {assignment.courierName ?? assignment.courierId}</small>}
                      {reading?.state === 'unavailable' && reading.value !== undefined && (
                        <small className="stale">
                          {assignment
                            ? 'Atribuição desatualizada'
                            : 'Sem atribuição na última consulta (desatualizada)'}
                        </small>
                      )}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        ) : (
          !error && (
            <div className="empty-state">
              {page ? (
                <>
                  <ClipboardList size={32} strokeWidth={1.5} aria-hidden="true" />
                  <h3>{postalCode ? 'Nenhuma entrega para o filtro informado' : 'Nenhuma entrega nesta página'}</h3>
                  {postalCode
                    ? <p>Confira o CEP ou limpe o filtro para ver todas as entregas.</p>
                    : pageNumber === 1 && <p>Crie um rascunho para consultar preço e prazo.</p>}
                </>
              ) : (
                <p role="status">Consultando entregas…</p>
              )}
            </div>
          )
        )}
        {page && (
          <footer className="pager">
            <span>
              {page.items.length} {page.items.length === 1 ? 'entrega' : 'entregas'} nesta página
            </span>
            <nav className="pager__controls" aria-label="Paginação de entregas">
              <button
                className="button button--quiet"
                type="button"
                disabled={pageNumber === 1}
                onClick={previous}
              >
                <ChevronLeft size={16} aria-hidden="true" /> Anterior
              </button>
              <span className="page-number" aria-current="page">
                Página {pageNumber}
              </span>
              <button
                className="button button--quiet"
                type="button"
                disabled={!page.nextCursor}
                onClick={() => {
                  if (page.nextCursor) next(page.nextCursor)
                }}
              >
                Próxima <ChevronRight size={16} aria-hidden="true" />
              </button>
            </nav>
          </footer>
        )}
      </section>
    </>
  )
}
