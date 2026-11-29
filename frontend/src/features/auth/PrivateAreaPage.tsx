import { RequireRole } from '../../shared/routing/RequireRole.tsx'
import type { Role } from '../../shared/routing/actorContext.ts'

// Entrada mínima das áreas privadas enquanto as features donas (F02: organizador; F03:
// participante) não criam as próprias páginas. Não tem conteúdo de negócio: só demonstra o
// redirecionamento ao login e o "Acesso negado". Rotas mais específicas das features
// (ex.: /me/tickets) têm precedência sobre estes curingas no React Router.
export function PrivateAreaPage({ role }: { role: Role }) {
  const title = role === 'organizer' ? 'Área do organizador' : 'Área do participante'
  return (
    <RequireRole role={role}>
      <main data-testid={`auth-private-area-${role}`}>
        <h1>{title}</h1>
        <p>Nenhuma funcionalidade disponível nesta versão.</p>
      </main>
    </RequireRole>
  )
}
