# Deploy script: build → Docker Hub → SSH redeploy

**Date:** 2026-08-13

## Summary

Added `scripts/deploy.sh`, a manually-run automation script that replaces the previous manual `docker build` + `docker run` VPS deployment flow. It builds the image locally, pushes it to the public `johnsafwat/health-care` Docker Hub repository, then SSHes into the VPS to pull the new image and restart the `health-care` container. No application code changed.

## Files changed

- `scripts/deploy.sh` (new) — build, push, SSH-redeploy script. Reads `DOCKERHUB_USERNAME`/`DOCKERHUB_TOKEN` from the environment (fails fast if unset), uses `docker login --password-stdin` so the token is never written to disk or echoed. Overridable via `IMAGE`, `SSH_TARGET`, `REMOTE_ENV_PATH`, `CONTAINER_NAME`, `PORT`, `PLATFORM` env vars, all defaulted to the current VPS setup. Remote side stops/removes the existing container, starts a new one with `--restart unless-stopped --env-file <path>`, prunes dangling images, and exits non-zero if the container isn't running afterward.
- Post-first-run fix: the build now passes `--platform linux/amd64` explicitly. Without it, running the script on an Apple Silicon Mac built an arm64 image, which the amd64 VPS rejected on `docker pull` with `no matching manifest for linux/amd64`.
- Post-first-run fix: default `CONTAINER_NAME` changed from `health-care` to `health_care_app`. The container actually running in production on the VPS was named `health_care_app` (started manually, pre-dating this script, from a locally-built image never pushed to Docker Hub) — the script's original `health-care` default never matched it, so the stop/remove step silently no-op'd and the new container failed with `port is already allocated` on `8022`. `docs/01-project-overview.md` corrected to match.
- `docs/01-project-overview.md` — "Deployment / Docker" section updated with a new "Deploy script" subsection documenting usage and required env vars; removed the now-superseded manual `docker build`/`docker run` VPS instructions.

## API changes

None.

## Schema changes

None.

## Security impact

- No credentials are hardcoded anywhere in the script. `DOCKERHUB_USERNAME`/`DOCKERHUB_TOKEN` are required env vars on the machine that runs the script; the Docker Hub token is piped via stdin to `docker login`, never passed as a CLI arg (which would leak into shell history/process listings) or logged.
- The server-side `.env` file (DB/JWT secrets) is not created, edited, or transferred by this script — it must already exist at `REMOTE_ENV_PATH` (`/root/health-care/.env` by default) and is managed manually on the VPS, unchanged from the existing convention.
- The `johnsafwat/health-care` Docker Hub repository is public by design (no PHI or secrets are baked into the image per §11), so no Docker Hub credentials are needed on the server side, only on the machine pushing.

## Configuration

New env vars, required only when running `scripts/deploy.sh` (not consumed by the Spring Boot app itself, so not added to `.env.example`):

- `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN` — required.
- `IMAGE` (default `johnsafwat/health-care`), `SSH_TARGET` (default `root@50.6.36.41`), `REMOTE_ENV_PATH` (default `/root/health-care/.env`), `CONTAINER_NAME` (default `health-care`), `PORT` (default `8022`) — optional overrides.

## Known limitations / follow-up

- No automated rollback: the script always builds/deploys `:latest`, so reverting a bad deploy currently means re-running the script from a previous commit rather than retagging an existing image. A git-SHA tagging scheme was considered and deferred in favor of simplicity (see the plan discussion in this session).
- Not wired into CI — it's a manually-invoked local script, not a GitHub Actions workflow.
- Should be smoke-tested against the real VPS on first use; the container-running check at the end only confirms `docker inspect` reports `Running`, not that the app itself booted successfully (no `/actuator/health` endpoint exists yet — `spring-boot-starter-actuator` isn't on the classpath).
