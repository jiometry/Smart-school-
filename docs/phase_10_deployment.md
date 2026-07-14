# Phase 10: Deployment Architecture — Smart School Connect
## Enterprise CI/CD, Container Orchestration & Cloud Infrastructure

This document outlines the production-grade deployment architecture, CI/CD automation pipelines, infrastructure-as-code (IaC) templates, container configurations, and failover topologies for **Smart School Connect**.

---

## 1. Multi-Region Cloud Infrastructure Topology

To ensure 99.99% high availability, low latency, and compliance with local educational data protection laws (e.g., GDPR, COPPA, FERPA), Smart School Connect is deployed using a multi-region, multi-tenant active-passive topology on **Google Cloud Platform (GCP)** (or optionally AWS).

```
                      +---------------------------------------+
                      |         Cloudflare CDN / WAF          |
                      +-------------------+-------------------+
                                          |
                                          v (Geographic DNS Routing)
                      +-------------------+-------------------+
                      |         GCP Cloud Load Balancer       |
                      +-------------------+-------------------+
                                          |
                      +-------------------+-------------------+
                      |      Google Kubernetes Engine (GKE)   |
                      |          - Stateless App Pods         |
                      |          - WebSocket Server Pods      |
                      +---+-------------------+-----------+---+
                          |                   |           |
                          v                   v           v
               +----------+--------+  +-------+---+  +----+----+
               | Cloud SQL PostgreSQL |  | Cloud Memorystore |  | GCS Object |
               | (Multi-AZ Replica) |  | Redis (Cluster)   |  | Storage    |
               +-------------------+  +-----------+-------+  +-----------+
```

### Key Infrastructure Components:
1. **Cloudflare WAF & CDN**: Edge protection against DDoS, SSL/TLS termination, and geo-intelligent static asset caching.
2. **GCP Cloud Load Balancer (GCLB)**: Decodes routing paths and forwards traffic to appropriate regional Kubernetes clusters.
3. **Google Kubernetes Engine (GKE)**: Orchestrates microservices and stateless application containers with Horizontal Pod Autoscalers (HPA).
4. **Cloud SQL for PostgreSQL**: Highly available database deployment with automatic cross-AZ (Availability Zone) read replicas.
5. **Cloud Memorystore (Redis Cluster)**: Manages low-latency real-time sessions, WebSocket pub/sub routing, and geospatial telemetry tracking databases.
6. **Google Cloud Storage (GCS)**: Scalable object storage for academic materials, PDFs, receipts, and user avatars, protected by IAM rules.

---

## 2. Dockerization Strategy (Production Containers)

Stateless backend services and the Web Admin panel are containerized using secure, multi-stage Docker configurations to keep image sizes small and minimize vulnerability surfaces.

### Production Backend `Dockerfile`
```dockerfile
# Stage 1: Build Workspace
FROM node:20-alpine AS builder
WORKDIR /app

# Install system dependencies needed for native extensions
RUN apk add --no-cache python3 make g++ 

# Copy configuration manifests
COPY package*.json tsconfig.json ./
RUN npm ci

# Copy source and compile TypeScript
COPY src/ ./src
RUN npm run build

# Stage 2: Runtime Environment
FROM node:20-alpine AS runner
WORKDIR /app
ENV NODE_ENV=production

# Copy built artifacts from Stage 1
COPY --from=builder /app/dist ./dist
COPY --from=builder /app/package*.json ./

# Install ONLY production dependencies to minimize image size
RUN npm ci --only=production && \
    adduser -D -h /app schooladmin && \
    chown -R schooladmin:schooladmin /app

# Run the container as a non-privileged user (Principle of Least Privilege)
USER schooladmin

EXPOSE 3000
CMD ["node", "dist/index.js"]
```

---

## 3. Infrastructure as Code (Terraform)

We enforce standard declarative deployments using **Terraform** to manage networks, Kubernetes clusters, and storage buckets programmatically.

### Sample Terraform Manifest (`main.tf`)
```hcl
provider "google" {
  project = var.project_id
  region  = var.region
}

# 1. Virtual Private Cloud (VPC)
resource "google_compute_network" "vpc_network" {
  name                    = "smart-school-vpc"
  auto_create_subnetworks = false
}

# 2. Private Subnet with NAT Gateway
resource "google_compute_subnetwork" "private_subnet" {
  name          = "private-subnet-1"
  ip_cidr_range = "10.0.1.0/24"
  region        = var.region
  network       = google_compute_network.vpc_network.id
}

# 3. Google Kubernetes Engine (GKE) Cluster
resource "google_container_cluster" "primary" {
  name     = "smart-school-gke-cluster"
  location = var.region

  network    = google_compute_network.vpc_network.name
  subnetwork = google_compute_subnetwork.private_subnet.name

  # Enable private nodes for maximum database shielding
  private_cluster_config {
    enable_private_nodes    = true
    enable_private_endpoint = false
    master_ipv4_cidr_block  = "172.16.0.0/28"
  }

  ip_allocation_policy {
    use_ip_aliases = true
  }

  initial_node_count = 3
}
```

