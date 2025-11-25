# Hubi Backend Deployment Guide

This guide documents the process for deploying backend changes to production.

## Production Environment

- **Server**: Oracle Cloud (accessible via `ssh oracle`)
- **Backend Path**: `~/.africapoa/hubi/backend/`
- **Docker Compose**: `~/.africapoa/web/docker-compose.yml`
- **Production URL**: https://hubi.africapoa.com
- **Services**: hubi-backend, hubi-worker, hubi-scheduler, hubi-postgres

## Deployment Process

### 1. Sync Code to Server

```bash
# Sync entire backend directory
rsync -avz --exclude='__pycache__' --exclude='*.pyc' --exclude='.venv' --exclude='*.log' \
  ~/Desktop/hubi/backend/ \
  oracle:.africapoa/hubi/backend/
```

**What gets synced:**
- Python source files
- Alembic migrations
- API routes
- Models and schemas
- Configuration files

### 2. Restart Backend Services

```bash
ssh oracle "cd .africapoa/web && docker compose restart hubi-backend hubi-worker hubi-scheduler"
```

**Note**: Only restart if you DON'T need to rebuild (i.e., no new dependencies in requirements.txt)

### 3. Rebuild Container (If Needed)

**When to rebuild:**
- Added new Python packages to requirements.txt
- Changed Dockerfile
- Need system-level dependencies

```bash
ssh oracle "cd .africapoa/web && docker compose build hubi-backend"
```

**⚠️ Warning**: Building can take 10-15 minutes due to installing build-essential, libpq-dev, and Python packages.

### 4. Run Database Migrations

**IMPORTANT**: Check migration down_revision compatibility first!

```bash
# Check current migration version
ssh oracle "cd .africapoa/web && docker compose exec -T hubi-backend alembic current"

# Run migration
ssh oracle "cd .africapoa/web && docker compose exec -T hubi-backend alembic upgrade head"
```

### 5. Verify Deployment

```bash
# Check backend health
curl -s https://hubi.africapoa.com/healthz | jq .

# Check container status
ssh oracle "cd .africapoa/web && docker compose ps"

# View recent logs
ssh oracle "cd .africapoa/web && docker compose logs --tail=50 hubi-backend"
```

## Common Issues and Solutions

### Issue 1: Migration Down Revision Mismatch

**Symptom:**
```
KeyError: '0005'
Revision 0005 referenced from ... is not present
```

**Cause**: Your migration file references a down_revision that doesn't match the actual revision ID in the previous migration.

**Solution:**
1. Check the actual revision ID in the previous migration:
   ```bash
   ssh oracle "head -20 ~/.africapoa/hubi/backend/alembic/versions/0005_*.py"
   ```
2. Look for `revision = "actual_revision_id"`
3. Update your migration file's `down_revision` to match
4. Re-sync the migration file:
   ```bash
   rsync -avz ~/Desktop/hubi/backend/alembic/versions/YOUR_MIGRATION.py \
     oracle:.africapoa/hubi/backend/alembic/versions/
   ```
5. Restart backend and retry migration

**Example:**
If previous migration has `revision = "0005_favorites_notifications"`, your new migration must use:
```python
down_revision = "0005_favorites_notifications"  # NOT "0005"
```

### Issue 2: Docker Build Timeout/Failure

**Symptom**: Build hangs or fails during package installation

**Solutions:**
- Use existing image and just restart services if possible
- Check Docker build logs: `ssh oracle "cd .africapoa/web && docker compose logs --tail=100"`
- Ensure server has enough disk space: `ssh oracle "df -h"`
- Try building with more verbose output to see where it fails

### Issue 3: Permission Denied on Upload Directory

**Symptom**: Image uploads fail with permission errors

**Solution:**
```bash
ssh oracle "cd .africapoa/web && docker compose exec -T hubi-backend mkdir -p /app/app/static/uploads/services && docker compose exec -T hubi-backend chmod -R 755 /app/app/static/uploads"
```

### Issue 4: Import Errors After Deployment

**Symptom**: Backend logs show `ModuleNotFoundError` or `ImportError`

**Solutions:**
1. Check if new dependencies were added to requirements.txt - if yes, rebuild container
2. Verify all __init__.py files are synced
3. Check for circular imports in new code
4. Restart backend: `ssh oracle "cd .africapoa/web && docker compose restart hubi-backend"`

## Quick Deployment Script

For simple code changes (no migration, no new dependencies):

```bash
#!/bin/bash
# Quick deploy script
rsync -avz --exclude='__pycache__' --exclude='*.pyc' --exclude='.venv' \
  ~/Desktop/hubi/backend/ \
  oracle:.africapoa/hubi/backend/ && \
ssh oracle "cd .africapoa/web && docker compose restart hubi-backend hubi-worker hubi-scheduler" && \
echo "✅ Deployment complete!" && \
curl -s https://hubi.africapoa.com/healthz | jq .
```

## Migration Best Practices

1. **Always check the previous migration's actual revision ID**
   - Don't assume it matches the filename
   - Use `head -20` to inspect the migration file

2. **Test migrations locally first**
   ```bash
   cd ~/Desktop/hubi/backend
   alembic upgrade head
   ```

3. **Use descriptive migration messages**
   - Good: `0006_add_service_offerings.py`
   - Bad: `0006_update.py`

4. **Keep down_revision and upgrade/downgrade in sync**
   - If you change down_revision, ensure your migration still makes logical sense

5. **Never edit migrations that have been applied to production**
   - Create a new migration to fix issues
   - Only exception: fixing a migration that hasn't been applied yet

## Monitoring Production

