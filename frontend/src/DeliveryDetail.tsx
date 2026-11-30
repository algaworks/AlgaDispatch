import { ArrowLeft, ArrowRight, CircleDot, Copy, MapPin, Pencil, Send } from 'lucide-react'
import { useEffect, useRef, useState, type SubmitEvent } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import {
  getDelivery,
  getDispatch,
  HttpError,
  isUuid,
  writeDelivery,
  type Address,
  type Delivery,
  type DeliveryChange,
} from './api'
import { AddressFields, OperationNotice, ProgressBadge, RefreshButton, ServiceArea } from './components'
import {
  formatCep,
  formatDate,
  formatPrice,
  readOperation,
  saveOperation,
  type DispatchReading,
} from './deliveryView'
import { usePolling } from './usePolling'

interface DetailSnapshot {
  delivery: Delivery
  dispatch?: DispatchReading
}

export function DeliveryDetailRoute() {
  const { deliveryId } = useParams()
  const initial = useLocation().state?.delivery as Delivery | undefined
  if (!deliveryId || !isUuid(deliveryId)) {
    return <DetailError message="Informe um UUID completo para abrir a entrega." />
  }
  const id = deliveryId.toLowerCase()
  return (
    <DeliveryDetail key={id} id={id} initial={initial?.deliveryId === id ? initial : undefined} />
  )
}

function DetailError({ message }: { message: string }) {
  return (
    <>
      <Link className="back-link" to="/entregas">
        <ArrowLeft size={17} aria-hidden="true" /> Entregas
      </Link>
      <header className="page-heading">
        <div>
          <h1>Detalhe da entrega</h1>
          <p role="alert">{message}</p>
        </div>
      </header>
    </>
  )
}

function AddressText({ address }: { address: Address }) {
  return (
    <>
      <strong>{address.addressLine}</strong>
      <small>CEP {formatCep(address.postalCode)}</small>
    </>
  )
}

function DispatchComparison({
  delivery,
  reading,
}: {
  delivery: Delivery
  reading?: DispatchReading
}) {
  const assignment = reading?.value
  return (
    <section className="panel comparison" aria-labelledby="comparison-heading">
      <div className="panel-heading">
        <h2 id="comparison-heading">Acompanhamento da expedição</h2>
        <div aria-live="polite">
          <ProgressBadge delivery={delivery} reading={reading} />
        </div>
      </div>
      <div className="comparison__route">
        <div className="comparison__stop comparison__stop--registered">
          <h3>
            <CircleDot size={18} aria-hidden="true" /> Destino cadastrado
          </h3>
          <span className="revision">Revisão {delivery.revision}</span>
          <AddressText address={delivery.destination} />
        </div>
        <div className="comparison__connector" aria-hidden="true">
          <ArrowRight size={20} />
        </div>
        <div className="comparison__stop">
          <h3>
            <MapPin size={18} aria-hidden="true" /> Destino aplicado
          </h3>
          {assignment ? (
            <>
              <span className="revision">Revisão {assignment.appliedRevision}</span>
              <AddressText address={assignment.destination} />
              {reading.state === 'unavailable' && (
                <small className="stale">Atribuição desatualizada</small>
              )}
            </>
          ) : (
            <p>
              {reading?.state === 'unavailable'
                ? reading.value === null
                  ? 'Sem atribuição na última consulta (desatualizada).'
                  : 'Não foi possível consultar a atribuição.'
                : reading
                  ? 'O destino aplicado aparece após a atribuição.'
                  : 'Consultando a atribuição…'}
            </p>
          )}
        </div>
      </div>
      {assignment && (
        <dl className="assignment">
          <div>
            <dt>Entregador</dt>
            <dd>{assignment.courierName ?? assignment.courierId}</dd>
          </div>
          <div>
            <dt>Atribuída em</dt>
            <dd>
              <time dateTime={assignment.assignedAt}>{formatDate(assignment.assignedAt)}</time>
            </dd>
          </div>
        </dl>
      )}
    </section>
  )
}

