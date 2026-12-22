# Ansible deployment

Deploys ScaleCart to an Ubuntu host with Docker Compose.

Prerequisites on the control machine: Ansible with the `ansible.posix` collection (`ansible-galaxy collection install ansible.posix`) and `rsync`.

1. Copy `inventory.example` to `inventory` and set your host.
2. Copy `group_vars/all.yml.example` to `group_vars/all.yml`, set real secrets (and optional AI settings), then encrypt it: `ansible-vault encrypt group_vars/all.yml`
3. Run: `ansible-playbook -i inventory playbook.yml --ask-vault-pass`

The playbook installs Docker Engine, the Compose plugin, and `rsync`; syncs project files to `/opt/scalecart` (excluding `.git/`, local `.env`, `target/`, `ansible/group_vars/all.yml`, `ansible/inventory`, `*.log`, and `PRD_*.pdf`); writes `.env` (mode `0600`, from vault vars including `AI_ENABLED` and `SPRING_AI_OPENAI_API_KEY`); runs `docker compose up -d --build`; and waits for the gateway health endpoint.
