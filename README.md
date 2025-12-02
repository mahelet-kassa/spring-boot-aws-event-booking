# Event Booking & Notification System

A production-ready, cloud-native event booking system built with Spring Boot and AWS services. This system demonstrates enterprise-level architecture patterns, async processing, and scalable cloud infrastructure.

## 🏗 Architecture Overview

```
┌─────────────┐
│   Client    │
└──────┬──────┘
       │
       ▼
┌─────────────────────────────────────┐
│   Event Service (Spring Boot)       │
│   - REST API                        │
│   - Event CRUD                      │
│   - Registration Requests           │
└──────┬──────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────┐
│   SQS Queue                         │
│   - Async Registration Processing   │
└──────┬──────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────┐
│   Booking Processor (Spring Boot)   │
│   - Consumes SQS Messages           │
│   - Processes Registrations         │
│   - Sends SNS Notifications         │
└──────┬──────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────┐
│   SNS Topic                         │
│   - Email Notifications             │
└─────────────────────────────────────┘
```

## 🚀 Features

### User Features
- ✅ Create events
- ✅ Register for events
- ✅ View available events
- ✅ Cancel registration
- ✅ Email confirmations

### Technical Features
- ✅ Spring Boot REST API with clean architecture
- ✅ JPA/Hibernate with PostgreSQL (RDS)
- ✅ Async message processing with SQS
- ✅ Email notifications via SNS
- ✅ CloudWatch logging and monitoring
- ✅ Infrastructure as Code (CloudFormation)
- ✅ Docker containerization
- ✅ ECS deployment ready

## 📦 AWS Services Used

- **VPC**: Isolated network environment
- **ECS**: Container orchestration for Spring Boot services
- **RDS PostgreSQL**: Relational database for events and bookings
- **SQS**: Message queue for async booking processing
- **SNS**: Email notification service
- **CloudWatch**: Logging and monitoring
- **IAM**: Secure role-based access
- **S3**: Optional storage for event images
- **CloudFormation**: Infrastructure as Code

## 🏛 Project Structure

```
event-booking-system/
├── event-service/              # Main REST API service
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/eventbooking/
│   │       │       ├── controller/
│   │       │       ├── dto/
│   │       │       ├── service/
│   │       │       ├── repository/
│   │       │       ├── entity/
│   │       │       ├── config/
│   │       │       └── EventServiceApplication.java
│   │       └── resources/
│   │           └── application.yml
│   ├── Dockerfile
│   └── pom.xml
├── booking-processor/          # Async worker service
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/eventbooking/
│   │       │       ├── processor/
│   │       │       ├── service/
│   │       │       ├── config/
│   │       │       └── BookingProcessorApplication.java
│   │       └── resources/
│   │           └── application.yml
│   ├── Dockerfile
│   └── pom.xml
├── cloudformation/             # Infrastructure templates
│   ├── vpc.yml
│   ├── rds.yml
│   ├── sqs-sns.yml
│   ├── ecs-cluster.yml
│   ├── event-service.yml
│   ├── booking-processor.yml
│   └── main.yml                # Master template
└── README.md
```

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Maven 3.8+
- AWS CLI configured
- Docker (for local testing)

### Local Development

1. **Start PostgreSQL locally** (or use RDS):
```bash
docker run -d -p 5432:5432 -e POSTGRES_PASSWORD=password postgres:15
```

2. **Run Event Service**:
```bash
cd event-service
mvn spring-boot:run
```

3. **Run Booking Processor**:
```bash
cd booking-processor
mvn spring-boot:run
```

### AWS Deployment

1. **Deploy Infrastructure**:
```bash
aws cloudformation create-stack \
  --stack-name event-booking-system \
  --template-body file://cloudformation/main.yml \
  --capabilities CAPABILITY_NAMED_IAM
```

2. **Build and Push Docker Images**:
```bash
# Build images
docker build -t event-service:latest ./event-service
docker build -t booking-processor:latest ./booking-processor

# Tag and push to ECR
aws ecr get-login-password | docker login --username AWS --password-stdin <account-id>.dkr.ecr.<region>.amazonaws.com
docker tag event-service:latest <account-id>.dkr.ecr.<region>.amazonaws.com/event-service:latest
docker push <account-id>.dkr.ecr.<region>.amazonaws.com/event-service:latest
```

3. **Update ECS Services**:
```bash
aws ecs update-service --cluster event-booking-cluster --service event-service --force-new-deployment
```

## 📡 API Endpoints

### Event Service

- `POST /api/events` - Create event
- `GET /api/events` - List all events
- `GET /api/events/{id}` - Get event details
- `PUT /api/events/{id}` - Update event
- `DELETE /api/events/{id}` - Delete event
- `POST /api/events/{id}/register` - Register for event
- `DELETE /api/bookings/{id}` - Cancel registration

## 🔧 Configuration

### Environment Variables

**Event Service:**
- `SPRING_DATASOURCE_URL`: RDS connection string
- `SPRING_DATASOURCE_USERNAME`: Database username
- `SPRING_DATASOURCE_PASSWORD`: Database password
- `AWS_REGION`: AWS region
- `SQS_QUEUE_URL`: SQS queue URL

**Booking Processor:**
- `SPRING_DATASOURCE_URL`: RDS connection string
- `SPRING_DATASOURCE_USERNAME`: Database username
- `SPRING_DATASOURCE_PASSWORD`: Database password
- `AWS_REGION`: AWS region
- `SQS_QUEUE_URL`: SQS queue URL
- `SNS_TOPIC_ARN`: SNS topic ARN

## 📊 Monitoring

- **CloudWatch Logs**: All application logs
- **CloudWatch Metrics**: Queue depth, processing time
- **CloudWatch Alarms**: Error rates, queue backlog

## 🔒 Security

- IAM roles with least privilege
- Security groups restricting network access
- RDS in private subnets
- Secrets Manager for credentials (recommended)

## 🎯 Interview Talking Points

### Scalability
- Horizontal scaling with ECS Auto Scaling
- SQS decouples services for independent scaling
- RDS read replicas for read-heavy workloads

### Failure Handling
- Dead-letter queues for failed messages
- Retry mechanisms with exponential backoff
- Circuit breakers in service layer
- Database connection pooling

### Async Processing
- Event-driven architecture with SQS
- Idempotent message processing
- Message visibility timeout handling

### Cost Optimization
- ECS Fargate spot instances
- SQS long polling
- CloudWatch log retention policies

## 📝 License

MIT License

