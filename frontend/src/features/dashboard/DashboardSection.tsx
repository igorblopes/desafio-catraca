import { useCallback, useEffect, useState } from 'react'
import { ApiError } from '../../shared/api/httpClient.ts'
import { formatCents } from '../../shared/format/money.ts'
import type { ManagementSectionProps } from '../organizer-events/managementSections.ts'
import { getEventDashboard, type EventMetrics } from './dashboardApi.ts'

// Rótulos exatos e data-testid da F07 (spec §20), na ordem do contrato.
const METRICS: { key: keyof EventMetrics; label: string; testId: string; money?: boolean }[] = [
  { key: 'confirmed', label: 'Confirmados', testId: 'metric-confirmed' },
  { key: 'pending', label: 'Pendentes', testId: 'metric-pending' },
  { key: 'checkIns', label: 'Check-ins', testId: 'metric-checkins' },
  { key: 'availableSeats', label: 'Vagas disponíveis', testId: 'metric-available' },
  { key: 'revenueCents', label: 'Receita', testId: 'metric-revenue', money: true },
  { key: 'refunded', label: 'Estornados', testId: 'metric-refunded' },
]

type State =
  | { kind: 'loading' }
  | { kind: 'loaded'; metrics: EventMetrics }
  | { kind: 'not-found' }
  | { kind: 'error' }

// Painel da página de gestão /organizer/events/:eventId (F07; B-F07-02; CAP-F02-005). Os números
// vêm prontos do backend (uma consulta, ADR-010); a tela só formata. Falha de leitura mostra uma
// mensagem e NENHUM número: zeros são um resultado, não um substituto de erro. Recarregar a página
// (ou "Atualizar indicadores") lê de novo; o cancelamento muda o status e também relê.
export function DashboardSection({ eventId, status }: ManagementSectionProps) {
  const [state, setState] = useState<State>({ kind: 'loading' })
  const [refreshing, setRefreshing] = useState(false)

  const load = useCallback(async () => {
    try {
      const metrics = await getEventDashboard(eventId)
      setState({ kind: 'loaded', metrics })
    } catch (e) {
      setState(e instanceof ApiError && e.status === 404 ? { kind: 'not-found' } : { kind: 'error' })
    }
  }, [eventId])

  useEffect(() => {
    let active = true
    getEventDashboard(eventId)
      .then((metrics) => active && setState({ kind: 'loaded', metrics }))
      .catch((e: unknown) =>
        active && setState(e instanceof ApiError && e.status === 404 ? { kind: 'not-found' } : { kind: 'error' }),
      )
    return () => {
      active = false
    }
    // O status entra nas dependências: depois do cancelamento a página relê o evento e o painel
    // também é relido (vagas 0, estornos).
  }, [eventId, status])

  async function handleRefresh() {
    setRefreshing(true)
    try {
      await load()
    } finally {
      setRefreshing(false)
    }
  }

  return (
    <>
      <h2>Painel</h2>
      {state.kind === 'loading' && <p data-testid="dashboard-loading">Carregando indicadores…</p>}
      {state.kind === 'not-found' && (
        <p role="alert" data-testid="dashboard-error">
          Evento não encontrado.
        </p>
      )}
      {state.kind === 'error' && (
        <p role="alert" data-testid="dashboard-error">
          Não foi possível carregar os indicadores. Tente novamente.
        </p>
      )}
      {state.kind === 'loaded' && (
        <dl className="event-facts dashboard-metrics" data-testid="dashboard-metrics">
          {METRICS.map(({ key, label, testId, money }) => (
            <div key={key}>
              <dt>{label}</dt>
              <dd data-testid={testId} data-value={state.metrics[key]}>
                {money ? formatCents(state.metrics[key]) : state.metrics[key]}
              </dd>
            </div>
          ))}
        </dl>
      )}
      <p>
        <small>Os indicadores refletem o momento da leitura; recarregue a página para ver novos pagamentos e check-ins.</small>
      </p>
      {state.kind !== 'not-found' && (
        <button type="button" onClick={handleRefresh} disabled={refreshing} data-testid="dashboard-refresh">
          Atualizar indicadores
        </button>
      )}
    </>
  )
}