### Check Backend Logs
```bash
# Live tail
ssh oracle "cd .africapoa/web && docker compose logs -f hubi-backend"

# Last 100 lines
ssh oracle "cd .africapoa/web && docker compose logs --tail=100 hubi-backend"

# Filter for errors
ssh oracle "cd .africapoa/web && docker compose logs hubi-backend | grep -i error"
```

### Check Database Status
```bash
# Connect to database
ssh oracle "cd .africapoa/web && docker compose exec -T hubi-postgres psql -U hubi_dev -d hubi_dev"

# List tables
ssh oracle "cd .africapoa/web && docker compose exec -T hubi-postgres psql -U hubi_dev -d hubi_dev -c '\\dt'"

# Check specific table
ssh oracle "cd .africapoa/web && docker compose exec -T hubi-postgres psql -U hubi_dev -d hubi_dev -c 'SELECT COUNT(*) FROM service_offerings;'"
```

### Check Container Resource Usage
```bash
ssh oracle "docker stats --no-stream"
```

## Rollback Procedure

If deployment causes issues:

1. **Rollback migration**:
   ```bash
   ssh oracle "cd .africapoa/web && docker compose exec -T hubi-backend alembic downgrade -1"
   ```

2. **Restore previous code**:
   ```bash
   ssh oracle "cd ~/.africapoa/hubi/backend && git log --oneline -10"
   ssh oracle "cd ~/.africapoa/hubi/backend && git checkout PREVIOUS_COMMIT"
   ssh oracle "cd .africapoa/web && docker compose restart hubi-backend"
   ```

3. **Check if rollback successful**:
   ```bash
   curl -s https://hubi.africapoa.com/healthz
   ```

## Environment Variables

Production environment variables are in `~/.africapoa/hubi/backend/.env` on the server.

**Never commit .env to git!**

Key variables:
- `DATABASE_URL`: PostgreSQL connection string
- `JWT_SECRET`: Secret key for JWT tokens
- `JWT_ACCESS_EXP_MINUTES`: Access token expiration (default: 30)
- `JWT_REFRESH_EXP_MINUTES`: Refresh token expiration (default: 20160 = 14 days)
- `OTP_SMS_PROVIDER`: SMS provider for OTP (use "mock" for dev)

## Docker Compose Services

```yaml
services:
  hubi-backend:    # Main FastAPI application
  hubi-worker:     # Celery worker for background tasks
  hubi-scheduler:  # Celery beat scheduler
  hubi-postgres:   # PostgreSQL database with PostGIS
  hubi-redis:      # Redis for Celery broker
  hubi-minio:      # MinIO for S3-compatible object storage
```

All services are in `~/.africapoa/web/docker-compose.yml`

## Nginx Configuration

Nginx reverse proxy handles:
- SSL/TLS termination
- Rate limiting
- API key validation for certain endpoints
- Routing to backend container

Nginx config is NOT in the hubi repo - it's managed separately in the server's nginx config directory.

## Helpful Commands

```bash
# Check all running containers
ssh oracle "docker ps"

# Check disk usage
ssh oracle "df -h"
ssh oracle "docker system df"

# Prune unused Docker resources (be careful!)
ssh oracle "docker system prune -a"

# View backend environment
ssh oracle "cd .africapoa/web && docker compose exec hubi-backend env | grep -v SECRET"

# Test database connection
ssh oracle "cd .africapoa/web && docker compose exec -T hubi-postgres pg_isready -U hubi_dev"

# Restart all services
ssh oracle "cd .africapoa/web && docker compose restart"

# Stop and start (full restart)
ssh oracle "cd .africapoa/web && docker compose down && docker compose up -d"
```

## Deployment Checklist

Before deploying:
- [ ] Test changes locally
- [ ] Run tests (`pytest`)
- [ ] Check migration down_revision matches previous migration
- [ ] Test migration locally (`alembic upgrade head`)
- [ ] Update CLAUDE.md or SESSION_SUMMARY.md if architecture changes
- [ ] Commit changes to git

During deployment:
- [ ] Sync code to server
- [ ] Restart or rebuild as needed
- [ ] Run migration if applicable
- [ ] Create any necessary directories (e.g., upload directories)
- [ ] Test API health endpoint
- [ ] Check backend logs for errors
- [ ] Test affected endpoints with curl or Postman

After deployment:
- [ ] Monitor logs for 5-10 minutes
- [ ] Test on Android app if UI changes
- [ ] Update documentation if needed
- [ ] Tag release in git if major feature

## Emergency Contacts

If production is down and you can't fix it:
1. Check #ops channel in Slack (if exists)
2. Roll back using procedure above
3. Check server status: `ssh oracle "uptime && free -h && df -h"`
4. Restart all services: `ssh oracle "cd .africapoa/web && docker compose restart"`

## Recent Deployment: Service Offerings (2025-11-25)

**What was deployed:**
- New database tables: `service_offerings` and `service_offering_images`
- API endpoints for CRUD operations on service offerings
- Image upload functionality with multipart/form-data
- Android app integration for image galleries

**Key learnings:**
- Migration 0005 uses revision ID "0005_favorites_notifications", not "0005"
- Docker builds take ~10-15 minutes on Oracle Cloud server
- Always verify down_revision before running migrations
- Upload directory needs explicit creation and chmod 755

**Files modified:**
- `backend/alembic/versions/0006_add_service_offerings.py`
- `backend/app/models/service.py`
- `backend/app/schemas/service_offering.py`
- `backend/app/api/v1/service_offerings.py`
- `backend/app/api/v1/__init__.py` (imported new router)
