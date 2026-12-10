import http from 'k6/http';
import { check, sleep } from 'k6';

const api = __ENV.API || 'http://localhost:8080';
const vus = Number(__ENV.VUS || 5);
const duration = __ENV.DURATION || '30s';
const rate = Number(__ENV.RATE || 0);
const stress = __ENV.STRESS === 'true';

const payload = JSON.stringify({
  origin: {
    postalCode: __ENV.ORIGIN_POSTAL_CODE || '01001000',
    addressLine: 'Origem de teste',
  },
  destination: {
    postalCode: __ENV.DESTINATION_POSTAL_CODE || '02002000',
    addressLine: 'Destino de teste',
  },
});

export const options = {
  thresholds: __ENV.EXPECT_ERRORS === 'true' ? {} : {
    checks: ['rate>0.99'],
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<2000'],
  },
};

if (rate > 0) {
  options.scenarios = {
    criacoes: {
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
  const response = http.post(`${api}/deliveries`, payload, {
    headers: { 'Content-Type': 'application/json' },
    tags: { name: 'POST /deliveries' },
  });

  check(response, {
    'recebeu HTTP 201': (result) => result.status === 201,
  });

  if (rate === 0) {
    sleep(1);
  }
}
