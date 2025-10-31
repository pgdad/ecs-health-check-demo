# ECS Health Check Demo Application - Implementation Plan

## 1. Application Overview

**Purpose:** A Spring Boot REST API application that demonstrates and tests various AWS ECS Fargate health check mechanisms with AWS AppConfig integration and AZ-specific configuration.

**Technology Stack:**
- **Backend:** Java 21 with Spring Boot 3.x
- **Framework:** Spring Web, Spring Boot Actuator, Spring Cloud (for @RefreshScope)
- **Build Tool:** Maven
- **Output Format:** JSON only (no UI)
- **Testing:** JUnit 5 (Jupiter)
- **Container:** Docker with Eclipse Temurin 21 JRE
- **Logging:** Standard Spring Boot logging (Logback)
- **Infrastructure:** AWS ECS Fargate, NLB, ALB, AppConfig, Terraform
- **Region:** us-east-1
- **AWS Profile:** adfs

---

## 2. Infrastructure Architecture

```
Internet (75.188.88.158/32)
    │
    ▼
┌─────────────────────────────────┐
│ Network Load Balancer (NLB)    │
│ - Internet-facing               │
│ - Public subnets (existing VPC) │
│ - Health Check: TCP/HTTP to ALB │
└─────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────┐
│ Application Load Balancer (ALB)    │
│ - Security Group: 75.188.88.158/32 │
│ - Health Check: /actuator/health/  │
│   readiness → ECS                   │
└─────────────────────────────────────┘
    │
    ▼
┌───────────────────────────────────────────────┐
│ ECS Fargate Tasks (Multi-AZ: 1a, 1b, 1c)    │
│ - awsvpc mode                                 │
│ - 2 containers per task:                      │
│   1. Spring Boot App (port 8080)              │
│      Container Health: /actuator/keepalive    │
│   2. AppConfig Agent (port 2772)              │
│                                               │
│ AZ Detection: ECS_CONTAINER_METADATA_URI_V4  │
└───────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────┐
│ AWS AppConfig Service           │
│ - AZ-specific configuration     │
│ - Default fallback config       │
│ - 30-second refresh cycle       │
└─────────────────────────────────┘
```

---

## 3. Health Check Strategy (Three Layers)

### Layer 1: NLB → ALB Health Check
- **Type:** HTTP
- **Target:** `/actuator/health`
- **Interval:** 30 seconds
- **Healthy/Unhealthy Threshold:** 3/3
- **Timeout:** 10 seconds

### Layer 2: ALB → ECS Tasks Health Check
- **Type:** HTTP
- **Path:** `/actuator/health/readiness`
- **Port:** 8080
- **Interval:** 30 seconds
- **Timeout:** 5 seconds
- **Healthy/Unhealthy Threshold:** 2/2
- **Success Codes:** 200

### Layer 3: ECS Container Health Check
- **Type:** Docker HEALTHCHECK
- **Command:** `curl -f http://localhost:8080/actuator/keepalive || exit 1`
- **Interval:** 30 seconds
- **Timeout:** 5 seconds
- **Retries:** 3
- **Start Period:** 60 seconds

---

## 4. AppConfig Integration - AZ-Specific

### Configuration Structure

```json
{
  "default": {
    "keepaliveEnabled": true,
    "readinessEnabled": true,
    "databaseHealthEnabled": true,
    "externalServiceHealthEnabled": true,
    "simulateFailure": false,
    "failureRate": 0.0,
    "responseDelay": 0
  },
  "us-east-1a": {
    "keepaliveEnabled": true,
    "readinessEnabled": false,
    "databaseHealthEnabled": false,
    "externalServiceHealthEnabled": false,
    "simulateFailure": true,
    "failureRate": 0.5,
    "responseDelay": 5000
  },
  "us-east-1b": {
    "keepaliveEnabled": true,
    "readinessEnabled": true,
    "databaseHealthEnabled": true,
    "externalServiceHealthEnabled": true,
    "simulateFailure": false,
    "failureRate": 0.0,
    "responseDelay": 0
  },
  "us-east-1c": {
    "keepaliveEnabled": true,
    "readinessEnabled": true,
    "databaseHealthEnabled": true,
    "externalServiceHealthEnabled": true,
    "simulateFailure": false,
    "failureRate": 0.0,
    "responseDelay": 0
  },
  "lastUpdated": "2025-10-31T18:00:00Z"
}
```

