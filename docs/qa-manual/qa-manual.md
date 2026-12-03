# WorkWheels — Manual de Qualidade (QA Manual)

Testes e Qualidade de Software 2026/27 · Grupo G5 · Versão 1.0 (iteração 2)

## 1. Equipa e papéis

| Papel | Elemento | Responsabilidades na qualidade |
|---|---|---|
| Team Coordinator | Marcelo Junior | Distribuição de tarefas, cumprimento do plano |
| Product Owner | Anderson Tsembe | Critérios de aceitação, aceitação das stories |
| QA Engineer | Felizardo Xavier | Ferramentas de qualidade, cumprimento das práticas e das regras de IA |
| DevOps Master | Joao Tomas | Repositório, pipelines, containers, deployment |

## 2. Gestão do projeto

- Scrum em Jira (projeto `SCRUM`), sprints de uma semana alinhados com as iterações. Configuração em [docs/jira/README.md](../jira/README.md).
- Cada story tem story points, critérios de aceitação e responsável.
- A chave da story (`SCRUM-n`) aparece no nome do branch, nas mensagens de commit e no título do PR.

## 3. Definition of Done

Uma story está *Done* quando:

1. Os critérios de aceitação estão cumpridos e o PO aceitou a story.
2. O código está no `dev` através de um PR aprovado por outro elemento (e chega ao `main` no PR de release da iteração).
3. O CI está verde e o quality gate do SonarQube passou.
4. Tem os testes indicados na tabela seguinte, ligados à story no Xray.
5. A API nova está documentada (OpenAPI) e a documentação afetada está atualizada.

| Tipo de alteração | Testes obrigatórios |
|---|---|
| Regra de negócio (serviço de domínio) | Unitários (JUnit 5 + Mockito); TDD quando a regra é crítica |
| Endpoint REST | Teste de controlador (`@WebMvcTest`) + teste de integração (`*IT`) |
| Persistência | Teste de integração com PostgreSQL em Testcontainers |
| Adaptador (MQTT, Stripe) | Teste de integração com Mosquitto em Testcontainers / gateway simulado |
| Story core com Gherkin | Cenários automatizados com Cucumber |
| Fluxo de UI core | E2E com Playwright (workflow próprio, não em todos os builds) |

## 4. Estratégia de testes

| Nível | Ferramenta | Onde corre | Comando |
|---|---|---|---|
| Unitários | JUnit 5, Mockito, AssertJ | Cada push (surefire) | `./mvnw test` |
| Integração | Spring Boot Test, Testcontainers | Cada push (failsafe) | `./mvnw verify` |
| Aceitação (BDD) | Cucumber | Cada push | `./mvnw verify` |
| E2E | Playwright | Nightly / manual | *a definir (I4)* |
| Carga | k6 com thresholds dos SLOs | Manual / antes de cada release | *a definir (I4)* |

Convenção: classes `*Test` são unitárias; classes `*IT` são de integração e só correm na fase `verify`.

### 4.1 Cenários de aceitação

- Cada story core tem um ficheiro `backend/src/test/resources/features/<story>.feature` com a tag da story (`@SCRUM-n`). O texto dos cenários é o dos critérios de aceitação do Jira e não se altera para o teste passar.
- Os passos ficam em classes `*Steps` no pacote `acceptance` e usam a API REST (MockMvc), não os repositórios, para testar o comportamento visível.
- Cenários de stories ainda não implementadas levam a tag `@wip` e não correm.

### 4.2 Dados de teste

- Só dados sintéticos: e-mails `@altamar.example`, nomes e matrículas fictícios. Nunca dados pessoais reais.
- Os testes de integração começam de uma base de dados conhecida (migrações Flyway + limpeza antes de cada cenário) e não dependem da ordem em que correm.
- Serviços externos (Stripe, broker MQTT) são substituídos por Testcontainers ou por um gateway simulado; nenhum teste chama serviços reais.

### 4.3 Rastreabilidade (Xray)

- Em cada build do `dev` e do `main` o CI importa os resultados JUnit e Cucumber para o Xray (job `xray-import`), criando uma *Test Execution* por build.
- Os cenários Cucumber ficam ligados à story pela tag `@SCRUM-n`; os testes JUnit relevantes ligam-se à story no Xray com a relação *tests*.
- A cobertura de requisitos de cada sprint consulta-se no relatório *Traceability* do Xray.

### 4.4 Defeitos

- Um defeito encontrado depois do merge regista-se no Jira como *Bug*, ligado à story afetada, com passos para reproduzir.
- A correção traz primeiro um teste que falha e reproduz o defeito (teste de regressão) e só depois o código que o corrige.
- Um teste instável (*flaky*) é tratado como defeito: não se desativa sem um *Bug* aberto no Jira.

## 5. Qualidade de código

- **SonarQube (SonarCloud)** com cobertura JaCoCo; quality gate no código novo: cobertura ≥ 80 %, sem bugs nem vulnerabilidades novas, todos os *security hotspots* revistos. O PR não pode ser integrado se o gate falhar.
- **OSV-Scanner** no CI: em cada build verifica as dependências do backend (Maven) e do frontend (npm) contra a base de dados OSV; o build falha se houver uma vulnerabilidade conhecida. Não abre pull requests automáticos (a equipa optou por não usar o Dependabot).
- **Revisão de código:** todos os PRs são aprovados por outro elemento. Guia em [CONTRIBUTING.md](../../CONTRIBUTING.md).

## 6. DevOps

