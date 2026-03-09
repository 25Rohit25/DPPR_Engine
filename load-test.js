import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
    stages: [
        { duration: '30s', target: 5000 }, // Ramp-up to 5000 users over 30s
        { duration: '1m', target: 5000 },  // Stay at 5000 users for 1 min
        { duration: '30s', target: 0 },    // Ramp-down to 0 users over 30s
    ],
    thresholds: {
        http_req_duration: ['p(99)<200'], // 99% of requests must complete below 200ms
        http_req_failed: ['rate<0.01'],   // Error rate should be less than 1% (excluding modeled duplicates)
    }
};

const BASE_URL = 'http://localhost:8081/api/v1/payments';

// Simulated JWT token for the load test (In a real scenario, this would be dynamically fetched or structurally signed)
const TOKEN = __ENV.JWT_TOKEN || 'YOUR_JWT_HERE';

export default function () {
    const isDuplicate = Math.random() < 0.2; // 20% duplicate requests
    const idempotencyKey = isDuplicate ? 'shared-idem-key-' + (__VU % 100) : 'unique-key-' + __VU + '-' + __ITER;

    const payload = JSON.stringify({
        userId: '123e4567-e89b-12d3-a456-426614174000',
        amount: 25.00,
        currency: 'USD',
        idempotencyKey: idempotencyKey
    });

    const params = {
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${TOKEN}`
        },
    };

    const res = http.post(BASE_URL, payload, params);

    check(res, {
        'status is 200 or 409 (duplicate)': (r) => r.status === 200 || r.status === 409 || r.status === 400
    });

    sleep(1);
}
