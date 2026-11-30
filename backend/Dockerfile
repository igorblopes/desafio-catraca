# syntax=docker/dockerfile:1
# Backend do Catraca — build multi-stage (ADR-002, ADR-012).
# Estágio 1: JDK 21 + Maven Wrapper compilam o jar a partir dos arquivos versionados.
# Estágio 2: só o JRE 21 e o jar, executados por usuário sem privilégios.
# Imagens com versão fixa (sem "latest"); ambas publicadas para linux/amd64 e linux/arm64.

ARG JDK_IMAGE=eclipse-temurin:21.0.13_9-jdk-noble
ARG JRE_IMAGE=eclipse-temurin:21.0.13_9-jre-alpine

FROM ${JDK_IMAGE} AS build
WORKDIR /workspace

# 1) Wrapper e POM primeiro: a camada de dependências só é refeita quando o pom.xml muda.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# O cache do Maven (~/.m2) fica num cache do BuildKit, compartilhado entre builds e
# worktrees, mas fora da imagem final.
# Downloads do Maven Central (distribuição do Maven pelo wrapper e dependências) falham de forma
# intermitente nos runners do CI (ex.: "wget: Failed to fetch .../apache-maven-3.9.16-bin.tar.gz"
# na main em 3a3efe6 e ebaac11, com a mesma árvore aprovada na branch). Até 5 tentativas com
# espera crescente (10/20/30/40 s); se todas falharem, o build falha como antes.
RUN --mount=type=cache,id=catraca-m2,target=/root/.m2 \
    chmod +x mvnw && for i in 1 2 3 4 5; do \
      ./mvnw -B -ntp -q dependency:go-offline && exit 0; \
      [ "$i" -lt 5 ] && echo "dependency:go-offline falhou (tentativa $i/5); nova tentativa em $((i * 10)) s" >&2 && sleep $((i * 10)); \
    done; exit 1

# 2) Código-fonte e empacotamento. Os testes NÃO rodam aqui: são executados pelos gates
#    (Passo 07); a imagem só precisa do artefato executável.
COPY src/ src/
RUN --mount=type=cache,id=catraca-m2,target=/root/.m2 \
    ./mvnw -B -ntp -DskipTests package \
    && cp target/catraca-backend-*.jar /workspace/app.jar

# Estágio "test" (Passo 07): imagem do executor dos quality gates (serviço backend-tests do
# docker-compose.gates.yml). NÃO é usada pelo produto; o alvo padrão do build continua sendo o
# último estágio (runtime). Diferenças em relação ao estágio "build":
#   - o repositório Maven fica DENTRO da imagem (não em cache do BuildKit), para que a execução
#     dos testes quase não precise baixar nada;
#   - o build compila produção e testes (GATE-03: erros de compilação e avisos do javac
#     falham aqui); os testes rodam depois, no container, pelo gates-runner.sh.
FROM ${JDK_IMAGE} AS test
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Mesmas novas tentativas do estágio "build" para os downloads do Maven Central.
RUN chmod +x mvnw && for i in 1 2 3 4 5; do \
      ./mvnw -B -ntp -q dependency:go-offline dependency:resolve-plugins && exit 0; \
      [ "$i" -lt 5 ] && echo "dependency:go-offline falhou (tentativa $i/5); nova tentativa em $((i * 10)) s" >&2 && sleep $((i * 10)); \
    done; exit 1
COPY src/ src/
COPY gates-runner.sh ./
RUN chmod +x gates-runner.sh && ./mvnw -B -ntp -o test-compile
ENTRYPOINT []
CMD ["./gates-runner.sh"]

FROM ${JRE_IMAGE} AS runtime
# wget (BusyBox) já vem na imagem Alpine e é usado pelo health check do Compose.
RUN addgroup -S -g 10001 catraca && adduser -S -D -H -u 10001 -G catraca catraca
WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/app.jar /app/app.jar
USER 10001:10001
EXPOSE 8080
# Forma exec: o java é o PID 1 e recebe o SIGTERM do "docker compose down"
# (server.shutdown=graceful). Argumentos extras (ex.: seed.sh) são anexados ao final.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
