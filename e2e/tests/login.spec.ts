import { expect, test } from '@playwright/test'

const sessionToken = () => sessionStorage.getItem('workwheels.token')

test.describe('login', () => {
  test('the header leads to the login page', async ({ page }) => {
    await page.goto('/')

    await page.getByRole('link', { name: 'Entrar' }).click()

    await expect(page).toHaveURL('/login')
    await expect(page.getByRole('heading', { name: 'Entrar' })).toBeVisible()
  })

  // SCRUM-24 "Invalid login": I see an error and receive no token.
  test('a wrong password shows an error and gives no token', async ({ page }) => {
    await page.goto('/login')

    await page.getByLabel('Email da empresa').fill('ana@altamar.example')
    await page.getByLabel('Palavra-passe').fill('wrong-password')
    await page.getByRole('button', { name: 'Entrar' }).click()

    await expect(page.getByRole('alert')).toBeVisible()
    expect(await page.evaluate(sessionToken)).toBeNull()
    await expect(page).toHaveURL('/login')
  })
})
