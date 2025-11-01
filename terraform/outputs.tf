output "vpc_id" {
  description = "ID of the VPC"
  value       = data.aws_vpc.default.id
}

output "subnet_ids" {
  description = "IDs of the subnets"
  value       = data.aws_subnets.default.ids
}

output "ecr_repository_url" {
  description = "URL of the ECR repository"
  value       = aws_ecr_repository.app.repository_url
}

output "nlb_dns_name" {
  description = "DNS name of the Network Load Balancer"
  value       = aws_lb.nlb.dns_name
}

output "nlb_url" {
  description = "URL of the Network Load Balancer"
  value       = "http://${aws_lb.nlb.dns_name}"
}

output "alb_dns_name" {
  description = "DNS name of the Application Load Balancer"
  value       = aws_lb.alb.dns_name
}

output "alb_url" {
  description = "URL of the Application Load Balancer"
  value       = "http://${aws_lb.alb.dns_name}"
}

output "ecs_cluster_name" {
  description = "Name of the ECS cluster"
  value       = aws_ecs_cluster.main.name
}

output "ecs_service_name" {
  description = "Name of the ECS service"
  value       = aws_ecs_service.app.name
}

output "appconfig_application_id" {
  description = "ID of the AppConfig application"
  value       = aws_appconfig_application.main.id
}

output "appconfig_environment_id" {
  description = "ID of the AppConfig environment"
  value       = aws_appconfig_environment.production.environment_id
}

output "appconfig_configuration_profile_id" {
  description = "ID of the AppConfig configuration profile"
  value       = aws_appconfig_configuration_profile.health_config.configuration_profile_id
}

output "cloudwatch_log_group" {
  description = "Name of the CloudWatch log group"
  value       = aws_cloudwatch_log_group.app.name
}

output "test_commands" {
  description = "Commands to test the application"
  value = {
    nlb_keepalive    = "curl http://${aws_lb.nlb.dns_name}/actuator/keepalive"
    nlb_health       = "curl http://${aws_lb.nlb.dns_name}/actuator/health"
    nlb_scenarios    = "curl http://${aws_lb.nlb.dns_name}/api/control/scenarios"
    alb_keepalive    = "curl http://${aws_lb.alb.dns_name}/actuator/keepalive"
    alb_health       = "curl http://${aws_lb.alb.dns_name}/actuator/health"
    view_logs        = "aws logs tail /ecs/${var.project_name} --follow --region ${var.aws_region}"
  }
}

output "sns_topic_arn" {
  description = "ARN of the SNS topic for CloudWatch alarms"
  value       = aws_sns_topic.alb_alarms.arn
}

output "cloudwatch_dashboard_name" {
  description = "Name of the CloudWatch dashboard"
  value       = aws_cloudwatch_dashboard.alb_monitoring.dashboard_name
}

output "cloudwatch_dashboard_url" {
  description = "URL to view the CloudWatch dashboard"
  value       = "https://console.aws.amazon.com/cloudwatch/home?region=${var.aws_region}#dashboards:name=${aws_cloudwatch_dashboard.alb_monitoring.dashboard_name}"
}

output "alarm_arns" {
  description = "ARNs of CloudWatch alarms"
  value = {
    healthy_percentage_low = aws_cloudwatch_metric_alarm.healthy_target_percentage_low.arn
    unhealthy_count_high   = aws_cloudwatch_metric_alarm.unhealthy_host_count_high.arn
    healthy_count_low      = aws_cloudwatch_metric_alarm.healthy_host_count_low.arn
    response_time_high     = aws_cloudwatch_metric_alarm.target_response_time_high.arn
    target_5xx_errors      = aws_cloudwatch_metric_alarm.target_5xx_errors.arn
  }
}

output "nlb_alarm_arns" {
  description = "ARNs of NLB CloudWatch alarms"
  value = {
    unhealthy_target_count    = aws_cloudwatch_metric_alarm.nlb_unhealthy_target_count.arn
    healthy_target_count_low  = aws_cloudwatch_metric_alarm.nlb_healthy_target_count_low.arn
    active_flow_count_high    = aws_cloudwatch_metric_alarm.nlb_active_flow_count_high.arn
    processed_bytes_low       = aws_cloudwatch_metric_alarm.nlb_processed_bytes_low.arn
  }
}

output "nlb_dashboard_name" {
  description = "Name of the NLB CloudWatch dashboard"
  value       = aws_cloudwatch_dashboard.nlb_monitoring.dashboard_name
}

output "nlb_dashboard_url" {
  description = "URL to view the NLB CloudWatch dashboard"
  value       = "https://console.aws.amazon.com/cloudwatch/home?region=${var.aws_region}#dashboards:name=${aws_cloudwatch_dashboard.nlb_monitoring.dashboard_name}"
}