### Configuration Flow

1. Task starts in specific AZ (detected via ECS metadata)
2. AppConfig Agent polls AWS AppConfig service (every 20s)
3. Spring Boot app polls AppConfig Agent (every 30s)
4. App extracts AZ from ECS metadata
5. App selects AZ-specific config or falls back to "default"
6. @RefreshScope triggers Spring context refresh
7. Health indicators use updated configuration

---

## 5. Core Features

### 5.1 Primary Health Check Endpoints

| Endpoint | Purpose | Used By |
|----------|---------|---------|
| `/actuator/keepalive` | Simple liveness check | Container health check |
| `/actuator/health/readiness` | Readiness check | ALB health check |
| `/actuator/health` | Overall health | NLB health check |
| `/actuator/health/liveness` | Alternative liveness | Optional |

### 5.2 API Endpoints

**Information:**
- `GET /api/info` - Application and ECS metadata
- `GET /api/info/ecs` - ECS metadata only
- `GET /api/info/health-config` - Health check configuration

**AppConfig:**
- `GET /api/appconfig/current` - Current configuration with AZ info
- `POST /api/appconfig/refresh` - Manually trigger refresh

**Control (Testing):**
- `POST /api/control/readiness?enabled=true/false` - Toggle readiness
- `POST /api/control/liveness?enabled=true/false` - Toggle liveness
- `POST /api/control/simulate-failure?enabled=true&rate=0.3` - Simulate failures
- `POST /api/control/response-delay?milliseconds=5000` - Add delay
- `POST /api/control/scenario/{name}` - Run test scenario
- `POST /api/control/reset` - Reset all simulations
- `GET /api/control/status` - Get control settings

**Metrics:**
- `GET /api/metrics/health-checks` - Health check statistics
- `GET /api/metrics/summary` - Overall metrics

**Health Demo:**
- `GET /api/health-demo/simple` - Always 200 OK
- `GET /api/health-demo/deep` - Deep health check
- `GET /api/health-demo/slow?delay=5000` - Delayed response
- `GET /api/health-demo/random?failureRate=0.3` - Random failures
- `GET /api/health-demo/unhealthy` - Always 503

---

## 6. Spring Boot Application Structure

```
src/
├── main/
│   ├── java/
│   │   └── com/demo/ecshealthcheck/
│   │       ├── EcsHealthCheckApplication.java (@EnableScheduling)
│   │       │
│   │       ├── actuator/
│   │       │   └── KeepAliveEndpoint.java (Custom @Endpoint)
│   │       │
│   │       ├── config/
│   │       │   ├── ActuatorConfig.java
│   │       │   ├── AppConfigProperties.java (@RefreshScope)
│   │       │   ├── HealthCheckConfig.java
│   │       │   └── MetricsConfig.java
│   │       │
│   │       ├── controller/
│   │       │   ├── InfoController.java
│   │       │   ├── HealthDemoController.java
│   │       │   ├── ControlController.java
│   │       │   ├── MetricsController.java
│   │       │   └── AppConfigController.java
│   │       │
│   │       ├── health/
│   │       │   ├── CustomLivenessHealthIndicator.java
│   │       │   ├── CustomReadinessHealthIndicator.java (AZ-aware)
│   │       │   ├── SimulatedDatabaseHealthIndicator.java
│   │       │   ├── SimulatedExternalServiceHealthIndicator.java
│   │       │   └── ControllableHealthIndicator.java
│   │       │
│   │       ├── service/
│   │       │   ├── AppConfigService.java (@Scheduled polling)
│   │       │   ├── EcsMetadataService.java (AZ detection)
│   │       │   ├── HealthCheckService.java
│   │       │   ├── ControlService.java
│   │       │   ├── MetadataService.java
│   │       │   ├── MetricsService.java
│   │       │   └── ScenarioService.java
│   │       │
│   │       ├── model/
│   │       │   ├── ApplicationInfo.java
│   │       │   ├── EcsMetadata.java
│   │       │   ├── HealthCheckConfiguration.java
│   │       │   ├── ControlSettings.java
│   │       │   ├── HealthCheckMetrics.java
│   │       │   └── ScenarioConfig.java
│   │       │
│   │       └── util/
│   │           ├── HealthCheckSimulator.java
│   │           └── MetricsCollector.java
│   │
│   └── resources/
│       ├── application.yml
│       ├── application-local.yml
│       └── application-ecs.yml
│
└── test/
    └── java/
        └── com/demo/ecshealthcheck/
            ├── EcsHealthCheckApplicationTests.java
            ├── actuator/
            │   └── KeepAliveEndpointTest.java
            ├── config/
            │   └── AppConfigPropertiesTest.java
            ├── health/
            │   ├── CustomLivenessHealthIndicatorTest.java
            │   ├── CustomReadinessHealthIndicatorTest.java
            │   ├── SimulatedDatabaseHealthIndicatorTest.java
            │   ├── SimulatedExternalServiceHealthIndicatorTest.java
            │   └── ControllableHealthIndicatorTest.java
            ├── controller/
            │   ├── InfoControllerTest.java
            │   ├── HealthDemoControllerTest.java
            │   ├── ControlControllerTest.java
            │   ├── MetricsControllerTest.java
            │   └── AppConfigControllerTest.java
            └── service/
                ├── AppConfigServiceTest.java
                ├── EcsMetadataServiceTest.java
                ├── HealthCheckServiceTest.java
                ├── ControlServiceTest.java
                └── ScenarioServiceTest.java
```

