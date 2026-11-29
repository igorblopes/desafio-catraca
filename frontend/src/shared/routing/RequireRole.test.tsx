import { render, screen } from '@testing-library/react'
import { MemoryRouter, useRoutes } from 'react-router'
import { describe, expect, it } from 'vitest'
import { ActorContext, type Actor } from './actorContext.ts'
import { RequireRole } from './RequireRole.tsx'

function Routes() {
  return useRoutes([
    { path: '/login', element: <p>tela de login</p> },
    {
      path: '/area',
      element: (
        <RequireRole role="organizer">
          <p>área do organizador</p>
        </RequireRole>
      ),
    },
  ])
}

function renderAs(actor: Actor | null) {
  render(
    <ActorContext value={actor}>
      <MemoryRouter initialEntries={['/area']}>
        <Routes />
      </MemoryRouter>
    </ActorContext>,
  )
}

describe('RequireRole', () => {
  it('[FE-UT-03] visitante é levado ao login', () => {
    renderAs(null)
    expect(screen.getByText('tela de login')).toBeInTheDocument()
    expect(screen.queryByText('área do organizador')).not.toBeInTheDocument()
  })

  it('[FE-UT-04] papel errado vê acesso negado, sem o conteúdo', () => {
    renderAs({ id: '1', role: 'participant' })
    expect(screen.getByRole('heading', { name: 'Acesso negado' })).toBeInTheDocument()
    expect(screen.queryByText('área do organizador')).not.toBeInTheDocument()
  })

  it('[FE-UT-05] papel certo vê o conteúdo', () => {
    renderAs({ id: '1', role: 'organizer' })
    expect(screen.getByText('área do organizador')).toBeInTheDocument()
  })
})
