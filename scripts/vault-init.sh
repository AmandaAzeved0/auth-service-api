#!/bin/sh
set -e

echo "Waiting for Vault to be ready..."
until vault status > /dev/null 2>&1; do
  sleep 1
done

echo "Enabling KV v2 secrets engine..."
vault secrets enable -path=secret -version=2 kv 2>/dev/null || true

echo "Generating RSA key pair for JWT signing..."
openssl genrsa -out /tmp/jwt-private.pem 2048 2>/dev/null
openssl rsa -in /tmp/jwt-private.pem -pubout -out /tmp/jwt-public.pem 2>/dev/null

JWT_PRIVATE_KEY=$(cat /tmp/jwt-private.pem)
JWT_PUBLIC_KEY=$(cat /tmp/jwt-public.pem)

echo "Populating secrets..."

vault kv put secret/auth-service/database \
  url="jdbc:postgresql://postgres:5432/authservice" \
  username="authservice" \
  password="authservice-dev"

vault kv put secret/auth-service/jwt-keys \
  private-key="$JWT_PRIVATE_KEY" \
  public-key="$JWT_PUBLIC_KEY"

vault kv put secret/auth-service/redis \
  host="redis" \
  port="6379" \
  password=""

vault kv put secret/auth-service/smtp \
  host="localhost" \
  port="1025" \
  username="dev" \
  password="dev" \
  from="noreply@auth-service.local"

rm -f /tmp/jwt-private.pem /tmp/jwt-public.pem

echo "Vault initialization complete!"
