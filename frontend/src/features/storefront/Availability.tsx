// Vagas exibidas como vêm do backend (R05): a tela nunca recalcula a ocupação.
export function Availability({ availableSeats }: { availableSeats: number }) {
  if (availableSeats <= 0) {
    return (
      <p className="sold-out" data-testid="sold-out-badge">
        Ingressos esgotados
      </p>
    )
  }
  return (
    <p data-testid="available-seats">
      {availableSeats === 1 ? '1 vaga disponível' : `${availableSeats} vagas disponíveis`}
    </p>
  )
}
