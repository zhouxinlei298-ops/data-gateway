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

## 3. 创建 MongoDB 文本索引

连接到 MongoDB 后，执行以下命令创建文本索引：

```javascript
// 切换到数据库
use apollo_data_gateway

// 创建文本索引（支持内容搜索）
db.alarm_push_log.createIndex(
  { title: "text", plainText: "text" },
  { weights: { title: 2, plainText: 1 }, name: "alarm_text_index" }
)

// 验证索引创建成功
db.alarm_push_log.getIndexes()
```

## 4. 验证配置

启动应用后，查看日志确认 MongoDB 连接成功：

```
MongoDB 连接成功: mongodb://admin:***@172.16.200.235:27017/apollo_data_gateway
```

## 5. 测试接口

配置完成后，可以测试以下接口：

1. **发送钉钉告警**: `POST /openapi/alarm/dingTalk`
2. **发送企业微信告警**: `POST /openapi/alarm/wechat`
3. **分页查询（支持关键字搜索）**: `POST /admin/alarm-push-log/page`
   - 传入 `keyword` 参数时使用文本搜索
   - 不传 `keyword` 时使用普通条件查询
4. **详情查询**: `GET /admin/alarm-push-log/getById?id=xxx`
5. **统计汇总**: `POST /admin/alarm-push-log/statistics`

## 6. 注意事项

> ⚠️ **文本索引必须手动创建**
>
> Spring Data MongoDB 不支持通过注解自动创建文本索引，请务必在 MongoDB 中手动执行第 3 步的索引创建命令。
>
> 如果不创建文本索引，当传入 `keyword` 参数进行搜索时会报错。