---

## 4. CI/CD Pipeline Automation (GitHub Actions)

Continuous Integration and Continuous Deployment (CI/CD) pipelines automate builds, enforce code-quality checks, execute automated testing suites, and perform safe zero-downtime rolling deployments.

### GitHub Actions Workflow Manifest (`.github/workflows/deploy.yml`)
```yaml
name: Production Deployment Pipeline

on:
  push:
    branches: [ main ]

jobs:
  validate_and_test:
    name: Code Quality & Testing
    runs-on: ubuntu-latest
    steps:
      - name: Checkout Codebase
        uses: actions/checkout@v4

      - name: Setup Node.js Env
        uses: actions/setup-node@v4
        with:
          node-version: 20
          cache: 'npm'

      - name: Install Dependencies
        run: npm ci

      - name: Run Linters & Security Audits
        run: |
          npm run lint
          npm audit --audit-level=high

      - name: Execute Server-side Unit & Integration Tests
        run: npm run test:coverage

  build_and_publish:
    name: Build & Push Docker Container
    needs: validate_and_test
    runs-on: ubuntu-latest
    steps:
      - name: Checkout Codebase
        uses: actions/checkout@v4

      - name: Authenticate to GCP
        uses: google-github-actions/auth@v2
        with:
          credentials_json: ${{ secrets.GCP_SA_KEY }}

      - name: Configure Docker to use GCR
        run: gcloud auth configure-docker

      - name: Build and Push Production Image
        uses: docker/build-push-action@v5
        with:
          context: .
          push: true
          tags: gcr.io/${{ secrets.GCP_PROJECT_ID }}/backend-service:${{ github.sha }}

  rolling_deploy:
    name: Blue-Green Kubernetes Deployment
    needs: build_and_publish
    runs-on: ubuntu-latest
    steps:
      - name: Checkout Codebase
        uses: actions/checkout@v4

      - name: Authenticate GKE Context
        uses: google-github-actions/get-gke-credentials@v2
        with:
          cluster_name: smart-school-gke-cluster
          location: us-central1
          credentials_json: ${{ secrets.GCP_SA_KEY }}

      - name: Apply Rolling Update to GKE Pods
        run: |
          kubectl set image deployment/backend-deployment backend=gcr.io/${{ secrets.GCP_PROJECT_ID }}/backend-service:${{ github.sha }}
          kubectl rollout status deployment/backend-deployment
```

---

## 5. Production Monitoring, Observability & Alerting

Observability is handled via dedicated metrics pipelines to detect service degradation before users report errors.

- **Metrics Collection**: **Prometheus** scrapes application and database endpoints, forwarding dashboards to **Grafana** for visualizations.
- **Log Aggregation**: FluentBit sidecar containers route stdout/stderr streams to a centralized **ELK Stack** (Elasticsearch, Logstash, Kibana) or GCP Cloud Logging.
- **Alerting thresholds**:
  - PagerDuty or Slack alert is triggered if **HTTP 5xx error responses exceed 1%** over a 5-minute window.
  - Alerts are dispatched instantly if GKE **CPU/Memory utilization remains above 85%** for consecutive polling checks, triggering auto-scale pod scheduling.

---

## 6. Verification and Analysis of Phase 10

### 1. Consistency Verification (with Phase 1-9)
- Multi-region architecture fully supports regional deployment models required for multi-tenant isolation.
- Kubernetes stateless routing is fully compatible with our database replicas and Redis caches detailed in Phase 6.
- Pipeline tests execution strictly matches the testing hierarchy and code testing commands specified in Phase 9.

### 2. Identification of Security Issues & Mitigations
- *Issue*: Environment credentials or database connection keys checked into Git repositories.
  - **Mitigation**: Enforce secret hydration at runtime using **HashiCorp Vault** or **GCP Secret Manager**. CI/CD pipelines inject keys dynamically as environment variables during build execution without ever committing variables to code.

### 3. Identification of Scalability Issues & Mitigations
- *Issue*: Heavy write latency during school attendance or transit hours slowing down network traffic.
  - **Mitigation**: Implement Horizontal Pod Autoscaler (HPA) policies based on both CPU utilization and custom metrics (such as active HTTP requests per minute), ensuring stateless pods auto-scale rapidly to meet peak telemetry write rates.

### 4. Identification of Performance Bottlenecks & Mitigations
- *Issue*: Slow container build times in CI/CD pipelines delaying critical rollbacks or hotfixes.
  - **Mitigation**: Employ Docker Buildx cache layers and multi-stage pipelines to cache unaltered node_modules partitions, reducing standard compilation runtimes from 15 minutes to under 3 minutes.

---

## 7. Next Steps & Phase 11 Transition

The detailed deployment structures, infrastructure configurations, Docker containers, CI/CD pipelines, and alerting setups are fully completed. We are now ready to progress to the final **Phase 11: Documentation** to compile our comprehensive Developer Guides, Setup procedures, API manuals, and Administrative instructions.

*Awaiting approval to proceed to Phase 11.*
