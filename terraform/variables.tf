variable "aws_region" {
  description = "AWS region for resources"
  type        = string
  default     = "us-east-2"
}

variable "environment" {
  description = "Environment name"
  type        = string
  default     = "production"
}

variable "project_name" {
  description = "Project name for resource naming"
  type        = string
  default     = "ecs-health-check-demo"
}

variable "allowed_cidr" {
  description = "CIDR block allowed to access the application"
  type        = string
  default     = "75.188.88.158/32"
}

variable "container_port" {
  description = "Port the container listens on"
  type        = number
  default     = 8080
}

variable "desired_count" {
  description = "Desired number of ECS tasks"
  type        = number
  default     = 3
}

variable "cpu" {
  description = "CPU units for the task"
  type        = number
  default     = 512
}

variable "memory" {
  description = "Memory in MB for the task"
  type        = number
  default     = 1024
}

variable "app_container_cpu" {
  description = "CPU units for the application container"
  type        = number
  default     = 256
}

variable "app_container_memory" {
  description = "Memory in MB for the application container"
  type        = number
  default     = 512
}

variable "appconfig_agent_cpu" {
  description = "CPU units for the AppConfig agent container"
  type        = number
  default     = 256
}

variable "appconfig_agent_memory" {
  description = "Memory in MB for the AppConfig agent container"
  type        = number
  default     = 512
}

variable "min_healthy_targets" {
  description = "Minimum number of healthy targets required"
  type        = number
  default     = 2
}

variable "response_time_threshold" {
  description = "Maximum acceptable target response time in seconds"
  type        = number
  default     = 2.0
}

variable "nlb_max_active_flows" {
  description = "Maximum number of active flows before triggering alarm"
  type        = number
  default     = 10000
}

variable "nlb_min_processed_bytes" {
  description = "Minimum processed bytes over 5 minutes before triggering alarm"
  type        = number
  default     = 1000
}
