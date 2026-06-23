// ============================================================================
//  AchieveMore - Azure infrastructure (Bicep)
//  Provisions everything the platform needs on Azure Container Apps:
//    - Log Analytics (observability)
//    - Azure Container Registry (image store)
//    - Container Apps Environment
//    - PostgreSQL Flexible Server (event store + read models)
//    - Event Hubs namespace with a Kafka-compatible endpoint (event broker)
//    - 3 Container Apps (command / query / notification)
//
//  Deploy:
//    az group create -n achievemore-rg -l centralindia
//    az deployment group create -g achievemore-rg -f infra/main.bicep \
//        -p namePrefix=achievemore pgAdminPassword='<StrongPassw0rd!>'
// ============================================================================

@description('Short prefix for all resource names (lowercase, no spaces).')
param namePrefix string = 'achievemore'

@description('Azure region. centralindia / southindia are closest for India.')
param location string = resourceGroup().location

@description('PostgreSQL administrator login.')
param pgAdminUser string = 'achieve'

@secure()
@description('PostgreSQL administrator password.')
param pgAdminPassword string

@description('Container image tag to deploy (usually the git SHA).')
param imageTag string = 'latest'

var acrName = '${namePrefix}acr${uniqueString(resourceGroup().id)}'
var logName = '${namePrefix}-logs'
var envName = '${namePrefix}-env'
var pgName  = '${namePrefix}-pg-${uniqueString(resourceGroup().id)}'
var ehNamespace = '${namePrefix}-kafka-${uniqueString(resourceGroup().id)}'
var dbName = 'achievemore'
var topicName = 'task-events'

// ---------------------------------------------------------------------------
// Observability
// ---------------------------------------------------------------------------
resource logs 'Microsoft.OperationalInsights/workspaces@2023-09-01' = {
  name: logName
  location: location
  properties: {
    sku: { name: 'PerGB2018' }
    retentionInDays: 30
  }
}

// ---------------------------------------------------------------------------
// Container registry
// ---------------------------------------------------------------------------
resource acr 'Microsoft.ContainerRegistry/registries@2023-11-01-preview' = {
  name: acrName
  location: location
  sku: { name: 'Basic' }
  properties: { adminUserEnabled: true }
}

// ---------------------------------------------------------------------------
// Event Hubs (Kafka-compatible broker)
// ---------------------------------------------------------------------------
resource eventHubs 'Microsoft.EventHub/namespaces@2024-01-01' = {
  name: ehNamespace
  location: location
  sku: { name: 'Standard', tier: 'Standard', capacity: 1 }  // Kafka needs Standard+
  properties: { kafkaEnabled: true }
}

resource taskTopic 'Microsoft.EventHub/namespaces/eventhubs@2024-01-01' = {
  parent: eventHubs
  name: topicName
  properties: {
    partitionCount: 3
    messageRetentionInDays: 1
  }
}

// ---------------------------------------------------------------------------
// PostgreSQL Flexible Server (Burstable B1ms - cheapest, free-tier friendly)
// ---------------------------------------------------------------------------
resource postgres 'Microsoft.DBforPostgreSQL/flexibleServers@2024-08-01' = {
  name: pgName
  location: location
  sku: { name: 'Standard_B1ms', tier: 'Burstable' }
  properties: {
    version: '16'
    administratorLogin: pgAdminUser
    administratorLoginPassword: pgAdminPassword
    storage: { storageSizeGB: 32 }
    backup: { backupRetentionDays: 7 }
  }
}

resource pgDatabase 'Microsoft.DBforPostgreSQL/flexibleServers/databases@2024-08-01' = {
  parent: postgres
  name: dbName
}

// Allow other Azure services (Container Apps) to reach the database.
resource pgFirewall 'Microsoft.DBforPostgreSQL/flexibleServers/firewallRules@2024-08-01' = {
  parent: postgres
  name: 'AllowAzureServices'
  properties: { startIpAddress: '0.0.0.0', endIpAddress: '0.0.0.0' }
}

// ---------------------------------------------------------------------------
// Container Apps environment
// ---------------------------------------------------------------------------
resource env 'Microsoft.App/managedEnvironments@2024-03-01' = {
  name: envName
  location: location
  properties: {
    appLogsConfiguration: {
      destination: 'log-analytics'
      logAnalyticsConfiguration: {
        customerId: logs.properties.customerId
        sharedKey: logs.listKeys().primarySharedKey
      }
    }
  }
}

