import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import { ApiError } from '../../shared/api/httpClient.ts'
import { formatDateTime } from '../../shared/format/dateTime.ts'
import { formatCents } from '../../shared/format/money.ts'
import { getMyEvent, publishEvent, STATUS_LABELS, updateEvent, type OrganizerEvent } from './eventsApi.ts'
import { EventForm } from './EventForm.tsx'
import { sectionsFor } from './managementSections.ts'

type State = { kind: 'loading' } | { kind: 'found'; event: OrganizerEvent } | { kind: 'not-found' } | { kind: 'error' }

// Página de gestão com URL própria (B-F02-05; CAP-F02-005): /organizer/events/:eventId. A edição
// e a publicação acontecem aqui mesmo; check-in, cancelamento e painel chegam como seções
// registradas (managementSections.ts). Evento de outro organizador = 404 no backend = "não
// encontrado" aqui, sem nenhum dado.
export function EventManagementPage() {
  const { eventId = '' } = useParams()
  // Outra URL de evento = página nova, com estado novo.
  return <ManagedEvent key={eventId} eventId={eventId} />
}

function ManagedEvent({ eventId }: { eventId: string }) {
  const [state, setState] = useState<State>({ kind: 'loading' })
  const [message, setMessage] = useState<string | null>(null)
  const [publishError, setPublishError] = useState<string | null>(null)
  const [publishing, setPublishing] = useState(false)
  const [formKey, setFormKey] = useState(0)

  useEffect(() => {
    let active = true
    getMyEvent(eventId)
      .then((event) => active && setState({ kind: 'found', event }))
      .catch((e: unknown) =>
        active && setState(e instanceof ApiError && e.status === 404 ? { kind: 'not-found' } : { kind: 'error' }),
      )
    return () => {
      active = false
    }
  }, [eventId])

  if (state.kind === 'loading') {
    return (
      <main>
        <p>Carregando…</p>
      </main>
    )
  }
  if (state.kind !== 'found') {
    return (
      <main data-testid="management-not-found">
        <h1>{state.kind === 'not-found' ? 'Evento não encontrado' : 'Não foi possível carregar o evento'}</h1>
        <p>
          <Link to="/organizer/events">Voltar para meus eventos</Link>
        </p>
      </main>
    )
  }

  const { event } = state

  function show(updated: OrganizerEvent, text: string) {
    setState({ kind: 'found', event: updated })
    setFormKey((k) => k + 1)
    setMessage(text)
  }

  // [F06] Seções que alteram o evento (cancelamento) pedem a releitura: o status exibido e as
  // ações disponíveis vêm sempre do backend, nunca de um status calculado na tela.
  async function refresh(text?: string) {
    try {
      const fresh = await getMyEvent(event.id)
      setState({ kind: 'found', event: fresh })
      setFormKey((k) => k + 1)
      setMessage(text ?? null)
    } catch {
      setMessage('Não foi possível recarregar o evento. Atualize a página.')
    }
  }

  async function handlePublish() {
    setPublishError(null)
    setMessage(null)
    setPublishing(true)
    try {
      show(await publishEvent(event.id), 'Evento publicado. Ele já aparece na vitrine.')
    } catch (err) {
      setPublishError(err instanceof ApiError ? err.message : 'Não foi possível publicar. Tente novamente.')
    } finally {
      setPublishing(false)
    }
  }

  return (
    <main data-testid="management-page" data-event-id={event.id} className="wide">
      <p>
        <Link to="/organizer/events">Meus eventos</Link>
      </p>
      <h1 data-testid="management-name">{event.name}</h1>
      <p>
        Status:{' '}
        <strong data-testid="management-status" data-status={event.status}>
          {STATUS_LABELS[event.status]}
        </strong>
      </p>
      <dl className="event-facts">
        <dt>Início</dt>
        <dd>{formatDateTime(event.startsAt)}</dd>
        <dt>Local</dt>
        <dd>{event.venue}</dd>
        <dt>Lotação</dt>
        <dd data-testid="management-capacity">{event.capacity}</dd>
        <dt>Preço atual</dt>
        <dd data-testid="management-price">{formatCents(event.priceCents)}</dd>
      </dl>
      {message && (
        <p role="status" data-testid="management-message">
          {message}
        </p>
      )}

      {event.status === 'draft' && (
        <section data-testid="management-publish-section">
          <h2>Publicação</h2>
          <p>Rascunhos não aparecem na vitrine. Publique quando o evento estiver pronto para venda.</p>
          <button type="button" onClick={handlePublish} disabled={publishing} data-testid="management-publish">
            Publicar evento
          </button>
          {publishError && (
            <p role="alert" data-testid="management-publish-error">
              {publishError}
            </p>
          )}
        </section>
      )}

      <section data-testid="management-edit-section">
        <h2>Editar evento</h2>
        {event.status === 'cancelled' ? (
          <p>Evento cancelado não pode ser editado.</p>
        ) : (
          <EventForm
            key={formKey}
            initial={event}
            submitLabel="Salvar alterações"
            onSubmit={async (payload) => {
              setMessage(null)
              show(await updateEvent(event.id, payload), 'Alterações salvas.')
            }}
          />
        )}
      </section>

      {sectionsFor(event.status).map(({ id, Component }) => (
        <section key={id} data-testid={`management-section-${id}`}>
          <Component eventId={event.id} status={event.status} onEventChanged={refresh} />
        </section>
      ))}
    </main>
  )
}
