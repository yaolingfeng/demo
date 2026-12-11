# demo

Spring Boot 示例工程。

## 用户管理接口

基础路径 `/api/users`，密码使用 PBKDF2 加盐哈希存储，任何响应都不会返回密码或哈希。错误统一按 RFC 9457 `ProblemDetail` 返回。

| 方法 | 路径 | 说明 | 成功状态码 |
| --- | --- | --- | --- |
| POST | `/api/users` | 创建用户 | 201 + `Location` |
| GET | `/api/users` | 分页查询，支持 `keyword`、`status`、`role`、`page`、`size`、`sort`、`direction` | 200 |
| GET | `/api/users/{id}` | 查询用户详情 | 200 |
| PUT | `/api/users/{id}` | 更新资料（邮箱、显示名称、手机号、角色） | 200 |
| PATCH | `/api/users/{id}/status` | 修改状态：`ACTIVE` / `DISABLED` / `LOCKED` | 200 |
| PUT | `/api/users/{id}/password` | 重置密码 | 204 |
| DELETE | `/api/users/{id}` | 删除用户 | 204 |

创建示例：

```bash
curl -i -X POST http://localhost:8080/api/users \
  -H 'Content-Type: application/json' \
  -d '{"username":"alice","email":"alice@example.com","displayName":"Alice","phone":"13800000000","password":"Passw0rd123","role":"USER"}'
```

查询示例：

```bash
curl 'http://localhost:8080/api/users?keyword=ali&status=ACTIVE&page=0&size=20&sort=createdAt&direction=desc'
```

约定：

- 用户名 3-32 位，仅允许字母、数字、`_`、`.`、`-`，大小写不敏感且全局唯一；创建后不可修改。
- 邮箱、用户名重复返回 `409`，字段级校验失败返回 `400` 并在 `errors` 中列出字段。
- `sort` 支持 `id`、`username`、`email`、`createdAt`、`updatedAt`、`status`；`size` 上限 100。
- 用户数据当前保存在内存仓储 `InMemoryUserRepository`，重启后清空；接口层已与存储解耦，可替换为 JPA/MyBatis 实现。

## Getting Started

### Reference Documentation

For further reference, please consider the following sections:

* [Official Apache Maven documentation](https://maven.apache.org/guides/index.html)
* [Spring Boot Maven Plugin Reference Guide](https://docs.spring.io/spring-boot/4.1.0/maven-plugin)
* [Create an OCI image](https://docs.spring.io/spring-boot/4.1.0/maven-plugin/build-image.html)
* [Spring Web](https://docs.spring.io/spring-boot/4.1.0/reference/web/servlet.html)

### Guides

The following guides illustrate how to use some features concretely:

* [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)
* [Serving Web Content with Spring MVC](https://spring.io/guides/gs/serving-web-content/)
* [Building REST services with Spring](https://spring.io/guides/tutorials/rest/)

### Maven Parent overrides

Due to Maven's design, elements are inherited from the parent POM to the project POM.
While most of the inheritance is fine, it also inherits unwanted elements like `<license>` and `<developers>` from the parent.
To prevent this, the project POM contains empty overrides for these elements.
If you manually switch to a different parent and actually want the inheritance, you need to remove those overrides.