---

## 7. Terraform Module Structure

```
terraform/
├── modules/
│   ├── vpc-lookup/          # Query existing VPC/subnets (multi-AZ)
│   ├── security-groups/     # ALB and ECS security groups (IP restricted)
│   ├── nlb/                 # Network Load Balancer
│   ├── alb/                 # Application Load Balancer
│   ├── ecr/                 # ECR repository
│   ├── ecs-cluster/         # ECS Cluster
│   ├── ecs-task-definition/ # Task definition with AppConfig Agent
│   ├── ecs-service/         # ECS Fargate service (multi-AZ)
│   ├── iam/                 # IAM roles and policies (AppConfig access)
│   ├── appconfig/           # AppConfig resources
│   │   └── hosted-configurations/
│   │       ├── health-config-healthy.json
│   │       ├── health-config-az1a-down.json
│   │       ├── health-config-rolling.json
│   │       └── health-config-default-only.json
│   ├── cloudwatch/          # CloudWatch logs and alarms
│   └── vpc-endpoints/       # VPC endpoints (optional)
│
└── environments/
    ├── demo-basic/
    │   ├── main.tf
    │   ├── variables.tf
    │   ├── terraform.tfvars
    │   └── outputs.tf
    └── demo-advanced/
```

---

## 8. Key Configuration Values

### Infrastructure
- **AWS Region:** us-east-1
- **AWS Profile:** adfs
- **VPC:** Use existing default VPC
- **Subnets:** Use existing subnets (multi-AZ)
- **Allowed IP:** 75.188.88.158/32
- **Task Count:** 3 (one per AZ: 1a, 1b, 1c)
- **Task CPU:** 512
- **Task Memory:** 1024 MB

### Application
- **Java Version:** 21
- **Spring Boot Version:** 3.2.x
- **Application Port:** 8080
- **AppConfig Agent Port:** 2772
- **Polling Interval:** 30 seconds

### Health Checks
- **Container:** `/actuator/keepalive` every 30s
- **ALB:** `/actuator/health/readiness` every 30s
- **NLB:** `/actuator/health` every 30s

---

## 9. Implementation Phases

### Phase 1: Foundation (MVP)
**Goal:** Basic Spring Boot REST API with actuator health checks

**Tasks:**
- [ ] Create Spring Boot project with Maven
- [ ] Configure Java 21 and Spring Boot 3.2.x
- [ ] Implement basic REST controllers (InfoController)
- [ ] Configure Spring Boot Actuator
- [ ] Create custom KeepAliveEndpoint
- [ ] Basic health indicators (liveness, readiness)
- [ ] Dockerfile with health check
- [ ] Local testing with Docker
- [ ] Basic Terraform: ECR repository

