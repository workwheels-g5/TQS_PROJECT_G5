import AxeBuilder from '@axe-core/playwright'
import { execFileSync } from 'node:child_process'
import { expect, test, type APIRequestContext, type Page } from '@playwright/test'
import { availableAt, IS_LOCAL_STACK } from './fleet'
import { story } from './story'

const PASSWORD = 's3cret-pass'
const WCAG_21_AA = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']

/** Writes to the database of the local Docker Compose stack, so these tests never run against the VM (IS_LOCAL_STACK). */
function sql(statement: string) {
  execFileSync('docker', ['compose', 'exec', '-T', 'db', 'psql', '-U', 'workwheels', '-v', 'ON_ERROR_STOP=1', '-c', statement], {
    stdio: 'pipe',
  })
}

/** A new synthetic account; no API creates the first operator (README, "First admin"), so the role is set in the database. */
async function account(request: APIRequestContext, role: 'EMPLOYEE' | 'OPERATOR', name = `E2E ${role}`): Promise<string> {
  const email = `e2e-${role.toLowerCase()}-${Date.now()}-${Math.floor(Math.random() * 1e6)}@altamar.example`
  accounts.push(email)
  const registered = await request.post('/api/auth/register', {
    data: { name, email, password: PASSWORD, department: 'IT' },
  })
  expect(registered.status()).toBe(201)
  if (role === 'OPERATOR') sql(`UPDATE employee SET role = 'OPERATOR' WHERE email = '${email}'`)
  return email
}

/** Opens a page behind the login: it redirects to /login and comes back after it. */
async function logIn(page: Page, email: string, path: string) {
  await page.goto(path)
  await expect(page).toHaveURL('/login')
  await page.getByLabel('Email da empresa').fill(email)
  await page.getByLabel('Palavra-passe').fill(PASSWORD)
  await page.getByRole('button', { name: 'Entrar' }).click()
  await expect(page).toHaveURL(path)
}

/**
 * Scooters and accounts this file created, removed after each test: a persistent local database keeps its hubs
 * below capacity and no test accounts pile up.
 */
const created: string[] = []
const accounts: string[] = []

test.afterEach(() => {
  for (const code of created.splice(0)) {
    sql(`DELETE FROM maintenance_ticket WHERE vehicle_id IN (SELECT id FROM vehicle WHERE code = '${code}')`)
    sql(`DELETE FROM vehicle WHERE code = '${code}'`)
  }
  for (const email of accounts.splice(0)) sql(`DELETE FROM employee WHERE email = '${email}'`)
})

/**
 * A scooter at Portaria in that state, with a code unique across tests and retries (SC-000 is only an API format);
 * all codes have the same length, so none is the start of another and a row found by code is that scooter's.
 */
function scooterAtGate(status: 'AVAILABLE' | 'MAINTENANCE'): string {
  const code = `SC-T${Date.now()}${String(Math.floor(Math.random() * 1000)).padStart(3, '0')}`
  created.push(code)
  sql(`INSERT INTO vehicle (code, hub_id, status, battery_level) SELECT '${code}', id, '${status}', 80 FROM hub WHERE code = 'GATE'`)
  return code
}

/**
 * A scooter at Portaria left in MAINTENANCE with a critical ticket that is already overdue, as telemetry leaves it
 * after a FAULT (SCRUM-35). Written directly so the ticket can be overdue: the E2E stack has no simulator.
 */
function overdueTicket(): string {
  const code = scooterAtGate('MAINTENANCE')
  sql(`INSERT INTO maintenance_ticket (vehicle_id, reason, priority, status, opened_at, due_at)
       SELECT id, 'BRAKE_SENSOR', 'CRITICAL', 'OPEN', now() - interval '5 hours', now() - interval '1 hour'
       FROM vehicle WHERE code = '${code}'`)
  return code
}

