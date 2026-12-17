import AxeBuilder from '@axe-core/playwright'
import { expect, test, type Page } from '@playwright/test'
import { registerAndLogIn } from './session'
import { story } from './story'

/** T8 / SCRUM-59: no WCAG 2.1 level A or AA violations that axe can detect on the main pages. */
const WCAG_21_AA = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']

async function violations(page: Page) {
  const results = await new AxeBuilder({ page }).withTags(WCAG_21_AA).analyze()
  // id, impact and the offending elements, so a failure says what to fix
  return results.violations.map((v) => ({ id: v.id, impact: v.impact, nodes: v.nodes.map((n) => n.target.join(' ')) }))
}

// Both colour schemes: the UI follows the system theme (color-scheme: light dark).
for (const colorScheme of ['light', 'dark'] as const) {
  test.describe(`accessibility (axe, WCAG 2.1 AA, ${colorScheme})`, story('SCRUM-59'), () => {
    test.use({ colorScheme })

    test('hubs page', async ({ page }) => {
      await page.goto('/')
      await expect(page.getByTestId('hub-table').locator('tbody tr')).toHaveCount(5)

      expect(await violations(page)).toEqual([])
    })

    test('login page', async ({ page }) => {
      await page.goto('/login')

      expect(await violations(page)).toEqual([])
    })

    test('login page showing an error', async ({ page }) => {
      await page.goto('/login')
      await page.getByLabel('Email da empresa').fill('ana@altamar.example')
      await page.getByLabel('Palavra-passe').fill('wrong-password')
      await page.getByRole('button', { name: 'Entrar' }).click()
      await expect(page.getByRole('alert')).toBeVisible()

      expect(await violations(page)).toEqual([])
    })

    test('trip page', async ({ page, request }) => {
      // the trip page needs a session (SCRUM-192)
      await registerAndLogIn(page, request, '/trip')
      await expect(page.getByRole('heading', { name: 'Iniciar uma viagem' })).toBeVisible()
      await expect(page.getByRole('option', { name: 'Armazém A' })).toBeAttached()

      expect(await violations(page)).toEqual([])
    })

    test('reservation page', async ({ page, request }) => {
      await registerAndLogIn(page, request, '/reserve')
      await expect(page.getByRole('heading', { name: 'Reservar uma trotinete' })).toBeVisible()
      await expect(page.getByRole('option', { name: 'Armazém A' })).toBeAttached()

      expect(await violations(page)).toEqual([])
    })

    test('not-found page', async ({ page }) => {
      await page.goto('/nao-existe')

      expect(await violations(page)).toEqual([])
    })
  })
}

test('the skip link is the first thing the keyboard reaches and jumps to the content', story('SCRUM-59'), async ({ page }) => {
  await page.goto('/')

  await page.keyboard.press('Tab')
  const skip = page.getByRole('link', { name: 'Saltar para o conteúdo' })
  await expect(skip).toBeFocused()
  await page.keyboard.press('Enter')
  await expect(page.getByRole('main')).toBeFocused()
})
