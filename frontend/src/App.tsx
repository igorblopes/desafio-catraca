import { BrowserRouter } from 'react-router'
import { AppRoutes } from './shared/routing/AppRoutes.tsx'

// Aplicação da fundação: só o roteamento. As telas das features entram em src/features/<feature>
// e são registradas em src/shared/routing/featureRoutes.ts.
function App() {
  return (
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  )
}

export default App