// Reusable Kafka + datasource env vars for each app.
var kafkaBootstrap = '${ehNamespace}.servicebus.windows.net:9093'
var datasourceUrl = 'jdbc:postgresql://${pgName}.postgres.database.azure.com:5432/${dbName}?sslmode=require'

// Pull image credentials from ACR.
var acrServer = acr.properties.loginServer
var acrCreds = acr.listCredentials()

// Helper to build one container app (DRY via module would be cleaner; inlined for readability).
resource commandApp 'Microsoft.App/containerApps@2024-03-01' = {
  name: '${namePrefix}-command'
  location: location
  properties: {
    managedEnvironmentId: env.id
    configuration: {
      ingress: { external: true, targetPort: 8081 }
      registries: [ { server: acrServer, username: acrCreds.username, passwordSecretRef: 'acr-pwd' } ]
      secrets: [
        { name: 'acr-pwd', value: acrCreds.passwords[0].value }
        { name: 'pg-pwd', value: pgAdminPassword }
      ]
    }
    template: {
      containers: [ {
        name: 'command'
        image: '${acrServer}/task-command-service:${imageTag}'
        resources: { cpu: json('0.5'), memory: '1Gi' }
        env: [
          { name: 'SPRING_DATASOURCE_URL', value: datasourceUrl }
          { name: 'SPRING_DATASOURCE_USERNAME', value: pgAdminUser }
          { name: 'SPRING_DATASOURCE_PASSWORD', secretRef: 'pg-pwd' }
          { name: 'SPRING_KAFKA_BOOTSTRAP_SERVERS', value: kafkaBootstrap }
        ]
      } ]
      scale: { minReplicas: 1, maxReplicas: 3 }
    }
  }
}

resource queryApp 'Microsoft.App/containerApps@2024-03-01' = {
  name: '${namePrefix}-query'
  location: location
  properties: {
    managedEnvironmentId: env.id
    configuration: {
      ingress: { external: true, targetPort: 8082 }
      registries: [ { server: acrServer, username: acrCreds.username, passwordSecretRef: 'acr-pwd' } ]
      secrets: [
        { name: 'acr-pwd', value: acrCreds.passwords[0].value }
        { name: 'pg-pwd', value: pgAdminPassword }
      ]
    }
    template: {
      containers: [ {
        name: 'query'
        image: '${acrServer}/task-query-service:${imageTag}'
        resources: { cpu: json('0.5'), memory: '1Gi' }
        env: [
          { name: 'SPRING_DATASOURCE_URL', value: datasourceUrl }
          { name: 'SPRING_DATASOURCE_USERNAME', value: pgAdminUser }
          { name: 'SPRING_DATASOURCE_PASSWORD', secretRef: 'pg-pwd' }
          { name: 'SPRING_KAFKA_BOOTSTRAP_SERVERS', value: kafkaBootstrap }
        ]
      } ]
      scale: { minReplicas: 1, maxReplicas: 3 }
    }
  }
}

resource notifyApp 'Microsoft.App/containerApps@2024-03-01' = {
  name: '${namePrefix}-notify'
  location: location
  properties: {
    managedEnvironmentId: env.id
    configuration: {
      ingress: { external: true, targetPort: 8083 }
      registries: [ { server: acrServer, username: acrCreds.username, passwordSecretRef: 'acr-pwd' } ]
      secrets: [ { name: 'acr-pwd', value: acrCreds.passwords[0].value } ]
    }
    template: {
      containers: [ {
        name: 'notify'
        image: '${acrServer}/notification-service:${imageTag}'
        resources: { cpu: json('0.5'), memory: '1Gi' }
        env: [
          { name: 'SPRING_KAFKA_BOOTSTRAP_SERVERS', value: kafkaBootstrap }
        ]
      } ]
      scale: { minReplicas: 1, maxReplicas: 3 }
    }
  }
}

output acrLoginServer string = acrServer
output commandUrl string = 'https://${commandApp.properties.configuration.ingress.fqdn}'
output queryUrl string = 'https://${queryApp.properties.configuration.ingress.fqdn}'
output notifyUrl string = 'https://${notifyApp.properties.configuration.ingress.fqdn}'
