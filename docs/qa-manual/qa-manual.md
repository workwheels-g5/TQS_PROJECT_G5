# WorkWheels: manual de qualidade

Testes e Qualidade de Software 2026/27 · Grupo G5 · Versão 1.1 (iteração 5)

Marcelo Junior [nº mec.], Anderson Tembe [nº mec.], Felizardo Xavier [nº mec.], João Tomás Ribeiro [nº mec.]

Este manual diz a um novo elemento da equipa que práticas de qualidade seguimos, porquê, e onde está a evidência de cada uma. Cresce com o projeto.

Ligações usadas ao longo do manual:
[repositório](https://github.com/workwheels-g5/TQS_PROJECT_G5) ·
[board Jira](https://ua-tqs-project-g5.atlassian.net/jira/software/projects/SCRUM/boards/1) ·
[execuções do CI](https://github.com/workwheels-g5/TQS_PROJECT_G5/actions/workflows/ci.yml) ·
[SonarCloud](https://sonarcloud.io/dashboard?id=workwheels-g5_TQS_PROJECT_G5) ·
[Especificação do Produto](../product-specification/product-specification.md)

## 1 Análise de conformidade das práticas

Estado: **Feito** · **Parcial** (em curso, com evidência parcial) · **Por fazer** (prática esperada ainda sem evidência; indica a story) · **Não adotado** (prática valorizada que a equipa não seguiu).

| ID | Prática | Nível | Estado | Evidência / notas |
|---|---|---|---|---|
| PM1 | Gestão tipo Scrum em Jira | E | Parcial | [Board](https://ua-tqs-project-g5.atlassian.net/jira/software/projects/SCRUM/boards/1); sprints de uma semana desde o Sprint 2 (ver 2.2) |
| PM2 | User stories com pontos e critérios de aceitação | E | Feito | [backlog.csv](../jira/backlog.csv) e [board](https://ua-tqs-project-g5.atlassian.net/jira/software/projects/SCRUM/boards/1) |
| PM3 | Jira ligado ao Git | E | Parcial | Chave `SCRUM-n` em branches, commits e PRs (ex.: [#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20)); painel *Development* depende da app GitHub for Jira (SCRUM-53) |
| PM4 | Burndown e velocity | E | Parcial | Sprints de uma semana fechados no Jira até ao Sprint 4 (10/12); Sprint 5 (iteração 5) em curso; relatórios de burndown e velocity a juntar no fim do Sprint 5 |
| PM5 | Cobertura de requisitos no Xray | E | Feito | Job `xray-import` ([#24](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/24)): uma Test Execution por build do `dev`/`main`; os cenários Cucumber ficam ligados à sua story (ver 2.3) |
| T1 | BDD: cenários Gherkin automatizados com Cucumber | E | Feito | Runner `AcceptanceIT` ([#23](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23)) e [features/](../../backend/src/test/resources/features/): todas as stories com cenários Gherkin já integradas correm em cada push, das contas (SCRUM-24, SCRUM-25) às reservas e viagens (SCRUM-30, SCRUM-31) e à manutenção (SCRUM-35 a SCRUM-37) |
| T2 | Testes unitários da lógica de negócio | E | Feito | Cada regra integrada tem testes com os valores de fronteira, ex.: [ReservationServiceTest](../../backend/src/test/java/pt/ua/tqs/workwheels/trip/ReservationServiceTest.java) ([#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54)), [HubTest](../../backend/src/test/java/pt/ua/tqs/workwheels/hub/HubTest.java) ([#37](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/37)), [TripServiceTest](../../backend/src/test/java/pt/ua/tqs/workwheels/trip/TripServiceTest.java) e [OperatingHoursTest](../../backend/src/test/java/pt/ua/tqs/workwheels/trip/OperatingHoursTest.java) ([#39](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/39)) |
| T3 | Testes de integração, separados | E | Feito | Classes `*IT` com failsafe no [pom.xml](../../backend/pom.xml): [HubApiIT](../../backend/src/test/java/pt/ua/tqs/workwheels/hub/HubApiIT.java), [VehicleApiIT](../../backend/src/test/java/pt/ua/tqs/workwheels/vehicle/VehicleApiIT.java), [MqttTelemetryIT](../../backend/src/test/java/pt/ua/tqs/workwheels/telemetry/MqttTelemetryIT.java), [TripApiIT](../../backend/src/test/java/pt/ua/tqs/workwheels/trip/TripApiIT.java), [ReservationApiIT](../../backend/src/test/java/pt/ua/tqs/workwheels/trip/ReservationApiIT.java) (com pedidos simultâneos) |
| T4 | Testes end-to-end da UI web | E | Feito | Playwright em [e2e/](../../e2e/) contra a stack completa, com workflow próprio [e2e.yml](../../.github/workflows/e2e.yml) ([#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35), SCRUM-49); o fluxo principal (reservar → viajar → terminar) e o cancelamento correm em [reserve-and-ride.spec.ts](../../e2e/tests/reserve-and-ride.spec.ts) ([#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58)) |
| T5 | SLOs verificados por teste de carga k6 | E | Parcial | [load.js](../../performance/load.js) com os thresholds do SLO1 ao SLO3 ([#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61), SCRUM-48); [teste local com 50 utilizadores](../../performance/README.md) dentro dos limites; falta a validação na VM |
| T6 | Test-driven development | V | Feito | Commits *test first* antes do código nas regras de negócio: SCRUM-26 ([#37](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/37)), SCRUM-31 ([#39](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/39)), SCRUM-25 ([#51](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51)) e SCRUM-192 ([#55](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/55)) (ver 5.2) |
| T7 | Pairwise testing | V | Não adotado | |
| T8 | Verificações automáticas de acessibilidade | V | Feito | axe (WCAG 2.1 A e AA) em todas as páginas, nos temas claro e escuro, e teste do *skip link* por teclado ([accessibility.spec.ts](../../e2e/tests/accessibility.spec.ts), [#36](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/36), [#45](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/45), SCRUM-59); encontrou contraste insuficiente no modo escuro, corrigido no mesmo PR |
| T9 | Teste de contrato do feed GBFS | V | Não adotado | A concretização não publica feed GBFS |
| T10 | Outros testes não funcionais | V | Não adotado | |
| Q1 | Análise estática e dashboard de cobertura | E | Feito | [SonarCloud](https://sonarcloud.io/dashboard?id=workwheels-g5_TQS_PROJECT_G5) (cada release no `main`, ver 3.3), JaCoCo no [pom.xml](../../backend/pom.xml) |
| Q2 | Quality gate bloqueante | E | Feito | Nos PRs, `jacoco:check` no [pom.xml](../../backend/pom.xml) (80 % de linhas e de ramos); na release, SonarCloud no [ci.yml](../../.github/workflows/ci.yml) (ver 3.3). Antes da mudança de plano: "Merging is blocked" pelo gate da SonarCloud em [#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20) |
| Q3 | Análise de vulnerabilidades das dependências | E | Feito | Job `dependency-scan` (OSV-Scanner) no [ci.yml](../../.github/workflows/ci.yml); vulnerabilidade detetada e corrigida em [#22](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/22) |
| Q4 | Revisão de código por pares | E | Feito | Revisões aprovadas em [#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20), [#21](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/21), [#22](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/22) |
| Q5 | Guia de contribuição | E | Feito | [CONTRIBUTING.md](../../CONTRIBUTING.md) |
| Q6 | Análise de imagens de containers ou outros testes de segurança | V | Feito | Job `image-scan` (Trivy) no [ci.yml](../../.github/workflows/ci.yml), sobre as imagens do backend, frontend e simulador (SCRUM-58) |
| D1 | Feature branches, main protegido, merge por PR | E | Feito | [CONTRIBUTING.md](../../CONTRIBUTING.md#branches); bloqueio por proteção visível em [#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20); fluxo definido em [#21](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/21) |
| D2 | CI com quality gate, badge e notificação de falha | E | Feito | [ci.yml](../../.github/workflows/ci.yml), [execuções](https://github.com/workwheels-g5/TQS_PROJECT_G5/actions/workflows/ci.yml), badge no [README](../../README.md) |
| D3 | Infraestrutura como código | E | Feito | [docker-compose.yml](../../docker-compose.yml), [docker-compose.prod.yml](../../docker-compose.prod.yml) |
| D4 | Continuous delivery com dados representativos | E | Parcial | Job `deploy` do `main` na VM, http://deti-tqs-22.ua.pt/ ([#27](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/27), SCRUM-23); corre pela primeira vez na release v1.0 ([#48](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/48)); dados representativos na SCRUM-52 |
| D5 | Staging e produção separados | V | Não adotado | Uma só VM de deployment |
| D6 | Observabilidade com alertas sobre SLOs | V | Parcial | Prometheus e Grafana no [docker-compose.yml](../../docker-compose.yml); painel e um alerta por SLO em [infra/](../../infra/) ([#32](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/32), SCRUM-61). Os endpoints do SLO1 e do SLO2 já existem. Falta o backend registar a métrica do SLO4 (`workwheels.telemetry.lag`), sem a qual o painel e o alerta ficam sem dados, e confirmar os painéis na VM |
| AI1 | Política de IA e declaração de uso | E | Parcial | §6.1 e §6.2; declaração final na iteração 5 |
| AI2 | Instruções versionadas para agentes | E | Feito | [AGENTS.md](../../AGENTS.md) |
| AI3 | Revisão de código assistida por IA | E | Feito | Processo em [#28](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/28) (SCRUM-47); tabela *AI review* preenchida nos PRs, ex.: [#37](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/37), [#39](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/39)–[#42](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/42), [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54), [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58) |
| AI4 | Geração a partir da especificação (≥ 2 stories) | E | Parcial | SCRUM-30 gerada a partir dos cenários Gherkin e integrada ([#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54), [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58)); falta a segunda story (ver 6.4) |
| AI5 | Análise crítica do contributo da IA | E | Feito | §6.6; os números saem de [ai-contribution.py](../../docs/scripts/ai-contribution.py) (SCRUM-56) |
| AI6 | Coordenação de vários agentes | V | Não adotado | |
| AI7 | Agentes no pipeline de CI | V | Não adotado | |

## 2 Gestão do projeto

### 2.1 Papéis atribuídos

Todos os elementos desenvolvem; além disso:

| Papel | Elemento |
|---|---|
| Team Coordinator | Marcelo Junior |
| Product Owner | Anderson Tembe |
| QA Engineer | Felizardo Xavier |
| DevOps Master | João Tomás Ribeiro |

### 2.2 Gestão do backlog e acompanhamento do progresso

- **Ferramenta:** Jira, projeto `SCRUM`, com 10 épicos ([configuração](../jira/README.md)). Sprints de uma semana, alinhados com as iterações da cadeira; cada sprint tem datas e um objetivo.
- **Planeamento:** no início de cada iteração a equipa revê o backlog, escolhe as stories pelo valor para o cliente e pelas dependências, e distribui-as de forma equilibrada (responsabilidade do Team Coordinator).
- **Stories:** formato "Como … quero … para …", estimadas em story points (Fibonacci: 1, 2, 3, 5, 8), com critérios de aceitação; nas stories core os critérios são cenários Gherkin. Trabalho técnico sem valor direto para o utilizador é registado como *Task*.
- **Aceitação:** uma story passa a *Done* quando cumpre a definição de pronto (4.1) e o Product Owner a aceita.
- **Ligação ao Git:** a chave `SCRUM-n` aparece no nome do branch, nas mensagens de commit e no título do PR; a app GitHub for Jira mostra essa atividade no painel *Development* de cada story.
- **Progresso:** cada sprint é fechado no Jira antes do checkpoint; o burndown e a velocity vêm desses sprints. O Sprint 3 não foi usado no Jira (as iterações 2 e 3 decorreram dentro do Sprint 2), o que se vê nos relatórios.

### 2.3 Acompanhamento da cobertura de requisitos

- Cada cenário Cucumber tem a tag da story (`@SCRUM-n`). Os cenários chegam ao Xray pelo relatório JUnit do `AcceptanceIT` (um Test por cenário); o script [merge-junit.py](../../.github/scripts/merge-junit.py) junta a cada um a propriedade `requirements` com a story da tag, e o Xray liga o teste à story. Os testes JUnit relevantes ligam-se à story no Xray com a relação *tests*.
- Em cada build do `dev` e do `main`, o job `xray-import` do CI importa numa só chamada os resultados JUnit, incluindo os cenários Cucumber, criando uma *Test Execution* por build. Não se usa a importação de JSON Cucumber do Xray, que só aceita cenários já criados no Jira como testes do tipo Cucumber.
- A cobertura de cada sprint consulta-se no relatório *Traceability* do Xray; as stories core sem testes são assinaladas na revisão do sprint.

## 3 Gestão da qualidade do código

### 3.1 Guia para contribuidores

O guia completo está em [CONTRIBUTING.md](../../CONTRIBUTING.md), alinhado com as instruções para agentes em [AGENTS.md](../../AGENTS.md). As escolhas principais:

- **Java:** estilo próximo do [Google Java Style](https://google.github.io/styleguide/javaguide.html), indentação de 4 espaços, 120 colunas; pacotes organizados por funcionalidade (`hub`, `vehicle`, `telemetry`, …); injeção por construtor; DTOs como records; nenhum controlador devolve entidades.
- **Arquitetura:** a lógica de negócio depende de portas (`TelemetryPort`, `PaymentPort`), nunca de classes MQTT ou Stripe.
- **REST:** substantivos no plural, JSON, códigos corretos (201, 404, 409 em conflito de regra de negócio, 422 em validação).
- **Base de dados:** alterações só por uma nova migração Flyway, com o número seguinte e sem saltos; nunca se edita uma migração aplicada. Exceção conhecida: não há `V5`. Estava reservada para a SCRUM-35, mas a `V6` (funcionários, SCRUM-24) entrou antes; não se preenche o buraco depois, porque o Flyway recusa uma migração com número abaixo da última aplicada.
- **TypeScript/React:** configuração ESLint do projeto, componentes funcionais e hooks, sem `any`.

### 3.2 Prática de revisão de código

- **Quando:** todos os PRs, sem exceção; os branches `dev` e `main` não aceitam push direto.
- **Quem aprova:** outro elemento da equipa (1 aprovação obrigatória). Um novo commit anula a aprovação anterior.
- **Checklist do revisor** (também no template de PR): cumpre os critérios de aceitação; tem os testes da definição de pronto e estes testam comportamento; casos limite (vazio, valores de fronteira, uso concorrente); sem segredos nem dados pessoais; nomes claros; CI verde (inclui o gate de cobertura); achados da revisão por IA decididos.
- **Revisão assistida por IA:** o autor (ou o revisor) corre uma revisão por IA sobre o diff seguindo a secção *Review guidelines* do [AGENTS.md](../../AGENTS.md): critérios de aceitação, testes e valores de fronteira, arquitetura, migrações, segurança e documentação. Cada achado fica registado na tabela *AI review* do template de PR (aceite ou rejeitado, e porquê); o revisor humano decide e só aprova quando todos os achados têm decisão.

### 3.3 Análise estática e quality gates

- **Gate dos PRs:** o `jacoco:check` ([pom.xml](../../backend/pom.xml)) corre no `./mvnw verify` e exige pelo menos 80 % de cobertura de linhas e 80 % de ramos em todo o backend, com os testes unitários e de integração juntos (os mesmos dados do relatório JaCoCo, sem exclusões). Se a cobertura baixar, o job *Backend* falha; esse job é obrigatório na proteção do `dev` e do `main`, por isso o merge fica bloqueado.
- **SonarCloud nas releases:** o SonarQube Cloud ([dashboard](https://sonarcloud.io/dashboard?id=workwheels-g5_TQS_PROJECT_G5)) analisa cada release, no push para o `main`, e o job espera pelo quality gate (`sonar.qualitygate.wait=true`); se falhar, o deploy não corre. A organização e a chave do projeto estão no [pom.xml](../../backend/pom.xml); a versão do scanner está fixada no CI.
- **Quality gate da SonarCloud (código novo):** cobertura ≥ 80 %, sem bugs nem vulnerabilidades novas, todos os *security hotspots* revistos, duplicação baixa.
- **Porquê estes limites:** 80 % de linhas e de ramos obriga a testar cada story, incluindo as decisões; zero bugs e vulnerabilidades novas porque são baratos de corrigir; hotspots revistos para que nenhuma decisão de segurança fique por avaliar.
- **Porquê a mudança:** o trial do plano Team terminou e a organização passou para o plano Free, que só analisa a branch principal do projeto (`main`). O histórico de análises das outras branches e os comentários da SonarCloud nos PRs antigos continuam disponíveis.

### 3.4 Outras regras na inspeção do código

**Segurança**
- No código: *issues* de segurança e *security hotspots* do SonarQube, revistos após a análise de cada release no `main`; nos PRs, a segurança é vista na revisão por pares e por IA (3.2).
- Nas dependências: o OSV-Scanner corre em cada build sobre o SBOM do backend (CycloneDX) e o lockfile do frontend; o build falha com qualquer vulnerabilidade conhecida. Quem a encontra abre um PR de correção no próprio dia (exemplo: [#22](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/22)). A equipa preferiu o OSV-Scanner ao Dependabot para evitar dezenas de PRs automáticos de versões.
- Nas imagens de containers: o Trivy analisa em cada build as imagens que vão para a VM (backend, frontend e simulador), incluindo os pacotes do sistema base, que o OSV-Scanner não vê. O build falha com vulnerabilidades CRITICAL que já têm correção; as HIGH ficam só no relatório. O deploy só corre se esta análise passar.

**Acessibilidade**
- Verificações automáticas com axe (regras WCAG 2.1 A e AA) nas páginas principais, nos modos claro e escuro, dentro do workflow E2E; qualquer violação faz o teste falhar e mostra a regra e os elementos. Cada página nova entra no `accessibility.spec.ts`. O teclado também é verificado: o link "Saltar para o conteúdo" é o primeiro elemento focado.

## 4 Pipeline de entrega contínua (CI/CD) e observabilidade

### 4.1 Fluxo de desenvolvimento

**Fluxo de trabalho**

1. Escolher uma story no sprint do Jira, atribuí-la a si e passá-la a *In Progress*.
2. Criar um branch a partir do `dev` atualizado: `feature/SCRUM-n-descricao` (ou `fix/`, `docs/`, `chore/`).
3. Fazer commits pequenos, cada um começado pela chave (`SCRUM-n …`).
4. Abrir um PR **para o `dev`** com o título `SCRUM-n …`, preencher o template e passar a story a *In Review*.
5. Outro elemento revê; merge com **squash** só com aprovação e CI verde. Apaga-se o branch.
6. No fim de cada iteração, um PR de release `dev` → `main` (merge commit) leva o trabalho ao `main`, que é instalado na VM; o `main` recebe a tag da iteração (`iter1`, `iter2`, …).

Os branches `main` e `dev` estão protegidos: sem push direto, 1 aprovação, checks *Backend* e *Frontend* verdes, conversas resolvidas, sem force push nem eliminação, regras também para administradores.

A IA entra neste fluxo como assistente do autor e na revisão do PR, sempre dentro da política da secção 6.1.

**Definição de pronto (definition of done)**

Uma story está pronta quando:

1. Os critérios de aceitação estão cumpridos e o Product Owner aceitou a story.
2. O código está no `dev` através de um PR aprovado por outro elemento (e chega ao `main` no PR de release da iteração).
3. O CI está verde, incluindo o gate de cobertura (`jacoco:check`).
4. Tem os testes da tabela seguinte, ligados à story no Xray.
5. A API nova está documentada (OpenAPI) e a documentação afetada está atualizada.

| Tipo de alteração | Testes obrigatórios |
|---|---|
| Regra de negócio (serviço de domínio) | Unitários (JUnit 5 + Mockito); TDD quando a regra é crítica |
| Endpoint REST | Teste de controlador (`@WebMvcTest`) + teste de integração (`*IT`) |
| Persistência | Teste de integração com PostgreSQL em Testcontainers |
| Adaptador (MQTT, pagamentos) | Teste de integração com Mosquitto em Testcontainers / gateway simulado |
| Story core com Gherkin | Cenários automatizados com Cucumber |
| Fluxo de UI core | E2E com Playwright (workflow próprio, não em todos os builds) |

### 4.2 Pipeline de CI/CD e ferramentas

**Integração contínua** ([ci.yml](../../.github/workflows/ci.yml), [execuções](https://github.com/workwheels-g5/TQS_PROJECT_G5/actions/workflows/ci.yml))

- **Gatilhos:** cada push, em qualquer branch, e cada PR para `dev` ou `main`.
- **Job Backend:** `./mvnw verify` (unitários com surefire, integração e Cucumber com failsafe e Testcontainers, relatório JaCoCo e gate de cobertura `jacoco:check`), publicação dos relatórios de testes e artefactos JUnit e Cucumber; só nos pushes para o `main`, análise SonarQube à espera do quality gate.
- **Job Frontend:** `npm ci`, lint, testes de componentes e build.
- **Job Dependency scan:** SBOM do backend e OSV-Scanner sobre backend e frontend.
- **Job Xray:** importa os resultados para o Xray nos pushes para `dev` e `main` (ver 2.3).
- **Job Image scan:** constrói as imagens Docker do backend, frontend e simulador e analisa-as com o Trivy (ver 3.4).
- **Workflow E2E** ([e2e.yml](../../.github/workflows/e2e.yml)), separado do CI para não atrasar cada build: levanta a stack com `docker compose` e corre o Playwright. Corre em cada push para `dev` e `main`, à mão (*Run workflow*) e em cada PR que altere os testes E2E, seja qual for o branch de base. Está também agendado para todas as noites, o que só começa quando o workflow chegar ao `main` com a release v1.0. Guarda o relatório HTML e o `junit.xml` como artefactos.
- **Falhas:** o GitHub notifica por e-mail quem fez o push quando o workflow falha; o estado aparece no PR e no badge do [README](../../README.md).

**Entrega contínua**

- Containers: backend, frontend, PostgreSQL e Mosquitto, descritos em [docker-compose.yml](../../docker-compose.yml) (infraestrutura como código), com [docker-compose.prod.yml](../../docker-compose.prod.yml) para a VM.
- **Job Deploy:** cada merge no `main` (release `dev` → `main`) que passa no CI é instalado na VM do grupo (`deti-tqs-22`) pelo job `deploy`, num runner self-hosted ([#27](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/27), SCRUM-23). No fim, o job confirma que o backend está saudável e que a UI e `/api/hubs` respondem através do nginx.
- A aplicação fica em http://deti-tqs-22.ua.pt/ (só acessível na rede da UA), carregada com dados representativos e sintéticos (SCRUM-52).
- Ambientes: uma só VM (produção); não há staging separado.

### 4.3 Observabilidade do sistema

- O backend expõe `/actuator/health` e `/actuator/prometheus` (Micrometer, com histogramas de latência para calcular o p95).
- O Prometheus ([config](../../infra/prometheus/prometheus.yml)) recolhe as métricas a cada 15 s e avalia um alerta por SLO da [Especificação do Produto](../product-specification/product-specification.md) ([alerts.yml](../../infra/prometheus/alerts.yml)): latência p95 da leitura e da reserva, taxa de erros, atraso da telemetria e disponibilidade. O alerta do atraso da telemetria (SLO4) ainda não tem dados, porque o backend não regista essa métrica.
- O Grafana arranca já configurado a partir do repositório, com o painel *WorkWheels · SLOs* (um gráfico por SLO, com o limite marcado). Na VM: http://deti-tqs-22.ua.pt:3001 (leitura sem login; só na rede da UA). Prometheus: http://deti-tqs-22.ua.pt:9090/alerts.

### 4.4 Repositório de artefactos

Não usado: as imagens são construídas na própria VM a partir do `main`.

## 5 Testes contínuos

### 5.1 Estratégia geral de testes e prática de desenvolvimento de testes

| Nível | Ferramenta | Quando corre | Comando |
|---|---|---|---|
| Unitários | JUnit 5, Mockito, AssertJ | Cada push (surefire) | `./mvnw test` |
| Integração | Spring Boot Test, Testcontainers | Cada push (failsafe) | `./mvnw verify` |
| Aceitação (BDD) | Cucumber + MockMvc | Cada push (failsafe) | `./mvnw verify` |
| E2E e acessibilidade | Playwright + axe | Workflow próprio: pushes para `dev` e `main`, todas as noites (a partir da release v1.0), manual e nos PRs que mudam `e2e/` | `cd e2e && npx playwright test` com a stack a correr (`BASE_URL` para outra máquina); relatório HTML e `junit.xml` como artefactos |
| Carga | k6 com thresholds dos SLOs | Antes de cada release; medido em local, falta na VM | `k6 run performance/load.js` ([preparação](../../performance/README.md)) |

- Os testes unitários, de integração e de aceitação correm em cada push e fazem parte do job *Backend*, que é obrigatório para o merge: um teste a falhar bloqueia o PR.
- BDD nas stories core (5.3); TDD nas regras de negócio críticas (5.2).
- **Dados de teste:** só dados sintéticos (e-mails `@altamar.example`, nomes e matrículas fictícios). Os testes de integração partem de uma base de dados conhecida (migrações Flyway e reposição dos dados antes de cada cenário) e não dependem da ordem em que correm. Serviços externos (broker MQTT, pagamentos) são substituídos por Testcontainers ou por um gateway simulado.
- **Defeitos:** um defeito encontrado depois do merge regista-se no Jira como *Bug*, ligado à story; a correção traz primeiro um teste que falha e reproduz o defeito. Um teste instável (*flaky*) é tratado como defeito e não se desativa sem um *Bug* aberto.

### 5.2 Testes para programadores (unitários, integração, API)

- **Unitários (caixa aberta):** obrigatórios para cada regra de negócio, incluindo os valores de fronteira (ex.: bateria 19 % recusada, 20 % aceite). Usam Mockito para isolar o domínio dos repositórios e adaptadores. Classes `*Test`.
- **Integração:** classes `*IT`, só na fase `verify` (failsafe), por isso ficam separados dos unitários no build.
  - Persistência e API REST: `@SpringBootTest` com MockMvc e PostgreSQL em Testcontainers, sobre o esquema criado pelas migrações Flyway.
  - Adaptador do simulador: Mosquitto real em Testcontainers; o adaptador MQTT é o único a conhecer o broker.
  - Pagamentos: gateway simulado por trás do `PaymentPort`.
- **Frontend:** testes de componentes com Vitest e Testing Library (`*.test.ts(x)` em `frontend/src`), com a API simulada; correm no job *Frontend* do CI (`npm test`). Testam o que o utilizador vê (texto, papéis ARIA), não a implementação.
- **TDD:** nas regras críticas, o commit com os testes vem antes do commit com o código (*test first*), para ficar visível no histórico.
- **Regras que dependem da hora** (ex.: horário de funcionamento R2) recebem um `Clock` injetado; nos testes é substituído por um relógio ajustável (`MutableClock`), por isso o resultado não depende da hora a que o CI corre.

### 5.3 Testes de aceitação

- **Que stories:** todas as stories core com critérios de aceitação em Gherkin.
- **Quem e quando:** o Product Owner escreve os cenários no Jira quando a story entra no sprint; o programador copia-os para `backend/src/test/resources/features/<story>.feature`, com a tag `@SCRUM-n`, sem alterar o texto.
- **Automação:** Cucumber com o runner `AcceptanceIT`; os passos ficam em classes `*Steps` do pacote `acceptance` e usam a API REST (MockMvc), não os repositórios. Cenários de stories ainda não implementadas têm a tag `@wip` e não correm.
- **UI web:** os fluxos core da UI são testados com Playwright, sem Cucumber (SCRUM-49), em [e2e/tests](../../e2e/tests/). Um teste de um fluxo que ainda depende de stories por integrar fica em `test.fixme`, com a story indicada, em vez de passar por uma razão errada. Foi o caso do fluxo reservar → viajar, ativado quando a SCRUM-30 ficou completa. Os testes de reserva usam a hora real e ficam *skipped* fora das 07:00–19:15 (R2); as fronteiras do horário são testadas nos unitários e no Cucumber, com relógio ajustável.
- **Xray:** ver 2.3.

### 5.4 Testes não funcionais

- **Desempenho:** k6 no fluxo crítico "ver disponibilidade → reservar → iniciar viagem", com thresholds iguais aos SLOs da [Especificação do Produto](../product-specification/product-specification.md) (latência p95 e taxa de erros); o teste falha se um threshold falhar (SCRUM-48). No teste local de 17/12, com 50 utilizadores, todos os thresholds passaram ([resultados](../../performance/README.md)); falta medir na VM.
- **Acessibilidade:** axe com as regras WCAG 2.1 A e AA em todas as páginas (hubs, login, login com erro, reserva, viagem e página não encontrada), nos temas claro e escuro, mais um teste de navegação por teclado do *skip link*; corre no workflow E2E (SCRUM-59, [accessibility.spec.ts](../../e2e/tests/accessibility.spec.ts)).

### 5.5 Outras técnicas de teste

Nenhuma adotada até agora. Pairwise testing pode justificar-se nas regras de reserva (bateria × estado × quota do departamento × horário).

### 5.6 Testes exploratórios

Sessões curtas antes de cada release, sobre o fluxo do colaborador e do operador na VM; cada problema encontrado vira um *Bug* no Jira com um teste automático que o reproduz.

## 6 IA e agentes na engenharia de qualidade

### 6.1 Política da equipa para o uso de IA

1. Podemos usar assistentes e agentes de IA em código de produção, testes, documentação e revisões.
2. **Quem abre o PR é responsável** por cada linha, escrita por si ou por IA, e tem de a saber explicar em qualquer checkpoint.
3. Os agentes nunca fazem merge nem aprovam PRs: um humano aprova sempre.
4. Não se dão à IA segredos, credenciais nem dados pessoais. Só dados de teste sintéticos.
5. O uso de IA é indicado no template do PR (nenhum / assistido / geração a partir da especificação).
6. Cada PR recebe uma revisão por IA; os achados ficam registados na tabela *AI review* do PR, aceites ou rejeitados, com o motivo (3.2).
7. Pelo menos duas stories são geradas por um agente a partir dos cenários Gherkin (6.4); o CI e a revisão humana decidem.
8. As instruções para agentes estão em [AGENTS.md](../../AGENTS.md) e seguem este manual.

Conselho para quem chega: peça à IA alterações pequenas e com testes, leia o diff inteiro antes do commit e corra `./mvnw verify` localmente; se não conseguir explicar uma linha, não a submeta.

### 6.2 Declaração de uso de IA

Registo atualizado a cada iteração a partir da secção *AI use* dos PRs; fecha na iteração 5, com a análise da secção 6.6.

| Ferramenta ou agente (modelo) | Usado para | Como foi verificado |
|---|---|---|
| Claude Code (Anthropic) | Walking skeleton, pipeline de CI, documentação, Cucumber, importação para o Xray, fluxo de branches, adaptador MQTT ([#1](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/1), [#16](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/16), [#21](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/21)–[#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26)) | Leitura do diff pelo autor, `./mvnw verify` local, CI e revisão de outro elemento |
| Claude (Anthropic) | Configuração do SonarCloud ([#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20)); revisões assistidas de PRs ([#21](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/21)–[#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26)) | Resultado do quality gate; cada achado decidido pelo revisor humano |
| Claude (Anthropic) | Redação da Especificação do Produto | Revisão pelo Product Owner e pela equipa |
| Claude Code (Anthropic) | Base do frontend, E2E com Playwright, acessibilidade com axe, viagens (backend e frontend), correção da importação para o Xray ([#34](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/34)–[#36](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/36), [#39](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/39)–[#42](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/42), [#45](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/45)); revisões assistidas de PRs de colegas ([#37](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/37), [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38)) | Leitura do diff pelo autor, `./mvnw verify` e testes do frontend locais, CI (incluindo o E2E), revisão de outro elemento; a importação para o Xray foi confirmada no Jira |
| Claude (Anthropic) | Trivy no CI ([#30](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/30)), Prometheus e Grafana com alertas dos SLOs ([#32](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/32)), registar e editar hubs com TDD ([#37](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/37), SCRUM-26) | `./mvnw verify` local, CI e revisão de outro elemento |
| Claude Code (Anthropic) | Entrega contínua ([#27](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/27)), trotinetes disponíveis por hub ([#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46)), fecho e lista de tickets ([#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57)) | `./mvnw verify` local, CI e revisão de outro elemento |
| Claude Code e Claude (Anthropic) | Registo e login ([#44](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/44)), papéis ([#51](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51)), viagens e reservas com o token ([#55](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/55)), gate de cobertura ([#56](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/56)) | `./mvnw verify` local, CI e revisão de outro elemento |
| Claude Code (Anthropic) | OpenAPI ([#52](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/52)), testes ligados às stories no Xray ([#53](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/53)), reservas geradas a partir da especificação ([#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54), [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58)) | Leitura do diff pelo autor, `./mvnw verify`, E2E, CI e revisão de outro elemento |
| ChatGPT (OpenAI) | Tickets automáticos de manutenção ([#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38)), testes de carga k6 ([#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61)) | Testes locais, CI e revisão de outro elemento |

### 6.3 Instruções e coordenação de agentes

- O [AGENTS.md](../../AGENTS.md) cobre o projeto e a estrutura, os comandos de build e teste, as regras (branches, segredos, portas, migrações, DTOs), a definição de pronto, a geração a partir da especificação e as regras de revisão por IA.
- É mantido pelo QA Engineer. Qualquer PR que mude uma regra deste manual atualiza também o AGENTS.md no mesmo PR; se discordarem, este manual prevalece e a diferença é assinalada no PR.
- Não usamos vários agentes coordenados (AI6 não adotada).

### 6.4 Geração a partir da especificação

- **Ligação aos requisitos:** os critérios de aceitação de cada story core são cenários Gherkin. O agente recebe o `.feature` (que não pode alterar) e as regras do AGENTS.md, e produz os passos Cucumber, o código de produção e os testes, num PR com a chave da story e a indicação de que foi gerado.
- **Estado:** a SCRUM-30 (reservar uma trotinete) foi gerada com o Claude Code a partir de [reserve-scooter.feature](../../backend/src/test/resources/features/reserve-scooter.feature) e está integrada, com o backend no [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) e o ecrã e o cancelamento no [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58). A SCRUM-27 (registar trotinetes) também foi gerada ([#19](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/19)), mas esse PR foi fechado sem merge. Falta uma segunda story gerada e integrada.
- **Correções:** no [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54), o agente seguiu a cópia dos critérios que está no repositório, quando os critérios no Jira já tinham mudado (26/11). Faltavam o cancelamento e o limite das 19:15, e a própria revisão por IA afirmou que o cancelamento não fazia parte da story. Os testes passaram e a revisão humana não detetou a falta. Foi apanhada ao comparar a story com o Jira, e corrigida no [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58) com dois cenários novos. Lição: antes de gerar, confirmar os critérios no Jira. Os pedidos da revisão humana nestes PRs e as conclusões estão em 6.6.

### 6.5 Agentes no pipeline de CI

Não adotado (AI7). Nenhum agente corre no pipeline, e nenhum tem permissão para aprovar ou fazer merge.

### 6.6 Análise crítica do contributo da IA

Dados de 17 de dezembro de 2026, com os PRs integrados até ao [#59](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/59), o último a entrar, às 20h30 UTC (o de número mais alto é o [#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61)). Os números saem de `python3 docs/scripts/ai-contribution.py`, que lê os PRs integrados do GitHub. As outras fontes vêm indicadas junto de cada número. A classificação dos defeitos (secção 3) é manual.

**1. Quanto foi feito com IA**

- Dos 42 PRs integrados (nenhum de bots), 40 declaram IA (95 %). Os únicos sem declaração são [#17](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/17) e [#18](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/18), duas correções de uma linha de documentação.
- Ferramentas declaradas (o script separa "Claude Code" de "Claude", como vêm no PR): Claude Code em 25 PRs, Claude em 14, ChatGPT em 2 ([#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38), [#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61)) e 1 sem ferramenta indicada ([#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29)). Dois PRs declaram duas ferramentas ([#44](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/44), [#51](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51)), por isso a soma dá 42.
- 2 PRs são geração a partir da especificação (AI4): [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) e [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58). Os outros 38 com IA são "assistidos".
- Limite do método: a declaração é sim ou não por PR. Não diz que parte das linhas foi escrita pela IA, por isso não calculamos uma percentagem de código gerado.

**2. Revisão por IA: achados e decisões**

- 25 PRs têm a tabela *AI review* preenchida, com 119 achados: 75 aceites (63 %), 22 rejeitados (18 %) e 22 adiados (18 %); os arredondamentos somam 99 %. Os adiados são os "Rejected for now" e afins, recusados no PR mas assumidos como trabalho futuro; o mapeamento está no cabeçalho do script.
- No [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38) a tabela regista os 12 pedidos dos revisores humanos e não os de uma revisão por IA, e todos aparecem como aceites. Sem esse PR: 24 PRs e 107 achados, 63 aceites (59 %), 22 rejeitados (21 %) e 22 adiados (21 %); os arredondamentos somam 101 %. Nos [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) e [#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43) a tabela também inclui pontos dos revisores (o cabeçalho do [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) diz "mais a review do Felizardo"; o ponto 1 do [#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43) diz "Apontado pelo zardo"). Não dá para os separar dos outros, por isso só retirámos o [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38).
- Aceitámos cerca de dois terços. Entre os aceites há achados que mudaram o código. No [#51](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51), um administrador podia retirar a si próprio o papel de administrador (passou a dar 409) e o `nimbus-jose-jwt` estava fixado fora da versão do Spring Security. No [#34](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/34), versões do Vitest e do happy-dom com vulnerabilidades no OSV foram atualizadas.
- 5 dos 29 PRs com IA e número superior ao [#28](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/28) (o do template com a tabela) não a têm: [#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29), [#31](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/31), [#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46), [#47](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/47) e [#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61). O [#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29) entrou antes do template, mas o revisor já a pedira ([review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29#pullrequestreview-6181323076)). No [#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46) a secção existe só com "No findings", depois de o Anderson ter pedido alterações por ela faltar ([review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46#pullrequestreview-6286167752)). No [#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61) há uma frase de texto livre e não a tabela.

**3. Defeitos e retrabalho apanhados na revisão humana**

*Critério de contagem:* PR em que um revisor humano pediu alterações por um defeito que a revisão por IA (a tabela *AI review* do PR) não apanhou. A revisão é humana: é uma pessoa que decide e pede as alterações. Mas parte das revisões teve ajuda de IA: no [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26) e no [#27](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/27) o próprio texto da review diz "Revisto com ajuda do Claude", e a 6.2 declara revisões assistidas no [#23](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23) e no [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38) (e no [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26)). Contam na mesma, porque o pedido de alterações é do revisor, e o defeito não está na tabela *AI review* do PR; nos outros PRs da lista não encontrámos essa declaração, o que não prova que não houve ajuda. "Pediu alterações" é uma review `CHANGES_REQUESTED` ou uma review que lista o que falta antes de aprovar ([#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54), [#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57)). Notas e sugestões não bloqueantes ficam numa lista à parte e não contam. A classificação é manual, feita a partir das reviews e dos comentários; só entra o que tem ligação a um PR. Não sabemos que parte do código com defeito foi escrita pela IA.

*Resultado:* **13 dos 40 PRs com IA (32,5 %)**: [#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20), [#23](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23), [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26), [#27](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/27), [#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29), [#34](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/34), [#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35), [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38), [#40](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/40), [#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43), [#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46), [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) e [#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57). 9 têm defeitos de código ou de testes e 4 só falhas de processo ([#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20), [#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43), [#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46), [#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57)). Em 5 deles ([#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20), [#23](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23), [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26), [#27](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/27), [#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29)) ainda não havia tabela *AI review*, por isso não há achados com que comparar. Nos outros 8, a tabela não tem o defeito, ou só o regista como pedido do revisor ([#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38), [#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43), [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54)). A do [#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57) só tem a ordem das migrações.

**Defeitos de código ou de testes**

| PR | Defeito | Evidência |
|---|---|---|
| [#23](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23) | O manual dizia que a base de dados era reposta entre cenários Cucumber, mas o código não o fazia | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23#pullrequestreview-6165349262) |
| [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26) | Migrações V2 e V4 sem V3: o Flyway recusaria a V3 mais tarde e o backend deixaria de arrancar na VM | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26#pullrequestreview-6165502240) |
| [#27](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/27) | Runner self-hosted num repositório público, exposto a PRs vindos de forks | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/27#pullrequestreview-6165561840) |
| [#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29) | No simulador a bateria nunca recarregava: em cerca de 10 min a frota ficava inutilizável | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29#pullrequestreview-6181323076) |
| [#34](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/34) | Depois de um 401 a interface continuava a mostrar a sessão aberta | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/34#pullrequestreview-6248464895) |
| [#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35) | Teste E2E de login inválido que passava pelo motivo errado (404 em vez de 401): um falso positivo | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35#pullrequestreview-6215367897) |
| [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38) | Um código de falha longo derrubava a ligação MQTT; uma trotinete retirada ou em viagem passava a manutenção | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38#pullrequestreview-6246482173) |
| [#40](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/40) | Uma falha de rede fazia perder a viagem ativa guardada no separador | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/40#pullrequestreview-6248718096) |
| [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) | Depois de o [#51](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51) entrar, `/api/reservations/**` dava 401 e os testes partiam; foi preciso um `permitAll` temporário. Faltava também a regra `Reservation*` no `merge-junit.py`, e os testes não chegavam ao Xray | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54#pullrequestreview-6322877777), pontos 1 e 4 |

**Falhas de processo**

| PR | Falha | Evidência |
|---|---|---|
| [#20](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20) | Base do PR em `main` em vez de `dev` | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/20#pullrequestreview-6135386874) |
| [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26) | A SCRUM-27 entrou sem chave no título nem nos commits: o Jira não a ligava e perdia-se a evidência da AI4 | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26#pullrequestreview-6165502240) |
| [#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35) | O workflow E2E não corria em PRs empilhados. O [#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35) entrou no branch do [#34](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/34) e o [#40](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/40) no do [#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35), e não na `dev`; o [#45](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/45) voltou a trazer o ecrã da viagem | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35#pullrequestreview-6248509750); título do [#45](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/45) e descrição do [#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43) |
| [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38) | Descrição sem as secções *AI use* e *AI review*. A migração teve de passar de V4 a V5 e depois a V7 por causa de outros PRs | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38#pullrequestreview-6246482173), [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38#pullrequestreview-6253539421) |
| [#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43) | T4 do manual marcado como Feito com o fluxo principal ainda em `fixme` | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43#pullrequestreview-6253879933) |
| [#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46) | Faltava a secção *AI review* | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46#pullrequestreview-6286167752) |
| [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) | Faltava a tabela *AI review* e havia chaves do Jira com hífen (o Jira liga o PR a stories que não são as dele) | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54#pullrequestreview-6322877777), pontos 2 e 3 |
| [#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57) | A Especificação do Produto ficou por atualizar (R12, 2.5 e secções 5 e 9) e a story SCRUM-36 fala em atribuir tickets, que não estava implementado. Foi preciso juntar a `dev` para a V11 vir depois da V10 | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57#pullrequestreview-6396951814) |

**Apanhado na revisão humana, sem pedido de alterações** (não conta para os 13)

| Caso | O que se passou | Evidência |
|---|---|---|
| Token expirado nos endpoints públicos ([#51](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51)) | `POST /api/auth/login` e `GET /api/hubs` dão 401 se o pedido levar um token expirado; no login, a password certa só entra à segunda | [comentário](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51#issuecomment-7682439956) |
| Motivos de recusa sem tradução (origem [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54)) | `TripPage` não traduzia três motivos novos do `POST /api/trips` (quota, reserva ativa, reserva expirada), que apareciam em inglês | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/55#pullrequestreview-6323449036) |
| Ecrã da reserva ([#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58)) | Código de trotinete de teste com só 900 valores (colisão dá 409 no E2E); com a viagem iniciada noutro separador o ecrã diz "A sua reserva expirou"; faltava o motivo "not your reservation" | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58#pullrequestreview-6396807314) |
| Falta da tabela *AI review* ([#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29), [#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61)) | O revisor do [#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29) pediu-a como ponto "para depois". O [#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61) foi aprovado só com texto livre | [review](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29#pullrequestreview-6181323076); descrição do [#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61) |

**O que estes casos têm em comum**

1. **Fronteiras do sistema.** Estado partilhado entre testes ([#23](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23)), ordem das migrações ([#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26)), bateria que nunca recarrega ([#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29)), transições de estado proibidas e entradas externas sem limite ([#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38)), falha de rede ([#40](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/40)). Os testes cobriam o que o código fazia, não o que devia fazer.
2. **Teste que passa pelo motivo errado.** No [#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35) o CI ficava verde com evidência falsa. É o risco mais grave. Passou a `test.fixme` até existir o login.
3. **Documentação que afirma mais do que existe.** O manual descrevia uma limpeza da base de dados que não existia ([#23](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23)) e o T4 como Feito com o fluxo em `fixme` ([#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43)).
4. **PRs em paralelo que se atropelam.** A segurança do [#51](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51) partiu os testes do [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54), a ordem das migrações teve de ser acertada ([#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38), [#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57)) e as chaves do Jira e as regras do Xray falharam em mais de um PR. A causa foi não haver regra para o trabalho em paralelo, e não a IA.
5. **O processo da IA repete-se.** A tabela *AI review* faltou ou foi pedida depois em [#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29), [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38), [#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46), [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) e [#61](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/61), apesar de estar no template.
6. **A IA cumpre a especificação que recebe.** O [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) seguiu critérios desatualizados e o cancelamento e as 19:15 só entraram no [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58) (secção 5). A lógica do [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) foi elogiada na mesma review, incluindo a ordem dos locks e os testes de concorrência. O que falhou foi o encaixe e a fronteira, e não a lógica do caminho feliz.

**4. Quality gate**

- Até ao [#55](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/55), o gate dos PRs era o da SonarCloud. Nos comentários do bot, a cobertura do código novo foi de 100 % nos PRs [#37](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/37), [#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46), [#51](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/51), [#52](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/52) e [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54), 98,8 % no [#39](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/39), 96,3 % no [#44](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/44), 95,9 % no [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38) e 89,2 % no [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26) (9 PRs, todos com IA declarada). O bot só mostra o último estado de cada PR, por isso falhas corrigidas antes do merge não aparecem. No [#55](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/55) o bot mostra "analysis failed" e o revisor assinala o quality gate da SonarCloud vermelho na análise do *branch*, com a do PR verde ([comentário](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/55#issuecomment-7747278146), [nota do revisor](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/55#pullrequestreview-6323448298)).
- A partir do [#56](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/56) (SCRUM-467) o gate dos PRs é o `jacoco:check` (80 % de linhas e de ramos em todo o backend), porque o trial da SonarCloud acabou e o plano Free só analisa a `main`. A SonarCloud passa a analisar só as releases.
- Cobertura de referência (todos os valores são de `./mvnw clean verify` local, segundo a descrição do PR; nenhum vem de um relatório da CI): 96,59 % das linhas e 95,56 % dos ramos, com 274 testes unitários e 87 de integração, na descrição do [#56](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/56); 97,7 % das linhas e 96,4 % dos ramos, com 398 unitários e 156 de integração, na do [#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57), com a `dev` já integrada.
- Limite assumido no [#56](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/56): o `jacoco:check` mede o backend todo e não o código novo; um PR pequeno sem testes ainda passa. Fica como melhoria (diff-cover).

**5. Geração a partir da especificação (AI4)**

- O [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) gerou a reserva, a expiração aos 10 minutos e a quota, com testes de concorrência, a partir de `reserve-scooter.feature`. O [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58) fechou a story com o ecrã. A SCRUM-27 (registar trotinetes), também gerada a partir de um `.feature`, foi o [#19](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/19), fechado sem merge.
- O que se aprendeu: o [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) seguiu os critérios antigos que estavam no repositório. Os critérios mudaram no Jira a 26/11 e faltaram o cancelamento e o limite das 19:15, só corrigidos no [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58), quatro dias depois ([descrição do PR](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58)). O agente fez o que o `.feature` dizia; o `.feature` estava desatualizado. Contamos isto como aprendizagem da AI4: o erro foi da especificação, e a geração a partir dela só é tão boa como ela.
- O [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) saiu com limitações assumidas (reservas públicas até à SCRUM-192, sem cancelamento) que o [#55](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/55) e o [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58) resolveram. A revisão por IA do [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) já via o problema de a reserva ficar presa (achado 6), mas rejeitou-o com base nos critérios desatualizados, e a revisão humana também não deu pela falta.

**6. Conclusão**

A IA está presente em quase todos os PRs (40 de 42). Nos 9 PRs em que o Sonar mediu a cobertura do código novo (só esses; nos outros o bot não a mostra), esta ficou entre 89,2 % e 100 %, e o backend está acima de 96 % no JaCoCo. A revisão humana pediu alterações em 13 dos 40 PRs com IA (32,5 %): 9 por defeitos de código ou de testes, sobretudo nas fronteiras do sistema, e 4 só por processo. A revisão por IA produz achados úteis (63 % aceites) mas só vale se for decidida e registada: 5 PRs com IA não a registaram em tabela. A AI4 já não é zero: duas integrações, com uma aprendizagem concreta. Estes números dizem o que foi declarado e revisto; não medem a qualidade do código nem o tempo poupado.

**7. O que faríamos de forma diferente**

1. Pedir à IA os testes de fronteira e de falha antes do código (valores no limite, rede em baixo, estados proibidos, entradas externas grandes) e confirmar que cada teste novo começou vermelho. Assim um teste como o do [#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35) não chega ao CI.
2. Fazer a revisão por IA numa sessão diferente da que escreveu o código, preencher a tabela *AI review* ao abrir o PR e registar nela só os achados dessa revisão (como falhou em [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38), [#43](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/43), [#46](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/46) e [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54)).
3. Antes de abrir o PR, perguntar se entra em conflito com outro PR aberto (segurança, número da migração, regras do Xray, chaves do Jira). Os conflitos entre PRs estão por trás dos pedidos de alterações de 5 dos 13 PRs ([#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26), [#35](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/35), [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38), [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54) e [#57](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/57)), e as fronteiras do ponto 1 por trás de 5 ([#23](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/23), [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26), [#29](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/29), [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38) e [#40](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/40)); o [#26](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/26) e o [#38](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/38) estão nos dois grupos. São as duas causas mais frequentes.
4. Mudar os critérios no Jira e no `.feature` no mesmo dia, antes de gerar código a partir deles ([#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54)).
5. Repetir a AI4 noutra story e mais cedo. Só há uma story gerada (SCRUM-30) e entrou a 13 e 17 de dezembro, o que deixou pouco tempo para repetir e comparar.
6. Dar seguimento aos 22 achados adiados: cada "Rejected for now" devia ter uma story ou uma nota com data. E medir o contributo da IA com algo mais fino do que a caixa do template (por exemplo, commits com `Co-Authored-By`).