**Deliverables:**
- Working Spring Boot app returning JSON
- Actuator endpoints: `/actuator/health`, `/actuator/keepalive`
- Docker image builds successfully
- Can run locally

**Milestone Commit:** "Phase 1: Basic Spring Boot app with health endpoints"

---

### Phase 2: Custom Health Indicators + AppConfig
**Goal:** Implement custom health indicators with AppConfig integration

**Tasks:**
- [ ] Add Spring Cloud dependencies for @RefreshScope
- [ ] Create AppConfigProperties with @RefreshScope
- [ ] Create EcsMetadataService (AZ detection)
- [ ] Create AppConfigService with @Scheduled polling
- [ ] Enable @EnableScheduling in main application
- [ ] Create CustomLivenessHealthIndicator
- [ ] Create CustomReadinessHealthIndicator (AZ-aware)
- [ ] Create SimulatedDatabaseHealthIndicator
- [ ] Create SimulatedExternalServiceHealthIndicator
- [ ] Configure health groups (liveness, readiness)
- [ ] Write JUnit 5 tests for all health indicators
- [ ] Write tests for AppConfig components
- [ ] Create AppConfigController
- [ ] Test with mock AppConfig agent locally

**Deliverables:**
- 5 custom health indicators with tests
- AppConfig integration working
- AZ-specific configuration support
- 100% test coverage for health indicators

**Milestone Commit:** "Phase 2: Custom health indicators with AZ-aware AppConfig"

---

### Phase 3: Control API & Simulation
**Goal:** Interactive control for simulating various health scenarios

**Tasks:**
- [ ] Implement ControlController with all endpoints
- [ ] Implement ControlService
- [ ] Implement HealthCheckSimulator
- [ ] Implement ScenarioService with 8 scenarios
- [ ] Failure simulation logic
- [ ] Delay simulation logic
- [ ] Memory pressure simulation
- [ ] Implement MetricsService
- [ ] Implement MetricsController
- [ ] Write JUnit tests for controllers and services
- [ ] Add metrics collection

**Deliverables:**
- Full control API working
- All test scenarios implemented
- Metrics collection
- Controller/Service tests passing

**Milestone Commit:** "Phase 3: Control API and simulation features"

---

### Phase 4: Terraform Infrastructure
**Goal:** Complete AWS infrastructure for multi-AZ deployment

**Tasks:**
- [ ] Create vpc-lookup module (multi-AZ)
- [ ] Create security-groups module (IP restricted)
- [ ] Create nlb module
- [ ] Create alb module
- [ ] Create ecr module
- [ ] Create ecs-cluster module
- [ ] Create ecs-task-definition module (with AppConfig Agent)
- [ ] Create ecs-service module (multi-AZ)
- [ ] Create iam module (AppConfig permissions)
- [ ] Create appconfig module with hosted configs
- [ ] Create cloudwatch module
- [ ] Create demo-basic environment
- [ ] Create vpc-endpoints module (optional)
- [ ] Write build-and-push script
- [ ] Write deployment script

**Deliverables:**
- Modular Terraform code
- Multi-AZ deployment working
- NLB → ALB → ECS chain
- AppConfig provisioned
- IP restriction working

**Milestone Commit:** "Phase 4: Complete Terraform infrastructure with multi-AZ"

---

### Phase 5: Documentation & Polish
**Goal:** Complete documentation and final polish

**Tasks:**
- [ ] Write comprehensive README.md
- [ ] Document AppConfig integration
- [ ] Document AZ-specific configuration
- [ ] Document health check layers
- [ ] Create architecture diagrams
- [ ] Write deployment guide
- [ ] Write troubleshooting guide
- [ ] Document all API endpoints
- [ ] Document test scenarios
- [ ] Add example curl commands
- [ ] Environment variables reference
- [ ] Code cleanup and JavaDoc
- [ ] Final testing

**Deliverables:**
- Complete documentation
- Deployment runbook
- Troubleshooting guide
- Clean, well-commented code

**Milestone Commit:** "Phase 5: Documentation and final polish"

---

## 10. Success Criteria

