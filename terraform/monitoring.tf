# ================================
# CloudWatch Monitoring & Alarms
# ================================

# SNS Topic for CloudWatch Alarms
resource "aws_sns_topic" "alb_alarms" {
  name = "${var.project_name}-alb-alarms"

  tags = {
    Name = "${var.project_name}-alb-alarms"
  }
}

# SNS Topic Subscription (Email) - Optional, configure if needed
# resource "aws_sns_topic_subscription" "alb_alarms_email" {
#   topic_arn = aws_sns_topic.alb_alarms.arn
#   protocol  = "email"
#   endpoint  = "your-email@example.com"
# }

# ================================
# CloudWatch Alarms for ALB Target Health
# ================================

# Alarm: Less than 80% of targets are healthy
resource "aws_cloudwatch_metric_alarm" "healthy_target_percentage_low" {
  alarm_name          = "${var.project_name}-healthy-targets-below-80-percent"
  alarm_description   = "Alert when less than 80% of ALB targets are healthy"
  comparison_operator = "LessThanThreshold"
  evaluation_periods  = 2
  threshold           = 80
  treat_missing_data  = "notBreaching"

  # Use metric math to calculate percentage
  metric_query {
    id          = "healthy_percentage"
    expression  = "(healthy / (healthy + unhealthy)) * 100"
    label       = "Healthy Target Percentage"
    return_data = true
  }

  metric_query {
    id = "healthy"
    metric {
      metric_name = "HealthyHostCount"
      namespace   = "AWS/ApplicationELB"
      period      = 60
      stat        = "Average"
      dimensions = {
        TargetGroup  = aws_lb_target_group.app.arn_suffix
        LoadBalancer = aws_lb.alb.arn_suffix
      }
    }
  }

  metric_query {
    id = "unhealthy"
    metric {
      metric_name = "UnHealthyHostCount"
      namespace   = "AWS/ApplicationELB"
      period      = 60
      stat        = "Average"
      dimensions = {
        TargetGroup  = aws_lb_target_group.app.arn_suffix
        LoadBalancer = aws_lb.alb.arn_suffix
      }
    }
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-healthy-percentage-alarm"
  }
}

# Alarm: Unhealthy host count above threshold
resource "aws_cloudwatch_metric_alarm" "unhealthy_host_count_high" {
  alarm_name          = "${var.project_name}-unhealthy-targets-above-1"
  alarm_description   = "Alert when there are unhealthy targets in the ALB target group"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "UnHealthyHostCount"
  namespace           = "AWS/ApplicationELB"
  period              = 60
  statistic           = "Average"
  threshold           = 0
  treat_missing_data  = "notBreaching"

  dimensions = {
    TargetGroup  = aws_lb_target_group.app.arn_suffix
    LoadBalancer = aws_lb.alb.arn_suffix
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-unhealthy-count-alarm"
  }
}

# Alarm: Healthy host count below minimum threshold
resource "aws_cloudwatch_metric_alarm" "healthy_host_count_low" {
  alarm_name          = "${var.project_name}-healthy-targets-below-${var.min_healthy_targets}"
  alarm_description   = "Alert when healthy target count falls below ${var.min_healthy_targets}"
  comparison_operator = "LessThanThreshold"
  evaluation_periods  = 2
  metric_name         = "HealthyHostCount"
  namespace           = "AWS/ApplicationELB"
  period              = 60
  statistic           = "Average"
  threshold           = var.min_healthy_targets
  treat_missing_data  = "breaching"

  dimensions = {
    TargetGroup  = aws_lb_target_group.app.arn_suffix
    LoadBalancer = aws_lb.alb.arn_suffix
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-healthy-count-alarm"
  }
}

# Alarm: Target response time too high
resource "aws_cloudwatch_metric_alarm" "target_response_time_high" {
  alarm_name          = "${var.project_name}-target-response-time-high"
  alarm_description   = "Alert when ALB target response time exceeds ${var.response_time_threshold} seconds"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "TargetResponseTime"
  namespace           = "AWS/ApplicationELB"
  period              = 60
  statistic           = "Average"
  threshold           = var.response_time_threshold
  treat_missing_data  = "notBreaching"

  dimensions = {
    TargetGroup  = aws_lb_target_group.app.arn_suffix
    LoadBalancer = aws_lb.alb.arn_suffix
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-response-time-alarm"
  }
}

