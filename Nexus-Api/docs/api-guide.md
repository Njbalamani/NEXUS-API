# API guide

Base URLs:

- Local backend: `http://localhost:8080`
- Docker frontend: `http://localhost:3000`

All examples assume the backend is reachable directly.

## Authenticate

```bash
curl -s http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@nexusapi.local","password":"ChangeMe123!"}'
```

Store `accessToken` as `$TOKEN` for the following calls.

## Current user

```bash
curl -s http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer $TOKEN"
```

## Create an API

```bash
curl -s http://localhost:8080/api/v1/apis \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Payments API","slug":"payments","description":"Payment operations","category":"Fintech","visibility":"PUBLIC"}'
```

## Add a version

```bash
curl -s http://localhost:8080/api/v1/apis/$API_ID/versions \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"version":"1.0.0","basePath":"/v1","openApiSpec":"openapi: 3.0.3\ninfo:\n  title: Payments\n  version: 1.0.0\npaths:\n  /health:\n    get:\n      summary: Health\n      responses:\n        \"200\":\n          description: OK\n"}'
```

## Add a plan and route

```bash
curl -s http://localhost:8080/api/v1/apis/$API_ID/versions/$VERSION_ID/plans \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Developer","rateLimit":60,"quotaPerMonth":10000,"priceCents":0,"interval":"MONTHLY"}'

curl -s http://localhost:8080/api/v1/apis/$API_ID/versions/$VERSION_ID/routes \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Primary","path":"/v1","methods":"GET,POST","targetUrl":"https://api.example.com","authType":"API_KEY_OR_JWT","rateLimit":60}'
```

## Publish and subscribe

```bash
curl -s -X POST http://localhost:8080/api/v1/apis/$API_ID/versions/$VERSION_ID/publish \
  -H "Authorization: Bearer $TOKEN"

curl -s http://localhost:8080/api/v1/apis/discover -H "Authorization: Bearer $TOKEN"

curl -s http://localhost:8080/api/v1/subscriptions \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"apiVersionId":"'$VERSION_ID'","planId":"'$PLAN_ID'"}'
```

## Approve a subscription

```bash
curl -s -X POST http://localhost:8080/api/v1/subscriptions/$SUBSCRIPTION_ID/decision \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"approved":true,"reason":"Approved"}'
```

## Create an API key and call the gateway

```bash
curl -s http://localhost:8080/api/v1/api-keys \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Local client","subscriptionId":"'$SUBSCRIPTION_ID'"}'

curl -s http://localhost:8080/gateway/v1/health \
  -H "X-API-Key: $API_KEY"
```

## Analytics and testing

```bash
curl -s http://localhost:8080/api/v1/analytics/summary -H "Authorization: Bearer $TOKEN"
curl -s http://localhost:8080/api/v1/analytics/trend -H "Authorization: Bearer $TOKEN"
curl -s http://localhost:8080/api/v1/analytics/usage-report -H "Authorization: Bearer $TOKEN" -o usage.csv

curl -s http://localhost:8080/api/v1/testing/runs \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"apiVersionId":"'$VERSION_ID'","method":"GET","path":"/v1/health","expectedStatus":200,"baseUrl":"http://localhost:8080"}'
```
