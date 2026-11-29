import { describe, expect, it } from 'vitest'
import { centsToReaisInput, formatCents, parseReaisToCents } from './money.ts'

describe('dinheiro em centavos (F02 §11)', () => {
  it.each([
    [1, 'R$ 0,01'],
    [2000, 'R$ 20,00'],
    [9990, 'R$ 99,90'],
    [10000, 'R$ 100,00'],
    [15000, 'R$ 150,00'],
    [123456789, 'R$ 1.234.567,89'],
  ])('[F02-MONEY] %i centavos -> %s', (cents, text) => {
    expect(formatCents(cents)).toBe(text)
  })

  it.each([
    ['0,01', 1],
    ['20', 2000],
    ['99,90', 9990],
    ['99.90', 9990],
    ['100,5', 10050],
    [' 150,00 ', 15000],
    ['0.10', 10],
    ['0,07', 7],
  ])('[F02-MONEY] "%s" -> %i centavos, sem ponto flutuante', (text, cents) => {
    expect(parseReaisToCents(text)).toBe(cents)
  })

  it.each(['', 'abc', '10,999', '1.000,00', '-5', '1e3', '10,', ',50'])(
    '[F02-MONEY] "%s" é recusado em vez de arredondado',
    (text) => {
      expect(parseReaisToCents(text)).toBeNull()
    },
  )

  it('[F02-MONEY] centavos -> texto editável e de volta', () => {
    for (const cents of [1, 7, 10, 9990, 10000, 15000]) {
      expect(parseReaisToCents(centsToReaisInput(cents))).toBe(cents)
    }
  })
})
