import { expect, type APIRequestContext, type Page } from '@playwright/test'

const PASSWORD = 's3cret-pass'

/**
 * Registers a new synthetic employee through the API and logs in through the UI, starting from `path`
 * (a page behind the login redirects to /login and comes back after it). Returns the account's email.
 */
export async function registerAndLogIn(page: Page, request: APIRequestContext, path: string): Promise<string> {
  const email = `e2e-${Date.now()}-${Math.floor(Math.random() * 1e6)}@altamar.example`
  const registered = await request.post('/api/auth/register', {
    data: { name: 'E2E Employee', email, password: PASSWORD, department: 'IT' },
  })
  expect(registered.status()).toBe(201)

  await page.goto(path)
  await expect(page).toHaveURL('/login')
  await page.getByLabel('Email da empresa').fill(email)
  await page.getByLabel('Palavra-passe').fill(PASSWORD)
  await page.getByRole('button', { name: 'Entrar' }).click()
  await expect(page).toHaveURL(path)
  return email
}
