import { AlertCircle, CheckCircle2, RefreshCw } from 'lucide-react'
import { useEffect, useState } from 'react'
import { getServiceArea, type Address, type Delivery, type OperationResult } from './api'
import { cepDigits, formatCep, formatDuration, progress, type DispatchReading } from './deliveryView'

export function ProgressBadge({
  delivery,
  reading,
}: {
  delivery: Delivery
  reading?: DispatchReading
}) {
  const { label, tone } = progress(delivery, reading)
  return <span className={`badge badge--${tone}`}>{label}</span>
}

export function RefreshButton({
  refresh,
  refreshing,
  disabled,
}: {
  refresh: () => void
  refreshing: boolean
  disabled?: boolean
}) {
  return (
    <button className="button button--quiet" type="button" onClick={refresh} disabled={disabled}>
      <RefreshCw className={refreshing ? 'spinning' : undefined} size={17} aria-hidden="true" />
      Atualizar
    </button>
  )
}

export function OperationNotice({ result }: { result: OperationResult }) {
  const Icon = result.failed ? AlertCircle : CheckCircle2
  return (
    <div
      className={`notice notice--${result.failed ? 'error' : 'success'}`}
      role={result.failed ? 'alert' : 'status'}
    >
      <Icon size={19} aria-hidden="true" />
      <div>
        <strong>{result.message}</strong>
        <small>Tempo de resposta: {formatDuration(result.milliseconds)}</small>
      </div>
    </div>
  )
}

export function ServiceArea({ postalCode }: { postalCode: string }) {
  if (!/^[0-9]{8}$/.test(postalCode)) return null
  const prefix = postalCode.slice(0, 2)
  return <ServiceAreaName key={prefix} prefix={prefix} />
}

function ServiceAreaName({ prefix }: { prefix: string }) {
  const [name, setName] = useState('Consultando…')

  useEffect(() => {
    const controller = new AbortController()
    getServiceArea(prefix, controller.signal).then(
      ({ name }) => {
        if (!controller.signal.aborted) setName(name)
      },
      () => {
        if (!controller.signal.aborted) setName('Consulta indisponível')
      },
    )
    return () => controller.abort()
  }, [prefix])

  return (
    <p className="service-area" role="status">
      Área de atendimento <strong>{name}</strong>
    </p>
  )
}

export function AddressFields({
  value,
  onChange,
}: {
  value: Address
  onChange: (value: Address) => void
}) {
  return (
    <div className="address-fields">
      <label className="field">
        <span>CEP</span>
        <input
          value={formatCep(value.postalCode)}
          onChange={(event) => onChange({ ...value, postalCode: cepDigits(event.target.value) })}
          required
          inputMode="numeric"
          pattern="[0-9]{5}-[0-9]{3}"
          placeholder="00000-000"
          title="Informe os oito dígitos do CEP."
        />
      </label>
      <label className="field">
        <span>Endereço</span>
        <input
          value={value.addressLine}
          onChange={(event) => onChange({ ...value, addressLine: event.target.value })}
          required
          maxLength={200}
          pattern=".*\S.*"
          placeholder="Rua, número e complemento"
        />
      </label>
    </div>
  )
}
