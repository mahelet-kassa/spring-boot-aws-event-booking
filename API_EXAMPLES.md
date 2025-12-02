# API Examples

This document provides examples of how to use the Event Booking System API.

## Base URL

- **Local**: `http://localhost:8080`
- **AWS**: `http://<ALB_DNS_NAME>` (from CloudFormation outputs)

## Authentication

Currently, the API does not require authentication. In production, you should add:
- API Gateway with API keys
- AWS Cognito for user authentication
- OAuth2/JWT tokens

## Event Management

### Create an Event

```bash
curl -X POST http://localhost:8080/api/events \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Spring Boot Workshop",
    "description": "Learn Spring Boot from scratch",
    "eventDate": "2024-12-31T10:00:00",
    "location": "Virtual - Zoom",
    "maxCapacity": 100
  }'
```

**Response:**
```json
{
  "id": 1,
  "title": "Spring Boot Workshop",
  "description": "Learn Spring Boot from scratch",
  "eventDate": "2024-12-31T10:00:00",
  "location": "Virtual - Zoom",
  "maxCapacity": 100,
  "currentRegistrations": 0,
  "status": "ACTIVE",
  "createdAt": "2024-01-15T12:00:00",
  "updatedAt": "2024-01-15T12:00:00"
}
```

### Get All Events

```bash
curl http://localhost:8080/api/events
```

### Get Upcoming Events Only

```bash
curl http://localhost:8080/api/events?upcoming=true
```

### Get Event by ID

```bash
curl http://localhost:8080/api/events/1
```

### Update an Event

```bash
curl -X PUT http://localhost:8080/api/events/1 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Advanced Spring Boot Workshop",
    "description": "Advanced Spring Boot concepts",
    "eventDate": "2024-12-31T10:00:00",
    "location": "Virtual - Zoom",
    "maxCapacity": 150
  }'
```

### Delete an Event

```bash
curl -X DELETE http://localhost:8080/api/events/1
```

## Booking Management

### Register for an Event

```bash
curl -X POST http://localhost:8080/api/events/1/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.doe@example.com",
    "name": "John Doe"
  }'
```

**Response:**
```json
{
  "id": 1,
  "eventId": 1,
  "eventTitle": "Spring Boot Workshop",
  "email": "john.doe@example.com",
  "name": "John Doe",
  "status": "PENDING",
  "confirmationCode": "A1B2C3D4",
  "createdAt": "2024-01-15T12:05:00"
}
```

**Note**: The booking status will change to `CONFIRMED` after the Booking Processor processes the message from SQS and sends the confirmation email.

### Cancel a Booking

```bash
curl -X DELETE http://localhost:8080/api/bookings/1
```

### Get Bookings for an Event

```bash
curl http://localhost:8080/api/events/1/bookings
```

**Response:**
```json
[
  {
    "id": 1,
    "eventId": 1,
    "eventTitle": "Spring Boot Workshop",
    "email": "john.doe@example.com",
    "name": "John Doe",
    "status": "CONFIRMED",
    "confirmationCode": "A1B2C3D4",
    "createdAt": "2024-01-15T12:05:00"
  }
]
```

### Get Bookings by Email

```bash
curl "http://localhost:8080/api/bookings?email=john.doe@example.com"
```

## Health Check

### Application Health

```bash
curl http://localhost:8080/actuator/health
```

**Response:**
```json
{
  "status": "UP"
}
```

### Application Info

```bash
curl http://localhost:8080/actuator/info
```

### Application Metrics

```bash
curl http://localhost:8080/actuator/metrics
```

## Complete Workflow Example

### 1. Create an Event

```bash
EVENT_ID=$(curl -s -X POST http://localhost:8080/api/events \
  -H "Content-Type: application/json" \
  -d '{
    "title": "AWS Cloud Architecture Workshop",
    "description": "Learn to design scalable cloud architectures",
    "eventDate": "2024-12-31T14:00:00",
    "location": "Virtual - Microsoft Teams",
    "maxCapacity": 50
  }' | jq -r '.id')

echo "Created event with ID: $EVENT_ID"
```

### 2. Register Multiple Users

```bash
# Register user 1
curl -X POST http://localhost:8080/api/events/$EVENT_ID/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "alice@example.com",
    "name": "Alice Smith"
  }'

# Register user 2
curl -X POST http://localhost:8080/api/events/$EVENT_ID/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "bob@example.com",
    "name": "Bob Johnson"
  }'
```

### 3. Check Event Status

```bash
curl http://localhost:8080/api/events/$EVENT_ID
```

### 4. View All Bookings

```bash
curl http://localhost:8080/api/events/$EVENT_ID/bookings
```

