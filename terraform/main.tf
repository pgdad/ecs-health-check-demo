# ================================
# VPC and Networking Data Sources
# ================================

# Use the default VPC as requested
data "aws_vpc" "default" {
  default = true
}

# Get all subnets in the default VPC
data "aws_subnets" "default" {
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.default.id]
  }
}

# Get availability zones for the subnets
data "aws_subnet" "selected" {
  for_each = toset(data.aws_subnets.default.ids)
  id       = each.value
}

# Get the internet gateway
data "aws_internet_gateway" "default" {
  filter {
    name   = "attachment.vpc-id"
    values = [data.aws_vpc.default.id]
  }
}

# ================================
# ECR Repository
# ================================

resource "aws_ecr_repository" "app" {
  name                 = var.project_name
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }

  encryption_configuration {
    encryption_type = "AES256"
  }

  tags = {
    Name = "${var.project_name}-ecr"
  }
}

resource "aws_ecr_lifecycle_policy" "app" {
  repository = aws_ecr_repository.app.name

  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Keep last 10 images"
      selection = {
        tagStatus     = "any"
        countType     = "imageCountMoreThan"
        countNumber   = 10
      }
      action = {
        type = "expire"
      }
    }]
  })
}

# ================================
# AWS AppConfig Resources
# ================================

# AppConfig Application
resource "aws_appconfig_application" "main" {
  name        = var.project_name
  description = "ECS Health Check Demo Application Configuration"
}

# AppConfig Environment
resource "aws_appconfig_environment" "production" {
  name           = var.environment
  application_id = aws_appconfig_application.main.id
  description    = "Production environment"
}

# AppConfig Configuration Profile
resource "aws_appconfig_configuration_profile" "health_config" {
  application_id = aws_appconfig_application.main.id
  name           = "health-config"
  description    = "Health check configuration with AZ-specific settings"
  location_uri   = "hosted"

  type = "AWS.Freeform"
}

# AppConfig Hosted Configuration Version with AZ-specific configurations
resource "aws_appconfig_hosted_configuration_version" "health_config" {
  application_id           = aws_appconfig_application.main.id
  configuration_profile_id = aws_appconfig_configuration_profile.health_config.configuration_profile_id
  content_type             = "application/json"

  content = jsonencode({
    default = {
      keepaliveEnabled              = true
      readinessEnabled              = true
      databaseHealthEnabled         = true
      externalServiceHealthEnabled  = true
      simulateFailure               = false
      failureRate                   = 0.0
      responseDelay                 = 0
    }
    "us-east-2a" = {
      keepaliveEnabled              = true
      readinessEnabled              = true
      databaseHealthEnabled         = true
      externalServiceHealthEnabled  = true
      simulateFailure               = false
      failureRate                   = 0.0
      responseDelay                 = 0
    }
    "us-east-2b" = {
      keepaliveEnabled              = true
      readinessEnabled              = true
      databaseHealthEnabled         = true
      externalServiceHealthEnabled  = true
      simulateFailure               = false
      failureRate                   = 0.0
      responseDelay                 = 0
    }
    "us-east-2c" = {
      keepaliveEnabled              = true
      readinessEnabled              = true
      databaseHealthEnabled         = true
      externalServiceHealthEnabled  = true
      simulateFailure               = false
      failureRate                   = 0.0
      responseDelay                 = 0
    }
  })

  description = "Initial healthy configuration for all AZs"
}

# AppConfig Deployment Strategy
resource "aws_appconfig_deployment_strategy" "fast" {
  name                           = "${var.project_name}-fast-deployment"
  description                    = "Fast deployment strategy for quick updates"
  deployment_duration_in_minutes = 0
  growth_factor                  = 100
  replicate_to                   = "NONE"
  final_bake_time_in_minutes     = 0
}

# AppConfig Deployment
resource "aws_appconfig_deployment" "health_config" {
  application_id           = aws_appconfig_application.main.id
  configuration_profile_id = aws_appconfig_configuration_profile.health_config.configuration_profile_id
  configuration_version    = aws_appconfig_hosted_configuration_version.health_config.version_number
  deployment_strategy_id   = aws_appconfig_deployment_strategy.fast.id
  environment_id           = aws_appconfig_environment.production.environment_id
  description              = "Initial deployment of health configuration"
}

# ================================
# Security Groups
# ================================

