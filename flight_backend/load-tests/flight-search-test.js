import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
    stages: [
        { duration: '30s', target: 10 },
        { duration: '1m', target: 25 },
        { duration: '30s', target: 50 },
        { duration: '30s', target: 0 },
    ],

    thresholds: {
        http_req_failed: ['rate<0.05'],
        http_req_duration: ['p(95)<1000'],
    },
};

export default function () {

    const url =
        'http://localhost:8081/api/flights/search' +
        '?source=BLR' +
        '&destination=DEL' +
        '&date=2026-10-30' +
        '&page=0' +
        '&size=10';

    const response = http.get(url);

    check(response, {
        'status is 200': (r) => r.status === 200,
        'flight data returned': (r) => {
            try {
                const body = JSON.parse(r.body);
                return body.content && body.content.length > 0;
            } catch (e) {
                return false;
            }
        },
    });

    sleep(1);
}