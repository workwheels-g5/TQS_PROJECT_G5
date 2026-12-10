import type { TestDetails } from '@playwright/test'

/**
 * Links a test to its Jira stories. The JUnit report turns this annotation into <property name="requirements">,
 * which Xray reads to show the test under the story's test coverage (same as the @SCRUM-n tags of Cucumber).
 */
export const story = (...keys: string[]): TestDetails => ({
  annotation: { type: 'requirements', description: keys.join(',') },
})
