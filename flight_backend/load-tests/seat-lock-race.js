import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

const lockAcquired = new Counter('lock_acquired');
const lockRejected = new Counter('lock_rejected');
const unexpectedResponses = new Counter('unexpected_responses');

const VUS = Number(__ENV.VUS || 5);

export const options = {
    scenarios: {
        seat_lock_race: {
            executor: 'per-vu-iterations',
            vus: VUS,
            iterations: 1,
            maxDuration: '30s',
        },
    },

    thresholds: {
        // Exactly one request should acquire the seat.
        lock_acquired: ['count==1'],

        // No unexpected response should occur.
        unexpected_responses: ['count==0'],

        // Response time should remain reasonable.
        http_req_duration: ['p(95)<1000'],
    },
};

export default function () {

    const url =
        'http://localhost:8081/api/seat-locks/lock-specific' +
        '?flightId=7' +
        '&segmentId=52' +
        '&seatNumber=1A' +
        '&passengerId=53';

    const response = http.post(url, null, {
        headers: {
            Authorization: `Bearer ${__ENV.K6_ACCESS_TOKEN}`,
        },
    });

    if (response.status === 200) {

        lockAcquired.add(1);

        check(response, {
            'successful lock has LOCKED status': (r) => {
                try {
                    return JSON.parse(r.body).status === 'LOCKED';
                } catch (e) {
                    return false;
                }
            },
        });

    } else {

        lockRejected.add(1);

        const body = response.body || '';

        // Your SeatLockService throws this message when Redis
        // setIfAbsent() fails because another request owns the lock.
        const expectedContention =
            response.status === 409 ||
            body.includes('currently locked');

        if (!expectedContention) {
            unexpectedResponses.add(1);
        }
    }
}