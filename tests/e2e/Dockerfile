# syntax=docker/dockerfile:1
# Executor dos testes E2E (Passo 07). Imagem oficial do Playwright, com os navegadores já
# instalados na MESMA versão do pacote @playwright/test (package.json). Nada é instalado no host.
ARG PLAYWRIGHT_IMAGE=mcr.microsoft.com/playwright:v1.65.1-noble
FROM ${PLAYWRIGHT_IMAGE}
WORKDIR /e2e
COPY package.json package-lock.json ./
RUN --mount=type=cache,id=catraca-npm,target=/root/.npm \
    npm ci --no-audit --no-fund
COPY playwright.config.ts ./
COPY specs/ specs/
CMD ["npx", "playwright", "test"]