test.describe('maintenance tickets', () => {
  test.skip(!IS_LOCAL_STACK, 'the fixture needs the database of the local stack')

  test('an operator closes an overdue ticket and the scooter is available again', story('SCRUM-36', 'SCRUM-37'), async ({
    page,
    request,
  }) => {
    const code = overdueTicket()
    await logIn(page, await account(request, 'OPERATOR'), '/maintenance')

    const row = page.getByRole('row', { name: new RegExp(code) })
    await expect(row).toContainText('Em atraso')
    await row.getByRole('button', { name: `Fechar o ticket da trotinete ${code}` }).click()
    await page.getByLabel('Intervenção feita').fill('Sensor dos travões substituído')
    await page.getByRole('button', { name: 'Fechar ticket' }).click()

    await expect(page.getByText(`Ticket da trotinete ${code} fechado`)).toBeVisible()
    await expect(row).toHaveCount(0)
    expect(await availableAt(request, 'GATE')).toContain(code)
  })

  test('an employee is told that the tickets are for operators', story('SCRUM-36'), async ({ page, request }) => {
    await logIn(page, await account(request, 'EMPLOYEE'), '/maintenance')

    await expect(page.getByRole('alert')).toHaveText(
      'Só os operadores e os administradores podem ver os tickets de manutenção.',
    )
  })

  test('an operator opens a ticket by hand and assigns it to a technician, who sees it among his tickets', story(
    'SCRUM-36',
  ), async ({ page, request }) => {
    const code = scooterAtGate('AVAILABLE')
    const unassigned = overdueTicket()
    const technician = await account(request, 'OPERATOR', 'E2E Técnico')
    await logIn(page, await account(request, 'OPERATOR'), '/maintenance')

    // Exact: the technician choice of each row is labelled "… da trotinete SC-…" too.
    await page.getByLabel('Trotinete', { exact: true }).fill(code)
    await page.getByLabel('O que se passa').fill('Guiador solto')
    await page.getByRole('button', { name: 'Abrir ticket' }).click()
    const row = page.getByRole('row', { name: new RegExp(code) })
    await expect(row).toContainText('Normal (24 h)')
    expect(await availableAt(request, 'GATE')).not.toContain(code)

    await row.getByLabel(`Técnico do ticket da trotinete ${code}`).selectOption(technician)
    await row.getByRole('button', { name: `Atribuir o ticket da trotinete ${code}` }).click()
    await expect(page.getByText(`Ticket da trotinete ${code} atribuído a E2E Técnico.`)).toBeVisible()

    await page.getByRole('button', { name: 'Terminar sessão' }).click()
    await logIn(page, technician, '/maintenance')
    await expect(page.getByRole('row', { name: new RegExp(unassigned) })).toBeVisible()
    await page.getByRole('checkbox', { name: 'Só os meus tickets' }).check()
    await expect(page.getByRole('row', { name: new RegExp(code) })).toBeVisible()
    await expect(page.getByRole('row', { name: new RegExp(unassigned) })).toHaveCount(0)
    await expect(page.getByTestId('ticket-table').locator('tbody tr')).toHaveCount(1)
  })
})

// Same check as accessibility.spec.ts (SCRUM-59), on the operator's page with a ticket (and its technician choice and
// the form to open tickets), then with the closing form open.
for (const colorScheme of ['light', 'dark'] as const) {
  test.describe(`maintenance page accessibility (axe, WCAG 2.1 AA, ${colorScheme})`, story('SCRUM-36', 'SCRUM-37'), () => {
    test.skip(!IS_LOCAL_STACK, 'the fixture needs the database of the local stack')
    test.use({ colorScheme })

    test('list and closing form', async ({ page, request }) => {
      const code = overdueTicket()
      await logIn(page, await account(request, 'OPERATOR'), '/maintenance')
      await expect(page.getByLabel(`Técnico do ticket da trotinete ${code}`)).toBeVisible()

      const violations = async () =>
        (await new AxeBuilder({ page }).withTags(WCAG_21_AA).analyze()).violations.map((v) => ({
          id: v.id,
          impact: v.impact,
          nodes: v.nodes.map((n) => n.target.join(' ')),
        }))
      expect(await violations()).toEqual([])

      await page.getByRole('button', { name: `Fechar o ticket da trotinete ${code}` }).click()
      await expect(page.getByLabel('Intervenção feita')).toBeFocused()
      expect(await violations()).toEqual([])
    })
  })
}