# NLB Security Group (Layer 4)
resource "aws_security_group" "nlb" {
  name        = "${var.project_name}-nlb-sg"
  description = "Security group for Network Load Balancer"
  vpc_id      = data.aws_vpc.default.id

  # Allow HTTP from allowed CIDR
  ingress {
    description = "HTTP from allowed IP"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = [var.allowed_cidr]
  }

  egress {
    description = "All outbound traffic"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "${var.project_name}-nlb-sg"
  }
}

# ALB Security Group
resource "aws_security_group" "alb" {
  name        = "${var.project_name}-alb-sg"
  description = "Security group for Application Load Balancer"
  vpc_id      = data.aws_vpc.default.id

  # Allow HTTP from NLB
  ingress {
    description     = "HTTP from NLB"
    from_port       = 80
    to_port         = 80
    protocol        = "tcp"
    security_groups = [aws_security_group.nlb.id]
  }

  # Also allow from allowed CIDR for direct access (optional)
  ingress {
    description = "HTTP from allowed IP"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = [var.allowed_cidr]
  }

  egress {
    description = "All outbound traffic"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "${var.project_name}-alb-sg"
  }
}

# ECS Tasks Security Group
resource "aws_security_group" "ecs_tasks" {
  name        = "${var.project_name}-ecs-tasks-sg"
  description = "Security group for ECS tasks"
  vpc_id      = data.aws_vpc.default.id

  # Allow traffic from ALB
  ingress {
    description     = "HTTP from ALB"
    from_port       = var.container_port
    to_port         = var.container_port
    protocol        = "tcp"
    security_groups = [aws_security_group.alb.id]
  }

  egress {
    description = "All outbound traffic"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "${var.project_name}-ecs-tasks-sg"
  }
}

# ================================
# Application Load Balancer
# ================================

resource "aws_lb" "alb" {
  name               = "${var.project_name}-alb"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [aws_security_group.alb.id]
  subnets            = data.aws_subnets.default.ids

  enable_deletion_protection = false
  enable_http2              = true

  tags = {
    Name = "${var.project_name}-alb"
  }
}

resource "aws_lb_target_group" "app" {
  name        = "${var.project_name}-tg"
  port        = var.container_port
  protocol    = "HTTP"
  vpc_id      = data.aws_vpc.default.id
  target_type = "ip"

  health_check {
    enabled             = true
    healthy_threshold   = 2
    unhealthy_threshold = 3
    timeout             = 5
    interval            = 30
    path                = "/actuator/health/readiness"
    matcher             = "200"
  }

  deregistration_delay = 30

  tags = {
    Name = "${var.project_name}-tg"
  }
}

resource "aws_lb_listener" "http" {
  load_balancer_arn = aws_lb.alb.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.app.arn
  }
}

# ================================
# Network Load Balancer
# ================================

resource "aws_lb" "nlb" {
  name               = "${var.project_name}-nlb"
  internal           = false
  load_balancer_type = "network"
  subnets            = data.aws_subnets.default.ids

  enable_deletion_protection = false

  tags = {
    Name = "${var.project_name}-nlb"
  }
}

resource "aws_lb_target_group" "nlb_alb" {
  name        = "${var.project_name}-nlb-tg"
  port        = 80
  protocol    = "TCP"
  vpc_id      = data.aws_vpc.default.id
  target_type = "alb"

  health_check {
    enabled             = true
    healthy_threshold   = 2
    unhealthy_threshold = 2
    interval            = 30
    protocol            = "HTTP"
    path                = "/actuator/keepalive"
    matcher             = "200"
  }

  tags = {
    Name = "${var.project_name}-nlb-tg"
  }
}

# Attach ALB to NLB target group
resource "aws_lb_target_group_attachment" "nlb_to_alb" {
  target_group_arn = aws_lb_target_group.nlb_alb.arn
  target_id        = aws_lb.alb.arn
  port             = 80
}

resource "aws_lb_listener" "nlb_http" {
  load_balancer_arn = aws_lb.nlb.arn
  port              = 80
  protocol          = "TCP"

  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.nlb_alb.arn
  }
}

# ================================
# IAM Roles and Policies
# ================================

# ECS Task Execution Role
resource "aws_iam_role" "ecs_task_execution" {
  name = "${var.project_name}-ecs-task-execution-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Action = "sts:AssumeRole"
      Effect = "Allow"
      Principal = {
        Service = "ecs-tasks.amazonaws.com"
      }
    }]
  })

  tags = {
    Name = "${var.project_name}-ecs-task-execution-role"
  }
}

