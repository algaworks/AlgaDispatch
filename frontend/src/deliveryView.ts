import type { Delivery, Dispatch, OperationResult } from './api'

export type DispatchReading =
  { state: 'current'; value: Dispatch | null } | { state: 'unavailable'; value?: Dispatch | null }

export function progress(delivery: Delivery, reading?: DispatchReading) {
  if (delivery.status === 'DRAFT') return { label: 'Rascunho', tone: 'draft' }
  if (reading?.state === 'unavailable') {
    return { label: 'Consulta à expedição indisponível', tone: 'unavailable' }
  }
  if (!reading || (reading.value && reading.value.appliedRevision > delivery.revision)) {
    return { label: 'Atualizando entrega', tone: 'updating' }
  }
  if (!reading.value) return { label: 'Aguardando atribuição', tone: 'waiting' }
  if (reading.value.appliedRevision < delivery.revision) {
    return { label: 'Revisão pendente', tone: 'pending' }
  }
  return { label: 'Atribuída', tone: 'assigned' }
}

const currency = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const duration = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 2 })
const date = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'medium' })
const time = new Intl.DateTimeFormat('pt-BR', { timeStyle: 'medium' })

export const formatPrice = (cents: number) => currency.format(cents / 100)
export const formatDuration = (ms: number) =>
  ms < 1_000 ? `${Math.round(ms)} ms` : `${duration.format(ms / 1_000)} s`
export const formatDate = (instant: string) => date.format(new Date(instant))
export const formatTime = (instant: Date) => time.format(instant)
export const cepDigits = (value: string) => value.replace(/[^0-9]/g, '').slice(0, 8)

export function formatCep(postalCode: string) {
  return postalCode.length > 5
    ? `${postalCode.slice(0, 5)}-${postalCode.slice(5)}`
    : postalCode
}

export function readOperation(id: string): OperationResult | null {
  const saved = sessionStorage.getItem(`algadispatch.operation.${id}`)
  return saved ? JSON.parse(saved) : null
}

export function saveOperation(id: string, result: OperationResult) {
  sessionStorage.setItem(`algadispatch.operation.${id}`, JSON.stringify(result))
}
