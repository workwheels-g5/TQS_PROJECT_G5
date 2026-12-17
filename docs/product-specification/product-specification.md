# WorkWheels — Especificação do Produto

Testes e Qualidade de Software 2026/27 · Grupo G5 · Versão 1.0 (iteração 5)

| Versão | Data | Alterações |
|---|---|---|
| 0.1 | 2026-11-10 | Proposta I1 (bicicletas elétricas e cargo bikes) |
| 0.2 | 2026-11-17 | Frota passa a ser **só trotinetes elétricas**; colaboradores deixam de pagar; novo modelo de **planos de pagamento para a empresa cliente**; SLOs iniciais |
| 1.0 | 2026-12-17 | Estado de cada regra, cenário e épico na versão 1.0; cancelamento de reservas e limite das 19:15; papéis, segurança e observabilidade na arquitetura; limitações e trabalho futuro (secção 9) |

Este documento descreve a visão completa do produto. O que a versão 1.0 já faz está assinalado em cada secção:
**Feito**, **Parcial** ou **Futuro** (desenhado, mas fora da versão 1.0). O resumo está na [secção 9](#9-limitações-da-versão-10-e-trabalho-futuro).

---

## 1. Introdução

O tema do projeto é a mobilidade leve como serviço (*fleet-as-a-service*): um operador gere uma frota de veículos leves para um cliente institucional e para os utilizadores desse cliente.

A **WorkWheels** é o operador. Fornece um serviço de **trotinetes elétricas partilhadas** dentro do complexo industrial de uma empresa cliente, para as deslocações dos colaboradores entre edifícios e armazéns. A WorkWheels é dona da frota e trata da manutenção, das baterias e da redistribuição entre hubs, com níveis de serviço (SLA) definidos em contrato. A empresa cliente paga à WorkWheels através de um **plano mensal**; os colaboradores usam o serviço sem pagar.

## 2. Concretização

### 2.1 Cliente e contexto

O cliente é a **Altamar Industrial, S.A.** (empresa fictícia), com um complexo de produção e logística onde os edifícios ficam afastados entre si. Hoje as deslocações internas fazem-se a pé ou em carros da empresa, o que faz perder tempo e aumenta o tráfego dentro das instalações. A Altamar não quer comprar nem manter uma frota própria.

### 2.2 Modelo de utilização

- **Veículo:** um só tipo — trotinete elétrica.
- **Hubs fixos:** Portaria, Edifício Administrativo, Produção, Armazém A e Armazém B. Cada hub tem uma capacidade máxima.
- **Utilizadores:** colaboradores da Altamar, organizados por departamento.
- **Uso:** o colaborador reserva uma trotinete com antecedência ou inicia logo uma viagem; a viagem termina obrigatoriamente num hub com lugar livre.
- **Sem cobranças ao colaborador.** Cada viagem tem um custo calculado que é **imputado ao departamento** e contabilizado no plano da empresa (*Futuro*: a versão 1.0 regista o início e o fim de cada viagem, mas não calcula o custo).
- **Quotas por departamento:** número máximo de trotinetes em uso em simultâneo (*Feito*) e orçamento mensal de minutos (*Futuro*).

### 2.3 Modelo de pagamentos (empresa → WorkWheels)

> **Estado na versão 1.0: Futuro.** Os planos, a caução e a cobrança do excedente estão desenhados nesta secção, mas não estão implementados (SCRUM-39, SCRUM-40 e SCRUM-41).

A empresa cliente escolhe um plano mensal. O plano define a frota dedicada, os minutos incluídos e o preço do excedente.

| Plano | Trotinetes | Minutos incluídos / mês | Preço mensal | Excedente |
|---|---|---|---|---|
| Essencial | 15 | 3 000 | 450 € | 0,06 € / min |
| Profissional | 30 | 7 500 | 850 € | 0,05 € / min |
| Empresa | 50 | 15 000 | 1 300 € | 0,04 € / min |

Os valores são fictícios e configuráveis no backoffice.

**Como o desenho responde ao requisito de pagamentos do MVP** (caução e cobrança de tempo extra, num *payment sandbox*):

| Requisito do enunciado | Concretização na WorkWheels |
|---|---|
| Caução (*deposit*) | Ao ativar o contrato, é retida uma **caução** igual a uma mensalidade no cartão da empresa (Stripe em modo de teste, `PaymentIntent` com captura manual). É libertada no fim do contrato ou capturada em caso de dano/perda de veículos. |
| Cobrança de tempo extra (*overtime*) | No fecho do ciclo mensal, os **minutos acima do plano** e as **viagens acima da duração máxima** (R1) são cobrados ao cartão da empresa no Stripe em modo de teste. |
| Utilizador vê os seus "*charges*" | O dashboard do colaborador mostra o custo de cada viagem e o departamento a que foi imputado (sem pagamento). |

**Fora do âmbito:** emissão de faturas fiscais, NIF/IVA e contabilidade (o enunciado exclui a faturação B2B). Só processamos as cobranças no sandbox.

> **A validar com o docente:** o enunciado pede caução e tempo extra no pagamento, e exclui a faturação B2B. A nossa leitura é que cobrar a empresa no sandbox, sem emitir faturas, é aceitável. Se não for, a alternativa é pedir uma caução aos **visitantes convidados** (ver as extensões na secção 5), mantendo os colaboradores sem pagar.

### 2.4 Regras de negócio

Na visão do produto, a gestora do cliente altera os valores no backoffice (SCRUM-38, *Futuro*). Na versão 1.0 os valores são fixos; só a quota de cada departamento está na base de dados.

| ID | Regra | Valor inicial | Versão 1.0 |
|---|---|---|---|
| R1 | Duração máxima de uma viagem | 45 min | Futuro |
| R2 | O serviço só funciona dentro do horário definido | 07:00–20:00 (reservas até às 19:15) | Feito |
| R3 | Trotinetes em uso em simultâneo por departamento | Definido por departamento | Feito. Contam as viagens e as reservas ativas; a Logística começa com o limite de 5 e um departamento sem quota não tem limite |
| R4 | Orçamento mensal de minutos por departamento; ao ser atingido, só a gestora pode autorizar mais | Definido por departamento | Futuro |
| R5 | Bateria mínima para reservar ou iniciar uma viagem (vem da telemetria) | 20 % | Feito |
| R6 | Uma reserva expira se a viagem não começar a tempo; o colaborador pode cancelá-la antes | 10 min | Feito |
| R7 | Não é possível terminar a viagem num hub cheio | Capacidade do hub | Feito. São sugeridos os hubs com lugar mais próximos |
| R8 | Um colaborador só pode ter uma reserva ou viagem ativa | 1 | Feito |
| R9 | Velocidade máxima dentro do complexo; excesso gera alerta para a gestora | 15 km/h | Parcial: a velocidade chega pela telemetria e fica guardada, mas não gera alerta |
| R10 | Bateria abaixo do limiar ou falha reportada → trotinete passa a manutenção e é aberto um ticket | < 10 % ou evento `FAULT` | Feito. Se a trotinete estiver em viagem, só passa a manutenção quando a viagem termina |
| R11 | Antes de iniciar, o colaborador confirma a checklist de segurança (capacete, travões, uma pessoa por trotinete) | Obrigatório | Feito |
| R12 | Prazo de resolução de um ticket de manutenção (SLA) | 24 h (crítico: 4 h) | Feito. O ticket automático é crítico (4 h); o operador abre tickets à mão, normais (24 h) ou críticos (4 h), atribui-os a um técnico e fecha-os com a intervenção feita. A lista mostra primeiro os que têm menos tempo e assinala os atrasados |
| R13 | Disponibilidade mínima da frota (SLA) | 90 % das trotinetes do plano operacionais | Futuro |

As regras R9 e R11 inspiram-se no debate público sobre trotinetes partilhadas nas cidades portuguesas (limites de velocidade, um só ocupante, capacete); são tratadas como requisitos do produto.

### 2.5 Ciclo de vida da trotinete

```
            registar
               │
               ▼
  ┌──────► DISPONÍVEL ──reservar──► RESERVADA
  │            │  ▲                    │
  │   iniciar  │  │ expira ou cancela  │ iniciar
  │            ▼  │                    ▼
  │         EM USO ◄────────────────────┘
  │            │ terminar no hub
  │            ▼
  │        DISPONÍVEL
  │
  └── fechar ticket ── MANUTENÇÃO ◄── bateria baixa / falha / operador
                           │
                           └── abater ──► RETIRADA
```

**Versão 1.0:** estão feitos o registo, a reserva, a viagem, a passagem a manutenção (automática ou por um ticket que o operador abre, SCRUM-35 e SCRUM-36) e o fecho do ticket, que devolve a trotinete à frota (SCRUM-37). Uma trotinete em viagem só passa a manutenção quando a viagem termina, e o seu ticket só pode ser fechado depois. Abater a trotinete é *Futuro* (SCRUM-28).

## 3. Atores e personas

| Ator | Interesses principais |
|---|---|
| Colaborador (utilizador final) | Encontrar trotinetes disponíveis, reservar, viajar, reportar problemas, ver o seu histórico |
| Operador WorkWheels (inclui o técnico) | Registar trotinetes e hubs, gerir o ciclo de vida, tratar a manutenção dentro do SLA, redistribuir trotinetes |
| Gestora do cliente | Definir regras e quotas, escolher o plano, acompanhar KPIs, consumo e SLA |
| Administrador da plataforma | Gerir contas e papéis, acompanhar a saúde da plataforma |
| Sistemas externos | Stripe (modo de teste), simulador de telemetria (MQTT) |

Os quatro atores humanos correspondem aos papéis `EMPLOYEE`, `OPERATOR`, `CLIENT_MANAGER` e `ADMIN`. Uma conta nova é sempre `EMPLOYEE`; só um `ADMIN` muda o papel de outra conta. Na versão 1.0 a interface web serve o colaborador e, no ecrã Manutenção, o operador: abrir tickets, atribuí-los a um técnico e fechá-los. O registo de contas e o resto do trabalho do operador e do administrador (hubs, trotinetes, papéis) fazem-se pela API, e a gestora do cliente ainda não tem funcionalidades próprias.

| Persona | Papel | Objetivo principal | Frustração atual |
|---|---|---|---|
| **Carlos**, 34, logística | Colaborador | Ir do Armazém A à Produção várias vezes por dia sem perder tempo | Faz 15 min a pé em cada sentido |
| **Inês**, 28, engenheira de qualidade | Colaboradora | Fazer as rondas de inspeção pelos edifícios numa manhã | Depende de boleias nos carros da empresa |
| **Rui**, 41, técnico WorkWheels | Operador | Saber que trotinetes precisam de manutenção e tratar primeiro as mais perto do prazo do SLA | Descobre avarias só quando um colaborador se queixa |
| **Marta**, 45, gestora de instalações | Cliente | Controlar o custo por departamento e verificar se a WorkWheels cumpre o SLA | Não tem dados para negociar o contrato |

## 4. Cenários principais

Entre parênteses, o que a versão 1.0 já cobre.

1. **Viagem imediata** — Carlos chega ao hub do Armazém A, vê três trotinetes com bateria acima de 20 %, confirma a checklist de segurança e inicia a viagem. Termina no hub da Produção. O dashboard mostra 7 min e o custo imputado à Logística. *(Feito, com a duração no fim da viagem; o custo é Futuro.)*
2. **Reserva** — Inês reserva uma trotinete na Portaria às 08:50 para as rondas. Se não a levantar em 10 min, a reserva expira e a trotinete volta a ficar disponível. Também a pode cancelar antes. *(Feito.)*
3. **Avaria** — o simulador publica um evento `FAULT` para a trotinete SC-014. A plataforma passa-a a manutenção, abre um ticket com prazo de 4 h e Rui vê-o no topo da lista. *(Feito: o ticket abre com o prazo de 4 h e fica no topo da lista do ecrã Manutenção; Rui fecha-o com a intervenção feita e a trotinete volta à frota, SCRUM-36 e SCRUM-37.)*
4. **Quota atingida** — a Logística tem 5 trotinetes em uso, o seu limite. Um sexto colaborador da Logística não consegue iniciar a viagem e vê a razão. *(Feito, também para as reservas.)*
5. **Fecho do mês** — a Altamar consumiu 3 400 min no plano Essencial. A plataforma cobra 400 min × 0,06 € = 24 € no Stripe (modo de teste) e Marta vê o detalhe por departamento. *(Futuro.)*

## 5. Backlog

O backlog inicial, com critérios de aceitação, está em [docs/jira/backlog.csv](../jira/backlog.csv) e foi importado para o Jira (projeto `SCRUM`), onde está a versão atual.

| Épico (Jira) | Stories principais | Iteração planeada | Versão 1.0 |
|---|---|---|---|
| SCRUM-8 Authentication & User Management | Registo, login, papéis | I3 | Feito |
| SCRUM-9 Scooter Fleet Management | Registar trotinetes, ciclo de vida | I2–I4 | Parcial: registo feito; ciclo de vida manual é Futuro |
| SCRUM-10 Reservations & Trips | Ver disponibilidade, reservar, iniciar/terminar, histórico | I2–I3 | Parcial: falta o histórico e os custos |
| SCRUM-11 Facilities & Stations Management | Registar e editar hubs | I2 | Feito |
| SCRUM-12 Maintenance Management | Tickets com prazo de SLA, atribuição ao técnico | I3–I4 | Feito: abertura automática (SCRUM-35) e à mão, atribuição ao técnico, lista por prazo (SCRUM-36) e fecho (SCRUM-37); o colaborador reportar um problema é Futuro (SCRUM-50) |
| SCRUM-13 Institutional Management | Regras, quotas, planos, caução e excedente (Stripe teste) | I3–I4 | Parcial: a quota de trotinetes é aplicada; gerir regras, planos e pagamentos é Futuro |
| SCRUM-14 Software Quality & Testing | QA Manual, Xray, Cucumber, k6, E2E, AGENTS.md | I2–I4 | Parcial: falta o teste de carga k6 (SCRUM-48) |
| SCRUM-16 Scooter Telemetry Integration | Simulador, adaptador MQTT, tickets automáticos | I2–I3 | Feito |
| SCRUM-17 DevOps & CI/CD | Walking skeleton, CI, quality gate, CD | I1–I3 | Feito |
| SCRUM-18 Reporting & Analytics | Dashboard do operador, KPIs | I3–I4 | Futuro |

**Extensões possíveis (se houver tempo):** notificações (confirmação, fim de viagem, alerta de SLA); visitantes convidados por um colaborador; mapa do complexo com zonas de velocidade (geofencing); sugestão de redistribuição entre hubs; feed GBFS v3.0.

## 6. Arquitetura

```
 ┌──────────────┐  HTTPS/JSON  ┌──────────────────────────────────────────┐
 │ Frontend     │ ───────────► │ Backend (Spring Boot 4, Java 21)         │
 │ React + Vite │              │                                          │
 └──────────────┘              │  REST API ─► Serviços de domínio         │
                               │                 │          │             │
                               │      TelemetryPort     PaymentPort       │
                               │         │                   │            │
                               │   MqttTelemetryAdapter  StripeAdapter *  │
                               └─────────┼───────────────────┼────────────┘
                                         │                   │
             ┌────────────┐   MQTT  ┌────┴─────┐       ┌─────┴─────────┐
             │ Simulador  │ ──────► │Mosquitto │       │Stripe (teste)*│
             │ (container)│         └──────────┘       └───────────────┘
             └────────────┘
                                   PostgreSQL 17 (Flyway)

 Prometheus ──► /actuator/prometheus (backend)      Grafana ──► Prometheus
```

\* Futuro: o `PaymentPort` e o adaptador do Stripe ainda não existem no código da versão 1.0.

- **Backend:** Spring Boot 4.1, Java 21, Spring Data JPA, Flyway, Actuator. Organizado por funcionalidade (`hub`, `vehicle`, `trip`, ...).
- **Portas e adaptadores:** a telemetria entra por uma interface (`TelemetryPort`), por isso trocar o simulador não mexe na lógica de negócio. Os pagamentos seguirão o mesmo desenho (`PaymentPort`).
- **Segurança:** palavras-passe com BCrypt e sessão com JWT. Cada pedido é autorizado pelo papel da conta, e as viagens e reservas pertencem sempre ao colaborador do token.
- **API:** documentada com OpenAPI, com a Swagger UI em `/api/docs/ui`. Os erros seguem o formato *problem detail* (RFC 9457).
- **Frontend:** React + TypeScript (Vite), servido por nginx, que faz *proxy* de `/api` para o backend.
- **Simulador:** serviço separado que publica telemetria em `workwheels/vehicles/{code}/telemetry` ([contrato](../../simulator/README.md)).
- **Infraestrutura:** tudo descrito em [docker-compose.yml](../../docker-compose.yml), a base comum do desenvolvimento e do deployment; as diferenças da VM (portas e segredos) estão em [docker-compose.prod.yml](../../docker-compose.prod.yml).
- **Observabilidade:** o Prometheus recolhe as métricas do backend e tem um alerta por SLO; o Grafana mostra um painel com os cinco.

## 7. Objetivos de nível de serviço (SLOs)

São verificados de duas formas:

- **Em funcionamento:** cada SLO tem um alerta no Prometheus ([alerts.yml](../../infra/prometheus/alerts.yml)) e um gráfico no Grafana.
- **Em carga:** com k6, no fluxo crítico "ver disponibilidade → reservar → iniciar viagem" (SCRUM-48). Os objetivos SLO1 a SLO3 foram cumpridos no [teste local com 50 utilizadores](../../performance/README.md). Falta validar na VM.

| ID | SLO | Objetivo | Como se mede |
|---|---|---|---|
| SLO1 | Latência da API de leitura (`GET /api/hubs/{id}/vehicles`) | p95 < 300 ms com 50 utilizadores virtuais | k6 `http_req_duration{p(95)}` |
| SLO2 | Latência de reservar/iniciar viagem | p95 < 500 ms com 50 utilizadores virtuais | k6 |
| SLO3 | Taxa de erros da API | < 1 % | k6 `http_req_failed` |
| SLO4 | Atraso da telemetria (publicação → estado atualizado) | p95 < 5 s | métrica `workwheels_telemetry_lag_seconds` |
| SLO5 | Disponibilidade da aplicação em produção | ≥ 99 % no horário de funcionamento | Actuator health |

## 8. Equipa e papéis

| Elemento | Papel |
|---|---|
| Marcelo Junior | Team Coordinator |
| Anderson Tembe | Product Owner |
| Felizardo Xavier | QA Engineer |
| Joao Tomas | DevOps Master |

Todos os elementos desenvolvem.

## 9. Limitações da versão 1.0 e trabalho futuro

A versão 1.0 cobre o percurso do colaborador na interface web: entrar, ver trotinetes por hub, reservar, cancelar, viajar e terminar num hub com lugar. Cobre também a telemetria e os tickets de manutenção, no ecrã Manutenção: abertos automaticamente ou pelo operador, atribuídos a um técnico e fechados com a intervenção feita. O registo de contas, hubs e trotinetes faz-se pela API.

| Área | O que falta | Jira |
|---|---|---|
| Interface web | Ecrã de registo do colaborador e ecrãs do operador (além da manutenção), do administrador e da gestora | por criar |
| Pagamentos | Planos, caução e cobrança do excedente no Stripe em modo de teste | SCRUM-39, SCRUM-40, SCRUM-41 |
| Manutenção | Abater uma trotinete (ciclo de vida); o colaborador reportar um problema | SCRUM-28, SCRUM-50 |
| Regras e quotas | Editar regras e quotas no backoffice; orçamento mensal de minutos (R4); duração máxima (R1) | SCRUM-38, SCRUM-41 |
| Dashboards | Histórico e custos do colaborador, estado da frota, KPIs e disponibilidade (R13) | SCRUM-32, SCRUM-42, SCRUM-43 |
| Alertas | Excesso de velocidade (R9) | por criar |
| Desempenho | Teste de carga k6 contra os SLOs | SCRUM-48 |
