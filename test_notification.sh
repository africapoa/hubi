#!/bin/bash
# Test notification script with tracking

TOKEN="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE3NjU2NTY4NDcsInN1YiI6IjMiLCJ0eXBlIjoiYWNjZXNzIn0.ZtnSDd6pZbz0vANZkMBHAqqMxI-h5adX5sgSUyhQpYQ"
API_KEY="0ade1553bb204353ea9bc6ecb9846cec6caa98fb8cb8e1bc0efb69ec46079a80"
URL="https://hubi.africapoa.com/v1/notifications/test-critical"

curl -s -X POST "$URL" \
  -H "X-Hubi-API-Key: $API_KEY" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title": "VPN Test - Critical", "body": "This should trigger SMS fallback in 5 mins"}'
