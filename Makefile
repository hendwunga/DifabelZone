.PHONY: dev dev-up dev-down dev-logs build test clean

dev: dev-up

dev-up:
	docker compose -f docker-compose.dev.yml up -d --build

dev-down:
	docker compose -f docker-compose.dev.yml down

dev-logs:
	docker compose -f docker-compose.dev.yml logs -f

build:
	cd backend && ./mvnw clean package -DskipTests

test:
	cd backend && ./mvnw clean test

test-coverage:
	cd backend && ./mvnw clean test jacoco:report

run-h2:
	cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=h2

clean:
	cd backend && ./mvnw clean