- Um branch por story (`feature/SCRUM-n-descricao`) com PR para `dev`; no fim de cada iteração, PR de release `dev` → `main`. `main` e `dev` protegidos: merge só por PR, 1 aprovação, CI verde.
- CI no GitHub Actions ([ci.yml](../../.github/workflows/ci.yml)) em cada push e PR: build, testes unitários e de integração, quality gate.
- Infraestrutura como código: [docker-compose.yml](../../docker-compose.yml).
- CD para a VM de deployment a partir da iteração 3.

## 7. Política de IA da equipa (AI1)

1. Podemos usar assistentes e agentes de IA em código, testes, documentação e revisões.
2. **Quem abre o PR é responsável** por cada linha, escrita por si ou por IA, e tem de a saber explicar.
3. Os agentes nunca fazem merge: um humano aprova sempre o PR.
4. Não se dão à IA segredos, credenciais nem dados pessoais. Só dados de teste sintéticos.
5. O uso de IA é indicado no template do PR (nenhum / assistido / geração a partir da especificação).
6. Cada PR recebe uma revisão por IA; o autor regista no PR que achados aceitou e quais rejeitou, e porquê (ver 7.1).
7. Pelo menos duas stories são geradas por um agente a partir dos cenários Gherkin (AI4); o CI e a revisão humana decidem.
8. As instruções para agentes estão versionadas em [AGENTS.md](../../AGENTS.md) e seguem este manual.

### 7.1 Registo da revisão por IA

O autor corre a revisão por IA sobre o diff do PR e publica um comentário com esta forma:

```markdown
### Revisão por IA (<ferramenta>)
| # | Achado | Decisão | Motivo |
|---|---|---|---|
| 1 | <resumo do achado> | ✅ Aceite / ❌ Rejeitado | <porquê; commit da correção se aceite> |
```

O revisor humano confirma que todos os achados têm decisão antes de aprovar (*checklist* do template de PR).

### 7.2 Declaração de uso de IA

Registo atualizado a cada iteração a partir da secção *AI use* dos PRs. A versão final, com a análise crítica (AI5), fecha na iteração 5.

| Ferramenta | Usada para | Exemplos (PR) |
|---|---|---|
| Claude Code (Anthropic) | Walking skeleton, pipeline de CI, documentação, configuração de Cucumber e Xray, fluxo de branches | #1, #16, #21, #22, #23, #24 |
| Claude (Anthropic) | Configuração do SonarCloud | #20 |
| Agente de geração a partir da especificação (AI4) | Story "Registar trotinetes num hub", gerada a partir do Gherkin `register-scooter.feature` | #19 |

## 8. Tabela de conformidade

Estado: ✅ feito · 🟡 em curso · ⬜ por fazer. Cada linha liga à evidência.

| ID | Prática | Nível | Estado | Evidência |
|---|---|---|---|---|
| PM1 | Scrum em Jira (backlog, sprint, board) | E | 🟡 | *link do board Jira* |
| PM2 | Stories com SP e critérios de aceitação | E | 🟡 | [backlog.csv](../jira/backlog.csv) |
| PM3 | Jira ligado ao Git | E | ⬜ | |
| PM4 | Burndown e velocity | E | ⬜ | |
| PM5 | Cobertura de requisitos no Xray | E | ⬜ | |
| T1 | Gherkin + Cucumber nas stories core | E | ⬜ | |
| T2 | Testes unitários da lógica de negócio | E | 🟡 | [HubServiceTest](../../backend/src/test/java/pt/ua/tqs/workwheels/hub/HubServiceTest.java) |
| T3 | Testes de integração separados | E | 🟡 | [HubApiIT](../../backend/src/test/java/pt/ua/tqs/workwheels/hub/HubApiIT.java), failsafe no [pom.xml](../../backend/pom.xml) |
| T4 | E2E da UI | E | ⬜ | |
| T5 | SLOs + teste de carga k6 | E | 🟡 | SLOs na [Especificação §7](../product-specification/product-specification.md) |
| Q1 | Análise estática com cobertura | E | ✅ | [Dashboard SonarCloud](https://sonarcloud.io/dashboard?id=workwheels-g5_TQS_PROJECT_G5), cobertura JaCoCo configurada no [pom.xml](../../backend/pom.xml) |
| Q2 | Quality gate que bloqueia o merge | E | ✅ | `sonar.qualitygate.wait=true` no job Backend do [ci.yml](../../.github/workflows/ci.yml); check obrigatório na proteção de `main` e `dev` |
| Q3 | Análise de vulnerabilidades das dependências | E | 🟡 | Job `dependency-scan` no [ci.yml](../../.github/workflows/ci.yml) |
| Q4 | Revisão por pares de cada PR | E | 🟡 | [template de PR](../../.github/pull_request_template.md) |
| Q5 | Guia de contribuição | E | ✅ | [CONTRIBUTING.md](../../CONTRIBUTING.md) |
| D1 | Branch por story, main protegido | E | ✅ | [CONTRIBUTING.md](../../CONTRIBUTING.md#branches), regras de proteção de `main` e `dev` no GitHub |
| D2 | CI em cada push/PR com badge | E | 🟡 | [ci.yml](../../.github/workflows/ci.yml) |
| D3 | Infraestrutura como código | E | ✅ | [docker-compose.yml](../../docker-compose.yml) |
| D4 | Continuous delivery | E | ⬜ | |
| AI1 | Política e declaração de IA | E | 🟡 | §7 deste manual |
| AI2 | Instruções para agentes versionadas | E | ✅ | [AGENTS.md](../../AGENTS.md) |
| AI3 | Revisão de PR assistida por IA | E | ⬜ | |
| AI4 | Geração a partir da especificação (≥ 2 stories) | E | ⬜ | |
| AI5 | Análise crítica do contributo da IA | E | ⬜ | |
