#!/usr/bin/env bash
# Deploys one image digest from GHCR to a Fly app: copies it unchanged (same digest) into the app's
# private Fly registry, deploys it with blue/green and checks the health endpoint.
#
#   fly-deploy.sh <uat|prod> <sha256:digest>
#
# Env: FLY_API_TOKEN (deploy token of that app), GHCR_IMAGE (ghcr.io/owner/name), GHCR_USER, GHCR_TOKEN
# (read access to the package), HEALTH_URL (optional, default https://<app>.fly.dev/actuator/health).
set -euo pipefail

env_name="${1:?usage: fly-deploy.sh <uat|prod> <sha256:digest>}"
digest="${2:?usage: fly-deploy.sh <uat|prod> <sha256:digest>}"
[[ "$env_name" =~ ^(uat|prod)$ ]] || { echo "unknown environment: $env_name" >&2; exit 1; }
[[ "$digest" =~ ^sha256:[0-9a-f]{64}$ ]] || { echo "not an image digest: $digest" >&2; exit 1; }

app="skdvin-api-${env_name}"
config="fly.${env_name}.toml"
fly_image="registry.fly.io/${app}"
health_url="${HEALTH_URL:-https://${app}.fly.dev/actuator/health}"

command -v skopeo >/dev/null || { sudo apt-get update -qq && sudo apt-get install -y -qq skopeo; }

echo "::group::Copy ${GHCR_IMAGE}@${digest} to ${fly_image}"
flyctl auth docker # docker login for registry.fly.io with FLY_API_TOKEN; skopeo reads ~/.docker/config.json
skopeo copy --preserve-digests \
  --src-creds "${GHCR_USER}:${GHCR_TOKEN}" \
  "docker://${GHCR_IMAGE}@${digest}" "docker://${fly_image}:${digest#sha256:}"
echo "::endgroup::"

echo "::group::Deploy ${app}"
# --ha=false: one always-on machine. Without it the first deploy of an app creates a second machine
# "for high availability", which doubles the cost (ShedLock would keep it safe, but it isn't needed)
flyctl deploy --config "$config" --image "${fly_image}@${digest}" --ha=false --yes --wait-timeout 10m
echo "::endgroup::"

echo "Smoke test ${health_url}"
for i in 1 2 3 4 5 6; do
  if curl -fsS --max-time 10 "$health_url"; then echo; exit 0; fi
  sleep 10
done
echo "health check failed: ${health_url}" >&2
exit 1
