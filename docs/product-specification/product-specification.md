# WorkWheels — Especificação do Produto

Testes e Qualidade de Software 2026/27 · Grupo G5 · Versão de trabalho (iteração 2)

| Versão | Data | Alterações |
|---|---|---|
| 0.1 | 2026-11-10 | Proposta I1 (bicicletas elétricas e cargo bikes) |
| 0.2 | 2026-11-17 | Frota passa a ser **só trotinetes elétricas**; colaboradores deixam de pagar; novo modelo de **planos de pagamento para a empresa cliente**; SLOs iniciais |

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
- **Sem cobranças ao colaborador.** Cada viagem tem um custo calculado que é **imputado ao departamento** e contabilizado no plano da empresa.
- **Quotas por departamento:** número máximo de trotinetes em uso em simultâneo e orçamento mensal de minutos.

### 2.3 Modelo de pagamentos (empresa → WorkWheels)

A empresa cliente escolhe um plano mensal. O plano define a frota dedicada, os minutos incluídos e o preço do excedente.

| Plano | Trotinetes | Minutos incluídos / mês | Preço mensal | Excedente |
|---|---|---|---|---|
| Essencial | 15 | 3 000 | 450 € | 0,06 € / min |
| Profissional | 30 | 7 500 | 850 € | 0,05 € / min |
| Empresa | 50 | 15 000 | 1 300 € | 0,04 € / min |

Os valores são fictícios e configuráveis no backoffice.

**Como isto cumpre o requisito de pagamentos do MVP** (caução e cobrança de tempo extra, num *payment sandbox*):

| Requisito do enunciado | Concretização na WorkWheels |
|---|---|
| Caução (*deposit*) | Ao ativar o contrato, é retida uma **caução** igual a uma mensalidade no cartão da empresa (Stripe em modo de teste, `PaymentIntent` com captura manual). É libertada no fim do contrato ou capturada em caso de dano/perda de veículos. |
| Cobrança de tempo extra (*overtime*) | No fecho do ciclo mensal, os **minutos acima do plano** e as **viagens acima da duração máxima** (R1) são cobrados ao cartão da empresa no Stripe em modo de teste. |
| Utilizador vê os seus "*charges*" | O dashboard do colaborador mostra o custo de cada viagem e o departamento a que foi imputado (sem pagamento). |

**Fora do âmbito:** emissão de faturas fiscais, NIF/IVA e contabilidade (o enunciado exclui a faturação B2B). Só processamos as cobranças no sandbox.

> **A validar com o docente:** o enunciado pede caução e tempo extra no pagamento, e exclui a faturação B2B. A nossa leitura é que cobrar a empresa no sandbox, sem emitir faturas, é aceitável. Se não for, a alternativa é pedir uma caução aos **visitantes convidados** (ver as extensões na secção 5), mantendo os colaboradores sem pagar.

### 2.4 Regras de negócio

Os valores iniciais podem ser alterados pela gestora do cliente no backoffice.

| ID | Regra | Valor inicial |
|---|---|---|
| R1 | Duração máxima de uma viagem | 45 min |
| R2 | O serviço só funciona dentro do horário definido | 07:00–20:00 (reservas até às 19:15) |
| R3 | Trotinetes em uso em simultâneo por departamento | Definido por departamento |
| R4 | Orçamento mensal de minutos por departamento; ao ser atingido, só a gestora pode autorizar mais | Definido por departamento |
| R5 | Bateria mínima para reservar ou iniciar uma viagem (vem da telemetria) | 20 % |
| R6 | Uma reserva expira se a viagem não começar a tempo; o colaborador pode cancelá-la antes | 10 min |
| R7 | Não é possível terminar a viagem num hub cheio | Capacidade do hub |
| R8 | Um colaborador só pode ter uma reserva ou viagem ativa | 1 |
| R9 | Velocidade máxima dentro do complexo; excesso gera alerta para a gestora | 15 km/h |
| R10 | Bateria abaixo do limiar ou falha reportada → trotinete passa a manutenção e é aberto um ticket | < 10 % ou evento `FAULT` |
| R11 | Antes de iniciar, o colaborador confirma a checklist de segurança (capacete, travões, uma pessoa por trotinete) | Obrigatório |
| R12 | Prazo de resolução de um ticket de manutenção (SLA) | 24 h (crítico: 4 h) |
| R13 | Disponibilidade mínima da frota (SLA) | 90 % das trotinetes do plano operacionais |

As regras R9 e R11 inspiram-se no debate público sobre trotinetes partilhadas nas cidades portuguesas (limites de velocidade, um só ocupante, capacete); são tratadas como requisitos a implementar.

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

## 3. Atores e personas

| Ator | Interesses principais |
|---|---|
| Colaborador (utilizador final) | Encontrar trotinetes disponíveis, reservar, viajar, reportar problemas, ver o seu histórico |
| Operador WorkWheels (inclui o técnico) | Registar trotinetes e hubs, gerir o ciclo de vida, tratar a manutenção dentro do SLA, redistribuir trotinetes |
| Gestora do cliente | Definir regras e quotas, escolher o plano, acompanhar KPIs, consumo e SLA |
| Administrador da plataforma | Gerir contas e papéis, acompanhar a saúde da plataforma |
| Sistemas externos | Stripe (modo de teste), simulador de telemetria (MQTT) |

