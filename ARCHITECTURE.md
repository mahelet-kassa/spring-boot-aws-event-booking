# Architecture Documentation

## System Architecture Overview

The Event Booking System is a cloud-native, microservices-based application built on AWS with Spring Boot.

## High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                         Internet                             │
└───────────────────────────┬─────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│              Application Load Balancer (ALB)                 │
│                    Port 80/443                              │
└───────────────────────────┬─────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│              Event Service (ECS Fargate)                     │
│              - Spring Boot REST API                           │
│              - Port 8080                                      │
│              - Multiple Tasks (Auto Scaling)                 │
└───────────────┬───────────────────────────────┬─────────────┘
                │                               │
                ▼                               ▼
    ┌───────────────────────┐      ┌───────────────────────┐
    │   RDS PostgreSQL      │      │   SQS Queue           │
    │   - Events Table      │      │   - Booking Messages  │
    │   - Bookings Table    │      │   - Async Processing  │
    └───────────────────────┘      └───────────┬───────────┘
                                                 │
                                                 ▼
                                    ┌───────────────────────┐
                                    │ Booking Processor     │
                                    │ (ECS Fargate)         │
                                    │ - SQS Consumer        │
                                    │ - SNS Publisher        │
                                    └───────────┬───────────┘
                                                │
                                                ▼
                                    ┌───────────────────────┐
                                    │   SNS Topic           │
                                    │   - Email Notifications│
                                    └───────────────────────┘
```

## Component Details

### 1. Event Service

**Technology**: Spring Boot 3.2, Java 17

**Responsibilities**:
- Event CRUD operations
- Booking registration requests
- Sending messages to SQS for async processing

**Key Components**:
- `EventController`: REST endpoints for events
- `BookingController`: REST endpoints for bookings
- `EventService`: Business logic for events
- `BookingService`: Business logic for bookings
- `SqsMessageService`: SQS message publishing

**Database Schema**:
```sql
events (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    event_date TIMESTAMP NOT NULL,
    location VARCHAR(200) NOT NULL,
    max_capacity INTEGER NOT NULL,
    current_registrations INTEGER DEFAULT 0,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMP,
    updated_at TIMESTAMP
)

