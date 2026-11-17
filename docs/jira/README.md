# Configuração do Jira — WorkWheels (G5)

Guia para pôr o Jira a cumprir as práticas PM1–PM5 do enunciado.

## 1. Projeto

O projeto já existe: **Projeto TQS G5**, chave **`SCRUM`**, com 10 épicos (SCRUM-8 a SCRUM-18).

## 2. Importar o backlog

O ficheiro [backlog.csv](backlog.csv) tem 31 stories e tasks, cada uma já ligada ao seu épico pela coluna `Parent`:

| Épico | Chave |
|---|---|
| Epic 1 — Authentication & User Management | SCRUM-8 |
| Epic 2 — Scooter Fleet Management | SCRUM-9 |
| Epic 3 — Reservations & Trips | SCRUM-10 |
| Epic 4 — Facilities & Stations Management | SCRUM-11 |
| Epic 5 — Maintenance Management | SCRUM-12 |
| Epic 6 — Institutional Management (inclui planos e pagamentos) | SCRUM-13 |
| Epic 7 — Software Quality & Testing | SCRUM-14 |
| Epic 8 — Scooter Telemetry Integration | SCRUM-16 |
| Epic 9 — DevOps & CI/CD | SCRUM-17 |
| Epic 10 — Reporting & Analytics | SCRUM-18 |

1. Engrenagem ⚙️ (canto inferior esquerdo) → **System** → **External system import** → **CSV**. (Em alternativa: no topo, **Filters → Search work items → ⋯ → Import work items from CSV**.)
2. Escolher `backlog.csv`, codificação **UTF-8**, separador **vírgula**, projeto **Projeto TQS G5**.
3. Mapeamento de colunas:

   | Coluna CSV | Campo Jira |
   |---|---|
   | Issue Type | Issue Type (Work type) |
   | Summary | Summary |
   | Description | Description |
   | Priority | Priority |
   | Story Points | Story point estimate |
   | Labels | Labels |
   | Parent | Parent |

4. No fim, abrir um épico (ex.: SCRUM-10) e confirmar que tem as stories como filhas.

As *labels* `iter1`…`iter4` indicam a iteração prevista para cada item. Depois da importação, filtrar por label e arrastar os itens para o sprint certo.

## 3. Sprints = iterações

| Sprint | Datas (P1/P2) | Objetivo do sprint |
|---|---|---|
| SCRUM Sprint 1 (I1) | 10–16 nov | Walking skeleton, CI, conceito e arquitetura |
| SCRUM Sprint 2 (I2) | 17–23 nov | Primeiras stories core (uma gerada por IA a partir de Gherkin), simulador + MQTT, quality gate a bloquear, Xray, SLOs, QA Manual v1 |
| SCRUM Sprint 3 (I3) | 24–30 nov | CD, API completa, persistência, testes de integração |
| SCRUM Sprint 4 (I4) | 1–7 dez | MVP com dados representativos, k6, E2E, práticas valorizadas |
| SCRUM Sprint 5 (I5) | 8–14 dez | Estabilizar, relatórios, análise de IA, tag `final_v1` |

Para P3/P4, somar 3 dias a cada data. Fechar cada sprint antes do checkpoint e abrir o seguinte, para que os gráficos de **burndown** e **velocity** (PM4) fiquem com dados.

## 4. Regras de trabalho no Jira

- **Story** = uma funcionalidade com valor para um ator ("Como ... quero ... para ..."), com **story points** (Fibonacci: 1, 2, 3, 5, 8) e **critérios de aceitação**. Nas stories core os critérios são escritos em Gherkin (T1).
- **Task** = trabalho técnico sem valor direto para o utilizador (configurar ferramentas, relatórios).
- **Sub-task** = divisão interna de uma story, se for útil.
- Cada story tem **um responsável** (*assignee*). O Team Coordinator garante uma distribuição equilibrada.
- Colunas do board: `To Do → In Progress → In Review → Done`. Uma story só passa a *Done* quando o PO a aceita e cumpre a *definition of done* do QA Manual.

## 5. Ligação ao GitHub (PM3)

1. Instalar a app **GitHub for Jira** (Atlassian Marketplace, gratuita) e ligar a organização/conta do repositório `TQS_PROJECT_G5`.
2. A partir daí, tudo o que tiver a chave `SCRUM-n` aparece no painel *Development* da story:
   - branch: `feature/SCRUM-12-reservar-trotinete`
   - commit: `SCRUM-12 add reservation expiry`
   - PR: `SCRUM-12 Reservar uma trotinete`
3. Preferir este painel a regras de automação: o plano Free limita as execuções de automação por mês.

## 6. Xray (PM5)

1. Instalar **Xray Test Management** no Jira e ativá-lo no projeto `SCRUM`.
2. Para cada story core, criar testes (tipo *Cucumber* para os cenários Gherkin, *Generic* para JUnit) e ligá-los à story ("tests").
3. Criar uma API key do Xray (Client ID/Secret) e guardá-la como *secrets* do GitHub `XRAY_CLIENT_ID` e `XRAY_CLIENT_SECRET`. O passo de importação dos resultados JUnit/Cucumber no CI é a task S26 do backlog.
