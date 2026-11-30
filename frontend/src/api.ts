export interface Address {
  postalCode: string
  addressLine: string
}

export interface Delivery {
  deliveryId: string
  status: 'DRAFT' | 'PUBLISHED'
  revision: number
  origin: Address
  destination: Address
  quote: { priceCents: number; estimatedMinutes: number }
}

export interface Dispatch {
  deliveryId: string
  courierId: string
  courierName: string
  appliedRevision: number
  destination: Address
  assignedAt: string
}

export interface DeliveryPage {
  items: Delivery[]
  nextCursor: string | null
}

export type DeliveryChange =
  { kind: 'publish'; id: string } | { kind: 'correct'; id: string; destination: Address }

type DeliveryOperation = { kind: 'create'; origin: Address; destination: Address } | DeliveryChange

export interface OperationResult {
  message: string
  milliseconds: number
  failed: boolean
}

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

export function isUuid(value: string) {
  return UUID.test(value)
}

export class HttpError extends Error {
  constructor(readonly status: number) {
    super(`HTTP ${status}`)
  }
}

async function request<T>(path: string, signal: AbortSignal, method = 'GET', body?: unknown) {
  const response = await fetch(`/api${path}`, {
    method,
    cache: 'no-store',
    body: body === undefined ? undefined : JSON.stringify(body),
    headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
    signal: AbortSignal.any([signal, AbortSignal.timeout(15_000)]),
  })
  if (!response.ok) throw new HttpError(response.status)
  return { data: (await response.json()) as T, status: response.status }
}

export async function getServiceArea(prefix: string, signal: AbortSignal) {
  return (await request<{ name: string }>(`/service-areas/${prefix}`, signal)).data
}

export async function listDeliveries(
  cursor: string | null,
  postalCode: string,
  signal: AbortSignal,
) {
  const query = new URLSearchParams({ limit: '20' })
  if (cursor) query.set('cursor', cursor)
  if (postalCode) query.set('postalCode', postalCode)
  return (await request<DeliveryPage>(`/deliveries?${query}`, signal)).data
}

export async function getDelivery(id: string, signal: AbortSignal) {
  return (await request<Delivery>(`/deliveries/${id}`, signal)).data
}

export async function listDispatches(ids: string[], signal: AbortSignal) {
  const query = new URLSearchParams(ids.map((id) => ['deliveryIds', id]))
  return (await request<{ items: Dispatch[] }>(`/dispatches?${query}`, signal)).data.items
}

export async function getDispatch(id: string, signal: AbortSignal) {
  try {
    return (await request<Dispatch>(`/dispatches/${id}`, signal)).data
  } catch (error) {
    if (error instanceof HttpError && error.status === 404) return null
    throw error
  }
}

function sendDelivery(operation: DeliveryOperation, signal: AbortSignal) {
  switch (operation.kind) {
    case 'create':
      return request<Delivery>('/deliveries', signal, 'POST', {
        origin: operation.origin,
        destination: operation.destination,
      })
    case 'publish':
      return request<Delivery>(`/deliveries/${operation.id}/publication`, signal, 'POST')
    case 'correct':
      return request<Delivery>(
        `/deliveries/${operation.id}/destination`,
        signal,
        'PUT',
        operation.destination,
      )
  }
}

function successMessage(kind: DeliveryOperation['kind'], status: number, revision: number) {
  switch (kind) {
    case 'create':
      return 'Rascunho criado com cotação.'
    case 'publish':
      return status === 202
        ? `Publicação aceita na revisão ${revision}.`
        : `Entrega já publicada na revisão ${revision}.`
    case 'correct':
      return status === 202 ? `Correção aceita na revisão ${revision}.` : 'Destino confirmado.'
  }
}

function failureMessage(error: unknown) {
  switch (error instanceof HttpError ? error.status : undefined) {
    case 400:
      return 'Confira os dados informados e tente novamente.'
    case 404:
      return 'Entrega não encontrada. Confira o ID.'
    case 409:
      return 'A entrega mudou durante a operação. Confira os dados atualizados antes de tentar novamente.'
    case 503:
      return 'O serviço de cotação está indisponível. Tente novamente quando estiver pronto.'
    case 504:
      return 'A cotação excedeu o tempo limite. Tente novamente quando estiver pronto.'
    default:
      return 'Não foi possível confirmar a operação. Confira a entrega antes de tentar novamente.'
  }
}

export async function writeDelivery(operation: DeliveryOperation, signal: AbortSignal) {
  const start = performance.now()
  try {
    const { data, status } = await sendDelivery(operation, signal)
    return {
      delivery: data,
      result: {
        message: successMessage(operation.kind, status, data.revision),
        milliseconds: performance.now() - start,
        failed: false,
      },
    }
  } catch (error) {
    return {
      result: {
        message: failureMessage(error),
        milliseconds: performance.now() - start,
        failed: true,
      },
    }
  }
}
