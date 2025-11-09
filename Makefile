COMPOSE = docker-compose -f infra/docker-compose.yml

.PHONY: dev stop logs test lint seed migrate fmt backend-shell

dev:
	$(COMPOSE) up --build

stop:
	$(COMPOSE) down

logs:
	$(COMPOSE) logs -f

test:
	$(COMPOSE) run --rm backend make test

lint:
	$(COMPOSE) run --rm backend make lint

seed:
	$(COMPOSE) run --rm backend make seed

migrate:
	$(COMPOSE) run --rm backend alembic upgrade head

fmt:
	$(COMPOSE) run --rm backend make fmt

backend-shell:
	$(COMPOSE) exec backend bash
