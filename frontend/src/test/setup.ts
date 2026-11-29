// Configuração comum dos testes do frontend (Vitest + React Testing Library).
// - Matchers de DOM do jest-dom (toBeInTheDocument, toHaveTextContent...).
// - Desmonta o que cada teste renderizou, para que nenhum teste dependa de outro.
import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach } from 'vitest'

afterEach(() => {
  cleanup()
})