### Functional Requirements
- ✅ Spring Boot app runs on ECS Fargate in 3 AZs
- ✅ Three-layer health checks working (NLB, ALB, Container)
- ✅ AppConfig integration with 30-second refresh
- ✅ AZ-specific configuration with default fallback
- ✅ Interactive control panel for simulation
- ✅ All test scenarios working
- ✅ Access restricted to 75.188.88.158/32

### Technical Requirements
- ✅ Java 21 with Spring Boot 3.2.x
- ✅ Maven build system
- ✅ Docker multi-stage build
- ✅ JUnit 5 tests with >80% coverage
- ✅ JSON-only API responses
- ✅ Standard logging
- ✅ Uses existing VPC/subnets
- ✅ Multi-AZ deployment (1a, 1b, 1c)

### Infrastructure Requirements
- ✅ NLB → ALB → ECS architecture
- ✅ AppConfig Agent sidecar
- ✅ Proper IAM roles and policies
- ✅ Security groups configured
- ✅ CloudWatch logging
- ✅ No new VPC/NAT Gateway

### Documentation Requirements
- ✅ Comprehensive README
- ✅ API endpoint documentation
- ✅ Terraform documentation
- ✅ Deployment guide
- ✅ Architecture diagram

---

## 11. Test Scenarios

1. **Healthy** - All health checks pass in all AZs
2. **AZ-Specific Failure** - us-east-1a unhealthy, others healthy
3. **Rolling Failure** - Different configs per AZ
4. **Default Fallback** - No AZ-specific config, uses default
5. **Slow Startup** - Test start period/grace period
6. **Intermittent Failures** - Random failures to test thresholds
7. **Graceful Shutdown** - Test deregistration delay
8. **Configuration Update** - Live AppConfig update

---

## 12. Key Design Decisions

1. **No UI:** JSON API only for simplicity
2. **Multi-AZ:** 3 tasks across 3 AZs for high availability demo
3. **IP Restriction:** Security group at ALB level (NLB preserves source IP)
4. **AppConfig Agent:** Sidecar pattern for configuration management
5. **@RefreshScope:** Enable live configuration updates without restart
6. **AZ Detection:** ECS metadata service for AZ awareness
7. **Default Fallback:** Graceful degradation when AZ config missing
8. **Three Health Layers:** Defense-in-depth health monitoring
9. **Existing Infrastructure:** Use default VPC to minimize cost
10. **Terraform Modules:** Reusable, composable infrastructure

---

## 13. Development Workflow

1. **Local Development:**
   - Run with `mvn spring-boot:run`
   - Mock AppConfig agent for testing
   - Use `application-local.yml` profile

2. **Docker Testing:**
   - Build: `docker build -t ecs-health-check-demo .`
   - Run: `docker run -p 8080:8080 ecs-health-check-demo`
   - Test health: `curl http://localhost:8080/actuator/health`

3. **AWS Deployment:**
   - Build and push: `./scripts/build-and-push.sh`
   - Deploy infrastructure: `cd terraform/environments/demo-basic && terraform apply`
   - Test: `curl http://$NLB_DNS/api/info`

4. **Configuration Updates:**
   - Create new hosted config version
   - Deploy via AWS CLI
   - Wait 30-60 seconds for propagation
   - Verify: `curl http://$NLB_DNS/api/appconfig/current`

---

## 14. Monitoring and Observability

- **CloudWatch Logs:** Application and AppConfig Agent logs
- **CloudWatch Alarms:** Unhealthy targets at each layer
- **Health Check Metrics:** Success/failure rates
- **ECS Service Metrics:** Task count, CPU, memory
- **ALB Metrics:** Target health, request count
- **NLB Metrics:** Active connections, processed bytes

---

## 15. Security Considerations

- **IP Restriction:** Access limited to 75.188.88.158/32
- **Security Groups:** Least privilege networking
- **IAM Roles:** Minimal permissions for AppConfig
- **No Secrets in Code:** Use environment variables
- **Container Security:** Run as non-root user
- **VPC Endpoints:** Optional for private AWS service access

---

## End of Plan

This plan serves as the complete specification for implementing the ECS Health Check Demo Application. All features, architecture decisions, and implementation details are documented above.