resource "aws_iam_role_policy_attachment" "ecs_task_execution" {
  role       = aws_iam_role.ecs_task_execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

# ECS Task Role (for AppConfig access)
resource "aws_iam_role" "ecs_task" {
  name = "${var.project_name}-ecs-task-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Action = "sts:AssumeRole"
      Effect = "Allow"
      Principal = {
        Service = "ecs-tasks.amazonaws.com"
      }
    }]
  })

  tags = {
    Name = "${var.project_name}-ecs-task-role"
  }
}

# AppConfig access policy for ECS tasks
resource "aws_iam_role_policy" "appconfig_access" {
  name = "${var.project_name}-appconfig-access"
  role = aws_iam_role.ecs_task.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Action = [
          "appconfig:GetLatestConfiguration",
          "appconfig:StartConfigurationSession"
        ]
        Resource = "*"
      }
    ]
  })
}

# ================================
# ECS Cluster
# ================================

resource "aws_ecs_cluster" "main" {
  name = var.project_name

  setting {
    name  = "containerInsights"
    value = "disabled"
  }

  tags = {
    Name = "${var.project_name}-cluster"
  }
}

# ================================
# CloudWatch Log Group
# ================================

resource "aws_cloudwatch_log_group" "app" {
  name              = "/ecs/${var.project_name}"
  retention_in_days = 7

  tags = {
    Name = "${var.project_name}-logs"
  }
}

# ================================
# ECS Task Definition
# ================================

resource "aws_ecs_task_definition" "app" {
  family                   = var.project_name
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = var.cpu
  memory                   = var.memory
  execution_role_arn       = aws_iam_role.ecs_task_execution.arn
  task_role_arn            = aws_iam_role.ecs_task.arn

  container_definitions = jsonencode([
    {
      name      = "app"
      image     = "${aws_ecr_repository.app.repository_url}:latest"
      cpu       = var.app_container_cpu
      memory    = var.app_container_memory
      essential = true

      portMappings = [{
        containerPort = var.container_port
        protocol      = "tcp"
      }]

      environment = [
        {
          name  = "APPCONFIG_AGENT_URL"
          value = "http://localhost:2772"
        },
        {
          name  = "APPCONFIG_APPLICATION"
          value = aws_appconfig_application.main.name
        },
        {
          name  = "APPCONFIG_ENVIRONMENT"
          value = aws_appconfig_environment.production.name
        },
        {
          name  = "APPCONFIG_CONFIGURATION"
          value = aws_appconfig_configuration_profile.health_config.name
        },
        {
          name  = "SPRING_PROFILES_ACTIVE"
          value = "ecs"
        }
      ]

      dependsOn = [{
        containerName = "appconfig-agent"
        condition     = "START"
      }]

      logConfiguration = {
        logDriver = "awslogs"
        options = {
          "awslogs-group"         = aws_cloudwatch_log_group.app.name
          "awslogs-region"        = var.aws_region
          "awslogs-stream-prefix" = "app"
        }
      }

      healthCheck = {
        command     = ["CMD-SHELL", "curl -f http://localhost:${var.container_port}/actuator/keepalive || exit 1"]
        interval    = 30
        timeout     = 5
        retries     = 3
        startPeriod = 60
      }
    },
    {
      name      = "appconfig-agent"
      image     = "public.ecr.aws/aws-appconfig/aws-appconfig-agent:2.x"
      cpu       = var.appconfig_agent_cpu
      memory    = var.appconfig_agent_memory
      essential = true

      portMappings = [{
        containerPort = 2772
        protocol      = "tcp"
      }]

      logConfiguration = {
        logDriver = "awslogs"
        options = {
          "awslogs-group"         = aws_cloudwatch_log_group.app.name
          "awslogs-region"        = var.aws_region
          "awslogs-stream-prefix" = "appconfig-agent"
        }
      }
    }
  ])

  tags = {
    Name = "${var.project_name}-task-definition"
  }
}

# ================================
# ECS Service
# ================================

resource "aws_ecs_service" "app" {
  name            = var.project_name
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.app.arn
  desired_count   = var.desired_count
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = data.aws_subnets.default.ids
    security_groups  = [aws_security_group.ecs_tasks.id]
    assign_public_ip = true
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.app.arn
    container_name   = "app"
    container_port   = var.container_port
  }

  # Spread tasks across availability zones
  ordered_placement_strategy {
    type  = "spread"
    field = "attribute:ecs.availability-zone"
  }

  health_check_grace_period_seconds = 60

  depends_on = [
    aws_lb_listener.http,
    aws_iam_role_policy.appconfig_access
  ]

  tags = {
    Name = "${var.project_name}-service"
  }
}