| Persona | Papel | Objetivo principal | Frustração atual |
|---|---|---|---|
| **Carlos**, 34, logística | Colaborador | Ir do Armazém A à Produção várias vezes por dia sem perder tempo | Faz 15 min a pé em cada sentido |
| **Inês**, 28, engenheira de qualidade | Colaboradora | Fazer as rondas de inspeção pelos edifícios numa manhã | Depende de boleias nos carros da empresa |
| **Rui**, 41, técnico WorkWheels | Operador | Saber que trotinetes precisam de manutenção e tratar primeiro as mais perto do prazo do SLA | Descobre avarias só quando um colaborador se queixa |
| **Marta**, 45, gestora de instalações | Cliente | Controlar o custo por departamento e verificar se a WorkWheels cumpre o SLA | Não tem dados para negociar o contrato |

## 4. Cenários principais

1. **Viagem imediata** — Carlos chega ao hub do Armazém A, vê três trotinetes com bateria acima de 20 %, confirma a checklist de segurança e inicia a viagem. Termina no hub da Produção. O dashboard mostra 7 min e o custo imputado à Logística.
2. **Reserva** — Inês reserva uma trotinete na Portaria às 08:50 para as rondas. Se não a levantar em 10 min, a reserva expira e a trotinete volta a ficar disponível.
3. **Avaria** — o simulador publica um evento `FAULT` para a trotinete SC-014. A plataforma passa-a a manutenção, abre um ticket com prazo de 4 h e Rui vê-o no topo da lista.
4. **Quota atingida** — a Logística tem 5 trotinetes em uso, o seu limite. Um sexto colaborador da Logística não consegue iniciar a viagem e vê a razão.
5. **Fecho do mês** — a Altamar consumiu 3 400 min no plano Essencial. A plataforma cobra 400 min × 0,06 € = 24 € no Stripe (modo de teste) e Marta vê o detalhe por departamento.

## 5. Backlog inicial

O backlog completo, com critérios de aceitação, está em [docs/jira/backlog.csv](../jira/backlog.csv) e é importado para o Jira (projeto `SCRUM`).

| Épico (Jira) | Stories principais | Iteração |
|---|---|---|
| SCRUM-8 Authentication & User Management | Registo, login, papéis | I3 |
| SCRUM-9 Scooter Fleet Management | Registar trotinetes, ciclo de vida | I2–I4 |
| SCRUM-10 Reservations & Trips | Ver disponibilidade, reservar, iniciar/terminar, histórico | I2–I3 |
| SCRUM-11 Facilities & Stations Management | Registar e editar hubs | I2 |
| SCRUM-12 Maintenance Management | Tickets com prazo de SLA, atribuição ao técnico | I3–I4 |
| SCRUM-13 Institutional Management | Regras, quotas, planos, caução e excedente (Stripe teste) | I3–I4 |
| SCRUM-14 Software Quality & Testing | QA Manual, Xray, Cucumber, k6, E2E, AGENTS.md | I2–I4 |
| SCRUM-16 Scooter Telemetry Integration | Simulador, adaptador MQTT, tickets automáticos | I2–I3 |
| SCRUM-17 DevOps & CI/CD | Walking skeleton, CI, quality gate, CD | I1–I3 |
| SCRUM-18 Reporting & Analytics | Dashboard do operador, KPIs | I3–I4 |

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
                               │   MqttTelemetryAdapter  StripeAdapter    │
                               └─────────┼───────────────────┼────────────┘
                                         │                   │
             ┌────────────┐   MQTT  ┌────┴─────┐       ┌─────┴─────────┐
             │ Simulador  │ ──────► │Mosquitto │       │ Stripe (teste)│
             │ (container)│         └──────────┘       └───────────────┘
             └────────────┘
                                   PostgreSQL 17 (Flyway)
```

- **Backend:** Spring Boot 4.1, Java 21, Spring Data JPA, Flyway, Actuator. Organizado por funcionalidade (`hub`, `vehicle`, `trip`, ...).
- **Portas e adaptadores:** a telemetria e os pagamentos entram por interfaces (`TelemetryPort`, `PaymentPort`). Trocar o simulador ou passar de um gateway simulado para o Stripe não mexe na lógica de negócio.
- **Frontend:** React + TypeScript (Vite), servido por nginx, que faz *proxy* de `/api` para o backend.
- **Simulador:** serviço separado que publica telemetria em `workwheels/vehicles/{code}/telemetry` ([contrato](../../simulator/README.md)).
- **Infraestrutura:** tudo descrito em [docker-compose.yml](../../docker-compose.yml), igual em desenvolvimento e no deployment.

## 7. Objetivos de nível de serviço (SLOs)

Verificados com k6 no fluxo crítico "ver disponibilidade → reservar → iniciar viagem".

| ID | SLO | Objetivo | Como se mede |
|---|---|---|---|
| SLO1 | Latência da API de leitura (`GET /api/hubs/{id}/vehicles`) | p95 < 300 ms com 50 utilizadores virtuais | k6 `http_req_duration{p(95)}` |
| SLO2 | Latência de reservar/iniciar viagem | p95 < 500 ms com 50 utilizadores virtuais | k6 |
| SLO3 | Taxa de erros da API | < 1 % | k6 `http_req_failed` |
| SLO4 | Atraso da telemetria (publicação → estado atualizado) | p95 < 5 s | métrica Micrometer |
| SLO5 | Disponibilidade da aplicação em produção | ≥ 99 % no horário de funcionamento | Actuator health |

## 8. Equipa e papéis

| Elemento | Papel |
|---|---|
| Marcelo Junior | Team Coordinator |
| Anderson Tembe | Product Owner |
| Felizardo Xavier | QA Engineer |
| Joao Tomas | DevOps Master |

Todos os elementos desenvolvem.
