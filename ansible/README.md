# Ansible deployment

Deploys ScaleCart to an Ubuntu host with Docker Compose.

1. Copy `inventory.example` to `inventory` and set your host.
2. Copy `group_vars/all.yml.example` to `group_vars/all.yml`, set real secrets, then encrypt it: `ansible-vault encrypt group_vars/all.yml`
3. Run: `ansible-playbook -i inventory playbook.yml --ask-vault-pass`

The playbook installs Docker Engine + Compose plugin, copies the project to `/opt/scalecart`, writes `.env` (mode 0600, from vault vars), runs `docker compose up -d --build`, and waits for the gateway health endpoint.
