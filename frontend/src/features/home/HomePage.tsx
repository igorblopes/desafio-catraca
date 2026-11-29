import { Link } from 'react-router'

// Página para caminhos desconhecidos da SPA (a raiz é a vitrine desde a F02).
export function HomePage() {
  return (
    <main data-testid="not-found-page">
      <h1>Catraca</h1>
      <p>Página não encontrada.</p>
      <p>
        <Link to="/">Ver eventos à venda</Link>
      </p>
    </main>
  )
}
