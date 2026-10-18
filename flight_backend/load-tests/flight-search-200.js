import http from 'k6/http';
import { check } from 'k6';

export const options = {
    scenarios: {
        flight_search: {
            executor: 'constant-vus',
            vus: 250,
            duration: '10s',
        },
    },

    thresholds: {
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
                return JSON.parse(r.body).content?.length > 0;
            } catch (e) {
                return false;
            }
        },
    });
}