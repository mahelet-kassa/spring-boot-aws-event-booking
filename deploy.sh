#!/bin/bash

# Event Booking System Deployment Script
# This script deploys the entire infrastructure and services

set -e

ENVIRONMENT=${1:-production}
REGION=${2:-us-east-1}
STACK_NAME="event-booking-system-${ENVIRONMENT}"

echo "🚀 Deploying Event Booking System"
echo "Environment: ${ENVIRONMENT}"
echo "Region: ${REGION}"
echo "Stack Name: ${STACK_NAME}"

# Check if AWS CLI is installed
if ! command -v aws &> /dev/null; then
    echo "❌ AWS CLI is not installed. Please install it first."
    exit 1
fi

# Check if Docker is installed
if ! command -v docker &> /dev/null; then
    echo "❌ Docker is not installed. Please install it first."
    exit 1
fi

# Prompt for required parameters
read -sp "Enter database password: " DB_PASSWORD
echo
read -p "Enter notification email: " NOTIFICATION_EMAIL
read -p "Enter AWS Account ID: " AWS_ACCOUNT_ID

# Build and push Docker images
echo "📦 Building Docker images..."

cd event-service
docker build -t event-service:latest .
docker tag event-service:latest ${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com/event-service:latest
cd ..

cd booking-processor
docker build -t booking-processor:latest .
docker tag booking-processor:latest ${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com/booking-processor:latest
cd ..

# Login to ECR
echo "🔐 Logging into ECR..."
aws ecr get-login-password --region ${REGION} | docker login --username AWS --password-stdin ${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com

# Create ECR repositories if they don't exist
echo "📝 Creating ECR repositories..."
aws ecr describe-repositories --repository-names event-service --region ${REGION} || \
    aws ecr create-repository --repository-name event-service --region ${REGION}

aws ecr describe-repositories --repository-names booking-processor --region ${REGION} || \
    aws ecr create-repository --repository-name booking-processor --region ${REGION}

# Push images
echo "⬆️  Pushing Docker images..."
docker push ${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com/event-service:latest
docker push ${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com/booking-processor:latest

# Deploy CloudFormation stack
echo "☁️  Deploying CloudFormation stack..."
aws cloudformation create-stack \
    --stack-name ${STACK_NAME} \
    --template-body file://cloudformation/main.yml \
    --parameters \
        ParameterKey=Environment,ParameterValue=${ENVIRONMENT} \
        ParameterKey=DBPassword,ParameterValue=${DB_PASSWORD} \
        ParameterKey=NotificationEmail,ParameterValue=${NOTIFICATION_EMAIL} \
        ParameterKey=EventServiceImageUri,ParameterValue=${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com/event-service:latest \
        ParameterKey=BookingProcessorImageUri,ParameterValue=${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com/booking-processor:latest \
    --capabilities CAPABILITY_NAMED_IAM \
    --region ${REGION} \
    || aws cloudformation update-stack \
        --stack-name ${STACK_NAME} \
        --template-body file://cloudformation/main.yml \
        --parameters \
            ParameterKey=Environment,ParameterValue=${ENVIRONMENT} \
            ParameterKey=DBPassword,ParameterValue=${DB_PASSWORD} \
            ParameterKey=NotificationEmail,ParameterValue=${NOTIFICATION_EMAIL} \
            ParameterKey=EventServiceImageUri,ParameterValue=${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com/event-service:latest \
            ParameterKey=BookingProcessorImageUri,ParameterValue=${AWS_ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com/booking-processor:latest \
        --capabilities CAPABILITY_NAMED_IAM \
        --region ${REGION}

echo "⏳ Waiting for stack creation/update to complete..."
aws cloudformation wait stack-create-complete --stack-name ${STACK_NAME} --region ${REGION} || \
    aws cloudformation wait stack-update-complete --stack-name ${STACK_NAME} --region ${REGION}

# Get outputs
echo "✅ Deployment complete!"
echo ""
echo "📊 Stack Outputs:"
aws cloudformation describe-stacks \
    --stack-name ${STACK_NAME} \
    --region ${REGION} \
    --query 'Stacks[0].Outputs' \
    --output table

echo ""
echo "🎉 Event Booking System is now deployed!"
echo "API Endpoint: Check CloudFormation outputs for APIEndpoint"

