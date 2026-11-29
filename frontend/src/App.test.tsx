import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import App from './App.tsx'

// Página neutra da fundação (Passo 05). Verifica o comportamento observável que existe hoje,
// pela forma como o usuário a percebe (papéis e textos), não por detalhes de implementação.
describe('App (página da fundação)', () => {
  it('[FE-UT-01] mostra o nome do produto como título principal', () => {
    render(<App />)
    expect(screen.getByRole('heading', { level: 1, name: 'Catraca' })).toBeInTheDocument()
  })

  it('[FE-UT-02] informa que nenhuma funcionalidade está disponível e não oferece ações', () => {
    render(<App />)
    expect(screen.getByRole('main')).toHaveTextContent('Nenhuma funcionalidade disponível nesta versão.')
    expect(screen.queryByRole('button')).not.toBeInTheDocument()
    expect(screen.queryByRole('link')).not.toBeInTheDocument()
    expect(screen.queryByRole('form')).not.toBeInTheDocument()
  })
})
