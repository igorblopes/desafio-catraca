import { BrowserRouter } from 'react-router'
import { AuthHeader } from './features/auth/AuthHeader.tsx'
import { AuthProvider } from './features/auth/AuthProvider.tsx'
import './features/cancellation/registerCancellationSection.ts'
import './features/checkin/registerCheckInSection.ts'
import './features/dashboard/registerDashboardSection.ts'
import { AppRoutes } from './shared/routing/AppRoutes.tsx'

// Roteamento da aplicação. As telas das features entram em src/features/<feature> e são
// registradas em src/shared/routing/featureRoutes.ts. Desde a F01, a identidade da sessão
// (AuthProvider, a partir de GET /api/auth/me) envolve todas as rotas.
function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <AuthHeader />
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
