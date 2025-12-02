# Deployment Guide

This guide walks you through deploying the Event Booking System to AWS.

## Prerequisites

1. **AWS Account** with appropriate permissions
2. **AWS CLI** installed and configured
3. **Docker** installed and running
4. **Java 17+** and **Maven 3.8+** (for local development)
5. **PostgreSQL** (for local testing, optional)

## Step 1: Prepare AWS Environment

### Configure AWS CLI

```bash
aws configure
```

Enter your:
- AWS Access Key ID
- AWS Secret Access Key
- Default region (e.g., `us-east-1`)
- Default output format (e.g., `json`)

### Verify Access

```bash
aws sts get-caller-identity
```

## Step 2: Create ECR Repositories

```bash
# Set your AWS account ID and region
export AWS_ACCOUNT_ID=123456789012
export AWS_REGION=us-east-1

# Create repositories
aws ecr create-repository --repository-name event-service --region $AWS_REGION
aws ecr create-repository --repository-name booking-processor --region $AWS_REGION
```

## Step 3: Build and Push Docker Images

### Build Images

```bash
# Build Event Service
cd event-service
docker build -t event-service:latest .
docker tag event-service:latest $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/event-service:latest

# Build Booking Processor
cd ../booking-processor
docker build -t booking-processor:latest .
docker tag booking-processor:latest $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/booking-processor:latest
```

### Login to ECR

```bash
aws ecr get-login-password --region $AWS_REGION | \
    docker login --username AWS --password-stdin \
    $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com
```

### Push Images

```bash
docker push $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/event-service:latest
docker push $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/booking-processor:latest
```

## Step 4: Deploy Infrastructure

### Option A: Using Deployment Script (Recommended)

**Linux/Mac:**
```bash
chmod +x deploy.sh
./deploy.sh production us-east-1
```

**Windows (PowerShell):**
```powershell
.\deploy.ps1 -Environment production -Region us-east-1
```

### Option B: Manual CloudFormation Deployment

#### 4.1 Deploy VPC

```bash
aws cloudformation create-stack \
    --stack-name event-booking-vpc \
    --template-body file://cloudformation/vpc.yml \
    --parameters ParameterKey=Environment,ParameterValue=production
```

#### 4.2 Deploy RDS

```bash
aws cloudformation create-stack \
    --stack-name event-booking-rds \
    --template-body file://cloudformation/rds.yml \
    --parameters \
        ParameterKey=Environment,ParameterValue=production \
        ParameterKey=VPCId,ParameterValue=<VPC_ID> \
        ParameterKey=PrivateSubnet1Id,ParameterValue=<SUBNET_1_ID> \
        ParameterKey=PrivateSubnet2Id,ParameterValue=<SUBNET_2_ID> \
        ParameterKey=RDSSecurityGroupId,ParameterValue=<SG_ID> \
        ParameterKey=DBPassword,ParameterValue=<SECURE_PASSWORD>
```

#### 4.3 Deploy SQS and SNS

```bash
aws cloudformation create-stack \
    --stack-name event-booking-sqs-sns \
    --template-body file://cloudformation/sqs-sns.yml \
    --parameters \
        ParameterKey=Environment,ParameterValue=production \
        ParameterKey=NotificationEmail,ParameterValue=your-email@example.com
```

#### 4.4 Deploy IAM Roles

```bash
aws cloudformation create-stack \
    --stack-name event-booking-iam \
    --template-body file://cloudformation/iam.yml \
    --capabilities CAPABILITY_NAMED_IAM \
    --parameters \
        ParameterKey=Environment,ParameterValue=production \
        ParameterKey=BookingQueueArn,ParameterValue=<QUEUE_ARN> \
        ParameterKey=NotificationTopicArn,ParameterValue=<TOPIC_ARN>
```

#### 4.5 Deploy ECS Cluster

```bash
aws cloudformation create-stack \
    --stack-name event-booking-ecs \
    --template-body file://cloudformation/ecs-cluster.yml \
    --parameters ParameterKey=Environment,ParameterValue=production
```

#### 4.6 Deploy Application Load Balancer

```bash
aws cloudformation create-stack \
    --stack-name event-booking-alb \
    --template-body file://cloudformation/alb.yml \
    --parameters \
        ParameterKey=Environment,ParameterValue=production \
        ParameterKey=VPCId,ParameterValue=<VPC_ID> \
        ParameterKey=PublicSubnet1Id,ParameterValue=<SUBNET_1_ID> \
        ParameterKey=PublicSubnet2Id,ParameterValue=<SUBNET_2_ID> \
        ParameterKey=ALBSecurityGroupId,ParameterValue=<SG_ID>
```

#### 4.7 Deploy Event Service