### 5. Cancel a Booking

```bash
BOOKING_ID=1
curl -X DELETE http://localhost:8080/api/bookings/$BOOKING_ID
```

## Error Responses

### Validation Error

**Request:**
```bash
curl -X POST http://localhost:8080/api/events \
  -H "Content-Type: application/json" \
  -d '{
    "title": "",
    "eventDate": "2020-01-01T10:00:00"
  }'
```

**Response (400 Bad Request):**
```json
{
  "title": "Title is required",
  "eventDate": "Event date must be in the future",
  "location": "Location is required",
  "maxCapacity": "Max capacity is required"
}
```

### Event Not Found

**Request:**
```bash
curl http://localhost:8080/api/events/999
```

**Response (400 Bad Request):**
```json
{
  "error": "Event not found with id: 999"
}
```

### Event Full

**Request:**
```bash
curl -X POST http://localhost:8080/api/events/1/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "name": "User Name"
  }'
```

**Response (400 Bad Request):**
```json
{
  "error": "Event is full"
}
```

### Already Registered

**Response (400 Bad Request):**
```json
{
  "error": "Already registered for this event"
}
```

## Testing with Postman

1. Import the following collection:

```json
{
  "info": {
    "name": "Event Booking System",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "item": [
    {
      "name": "Create Event",
      "request": {
        "method": "POST",
        "header": [
          {
            "key": "Content-Type",
            "value": "application/json"
          }
        ],
        "body": {
          "mode": "raw",
          "raw": "{\n  \"title\": \"Test Event\",\n  \"description\": \"Test Description\",\n  \"eventDate\": \"2024-12-31T10:00:00\",\n  \"location\": \"Virtual\",\n  \"maxCapacity\": 100\n}"
        },
        "url": {
          "raw": "{{baseUrl}}/api/events",
          "host": ["{{baseUrl}}"],
          "path": ["api", "events"]
        }
      }
    },
    {
      "name": "Register for Event",
      "request": {
        "method": "POST",
        "header": [
          {
            "key": "Content-Type",
            "value": "application/json"
          }
        ],
        "body": {
          "mode": "raw",
          "raw": "{\n  \"email\": \"test@example.com\",\n  \"name\": \"Test User\"\n}"
        },
        "url": {
          "raw": "{{baseUrl}}/api/events/1/register",
          "host": ["{{baseUrl}}"],
          "path": ["api", "events", "1", "register"]
        }
      }
    }
  ],
  "variable": [
    {
      "key": "baseUrl",
      "value": "http://localhost:8080"
    }
  ]
}
```

2. Set the `baseUrl` variable to your API endpoint
3. Run the requests

## Testing with JavaScript/Node.js

```javascript
const axios = require('axios');

const API_BASE_URL = 'http://localhost:8080';

async function createEvent() {
  try {
    const response = await axios.post(`${API_BASE_URL}/api/events`, {
      title: 'JavaScript Workshop',
      description: 'Learn modern JavaScript',
      eventDate: '2024-12-31T10:00:00',
      location: 'Virtual',
      maxCapacity: 50
    });
    console.log('Event created:', response.data);
    return response.data.id;
  } catch (error) {
    console.error('Error creating event:', error.response?.data || error.message);
  }
}

async function registerForEvent(eventId) {
  try {
    const response = await axios.post(
      `${API_BASE_URL}/api/events/${eventId}/register`,
      {
        email: 'user@example.com',
        name: 'Test User'
      }
    );
    console.log('Registration successful:', response.data);
  } catch (error) {
    console.error('Error registering:', error.response?.data || error.message);
  }
}

// Usage
(async () => {
  const eventId = await createEvent();
  if (eventId) {
    await registerForEvent(eventId);
  }
})();
```

## Testing with Python

```python
import requests
import json

API_BASE_URL = 'http://localhost:8080'

def create_event():
    response = requests.post(
        f'{API_BASE_URL}/api/events',
        json={
            'title': 'Python Workshop',
            'description': 'Learn Python programming',
            'eventDate': '2024-12-31T10:00:00',
            'location': 'Virtual',
            'maxCapacity': 50
        }
    )
    response.raise_for_status()
    event = response.json()
    print(f'Event created: {event["id"]}')
    return event['id']

def register_for_event(event_id):
    response = requests.post(
        f'{API_BASE_URL}/api/events/{event_id}/register',
        json={
            'email': 'user@example.com',
            'name': 'Test User'
        }
    )
    response.raise_for_status()
    booking = response.json()
    print(f'Registration successful: {booking["confirmationCode"]}')

if __name__ == '__main__':
    event_id = create_event()
    register_for_event(event_id)
```

