import { execFileSync } from 'node:child_process'
import { expect, type APIRequestContext } from '@playwright/test'

const PASSWORD = 's3cret-pass'

/** The fixture writes to the database and the broker of the local stack, so it must never run against the VM. */
export const IS_LOCAL_STACK = !process.env.BASE_URL

/** R2: reservations are only accepted from 07:00 to 19:15 (Lisbon); the backend uses the real clock here. */
export function canReserveNow(now = new Date()): boolean {
  const time = new Intl.DateTimeFormat('en-GB', {
    hour: '2-digit',
    minute: '2-digit',
    timeZone: 'Europe/Lisbon',
  }).format(now)
  return time >= '07:00' && time < '19:15'
}

/** Runs a command in a container of the local Docker Compose stack. */
function inContainer(service: string, ...command: string[]) {
  execFileSync('docker', ['compose', 'exec', '-T', service, ...command], { stdio: 'pipe' })
}

async function hubId(request: APIRequestContext, hubCode: string): Promise<number> {
  const hubs = (await (await request.get('/api/hubs')).json()) as { id: number; code: string }[]
  const hub = hubs.find((h) => h.code === hubCode)
  if (!hub) throw new Error(`no hub ${hubCode}`)
  return hub.id
}

/** Codes of the scooters an employee can take at the hub now. */
export async function availableAt(request: APIRequestContext, hubCode: string): Promise<string[]> {
  const response = await request.get(`/api/hubs/${await hubId(request, hubCode)}/vehicles`)
  return ((await response.json()) as { code: string }[]).map((v) => v.code)
}

/**
 * Registers a new scooter at the hub and charges it through telemetry, as the real fleet does.
 * No API creates the first operator (README, "First admin"), so the account is promoted in the database.
 */
export async function addChargedScooter(request: APIRequestContext, hubCode: string): Promise<string> {
  const email = `e2e-operator-${Date.now()}@altamar.example`
  const account = { name: 'E2E Operator', email, password: PASSWORD, department: 'IT' }
  expect((await request.post('/api/auth/register', { data: account })).status()).toBe(201)
  inContainer('db', 'psql', '-U', 'workwheels', '-c', `UPDATE employee SET role='OPERATOR' WHERE email='${email}'`)
  const login = await request.post('/api/auth/login', { data: { email, password: PASSWORD } })
  const { token } = (await login.json()) as { token: string }

  const code = `SC-${100 + (Date.now() % 900)}`
  const registered = await request.post('/api/vehicles', {
    headers: { Authorization: `Bearer ${token}` },
    data: { code, hubId: await hubId(request, hubCode) },
  })
  expect(registered.status()).toBe(201)

  const reading = {
    vehicleCode: code,
    timestamp: new Date().toISOString(),
    batteryLevel: 80,
    hubCode,
    position: { lat: 40.6301, lon: -8.6577 },
    locked: true,
    speedKmh: 0,
  }
  inContainer('broker', 'mosquitto_pub', '-t', `workwheels/vehicles/${code}/telemetry`, '-m', JSON.stringify(reading))
  await expect.poll(() => availableAt(request, hubCode), { message: `${code} charged` }).toContain(code)
  return code
}