# Alarm: HTTP 5xx errors from targets
resource "aws_cloudwatch_metric_alarm" "target_5xx_errors" {
  alarm_name          = "${var.project_name}-target-5xx-errors"
  alarm_description   = "Alert when targets return 5xx errors"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "HTTPCode_Target_5XX_Count"
  namespace           = "AWS/ApplicationELB"
  period              = 300
  statistic           = "Sum"
  threshold           = 10
  treat_missing_data  = "notBreaching"

  dimensions = {
    TargetGroup  = aws_lb_target_group.app.arn_suffix
    LoadBalancer = aws_lb.alb.arn_suffix
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-5xx-errors-alarm"
  }
}

# ================================
# CloudWatch Dashboard for ALB Monitoring
# ================================

resource "aws_cloudwatch_dashboard" "alb_monitoring" {
  dashboard_name = "${var.project_name}-alb-dashboard"

  dashboard_body = jsonencode({
    widgets = [
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/ApplicationELB", "HealthyHostCount", "TargetGroup", aws_lb_target_group.app.arn_suffix, "LoadBalancer", aws_lb.alb.arn_suffix],
            [".", "UnHealthyHostCount", ".", ".", ".", "."]
          ]
          period = 60
          stat   = "Average"
          region = var.aws_region
          title  = "Target Health Status"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            [{
              expression = "(m1 / (m1 + m2)) * 100"
              label      = "Healthy %"
              id         = "e1"
            }],
            ["AWS/ApplicationELB", "HealthyHostCount", "TargetGroup", aws_lb_target_group.app.arn_suffix, "LoadBalancer", aws_lb.alb.arn_suffix, { id = "m1", visible = false }],
            [".", "UnHealthyHostCount", ".", ".", ".", ".", { id = "m2", visible = false }]
          ]
          period = 60
          region = var.aws_region
          title  = "Healthy Target Percentage"
          yAxis = {
            left = {
              min = 0
              max = 100
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/ApplicationELB", "TargetResponseTime", "TargetGroup", aws_lb_target_group.app.arn_suffix, "LoadBalancer", aws_lb.alb.arn_suffix, { stat = "Average", label = "Avg Response Time" }],
            ["...", { stat = "p99", label = "P99 Response Time" }]
          ]
          period = 60
          region = var.aws_region
          title  = "Target Response Time"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/ApplicationELB", "RequestCount", "TargetGroup", aws_lb_target_group.app.arn_suffix, "LoadBalancer", aws_lb.alb.arn_suffix, { stat = "Sum", label = "Total Requests" }]
          ]
          period = 60
          region = var.aws_region
          title  = "Request Count"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/ApplicationELB", "HTTPCode_Target_2XX_Count", "TargetGroup", aws_lb_target_group.app.arn_suffix, "LoadBalancer", aws_lb.alb.arn_suffix, { stat = "Sum", label = "2xx Responses" }],
            [".", "HTTPCode_Target_4XX_Count", ".", ".", ".", ".", { stat = "Sum", label = "4xx Responses" }],
            [".", "HTTPCode_Target_5XX_Count", ".", ".", ".", ".", { stat = "Sum", label = "5xx Responses" }]
          ]
          period = 300
          region = var.aws_region
          title  = "HTTP Response Codes"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      }
    ]
  })
}

# ================================
# CloudWatch Alarms for NLB
# ================================

# Alarm: Unhealthy target count for NLB
resource "aws_cloudwatch_metric_alarm" "nlb_unhealthy_target_count" {
  alarm_name          = "${var.project_name}-nlb-unhealthy-targets"
  alarm_description   = "Alert when NLB has unhealthy targets"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "UnHealthyHostCount"
  namespace           = "AWS/NetworkELB"
  period              = 60
  statistic           = "Average"
  threshold           = 0
  treat_missing_data  = "notBreaching"

  dimensions = {
    TargetGroup  = aws_lb_target_group.nlb_alb.arn_suffix
    LoadBalancer = aws_lb.nlb.arn_suffix
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-nlb-unhealthy-targets-alarm"
  }
}

