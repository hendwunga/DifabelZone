#!/usr/bin/env bash
set -euo pipefail

# ============================================================
#  DifabelZone — VPS Setup Script
#  Run ONCE on a fresh Ubuntu 22.04 / 24.04 server as root.
# ============================================================

echo "=== 1. Updating system packages ==="
apt-get update -qq
apt-get upgrade -y -qq

echo "=== 2. Installing Docker ==="
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | tee /etc/apt/sources.list.d/docker.list > /dev/null
apt-get update -qq
apt-get install -y -qq docker-ce docker-ce-cli containerd.io docker-compose-plugin

echo "=== 3. Adding current user to docker group ==="
usermod -aG docker "$SUDO_USER" || true

echo "=== 4. Creating application directory ==="
mkdir -p /opt/difabelzone

echo "=== 5. Creating .env file ==="
if [ ! -f /opt/difabelzone/.env ]; then
  cat > /opt/difabelzone/.env << 'ENVEOF'
DB_PASSWORD=changeme_please
JWT_SECRET=changeme_please_jwt_secret_min_32_chars!
RECAPTCHA_SECRET_KEY=
SENDGRID_API_KEY=
GITHUB_REPOSITORY=hendrowunga/DifabelZone
IMAGE_TAG=main
ENVEOF
  echo "  -> Created /opt/difabelzone/.env — EDIT THIS FILE NOW!"
else
  echo "  -> /opt/difabelzone/.env already exists, skipping"
fi

echo "=== 6. Creating docker-compose.yml ==="
curl -sL "https://raw.githubusercontent.com/hendrowunga/DifabelZone/main/docker-compose.prod.yml" \
  -o /opt/difabelzone/docker-compose.yml 2>/dev/null ||
  echo "  -> WARNING: Could not fetch from GitHub. Copy docker-compose.prod.yml manually."

echo ""
echo "============================================================"
echo "  SETUP COMPLETE"
echo "============================================================"
echo ""
echo "  NEXT STEPS:"
echo "    1. Edit the .env file:   nano /opt/difabelzone/.env"
echo "       - Set strong DB_PASSWORD and JWT_SECRET"
echo "    2. Test locally:         docker compose -f /opt/difabelzone/docker-compose.yml up -d"
echo "    3. Check logs:           docker compose -f /opt/difabelzone/docker-compose.yml logs -f"
echo "    4. Configure firewall:   ufw allow 8088/tcp"
echo "    5. Set up Nginx reverse proxy + SSL (recommended)"
echo ""
echo "  AUTOMATIC UPDATES (via Watchtower):"
echo "    docker compose -f /opt/difabelzone/docker-compose.yml --profile auto-update up -d"
echo ""
