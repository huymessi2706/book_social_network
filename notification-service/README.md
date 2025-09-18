# Notification service

## Prerequisites

### Mongodb
Install Mongodb from Docker Hub

`docker pull mongo:7.0`

Start Mongodb server at port 27017 with root username and password: root/root

`docker run -d --name mongodb -d  -e MONGO_INITDB_ROOT_USERNAME=root -e MONGO_INITDB_ROOT_PASSWORD=root -p 27017:27017 mongo:7.0`
