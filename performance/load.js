import http from 'k6/http';
import { check } from 'k6';
import exec from 'k6/execution';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';
const VUS = Number(__ENV.VUS || 50);
const ITERATIONS = Number(__ENV.ITERATIONS || 3);

const fixtures = JSON.parse(
    open(__ENV.FIXTURES_FILE || './fixtures.local.json')
);

export const options = {
    scenarios: {
        critical_flow: {
            executor: 'per-vu-iterations',
            vus: VUS,
            iterations: ITERATIONS,
            maxDuration: '5m',
        },
    },

    setupTimeout: '2m',

    thresholds: {
        'http_req_duration{operation:availability}': ['p(95)<300'],
        'http_req_duration{operation:reserve}': ['p(95)<500'],
        'http_req_duration{operation:start_trip}': ['p(95)<500'],
        http_req_failed: ['rate<0.01'],
        checks: ['rate==1'],
        iterations: [`count>=${VUS * ITERATIONS}`],
    },
};

function jsonOrNull(response) {
    try {
        return response.json();
    } catch (_) {
        return null;
    }
}

export function setup() {
    if (!__ENV.K6_PASSWORD) {
        throw new Error('K6_PASSWORD is required');
    }

    const users = fixtures.slice(0, VUS);

    if (users.length !== VUS ||
        new Set(users.map(u => u.email)).size !== VUS ||
        new Set(users.map(u => u.vehicleId)).size !== VUS) {
        throw new Error('Each VU needs a distinct employee and scooter');
    }

    return users.map(user => {
        const response = http.post(
            `${BASE_URL}/api/auth/login`,
            JSON.stringify({
                email: user.email,
                password: __ENV.K6_PASSWORD,
            }),
            {
                headers: { 'Content-Type': 'application/json' },
                tags: { operation: 'login' },
            }
        );

        const body = jsonOrNull(response);

        if (response.status !== 200 || !body?.token) {
            throw new Error(`Login failed: HTTP ${response.status}`);
        }

        return { ...user, token: body.token };
    });
}

export default function (users) {
    const user = users[exec.vu.idInTest - 1];

    const headers = {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${user.token}`,
    };

    // 1. Check scooter availability.
    const availability = http.get(
        `${BASE_URL}/api/hubs/${user.hubId}/vehicles`,
        {
            headers,
            tags: {
                operation: 'availability',
                name: 'GET /api/hubs/{id}/vehicles',
            },
        }
    );


    const vehicles = jsonOrNull(availability);

    if (!check(availability, {
        'availability returns 200': r => r.status === 200,
        'assigned scooter is available': () =>
            Array.isArray(vehicles) &&
            vehicles.some(v => v.id === user.vehicleId),
    })) {
        return;
    }

    // 2. Reserve the scooter.
    const reservation = http.post(
        `${BASE_URL}/api/reservations`,
        JSON.stringify({
            vehicleId: user.vehicleId,
        }),
        { headers, tags: { operation: 'reserve' } }
    );

    if (!check(reservation, {
        'reservation returns 201': r => r.status === 201,
    })) {
        return;
    }

    // 3. Start the trip.
    const trip = http.post(
        `${BASE_URL}/api/trips`,
        JSON.stringify({
            vehicleId: user.vehicleId,
            checklistConfirmed: true,
        }),
        { headers, tags: { operation: 'start_trip' } }
    );

    const tripBody = jsonOrNull(trip);

    if (!check(trip, {
        'trip returns 201': r => r.status === 201,
        'trip has an ID': () => Boolean(tripBody?.id),
    })) {
        return;
    }

    // 4. End the trip so the scooter can be reused.
    const end = http.post(
        `${BASE_URL}/api/trips/${tripBody.id}/end`,
        JSON.stringify({ hubId: user.hubId }),
        {
            headers,
            tags: {
                operation: 'end_trip',
                name: 'POST /api/trips/{id}/end',
            },
        }
    );

    check(end, {
        'trip ends successfully': r => r.status === 200,
    });
}
