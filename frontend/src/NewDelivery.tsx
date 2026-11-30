import { ArrowLeft, CircleDot, MapPin } from 'lucide-react'
import { useEffect, useRef, useState, type SubmitEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { writeDelivery, type Address, type OperationResult } from './api'
import { AddressFields, OperationNotice, ServiceArea } from './components'
import { saveOperation } from './deliveryView'

const emptyAddress: Address = { postalCode: '', addressLine: '' }

export function NewDelivery() {
  const navigate = useNavigate()
  const [origin, setOrigin] = useState(emptyAddress)
  const [destination, setDestination] = useState(emptyAddress)
  const [pending, setPending] = useState(false)
  const [result, setResult] = useState<OperationResult>()
  const inFlight = useRef<AbortController>(null)

  useEffect(() => () => inFlight.current?.abort(), [])

  async function create(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault()
    if (inFlight.current) return
    const controller = new AbortController()
    inFlight.current = controller
    setPending(true)
    setResult(undefined)
    const outcome = await writeDelivery({ kind: 'create', origin, destination }, controller.signal)
    if (controller.signal.aborted) return
    inFlight.current = null
    setPending(false)
    if (outcome.delivery) {
      saveOperation(outcome.delivery.deliveryId, outcome.result)
      navigate(`/entregas/${outcome.delivery.deliveryId}`, {
        state: { delivery: outcome.delivery },
        replace: true,
      })
    } else {
      setResult(outcome.result)
    }
  }

  return (
    <>
      <Link className="back-link" to="/entregas">
        <ArrowLeft size={17} aria-hidden="true" /> Entregas
      </Link>
      <header className="page-heading">
        <div>
          <h1>Nova entrega</h1>
          <p>Informe a rota para calcular a cotação e criar um rascunho.</p>
        </div>
      </header>
      {result && <OperationNotice result={result} />}
      <form className="panel route-form" onSubmit={create}>
        <fieldset disabled={pending}>
          <legend>
            <CircleDot size={22} aria-hidden="true" /> Origem
          </legend>
          <AddressFields value={origin} onChange={setOrigin} />
        </fieldset>
        <fieldset disabled={pending}>
          <legend>
            <MapPin size={22} aria-hidden="true" /> Destino
          </legend>
          <AddressFields value={destination} onChange={setDestination} />
          <ServiceArea postalCode={destination.postalCode} />
        </fieldset>
        <div className="form-actions">
          <Link className="button button--quiet" to="/entregas">
            Cancelar
          </Link>
          <button className="button button--primary" type="submit" disabled={pending}>
            {pending ? 'Calculando cotação…' : 'Cotar e criar rascunho'}
          </button>
        </div>
      </form>
    </>
  )
}