```bash
aws cloudformation create-stack \
    --stack-name event-booking-event-service \
    --template-body file://cloudformation/event-service.yml \
    --parameters \
        ParameterKey=Environment,ParameterValue=production \
        ParameterKey=ECSClusterName,ParameterValue=<CLUSTER_NAME> \
        ParameterKey=ALBListenerArn,ParameterValue=<LISTENER_ARN> \
        ParameterKey=ECSTaskExecutionRoleArn,ParameterValue=<ROLE_ARN> \
        ParameterKey=EventServiceTaskRoleArn,ParameterValue=<ROLE_ARN> \
        ParameterKey=EventServiceLogGroupName,ParameterValue=<LOG_GROUP> \
        ParameterKey=DBEndpoint,ParameterValue=<DB_ENDPOINT> \
        ParameterKey=DBName,ParameterValue=eventdb \
        ParameterKey=DBUsername,ParameterValue=admin \
        ParameterKey=DBPassword,ParameterValue=<PASSWORD> \
        ParameterKey=BookingQueueUrl,ParameterValue=<QUEUE_URL> \
        ParameterKey=ECSSecurityGroupId,ParameterValue=<SG_ID> \
        ParameterKey=PublicSubnet1Id,ParameterValue=<SUBNET_1_ID> \
        ParameterKey=PublicSubnet2Id,ParameterValue=<SUBNET_2_ID> \
        ParameterKey=ImageUri,ParameterValue=$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/event-service:latest
```

#### 4.8 Deploy Booking Processor

```bash
aws cloudformation create-stack \
    --stack-name event-booking-processor \
    --template-body file://cloudformation/booking-processor.yml \
    --parameters \
        ParameterKey=Environment,ParameterValue=production \
        ParameterKey=ECSClusterName,ParameterValue=<CLUSTER_NAME> \
        ParameterKey=ECSTaskExecutionRoleArn,ParameterValue=<ROLE_ARN> \
        ParameterKey=BookingProcessorTaskRoleArn,ParameterValue=<ROLE_ARN> \
        ParameterKey=BookingProcessorLogGroupName,ParameterValue=<LOG_GROUP> \
        ParameterKey=DBEndpoint,ParameterValue=<DB_ENDPOINT> \
        ParameterKey=DBName,ParameterValue=eventdb \
        ParameterKey=DBUsername,ParameterValue=admin \
        ParameterKey=DBPassword,ParameterValue=<PASSWORD> \
        ParameterKey=BookingQueueUrl,ParameterValue=<QUEUE_URL> \
        ParameterKey=NotificationTopicArn,ParameterValue=<TOPIC_ARN> \
        ParameterKey=ECSSecurityGroupId,ParameterValue=<SG_ID> \
        ParameterKey=PrivateSubnet1Id,ParameterValue=<SUBNET_1_ID> \
        ParameterKey=PrivateSubnet2Id,ParameterValue=<SUBNET_2_ID> \
        ParameterKey=ImageUri,ParameterValue=$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/booking-processor:latest
```

## Step 5: Verify Deployment

### Check Stack Status

```bash
aws cloudformation describe-stacks --stack-name event-booking-system-production
```

### Get API Endpoint

```bash
aws cloudformation describe-stacks \
    --stack-name event-booking-system-production \
    --query 'Stacks[0].Outputs[?OutputKey==`APIEndpoint`].OutputValue' \
    --output text
```

### Test API

```bash
# Get API endpoint
API_ENDPOINT=$(aws cloudformation describe-stacks \
    --stack-name event-booking-system-production \
    --query 'Stacks[0].Outputs[?OutputKey==`APIEndpoint`].OutputValue' \
    --output text)

# Test health endpoint
curl $API_ENDPOINT/actuator/health

# Create an event
curl -X POST $API_ENDPOINT/api/events \
    -H "Content-Type: application/json" \
    -d '{
        "title": "Spring Boot Workshop",
        "description": "Learn Spring Boot",
        "eventDate": "2024-12-31T10:00:00",
        "location": "Virtual",
        "maxCapacity": 100
    }'
```

## Step 6: Subscribe to SNS Notifications

1. Check your email for the SNS subscription confirmation
2. Click the confirmation link
3. You will now receive booking confirmation emails

## Troubleshooting

### Check ECS Service Logs

```bash
# Event Service logs
aws logs tail /ecs/production/event-service --follow

# Booking Processor logs
aws logs tail /ecs/production/booking-processor --follow
```

### Check ECS Service Status

```bash
aws ecs describe-services \
    --cluster production-event-booking-cluster \
    --services production-event-service
```

### Check SQS Queue

```bash
aws sqs get-queue-attributes \
    --queue-url <QUEUE_URL> \
    --attribute-names All
```

### Common Issues

1. **Stack creation fails**: Check CloudFormation events for specific errors
2. **ECS tasks not starting**: Check task definition, IAM roles, and security groups
3. **Database connection issues**: Verify security groups allow traffic on port 5432
4. **SQS messages not processing**: Check Booking Processor logs and IAM permissions

## Cleanup

To remove all resources:

```bash
# Delete all stacks (in reverse order)
aws cloudformation delete-stack --stack-name event-booking-processor
aws cloudformation delete-stack --stack-name event-booking-event-service
aws cloudformation delete-stack --stack-name event-booking-alb
aws cloudformation delete-stack --stack-name event-booking-ecs
aws cloudformation delete-stack --stack-name event-booking-iam
aws cloudformation delete-stack --stack-name event-booking-sqs-sns
aws cloudformation delete-stack --stack-name event-booking-rds
aws cloudformation delete-stack --stack-name event-booking-vpc

# Delete ECR images
aws ecr batch-delete-image \
    --repository-name event-service \
    --image-ids imageTag=latest

aws ecr batch-delete-image \
    --repository-name booking-processor \
    --image-ids imageTag=latest
```

## Cost Optimization Tips

1. Use `db.t3.micro` for RDS in development
2. Use Fargate Spot for non-critical workloads
3. Set up CloudWatch log retention policies
4. Use S3 lifecycle policies for old logs
5. Scale down services during off-hours