# Alarm: Healthy target count below minimum
resource "aws_cloudwatch_metric_alarm" "nlb_healthy_target_count_low" {
  alarm_name          = "${var.project_name}-nlb-healthy-targets-below-1"
  alarm_description   = "Alert when NLB healthy target count is below 1"
  comparison_operator = "LessThanThreshold"
  evaluation_periods  = 2
  metric_name         = "HealthyHostCount"
  namespace           = "AWS/NetworkELB"
  period              = 60
  statistic           = "Average"
  threshold           = 1
  treat_missing_data  = "breaching"

  dimensions = {
    TargetGroup  = aws_lb_target_group.nlb_alb.arn_suffix
    LoadBalancer = aws_lb.nlb.arn_suffix
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-nlb-healthy-count-alarm"
  }
}

# Alarm: Active flow count too high
resource "aws_cloudwatch_metric_alarm" "nlb_active_flow_count_high" {
  alarm_name          = "${var.project_name}-nlb-active-flows-high"
  alarm_description   = "Alert when NLB active flow count exceeds threshold"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "ActiveFlowCount"
  namespace           = "AWS/NetworkELB"
  period              = 60
  statistic           = "Average"
  threshold           = var.nlb_max_active_flows
  treat_missing_data  = "notBreaching"

  dimensions = {
    LoadBalancer = aws_lb.nlb.arn_suffix
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-nlb-active-flows-alarm"
  }
}

# Alarm: Processed bytes too low (possible connectivity issue)
resource "aws_cloudwatch_metric_alarm" "nlb_processed_bytes_low" {
  alarm_name          = "${var.project_name}-nlb-processed-bytes-low"
  alarm_description   = "Alert when NLB processed bytes is too low"
  comparison_operator = "LessThanThreshold"
  evaluation_periods  = 3
  metric_name         = "ProcessedBytes"
  namespace           = "AWS/NetworkELB"
  period              = 300
  statistic           = "Sum"
  threshold           = var.nlb_min_processed_bytes
  treat_missing_data  = "notBreaching"

  dimensions = {
    LoadBalancer = aws_lb.nlb.arn_suffix
  }

  alarm_actions = [aws_sns_topic.alb_alarms.arn]
  ok_actions    = [aws_sns_topic.alb_alarms.arn]

  tags = {
    Name = "${var.project_name}-nlb-processed-bytes-alarm"
  }
}

# ================================
# CloudWatch Dashboard for NLB Monitoring
# ================================

resource "aws_cloudwatch_dashboard" "nlb_monitoring" {
  dashboard_name = "${var.project_name}-nlb-dashboard"

  dashboard_body = jsonencode({
    widgets = [
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/NetworkELB", "HealthyHostCount", "TargetGroup", aws_lb_target_group.nlb_alb.arn_suffix, "LoadBalancer", aws_lb.nlb.arn_suffix],
            [".", "UnHealthyHostCount", ".", ".", ".", "."]
          ]
          period = 60
          stat   = "Average"
          region = var.aws_region
          title  = "NLB Target Health Status"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/NetworkELB", "ActiveFlowCount", "LoadBalancer", aws_lb.nlb.arn_suffix, { stat = "Average", label = "Active Flows (Avg)" }],
            ["...", { stat = "Maximum", label = "Active Flows (Max)" }]
          ]
          period = 60
          region = var.aws_region
          title  = "NLB Active Flow Count"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/NetworkELB", "NewFlowCount", "LoadBalancer", aws_lb.nlb.arn_suffix, { stat = "Sum", label = "New Flows" }]
          ]
          period = 60
          region = var.aws_region
          title  = "NLB New Flow Count"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/NetworkELB", "ProcessedBytes", "LoadBalancer", aws_lb.nlb.arn_suffix, { stat = "Sum", label = "Processed Bytes" }]
          ]
          period = 60
          region = var.aws_region
          title  = "NLB Processed Bytes"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/NetworkELB", "TCP_Client_Reset_Count", "LoadBalancer", aws_lb.nlb.arn_suffix, { stat = "Sum", label = "Client Resets" }],
            [".", "TCP_ELB_Reset_Count", ".", ".", { stat = "Sum", label = "NLB Resets" }],
            [".", "TCP_Target_Reset_Count", ".", ".", { stat = "Sum", label = "Target Resets" }]
          ]
          period = 60
          region = var.aws_region
          title  = "NLB TCP Reset Counts"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/NetworkELB", "ConsumedLCUs", "LoadBalancer", aws_lb.nlb.arn_suffix, { stat = "Average", label = "Consumed LCUs" }]
          ]
          period = 60
          region = var.aws_region
          title  = "NLB Consumed Load Balancer Capacity Units"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      }
    ]
  })
}
