# 见微 · 非遗数字馆

一个介绍非物质文化遗产的展示站点。前端 Vue 3，后端 Spring Boot，数据存 MySQL。

最初是课程作业，后来一点点加东西，慢慢变成了现在这个样子：馆藏档案浏览之外，还有活动预约、榜单、知识闯关、心愿墙、签到积分、站内消息这些模块，右下角挂了一个 AI 导览，可以问馆藏相关的问题。

## 跑起来

需要 JDK 17、Maven、Node 18 以上、MySQL（5.7 或 8.0 都试过）。

**1. 数据库**

不用手动建库。后端启动时会执行 `backend/src/main/resources/db/schema.sql` 和 `data.sql`，脚本写成了幂等的，第一次启动自动建 `jianwei_ich` 库、建表、灌演示数据，之后重启不会重复插入。

数据库账号默认读环境变量，不配就用 `root` 空密码。自己电脑上有密码的话，起服务前设一下：

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的密码"
```

**2. 后端**

```powershell
cd backend
mvn spring-boot:run
```

默认 8080。如果 8080 被别的服务占了（我这台机器就是被系统组件占着），换个端口：

```powershell
$env:SERVER_PORT = "18080"
mvn spring-boot:run
```

**3. 前端**

```powershell
cd frontend
npm install
npm run dev
```

开发服务器默认把 `/api` 代理到 `http://localhost:8080`。后端换了端口的话：

```powershell
$env:VITE_API_TARGET = "http://127.0.0.1:18080"
npm run dev
```

打包用 `npm run build`，产物在 `dist`。

## 演示账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 普通用户 | visitor@feiyi.local | Visitor@123456 |
| 管理员 | admin@feiyi.local | Admin@123456 |

管理员能看到后台，用来增删改馆藏和活动。

## 目录

```
frontend/    Vue 3 + Vite + Element Plus
  src/views       页面（首页、馆藏列表、详情、活动、榜单、闯关、个人中心、后台……）
  src/components  页头页脚、馆藏卡片、公告条、AI 导览抽屉
  src/services    http.js 是 axios 实例，api.js 按模块封了接口
  src/stores      登录状态（一个 reactive 对象，没上 Pinia）
  src/styles      宣纸底色 + 朱砂点缀的那套样式
backend/     Spring Boot 3.2 + MyBatis
  src/main/java/com/jianwei/feiyi
    controller  按业务分，一共 18 个
    service / mapper / entity / dto
  src/main/resources
    db/         建表和种子数据
    mapper/     MyBatis XML
docs/        截图
```

## 几个实现上的选择

登录用的是 Session，没有发 Token。前端 axios 开了 `withCredentials`，后端 CORS 放行前端地址，这样浏览器里 Cookie 能带过去，也省得处理 token 过期和续期。

用户头像和活动封面上传走 `multipart`，文件落在 `backend/uploads`，单文件限制 5MB。

AI 导览默认不连外部大模型——没配 `OPENAI_API_KEY` 的时候走站内知识库检索，从馆藏数据里挑相关的几条拼成回答。配了 key 就转成调用 OpenAI 兼容接口，可以在 `application.yml` 里改 `OPENAI_BASE_URL` 指向别的服务。

## 截图

首页

![首页](docs/screenshots/home.jpg)

馆藏列表

![馆藏列表](docs/screenshots/archive.jpg)

档案详情

![档案详情](docs/screenshots/detail.jpg)

登录

![登录](docs/screenshots/login.jpg)

## 还没弄好的地方

- `data.sql` 里的馆藏文本是我自己整理的，出处没有逐条核对，真要引用得回原资料查。
- 接口和表结构改过好几轮，原来那两份接口清单、数据表说明已经对不上了，暂时没重写。
- 活动预约没有做并发控制，两个人同时抢最后一个席位有可能都成功。
- 上传的图片没有压缩，也没有清理机制，时间长了 `uploads` 会越来越大。
