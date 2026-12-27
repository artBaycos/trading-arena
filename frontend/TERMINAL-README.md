# Trading Arena Terminal v0.1

Overlay para o projeto Angular 20 já criado em C:\Projetos\trading-arena\frontend.
Não substitui o seu backend, nem package.json, lockfile, angular.json, app.routes.ts ou configurações de segredos.

## Instalação

1. Pare somente o Angular (Ctrl+C no terminal do frontend). Mantenha o Spring Boot e o PostgreSQL rodando.
2. Extraia o conteúdo do ZIP na raiz de frontend, aceitando substituir os arquivos de scaffold listados no ZIP.
3. No terminal do frontend:
   ```powershell
   npm run build
   npm test -- --watch=false --browsers=ChromeHeadless
   npx ng serve --proxy-config proxy.conf.json
   ```
4. Abra http://localhost:4200. O proxy usa 127.0.0.1:8080. Nenhuma dependência adicional é necessária.
   Se o npm start já inclui --proxy-config proxy.conf.json, você pode usá-lo para iniciar.

## Funcionalidades

- ARENA: overview, ranking, preços, patrimônio, posições e últimas decisões.
- MKT: preços e gráfico de cotações coletadas pela própria aba (15s).
- RANK: classificação por patrimônio marcado a mercado e alocação.
- PORT: saldo, patrimônio e posições por agente.
- TRD: histórico de operações, filtrável.
- AI / MEM: decisões persistidas e justificativas, filtráveis por agente.
- STAT: metadados de uso e latência do último round com uso de IA e acumulados.
- SYS: status da consulta, actuator health e fontes.
- A cada 15 segundos consulta as APIs. Em falha, conserva a última leitura e indica STALE.
- Somente GET. Não envia ordens, não muda o scheduler e não acessa chaves de LLM.

## Contrato e cálculos

As APIs esperadas são GET /api/agents, /api/assets, /api/portfolios, /api/trades, /api/decisions e /actuator/health.
Os IDs ligam agentes, ativos, portfólios, operações e decisões. As listas podem ser arrays JSON ou objetos {value:[]}.
O frontend reconstitui posições com histórico cronológico completo de trades executados. Usa custo médio ponderado
e soma os lucros realizados registrados pelo backend. Patrimônio = saldo + quantidade * cotação atual de cada posição.
Retorno = (patrimônio - 1000) / 1000. O capital inicial por agente é 1000 USDT.
As contas usam números JavaScript para visualização; BigDecimal e as regras transacionais continuam no backend.
Se faltar cotação de uma posição aberta ou houver venda sem saldo no histórico, o patrimônio fica indisponível.
Pressupõe histórico completo desde o início do experimento (sem transferências externas).
Em caso de depósitos, saques ou histórico paginado, evolua para um endpoint agregado de posições e desempenho no backend.
Não é um terminal para negociação real.

O gráfico não exibe candles ou preços anteriores à abertura da aba. Retém até 240 amostras por ativo em memória.
A variação SESSION é relativa à primeira amostra retida; não corresponde à variação diária.
A aba MEM apresenta decisões persistidas, sem afirmar que todas foram incluídas no prompt de cada agente.
A telemetria usa apenas registros com metadados de uso; não estima custo monetário ou tokens ausentes.

## Validação

Compilação verificada em um projeto Angular CLI 20 independente.
10 testes Jasmine/Karma: classificação, custo médio, cotação ausente, trades duplicados,
histórico incompleto, formato de API, telemetria, integração HTTP e estado offline.
Smoke test no Chromium com uma réplica local dos retornos fornecidos: ranking, filtros, decisões,
health, refresh e layout mobile. Seu backend real continua precisando da validação local.
