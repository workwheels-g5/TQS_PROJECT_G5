import { expect, test } from '@playwright/test'

test.describe('hubs', () => {
  test('an employee sees the five campus hubs with their capacity', async ({ page }) => {
    await page.goto('/')

    await expect(page.getByRole('heading', { name: 'Hubs' })).toBeVisible()
    const rows = page.getByTestId('hub-table').locator('tbody tr')
    await expect(rows).toHaveCount(5)
    await expect(rows.first()).toContainText('Armazém A')
    await expect(rows.first()).toContainText('8')
  })

  test('an unknown address shows the not-found page with a way back', async ({ page }) => {
    await page.goto('/nao-existe')

    await expect(page.getByRole('heading', { name: 'Página não encontrada' })).toBeVisible()
    await page.getByRole('link', { name: 'Voltar aos hubs' }).click()
    await expect(page).toHaveURL('/')
  })
})
