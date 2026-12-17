import { expect, test } from '@playwright/test'
import { registerAndLogIn } from './session'
import { story } from './story'

// SCRUM-192: the trip page belongs to the logged-in employee.
test.describe('trip page and the session', () => {
  test('without a session the trip page sends the visitor to the login and back', story('SCRUM-192'), async ({ page, request }) => {
    await page.goto('/trip')

    await expect(page).toHaveURL('/login')
    await expect(page.getByRole('heading', { name: 'Entrar' })).toBeVisible()

    await registerAndLogIn(page, request, '/trip')
    await expect(page.getByRole('heading', { name: 'Viagem', level: 1 })).toBeVisible()
  })

  test('the start form has no email field: the trip is the one of the logged-in employee', story('SCRUM-192'), async ({ page, request }) => {
    await registerAndLogIn(page, request, '/trip')

    await expect(page.getByRole('heading', { name: 'Iniciar uma viagem' })).toBeVisible()
    await expect(page.getByLabel('Hub onde está')).toBeVisible()
    await expect(page.getByLabel('Email da empresa')).toHaveCount(0)
  })

  test('the trip API refuses a request without a token', story('SCRUM-192'), async ({ request }) => {
    const response = await request.get('/api/trips/active')

    expect(response.status()).toBe(401)
  })
})
