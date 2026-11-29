// Dinheiro no frontend (ADR-003; F02 §11): o backend trabalha só com centavos inteiros e a tela
// converte texto em reais <-> centavos sem ponto flutuante, para nunca arredondar em silêncio.

/** Formato brasileiro fixo, igual ao Money.format() do backend: 150000 -> "R$ 1.500,00". */
export function formatCents(cents: number): string {
  const negative = cents < 0
  const abs = Math.abs(Math.trunc(cents))
  const reais = Math.floor(abs / 100).toString()
  const fraction = (abs % 100).toString().padStart(2, '0')
  const grouped = reais.replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  return `${negative ? '-' : ''}R$ ${grouped},${fraction}`
}

const REAIS = /^(\d{1,12})(?:[,.](\d{1,2}))?$/

/**
 * Texto em reais -> centavos: "100", "100,5", "100,50" e "99.90" são aceitos; mais de duas casas
 * decimais, separador de milhar, sinal ou texto devolvem null (o formulário pede correção em vez
 * de arredondar).
 */
export function parseReaisToCents(text: string): number | null {
  const match = REAIS.exec(text.trim())
  if (!match) {
    return null
  }
  const reais = Number(match[1])
  const fraction = Number((match[2] ?? '').padEnd(2, '0'))
  const cents = reais * 100 + fraction
  return Number.isSafeInteger(cents) ? cents : null
}

/** Centavos -> texto editável no formulário: 9990 -> "99,90". */
export function centsToReaisInput(cents: number): string {
  return `${Math.floor(cents / 100)},${(cents % 100).toString().padStart(2, '0')}`
}