bookings (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT REFERENCES events(id),
    email VARCHAR(255) NOT NULL,
    name VARCHAR(100) NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    confirmation_code VARCHAR(8) UNIQUE,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
)
```

### 2. Booking Processor

**Technology**: Spring Boot 3.2, Java 17

**Responsibilities**:
- Consuming messages from SQS
- Processing booking confirmations
- Sending email notifications via SNS

**Key Components**:
- `SqsMessageProcessor`: Scheduled message consumer
- `SqsConsumer`: SQS client wrapper
- `BookingProcessingService`: Business logic for processing
- `SnsNotificationService`: SNS email publishing

**Processing Flow**:
1. Poll SQS queue (long polling, 20 seconds)
2. Receive booking messages
3. Update booking status to CONFIRMED
4. Send confirmation email via SNS
5. Delete message from queue

### 3. AWS Infrastructure

#### VPC and Networking
- **VPC**: 10.0.0.0/16 CIDR block
- **Public Subnets**: For ALB and Event Service
- **Private Subnets**: For RDS and Booking Processor
- **NAT Gateway**: For private subnet internet access
- **Internet Gateway**: For public subnet internet access

#### Security Groups
- **ALB Security Group**: Allows HTTP/HTTPS from internet
- **ECS Security Group**: Allows traffic from ALB on port 8080
- **RDS Security Group**: Allows PostgreSQL traffic from ECS tasks

#### RDS PostgreSQL
- **Engine**: PostgreSQL 15.4
- **Instance Class**: db.t3.micro (configurable)
- **Storage**: 20GB gp3 (encrypted)
- **Backup**: 7-day retention
- **Multi-AZ**: Disabled (can be enabled for production)

#### SQS Queue
- **Queue Type**: Standard Queue
- **Visibility Timeout**: 30 seconds
- **Message Retention**: 4 days
- **Long Polling**: 20 seconds
- **Dead Letter Queue**: For failed messages

#### SNS Topic
- **Protocol**: Email
- **Subscriptions**: Email notifications
- **Message Format**: JSON

#### ECS Cluster
- **Launch Type**: Fargate
- **Capacity Providers**: FARGATE, FARGATE_SPOT
- **Container Insights**: Enabled
- **Auto Scaling**: Configured for Event Service

#### Application Load Balancer
- **Type**: Application Load Balancer
- **Scheme**: Internet-facing
- **Health Checks**: /actuator/health
- **Target Groups**: Event Service tasks

### 4. IAM Roles

#### ECSTaskExecutionRole
- Allows ECS to pull images from ECR
- Allows writing to CloudWatch Logs

#### EventServiceTaskRole
- Allows sending messages to SQS
- Allows reading queue attributes

#### BookingProcessorTaskRole
- Allows receiving/deleting messages from SQS
- Allows publishing to SNS
- Allows writing to CloudWatch Logs

## Data Flow

### Event Registration Flow

1. **Client** → POST `/api/events/{id}/register`
2. **Event Service** validates request
3. **Event Service** creates booking record (PENDING)
4. **Event Service** increments event registration count
5. **Event Service** sends message to SQS
6. **Event Service** returns booking response with confirmation code
7. **Booking Processor** polls SQS queue
8. **Booking Processor** receives message
9. **Booking Processor** updates booking status to CONFIRMED
10. **Booking Processor** sends email via SNS
11. **Booking Processor** deletes message from queue
12. **User** receives confirmation email

### Event Creation Flow

1. **Client** → POST `/api/events`
2. **Event Service** validates request
3. **Event Service** creates event in database
4. **Event Service** returns created event

## Scalability Considerations

### Horizontal Scaling
- **Event Service**: Auto-scales based on CPU/memory metrics
- **Booking Processor**: Can scale based on SQS queue depth
- **RDS**: Can add read replicas for read-heavy workloads

### Vertical Scaling
- **RDS**: Can upgrade instance class
- **ECS Tasks**: Can increase CPU/memory allocation

### Performance Optimization
- **Connection Pooling**: HikariCP with 10 max connections
- **SQS Long Polling**: Reduces API calls
- **Database Indexing**: On frequently queried columns
- **Caching**: Can add Redis for frequently accessed data

## Failure Handling

### Retry Mechanisms
- **SQS**: Automatic retry with visibility timeout
- **Dead Letter Queue**: For messages that fail repeatedly
- **Database**: Connection retry with HikariCP

### Circuit Breakers
- Can implement Hystrix or Resilience4j for service calls
- Prevents cascade failures

### Monitoring
- **CloudWatch Logs**: All application logs
- **CloudWatch Metrics**: Queue depth, processing time
- **CloudWatch Alarms**: Error rates, queue backlog

## Security

### Network Security
- Private subnets for sensitive resources
- Security groups with least privilege
- No direct internet access to RDS

### Data Security
- RDS encryption at rest
- Secrets in environment variables (consider AWS Secrets Manager)
- IAM roles with least privilege

### Application Security
- Input validation on all endpoints
- SQL injection prevention via JPA
- XSS protection via Spring Security (can be added)

## Cost Optimization

### Development Environment
- Use smaller instance types
- Single AZ deployment
- Reduced backup retention

### Production Environment
- Multi-AZ for high availability
- Automated backups
- CloudWatch log retention policies
- S3 lifecycle policies for old logs

## Future Enhancements

1. **API Gateway**: Add API Gateway for rate limiting and API keys
2. **Cognito**: User authentication and authorization
3. **ElastiCache**: Redis for caching
4. **CloudFront**: CDN for static assets
5. **Lambda**: For serverless processing options
6. **EventBridge**: For event-driven architecture
7. **X-Ray**: Distributed tracing
8. **WAF**: Web Application Firewall

