import { test } from '@playwright/test'
import { story } from './story'

/**
 * SCRUM-49 core use case. Enabled when the UI can reserve (SCRUM-30) and ride (SCRUM-31) a scooter;
 * the steps below are the flow this test must drive.
 */
test.fixme('an employee reserves a scooter, starts the trip and ends it at a hub', story('SCRUM-30', 'SCRUM-31'), async () => {
  // 1. Log in as an employee (SCRUM-24): registerAndLogIn() in ./session.ts; /trip needs the session (SCRUM-192).
  // 2. Open a hub and pick an available scooter with battery >= 20 % (SCRUM-29).
  // 3. Reserve it: it shows as RESERVED for 10 minutes (SCRUM-30).
  // 4. Confirm the safety checklist and start the trip (SCRUM-31).
  // 5. End the trip at a hub with free space: the scooter is AVAILABLE there again.
})
