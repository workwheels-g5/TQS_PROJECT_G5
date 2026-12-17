import { expect, test, type Page } from '@playwright/test'
import { addChargedScooter, availableAt, canReserveNow, IS_LOCAL_STACK } from './fleet'
import { registerAndLogIn } from './session'
import { story } from './story'

async function reserve(page: Page, hub: string, scooter: string) {
  await page.getByLabel('Hub onde está').selectOption({ label: hub })
  await page.getByRole('radio', { name: scooter }).check()
  await page.getByRole('button', { name: 'Reservar' }).click()
  await expect(page.getByRole('heading', { name: 'Reserva ativa' })).toBeVisible()
}

/** SCRUM-49 core use case: reserve (SCRUM-30), ride and end the trip (SCRUM-31). */
test.describe('reserve and ride', () => {
  test.skip(!IS_LOCAL_STACK, 'creates its own scooter: only against the local stack')
  test.skip(() => !canReserveNow(), 'R2: no reservations outside 07:00-19:15')

  test('an employee reserves a scooter, starts the trip and ends it at a hub', story('SCRUM-30', 'SCRUM-31'), async ({ page, request }) => {
    const scooter = await addChargedScooter(request, 'WH-A')
    await registerAndLogIn(page, request, '/reserve')

    await reserve(page, 'Armazém A', scooter)
    await expect(page.getByRole('timer', { name: 'Tempo restante' })).toHaveText(/^(10:00|9:\d\d)$/)
    expect(await availableAt(request, 'WH-A')).not.toContain(scooter)

    for (const item of ['Tenho capacete', 'Verifiquei os travões', 'Só vai uma pessoa na trotinete']) {
      await page.getByLabel(item).check()
    }
    await page.getByRole('button', { name: 'Iniciar viagem' }).click()
    await expect(page).toHaveURL('/trip')
    await expect(page.getByRole('heading', { name: 'Viagem em curso' })).toBeVisible()

    await page.getByLabel('Hub de chegada').selectOption({ label: 'Armazém B' })
    await page.getByRole('button', { name: 'Terminar viagem' }).click()
    await expect(page.getByRole('heading', { name: 'Viagem terminada' })).toBeVisible()
    expect(await availableAt(request, 'WH-B')).toContain(scooter)
  })

  test('an employee cancels the reservation and the scooter is available again', story('SCRUM-30'), async ({ page, request }) => {
    const scooter = await addChargedScooter(request, 'WH-A')
    await registerAndLogIn(page, request, '/reserve')
    await reserve(page, 'Armazém A', scooter)

    await page.getByRole('button', { name: 'Cancelar reserva' }).click()

    await expect(page.getByText('Reserva cancelada.')).toBeVisible()
    expect(await availableAt(request, 'WH-A')).toContain(scooter)
  })
})
