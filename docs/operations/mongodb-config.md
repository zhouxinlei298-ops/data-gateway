# MongoDB 配置说明

> **📌 文档定位**　类型：操作指南 · 受众：运维 / 后端开发 · 状态：活文档 · 真相源：配置文件与代码（冲突时以配置为准）

## 1. 在 Nacos 中添加 MongoDB 配置

在 Nacos 配置中心（DataID: `data-gateway-server.yaml` 或 `data-gateway-server.properties`）中添加以下配置：

### YAML 格式

```yaml
spring:
  data:
    mongodb:
      uri: mongodb://admin:123456@172.16.200.235:27017/apollo_data_gateway?authSource=admin
```

### Properties 格式

```properties
spring.data.mongodb.uri=mongodb://admin:123456@172.16.200.235:27017/apollo_data_gateway?authSource=admin
```

## 2. 连接信息说明

| 参数 | 值 | 说明 |
|------|-----|------|
| 协议 | mongodb:// | MongoDB 连接协议 |
| 用户名 | admin | 数据库用户名 |
| 密码 | 123456 | 数据库密码 |
| 主机 | 172.16.200.235 | MongoDB 服务器地址 |
| 端口 | 27017 | MongoDB 端口 |
| 数据库 | apollo_data_gateway | 数据库名称 |
| 认证库 | admin | 认证数据库名 |

## 3. 验证配置

启动应用后，查看日志确认 MongoDB 连接成功：

```
MongoDB 连接成功: mongodb://admin:***@172.16.200.235:27017/apollo_data_gateway
```

## 4. 测试接口

配置完成后，可以测试以下接口：

1. **发送钉钉告警**: `POST /openapi/alarm/dingTalk`
2. **发送企业微信告警**: `POST /openapi/alarm/wechat`