function DeliveryDetail({ id, initial }: { id: string; initial?: Delivery }) {
  const [snapshot, setSnapshot] = useState<DetailSnapshot | undefined>(
    initial && { delivery: initial },
  )
  const [readError, setReadError] = useState<string>()
  const [destination, setDestination] = useState<Address>()
  const [pending, setPending] = useState<'publish' | 'correct'>()
  const [result, setResult] = useState(() => readOperation(id))
  const [copyMessage, setCopyMessage] = useState('')
  const inFlight = useRef<AbortController>(null)

  useEffect(() => () => inFlight.current?.abort(), [])

  const { refresh, refreshing } = usePolling(async (signal) => {
    try {
      const delivery = await getDelivery(id, signal)
      if (signal.aborted || document.hidden) return
      let dispatch: DispatchReading | undefined
      if (delivery.status === 'PUBLISHED') {
        try {
          dispatch = { state: 'current', value: await getDispatch(id, signal) }
        } catch {
          dispatch = { state: 'unavailable' }
        }
      }
      if (signal.aborted || inFlight.current) return
      setReadError(undefined)
      setSnapshot((previous) => ({
        delivery,
        dispatch:
          dispatch?.state === 'unavailable'
            ? { ...dispatch, value: previous?.dispatch?.value }
            : dispatch,
      }))

      if (dispatch?.value && dispatch.value.appliedRevision > delivery.revision) return 'retry'
    } catch (error) {
      if (signal.aborted || inFlight.current) return
      if (error instanceof HttpError && error.status === 404) {
        setSnapshot(undefined)
        setReadError('Entrega não encontrada. Confira o ID informado.')
      } else {
        setReadError('Não foi possível consultar a entrega. Use Atualizar para tentar novamente.')
      }
    }
  }, Boolean(pending))

  async function submit(operation: DeliveryChange) {
    if (inFlight.current) return
    const controller = new AbortController()
    inFlight.current = controller
    setPending(operation.kind)
    setResult(null)
    const outcome = await writeDelivery(operation, controller.signal)
    if (controller.signal.aborted) return
    inFlight.current = null
    setResult(outcome.result)
    saveOperation(id, outcome.result)
    if (outcome.delivery) {
      const delivery = outcome.delivery
      setSnapshot((previous) => ({ delivery, dispatch: previous?.dispatch }))
      setDestination(undefined)
      setReadError(undefined)
    }
    setPending(undefined)
  }

  async function copyId() {
    try {
      await navigator.clipboard.writeText(id)
      setCopyMessage('ID copiado.')
    } catch {
      setCopyMessage('Selecione o ID para copiá-lo.')
    }
  }

  function correct(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    if (destination) void submit({ kind: 'correct', id, destination })
  }

  const delivery = snapshot?.delivery

  return (
    <>
      <Link className="back-link" to="/entregas">
        <ArrowLeft size={17} aria-hidden="true" /> Entregas
      </Link>
      <header className="page-heading page-heading--detail">
        <div>
          <h1>Detalhe da entrega</h1>
          <div className="delivery-id">
            <code aria-label="ID da entrega">{id}</code>
            <button
              className="icon-button"
              type="button"
              onClick={() => void copyId()}
              aria-label="Copiar ID"
              title="Copiar ID"
            >
              <Copy size={17} aria-hidden="true" />
            </button>
            <span role="status">{copyMessage}</span>
          </div>
        </div>
        <RefreshButton refresh={refresh} refreshing={refreshing} disabled={Boolean(pending)} />
      </header>

      {readError && (
        <p className="notice notice--error" role="alert">
          {delivery && 'Dados desatualizados. '}
          {readError}
        </p>
      )}
      {result && <OperationNotice result={result} />}
      {delivery ? (
        <>
          <section className="panel" aria-labelledby="route-heading">
            <div className="panel-heading">
              <h2 id="route-heading">Rota cadastrada</h2>
              {delivery.status === 'DRAFT' && <ProgressBadge delivery={delivery} />}
            </div>
            <div className="route-summary">
              <dl className="route-summary__addresses">
                <div>
                  <dt>
                    <CircleDot size={18} aria-hidden="true" /> Origem
                  </dt>
                  <dd>
                    <AddressText address={delivery.origin} />
                  </dd>
                </div>
                <div>
                  <dt>
                    <MapPin size={18} aria-hidden="true" /> Destino
                  </dt>
                  <dd>
                    <AddressText address={delivery.destination} />
                    <ServiceArea postalCode={delivery.destination.postalCode} />
                  </dd>
                </div>
              </dl>
              <dl className="route-summary__quote">
                <div>
                  <dt>Preço estimado</dt>
                  <dd>{formatPrice(delivery.quote.priceCents)}</dd>
                </div>
                <div>
                  <dt>Prazo estimado</dt>
                  <dd>{delivery.quote.estimatedMinutes} min</dd>
                </div>
              </dl>
            </div>
            {destination ? (
              <form className="correction" onSubmit={correct}>
                <fieldset disabled={Boolean(pending)}>
                  <legend>Corrigir destino</legend>
                  <AddressFields value={destination} onChange={setDestination} />
                </fieldset>
                <div className="form-actions">
                  <button
                    className="button button--quiet"
                    type="button"
                    disabled={Boolean(pending)}
                    onClick={() => setDestination(undefined)}
                  >
                    Cancelar
                  </button>
                  <button
                    className="button button--primary"
                    type="submit"
                    disabled={Boolean(pending)}
                  >
                    {pending === 'correct' ? 'Salvando destino…' : 'Salvar destino'}
                  </button>
                </div>
              </form>
            ) : (
              <div className="form-actions">
                <button
                  className="button button--quiet"
                  type="button"
                  disabled={Boolean(pending)}
                  onClick={() => setDestination(delivery.destination)}
                >
                  <Pencil size={17} aria-hidden="true" /> Corrigir destino
                </button>
                {delivery.status === 'DRAFT' && (
                  <button
                    className="button button--primary"
                    type="button"
                    disabled={Boolean(pending)}
                    onClick={() => void submit({ kind: 'publish', id })}
                  >
                    <Send size={17} aria-hidden="true" />{' '}
                    {pending === 'publish' ? 'Publicando…' : 'Publicar entrega'}
                  </button>
                )}
              </div>
            )}
          </section>
          {delivery.status === 'PUBLISHED' && (
            <DispatchComparison delivery={delivery} reading={snapshot.dispatch} />
          )}
        </>
      ) : (
        !readError && <p role="status">Consultando entrega…</p>
      )}
    </>
  )
}
