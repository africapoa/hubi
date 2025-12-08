#!/bin/bash
# Deploy Hubi backend to production
# Usage: ./scripts/deploy-backend.sh

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$(dirname "$SCRIPT_DIR")/backend"

echo "🚀 Deploying Hubi backend..."

# Step 1: Build Docker image
echo "📦 Building Docker image..."
cd "$BACKEND_DIR"
docker build -t ghcr.io/africapoa/hubi-backend:latest .

# Step 2: Push to GHCR
echo "📤 Pushing to GitHub Container Registry..."
docker push ghcr.io/africapoa/hubi-backend:latest

# Step 3: Pull and restart on server
echo "🔄 Pulling and restarting on oracle server..."
ssh oracle "cd .africapoa/web && docker compose pull hubi-backend hubi-worker hubi-scheduler && docker compose up -d"

# Step 4: Verify
echo "✅ Deployment complete!"
echo ""
echo "🔍 Checking container status..."
ssh oracle "cd .africapoa/web && docker compose ps | grep hubi"
