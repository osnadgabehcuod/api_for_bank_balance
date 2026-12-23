variable "aws_region" {
  description = "AWS deployment region"
  type        = string
  default     = "ca-central-1"
}

variable "project_name" {
  description = "Prefix for AWS resources"
  type        = string
  default     = "fintech-bank-api"
}

variable "db_password" {
  description = "RDS PostgreSQL master password"
  type        = string
  sensitive   = true
}

variable "jwt_secret" {
  description = "HMAC-SHA256 signing key for JWTs"
  type        = string
  sensitive   = true
}

output "ecr_repository_url" {
  value = aws_ecr_repository.bank_api.repository_url
}

output "rds_endpoint" {
  value = aws_db_instance.postgres.endpoint
}
