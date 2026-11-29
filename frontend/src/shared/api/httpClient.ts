// Cliente HTTP único do frontend (architecture.md §21): cookies de mesma origem, token CSRF do
// cookie XSRF-TOKEN no cabeçalho X-XSRF-TOKEN e erros no formato {error, message}.

export class ApiError extends Error {
  readonly status: number
  readonly code: string

  constructor(status: number, code: string, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

export type RequestOptions = {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
}

const SAFE_METHODS = new Set(['GET', 'HEAD'])

// F01: quem mantém a sessão no frontend (AuthProvider) é avisado de qualquer 401 para limpar a
// identidade local; as rotas protegidas então levam ao /login. A proteção real é do backend.
type UnauthorizedListener = (path: string) => void
let unauthorizedListener: UnauthorizedListener | null = null

export function onUnauthorized(listener: UnauthorizedListener | null): void {
  unauthorizedListener = listener
}

function readCookie(name: string): string | null {
  const prefix = `${name}=`
  const entry = document.cookie.split('; ').find((c) => c.startsWith(prefix))
  return entry ? decodeURIComponent(entry.slice(prefix.length)) : null
}

async function readJson(response: Response): Promise<unknown> {
  const text = await response.text()
  if (!text) {
    return undefined
  }
  try {
    return JSON.parse(text)
  } catch {
    return undefined
  }
}

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const method = options.method ?? 'GET'
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }
  if (!SAFE_METHODS.has(method)) {
    const token = readCookie('XSRF-TOKEN')
    if (token) {
      headers['X-XSRF-TOKEN'] = token
    }
  }
  const response = await fetch(path, {
    method,
    headers,
    credentials: 'same-origin',
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })
  const payload = await readJson(response)
  if (!response.ok) {
    if (response.status === 401) {
      unauthorizedListener?.(path)
    }
    const error = (payload ?? {}) as { error?: string; message?: string }
    throw new ApiError(response.status, error.error ?? 'unknown', error.message ?? 'Não foi possível concluir a operação.')
  }
  return payload as T
}
