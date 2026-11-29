# syntax=docker/dockerfile:1
# Frontend do Catraca — build multi-stage (ADR-002, ADR-012).
# Estágio 1: Node.js LTS instala as dependências pelo lockfile e gera dist/.
# Estágio 2: Nginx (variante sem root, porta 8080) serve dist/ e faz proxy de /api para o api.
# Imagens com versão fixa; ambas publicadas para linux/amd64 e linux/arm64.

ARG NODE_IMAGE=node:24.22.3-bookworm-slim
ARG NGINX_IMAGE=nginxinc/nginx-unprivileged:1.30.6-alpine

FROM ${NODE_IMAGE} AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,id=catraca-npm,target=/root/.npm \
    npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM ${NGINX_IMAGE} AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
# A imagem já roda como usuário "nginx" (uid 101) e escuta em porta não privilegiada.
EXPOSE 8080
