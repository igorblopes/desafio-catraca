import { Link, useNavigate } from 'react-router'
import { EventForm } from './EventForm.tsx'
import { createEvent } from './eventsApi.ts'

// Criação (B-F02-01): o evento nasce em rascunho; a publicação é uma ação separada na gestão.
export function NewEventPage() {
  const navigate = useNavigate()
  return (
    <main data-testid="new-event-page">
      <h1>Criar evento</h1>
      <p>O evento é criado como rascunho e só aparece na vitrine depois de publicado.</p>
      <EventForm
        submitLabel="Criar rascunho"
        onSubmit={async (payload) => {
          const created = await createEvent(payload)
          navigate(`/organizer/events/${created.id}`)
        }}
      />
      <p>
        <Link to="/organizer/events">Voltar para meus eventos</Link>
      </p>
    </main>
  )
}
