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
| AI5 | Análise crítica do contributo da IA | E | Por fazer | SCRUM-56 (iteração 5) |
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
- **Correções:** no [#54](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/54), o agente seguiu a cópia dos critérios que está no repositório, quando os critérios no Jira já tinham mudado (26/11). Faltavam o cancelamento e o limite das 19:15, e a própria revisão por IA afirmou que o cancelamento não fazia parte da story. Os testes passaram e a revisão humana não detetou a falta. Foi apanhada ao comparar a story com o Jira, e corrigida no [#58](https://github.com/workwheels-g5/TQS_PROJECT_G5/pull/58) com dois cenários novos. Lição: antes de gerar, confirmar os critérios no Jira.

### 6.5 Agentes no pipeline de CI

Não adotado (AI7). Nenhum agente corre no pipeline, e nenhum tem permissão para aprovar ou fazer merge.

### 6.6 Análise crítica do contributo da IA

A escrever na iteração 5 (SCRUM-56), com dados: percentagem de alterações integradas feitas sobretudo por IA (a partir da secção *AI use* dos PRs), achados da revisão por IA aceites e rejeitados, defeitos ou retrabalho causados por código gerado, e falhas do quality gate em alterações geradas. Termina com o que a equipa faria de forma diferente.
