import http from 'k6/http';
import { check, sleep } from 'k6';

const api = __ENV.API || 'http://localhost:8080';
const postalCode = __ENV.POSTAL_CODE || '';
const vus = Number(__ENV.VUS || 5);
const duration = __ENV.DURATION || '30s';
const rate = Number(__ENV.RATE || 0);
const stress = __ENV.STRESS === 'true';

const filter = postalCode ? `&postalCode=${encodeURIComponent(postalCode)}` : '';
const url = `${api}/deliveries?limit=20${filter}`;

export const options = {
  thresholds: __ENV.EXPECT_ERRORS === 'true' ? {} : {
    checks: ['rate>0.99'],
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<2000'],
  },
};

if (rate > 0) {
  options.scenarios = {
    listagens: {
      executor: 'constant-arrival-rate',
      rate,
      timeUnit: '1s',
      duration,
      preAllocatedVUs: Number(__ENV.PREALLOCATED_VUS || 10),
      maxVUs: Number(__ENV.MAX_VUS || 200),
    },
  };
  options.thresholds.dropped_iterations = ['count==0'];
} else if (stress) {
  options.stages = [
    { duration: '15s', target: 10 },
    { duration: '15s', target: 30 },
    { duration: '30s', target: 60 },
    { duration: '10s', target: 0 },
  ];
} else {
  options.vus = vus;
  options.duration = duration;
}

export default function () {
  const response = http.get(url, { tags: { name: 'GET /deliveries' } });

  check(response, {
    'recebeu HTTP 200': (result) => result.status === 200,
  });

  if (rate === 0) {
    sleep(1);
  }
}
